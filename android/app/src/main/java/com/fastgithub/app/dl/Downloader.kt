package com.fastgithub.app.dl

import com.fastgithub.app.data.Hx
import okhttp3.Request
import java.io.File
import java.io.RandomAccessFile
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * 多通道分片下载器：和桌面版同一套策略。
 *  · 一条通道慢/失败自动换下一条，分片按 8MB 错开起始通道
 *  · 断点续传按分片记录（.part.state），重启后已下完的分片不重下
 *  · 下完比对官方 SHA256（release 资产里 GitHub 提供的 digest）
 */
class Downloader(
    private val url: String,
    private val sources: List<String>,
    private val saveFile: File,
    private val concurrency: Int = 16,
    private val expectedSize: Long = -1,
    private val expectedSha: String = "",
    private val maxBps: Long = 0
) {

    private class Seg(var start: Long, var end: Long) {
        var written = 0L
        var done = false
        var taken = false
        var fails = 0
        val length: Long get() = if (end >= start) end - start + 1 else 0
    }

    private val partFile = File(saveFile.absolutePath + ".part")
    private val stateFile = File(saveFile.absolutePath + ".part.state")
    private val segLock = Any()
    private val ioLock = Any()
    private val segs = ArrayList<Seg>()
    private val written = AtomicLong(0)
    private var raf: RandomAccessFile? = null

    @Volatile var stop = false
    @Volatile var pause = false
    @Volatile var size = -1L
        private set
    @Volatile var error: String? = null
        private set
    @Volatile var singleMode = false
        private set
    @Volatile var finished = false
        private set
    @Volatile private var failedSegs = 0

    val partPath: String get() = partFile.absolutePath

    fun cancel() {
        stop = true
    }

    /** 阻塞执行；返回是否成功 */
    fun run(onTick: (done: Long, total: Long, bps: Double) -> Unit): Boolean {
        try {
            init()
            if (finished) return true

            val workers = if (singleMode) 1 else maxOf(1, minOf(concurrency, segs.size))
            val threads = ArrayList<Thread>()
            for (i in 0 until workers) {
                val t = Thread { workerLoop() }
                t.isDaemon = true
                threads.add(t)
                t.start()
            }

            val startAt = System.currentTimeMillis()
            while (threads.any { it.isAlive }) {
                Thread.sleep(250)
                val now = written.get()
                val elapsed = (System.currentTimeMillis() - startAt) / 1000.0
                val bps = if (elapsed > 0.5) now / elapsed else 0.0
                onTick(now, size, bps)
            }
            threads.forEach { it.join(1000) }
            onTick(written.get(), size, 0.0)

            if (stop) return false
            if (failedSegs > 0 || !allDone()) {
                error = "有分片下载失败（已试过全部通道），已下载部分会保留，可稍后续传"
                flush()
                return false
            }
            return complete()
        } catch (e: Exception) {
            error = "下载失败：" + (e.message ?: e.javaClass.simpleName)
            flush()
            return false
        } finally {
            try { raf?.close() } catch (_: Exception) { }
            raf = null
        }
    }

    // ------------------------------------------------------------------ 初始化

    private fun init() {
        saveFile.parentFile?.mkdirs()
        size = if (expectedSize > 0) expectedSize else detectSize()

        if (size <= 0) {
            // 拿不到大小（chunked），退化成单连接顺序下载
            singleMode = true
            segs.add(Seg(0, -1))
            raf = RandomAccessFile(partFile, "rw")
            raf!!.setLength(0)
            return
        }

        if (saveFile.exists() && saveFile.length() == size) {
            finished = true
            return
        }

        buildSegments()

        val reuse = partFile.exists() && partFile.length() == size
        raf = RandomAccessFile(partFile, "rw")
        if (!reuse) {
            raf!!.setLength(size)
            try { stateFile.delete() } catch (_: Exception) { }
        } else {
            loadState()
        }
    }

    private fun detectSize(): Long {
        for (src in sources) {
            try {
                val n = Hx.remoteSize(src)
                if (n > 0) return n
            } catch (_: Exception) { }
        }
        return -1
    }

    private fun buildSegments() {
        var segSize = size / maxOf(1, concurrency * 4)
        if (segSize < (1L shl 20)) segSize = 1L shl 20
        if (segSize > (8L shl 20)) segSize = 8L shl 20
        var pos = 0L
        while (pos < size) {
            var end = pos + segSize - 1
            if (end >= size) end = size - 1
            segs.add(Seg(pos, end))
            pos = end + 1
        }
    }

    private fun loadState() {
        try {
            if (!stateFile.exists()) return
            stateFile.forEachLine { line ->
                val p = line.trim().split('-')
                if (p.size == 2) {
                    val st = p[0].toLongOrNull()
                    val en = p[1].toLongOrNull()
                    if (st != null && en != null) {
                        segs.firstOrNull { it.start == st && it.end == en }?.let {
                            it.done = true
                            it.written = it.length
                            written.addAndGet(it.length)
                        }
                    }
                }
            }
        } catch (_: Exception) { }
    }

    private fun appendState(s: Seg) {
        try { stateFile.appendText("${s.start}-${s.end}\n") } catch (_: Exception) { }
    }

    // ------------------------------------------------------------------ 调度

    private fun workerLoop() {
        while (!stop) {
            val s = takeNext() ?: return
            while (pause && !stop) Thread.sleep(200)
            if (stop) return

            val ok = fetchSegment(s)
            synchronized(segLock) {
                s.taken = false
                if (ok) {
                    s.done = true
                    s.written = s.length
                    appendState(s)
                    if (s.fails > 0) { failedSegs -= s.fails; s.fails = 0 }
                } else if (!stop) {
                    s.fails++
                    failedSegs++
                }
            }
        }
    }

    private fun takeNext(): Seg? = synchronized(segLock) {
        for (s in segs) {
            if (!s.done && !s.taken && s.fails < 3) {
                s.taken = true
                return s
            }
        }
        null
    }

    private fun allDone(): Boolean = synchronized(segLock) { segs.all { it.done } }

    private fun fetchSegment(s: Seg): Boolean {
        val n = sources.size
        if (n == 0) return false
        val offset = ((s.start / (8L shl 20)) % n).toInt()
        for (attempt in 0..n) {
            if (stop) return false
            val src = sources[(offset + attempt) % n]
            if (fetchOnce(s, src)) return true
        }
        return false
    }

    private fun fetchOnce(s: Seg, src: String): Boolean {
        val from = s.start + s.written
        if (s.end >= 0 && from > s.end) return true

        val b = Request.Builder().url(src)
            .header("User-Agent", Hx.UA)
            .header("Accept-Encoding", "identity")
        if (!singleMode) b.header("Range", "bytes=$from-${s.end}")
        val call = Hx.client().newCall(b.build())
        val startedAt = System.currentTimeMillis()

        try {
            call.execute().use { resp ->
                if (!resp.isSuccessful) return false
                if (Hx.isHtmlError(resp.header("Content-Type"), src)) return false
                if (!singleMode && resp.code != 206) return false
                val body = resp.body ?: return false

                val input = body.byteStream()
                val buf = ByteArray(128 * 1024)
                var pos = from
                val end = s.end
                while ((end < 0 || pos <= end) && !stop) {
                    while (pause && !stop) Thread.sleep(150)
                    if (stop) return false
                    val want = if (end < 0) buf.size else minOf(buf.size.toLong(), end - pos + 1).toInt()
                    val n = input.read(buf, 0, want)
                    if (n <= 0) break
                    synchronized(ioLock) {
                        raf?.seek(pos)
                        raf?.write(buf, 0, n)
                    }
                    pos += n
                    s.written += n
                    val total = written.addAndGet(n.toLong())

                    // 全局限速：累计字节换算成“最早允许的时间点”，超了就睡
                    if (maxBps > 0) {
                        val allowed = total * 1000 / maxBps
                        val elapsed = System.currentTimeMillis() - startedAt
                        if (allowed > elapsed) {
                            Thread.sleep(minOf(300L, allowed - elapsed))
                        }
                    }
                }
                return end < 0 || pos > end
            }
        } catch (e: Exception) {
            return false
        } finally {
            try { call.cancel() } catch (_: Exception) { }
        }
    }

    // ------------------------------------------------------------------ 收尾

    private fun flush() {
        try { raf?.fd?.sync() } catch (_: Exception) { }
    }

    private fun complete(): Boolean {
        flush()
        try { raf?.close() } catch (_: Exception) { }
        raf = null

        if (size > 0 && partFile.length() != size) {
            error = "文件大小与预期不符，可能被截断"
            return false
        }
        if (expectedSha.isNotBlank()) {
            val got = sha256(partFile)
            if (!got.equals(expectedSha, ignoreCase = true)) {
                error = "SHA256 校验不通过（文件可能被中转篡改或下载不完整）"
                return false
            }
        }
        try {
            if (saveFile.exists()) saveFile.delete()
            if (!partFile.renameTo(saveFile)) {
                partFile.copyTo(saveFile, overwrite = true)
                partFile.delete()
            }
            stateFile.delete()
        } catch (e: Exception) {
            error = "保存文件失败：" + (e.message ?: "")
            return false
        }
        finished = true
        return true
    }

    companion object {
        fun sha256(f: File): String {
            val md = MessageDigest.getInstance("SHA-256")
            f.inputStream().use { ins ->
                val buf = ByteArray(256 * 1024)
                while (true) {
                    val n = ins.read(buf)
                    if (n <= 0) break
                    md.update(buf, 0, n)
                }
            }
            val sb = StringBuilder()
            for (b in md.digest()) sb.append(String.format("%02x", b))
            return sb.toString()
        }

        fun digestOf(raw: String): String {
            val s = raw.trim()
            return if (s.startsWith("sha256:", true)) s.substring(7) else s
        }
    }
}
