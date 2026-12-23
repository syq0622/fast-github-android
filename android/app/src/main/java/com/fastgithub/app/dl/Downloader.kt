package com.fastgithub.app.dl

import com.fastgithub.app.data.Hx
import okhttp3.Request
import java.io.File
import java.io.RandomAccessFile
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

/**
 * 分片下载器（5.7 重写）。
 *
 * 老版本的问题：每个分片都在 11 条通道里轮着试，而其中大半是死链或秒回 502，
 * 每条又要等满 40 秒读超时 —— 越下越慢，最后所有分片都判定失败。
 * 现在改成：
 *  · 先花几秒「探路」：每个通道发一个 64KB 的 Range 请求，只留真的回了 206 的，
 *    按实测速度排序，取最快的一条当主通道，其余当备胎（不再无脑撒）
 *  · 分片固定 2MB（不随并发数变），跨次续传时边界稳定，已下的分片和半截分片都能接上
 *  · 速度用滚动窗口算瞬时值（不再是「总字节 / 总耗时」那种一路往下掉的假数据）
 *  · 暂停 / 停止 / 失败都有明确结果，.part 与 .part.state 保留，续传不重下
 */
class Downloader(
    private val url: String,
    private val sources: List<String>,
    private val saveFile: File,
    private val concurrency: Int = 8,
    private val expectedSize: Long = -1,
    private val expectedSha: String = "",
    private val maxBps: Long = 0
) {

    enum class Result { DONE, PAUSED, STOPPED, FAILED }

    private class Seg(val start: Long, val end: Long) {
        @Volatile var written = 0L
        @Volatile var done = false
        @Volatile var taken = false
        var fails = 0
        val length: Long get() = if (end >= start) end - start + 1 else 0
    }

    /** 探路结果：一个真的能按 Range 取数据的通道 */
    private class Chan(val url: String, val ms: Long, val kbps: Double) {
        @Volatile var fails = 0
        @Volatile var lastFail = 0L
        /** 实测速度（KB/s，滑动加权）。探路只给初值，真正排序靠下起来的数据 */
        @Volatile var ewma = kbps
        @Volatile var measured = kbps > 0
        val score: Double get() = if (measured) ewma else -1.0
    }

    private val partFile = File(saveFile.absolutePath + ".part")
    private val stateFile = File(saveFile.absolutePath + ".part.state")
    private val segLock = Any()
    /** 这个文件用过哪几条通道：混通道拼分片时，万一镜像缓存的是旧版本，SHA 会不过 */
    private val usedHosts = java.util.Collections.synchronizedSet(HashSet<String>())
    private var singleChannelRetry = false
    /** 速度掉下去要马上换通道：中转站都是「开头给满、下到一定量就掐」，硬耗在同一条上只会越来越慢 */
    @Volatile private var rotateNow = false
    private val banned = HashMap<String, Long>()
    private val ioLock = Any()
    private val segs = ArrayList<Seg>()
    private val written = AtomicLong(0)
    private var raf: RandomAccessFile? = null
    /** 定位写：FileChannel.write(buf, pos) 不带文件位置状态，多线程可以同时写不同分片，不用抢锁 */
    private val fc: java.nio.channels.FileChannel? get() = raf?.channel

    /** 正在跑的连接：暂停/停止时直接掐掉，读取立刻返回，不用等满读超时 */
    private val activeCalls = java.util.Collections.synchronizedList(ArrayList<okhttp3.Call>())

    private val dlClient: okhttp3.OkHttpClient by lazy {
        Hx.client().newBuilder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    @Volatile private var stopFlag = false
    @Volatile private var pauseFlag = false

    var stop: Boolean
        get() = stopFlag
        set(v) {
            stopFlag = v
            if (v) cancelActive()
        }

    var pause: Boolean
        get() = pauseFlag
        set(v) {
            pauseFlag = v
            if (v) cancelActive()
        }

    private fun cancelActive() {
        synchronized(activeCalls) {
            for (c in activeCalls) try { c.cancel() } catch (_: Exception) { }
            activeCalls.clear()
        }
    }

    private fun track(c: okhttp3.Call): okhttp3.Call {
        activeCalls.add(c)
        if (stop || pause) cancelActive()
        return c
    }

    private fun untrack(c: okhttp3.Call) {
        activeCalls.remove(c)
    }

    @Volatile var size = -1L
        private set
    @Volatile var error: String? = null
        private set
    @Volatile var finished = false
        private set

    /** 连接断了正在重连（界面显示「重连中」，避免用户看到的是一动不动的 0 KB/s） */
    @Volatile var retrying = false
        private set

    /** 当前实际在用的通道（短名，给界面显示） */
    @Volatile var channel: String = ""
        private set

    /** 阶段文案：一个字节都没进来时，界面至少要说清在干嘛（探测通道 / 换通道） */
    @Volatile var phase: String = ""
    /** 这次任务实际在用的几条通道，给界面显示（多通道并发时不能只显示最后一条） */
    @Volatile var channelLabel: String = ""
        private set

    /** 最后一条失败的原因，全挂时原文抛给用户，别只说「下载失败」 */
    @Volatile var lastProblem: String? = null
        private set

    val partPath: String get() = partFile.absolutePath

    fun cancel() {
        stop = true
    }

    fun run(onTick: (done: Long, total: Long, bps: Double) -> Unit): Result {
        try {
            init()
            if (finished) return Result.DONE

            if (size <= 0) return streamOnce(onTick)
            val chans = probe()
            if (chans.isEmpty()) {
                // 一条能 Range 的都没有：退回单连接整文件下载
                return streamOnce(onTick)
            }
            channel = shortName(chans[0].url)
            phase = ""
            val r = multi(withFallback(chans), onTick)
            if (r != Result.DONE) flush()
            return r
        } catch (e: Exception) {
            error = "下载失败：" + (e.message ?: e.javaClass.simpleName)
            flush()
            return Result.FAILED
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
            raf = RandomAccessFile(partFile, "rw")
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

    /**
     * 固定 512KB 一片（以前 2MB）：14MB 的文件只切 8 片，16 路并发最多只能开 8 路，
     * 片下完一片就少一路，越到后面连接越少、看着就是「一开始几 MB，后来几十 KB」。
     * 分片边界固定，重启/改并发数都能对上，续传不受影响。
     */
    private fun buildSegments() {
        val segSize = 512L shl 10
        var pos = 0L
        while (pos < size) {
            var end = pos + segSize - 1
            if (end >= size) end = size - 1
            segs.add(Seg(pos, end))
            pos = end + 1
        }
    }

    /** 状态行：start-end-written（written == 长度即已下完） */
    private fun loadState() {
        try {
            if (!stateFile.exists()) return
            stateFile.forEachLine { line ->
                val p = line.trim().split('-')
                if (p.size >= 2) {
                    val st = p[0].toLongOrNull()
                    val en = p[1].toLongOrNull()
                    val wr = if (p.size >= 3) p[2].toLongOrNull() ?: 0L else -1L
                    if (st != null && en != null) {
                        segs.firstOrNull { it.start == st && it.end == en }?.let {
                            val len = it.length
                            val have = if (wr < 0) len else wr.coerceIn(0L, len)
                            it.written = have
                            it.done = have >= len
                            written.addAndGet(have)
                        }
                    }
                }
            }
        } catch (_: Exception) { }
    }

    /** 清空重来（混通道校验不过时用）：分片进度、.part 内容、状态文件一起归零 */
    private fun resetAll() {
        synchronized(segLock) {
            for (s in segs) { s.written = 0; s.done = false; s.fails = 0 }
            written.set(0)
        }
        try {
            raf?.setLength(0)
            raf?.setLength(size)
        } catch (_: Exception) { }
        try { stateFile.delete() } catch (_: Exception) { }
    }

    /** 整份重写状态（比逐行追加可靠：暂停/停止时也不会漏） */
    private fun saveState() {
        try {
            val sb = StringBuilder()
            synchronized(segLock) {
                for (s in segs) if (s.written > 0) sb.append(s.start).append('-').append(s.end).append('-').append(s.written).append('\n')
            }
            stateFile.writeText(sb.toString())
        } catch (_: Exception) { }
    }

    // ------------------------------------------------------------------ 探路

    /**
     * 探路分两批：先直连 + 两条镜像（够快了），全不通再测剩下的备胎。
     * 之前一次性并发十条、每条都要等到超时，开局就能卡你半分钟，看起来就是「0 B 不动」。
     */
    private fun probe(force: Boolean = false): List<Chan> {
        if (sources.isEmpty()) return emptyList()
        val ck = cacheKey()
        if (singleChannelRetry) {
            // 只走一条通道重下：直接取上回最快的那条，不再探路
            val hit = probeCache[ck]?.second?.firstOrNull()
            if (hit != null) return listOf(Chan(hit.first, -1, hit.second))
        } else {
            val hit = if (force) null else probeCache[ck]
            if (hit != null && System.currentTimeMillis() - hit.first < PROBE_TTL_MS && hit.second.isNotEmpty()) {
                return hit.second.map { Chan(it.first, -1, it.second) }
            }
        }
        // 一次探全部通道（默认 4 条）：以前只探前 3 条，第 4 条（ghproxy.net）永远轮不到，
        // 而常常是排前面的那条被限速
        val head = sources.take(minOf(5, sources.size))
        phase = "探测通道"
        var out = probeSome(head)
        if (out.isEmpty() && sources.size > head.size) {
            phase = "探测备用通道"
            out = probeSome(sources.drop(head.size).take(8))
        }
        phase = ""
        val sorted = out.sortedByDescending { it.kbps }
        if (sorted.isNotEmpty() && !force) {
            probeCache[cacheKey()] = System.currentTimeMillis() to sorted.map { it.url to it.kbps }
        }
        return sorted
    }

    private fun cacheKey(): String = url + "|" + sources.joinToString(",")

    private fun probeSome(targets: List<String>): List<Chan> {
        val out = java.util.Collections.synchronizedList(ArrayList<Chan>())
        val pc = dlClient.newBuilder()
            .connectTimeout(3, TimeUnit.SECONDS)
            .readTimeout(4, TimeUnit.SECONDS)
            .build()
        val threads = targets.map { src ->
            Thread {
                val t0 = System.currentTimeMillis()
                try {
                    val req = Request.Builder().url(src)
                        .header("User-Agent", Hx.UA)
                        .header("Accept-Encoding", "identity")
                        .header("Range", "bytes=0-65535")
                        .build()
                    val call = track(pc.newCall(req))
                    try {
                        call.execute().use { resp ->
                            if (!resp.isSuccessful || resp.code != 206) return@Thread
                            if (resp.header("Content-Range") == null) return@Thread
                            if (Hx.isHtmlError(resp.header("Content-Type"), src)) return@Thread
                            val body = resp.body ?: return@Thread
                            val ins = body.byteStream()
                            val buf = ByteArray(32 * 1024)
                            var n = 0L
                            while (n < 65536L) {
                                val k = ins.read(buf, 0, minOf(buf.size.toLong(), 65536L - n).toInt())
                                if (k <= 0) break
                                n += k
                            }
                            val dt = (System.currentTimeMillis() - t0).coerceAtLeast(1)
                            // 只读到 1KB 也算通，但速度按实测算，别让「秒回但很慢」的排前面
                            if (n > 0) out.add(Chan(src, dt, n / 1024.0 / (dt / 1000.0)))
                        }
                    } finally {
                        untrack(call)
                    }
                } catch (e: Exception) {
                    lastProblem = shortName(src) + " · " + (e.message ?: e.javaClass.simpleName)
                }
            }
        }
        threads.forEach { it.start() }
        threads.forEach { try { it.join(5000) } catch (_: Exception) { } }
        return out.sortedByDescending { it.kbps }
    }

    /** 探路结果里永远补上第一条源（直连）当备胎：别的通道抽风时还能回去试 */
    private fun withFallback(found: List<Chan>): ArrayList<Chan> {
        val out = ArrayList<Chan>()
        for (c in found) if (out.none { it.url == c.url }) out.add(Chan(c.url, c.ms, c.kbps))
        val first = sources.firstOrNull()
        if (first != null && out.none { it.url == first }) out.add(Chan(first, -1, 0.0))
        return out
    }

    private fun shortName(u: String): String {
        if (u == url) return "直连"
        return try {
            java.net.URI(u).host ?: u
        } catch (_: Exception) {
            u
        }
    }

    // ------------------------------------------------------------------ 多线程分片

    private fun multi(initial: ArrayList<Chan>, onTick: (Long, Long, Double) -> Unit): Result {
        var chans = initial
        var round = 0
        var lastBytes = written.get()
        var lastTs = System.currentTimeMillis()
        var ema = 0.0
        var peak = 0.0
        var peakTs = 0L
        var lowTicks = 0
        var rotates = 0

        while (true) {
            if (stop) { saveState(); onTick(written.get(), size, 0.0); return Result.STOPPED }
            if (pause) { saveState(); onTick(written.get(), size, 0.0); return Result.PAUSED }
            if (allDone()) break

            // 每一轮都把「被判死」的分片和通道放出来重试：手机网络上连接被掐断是常态，
            // 不能因为一次 reset 就断定这一片永远下不完
            synchronized(segLock) { for (s in segs) if (!s.done) s.fails = 0 }
            chans.forEach { it.fails = 0; it.lastFail = 0L }

            // 通道慢的时候硬开 24 路只会被对方 reset（公共镜像尤其怕），按探到的速度压并发
            val best = chans.firstOrNull()?.kbps ?: 0.0
            // 探路只读 64KB，握手时间也算在里头，实测值天生偏低；阈值放宽一点，
            // 别把「其实能跑满」的线路压到 8 路（之前一直只开一半并发）
            val eff = when {
                best in 1.0..25.0 -> minOf(concurrency, 4)
                best < 100.0 -> minOf(concurrency, 10)
                else -> concurrency
            }
            val workers = maxOf(1, minOf(eff, segs.count { !it.done }))
            val threads = ArrayList<Thread>()
            // 分片按通道实测速度分给每一条通道：以前 16 路全挤在第一名上，
            // 中转对单条线路有总限速，开再多路也是同一个上限
            val plan = workerPlan(chans, workers)
            for (i in 0 until workers) {
                val home = plan[i]
                val t = Thread { workerLoop(chans, home) }
                t.isDaemon = true
                threads.add(t)
                t.start()
            }

            while (threads.any { it.isAlive }) {
                Thread.sleep(300)
                val now = written.get()
                val ts = System.currentTimeMillis()
                val dt = (ts - lastTs).coerceAtLeast(1)
                val inst = (now - lastBytes) * 1000.0 / dt
                ema = if (ema <= 0.0) inst else ema * 0.6 + inst * 0.4
                // 掉速判定：见过高速之后再掉到 35% 以下、持续 3 个采样点（约 1 秒多一次），
                // 就是对面开始掐这条线路了，别继续硬耗
                if (ema > peak) { peak = ema; peakTs = ts; lowTicks = 0 }
                else if (peak > 40_000 && ema < peak * 0.35 && ts - peakTs > 8000) lowTicks++
                else lowTicks = 0
                if (lowTicks >= 3 && rotates < 6) {
                    lowTicks = 0
                    rotates++
                    rotateNow = true
                }
                lastBytes = now
                lastTs = ts
                if (usedHosts.isNotEmpty()) {
                    channelLabel = synchronized(usedHosts) { usedHosts.joinToString(" + ") }
                }
                onTick(now, size, ema.coerceAtLeast(0.0))
            }
            threads.forEach { try { it.join(500) } catch (_: Exception) { } }
            saveState()
            onTick(written.get(), size, 0.0)

            if (stop) return Result.STOPPED
            if (pause) return Result.PAUSED
            if (rotateNow) {
                rotateNow = false
                // 把刚被掐的这条通道禁 3 分钟，换一批通道重新分流
                val bad = channel
                if (bad.isNotBlank()) banned[bad] = System.currentTimeMillis() + 180_000
                peak = 0.0
                lowTicks = 0
                val fresh = probe(force = true)
                var usable = fresh.filterNot { isBanned(shortName(it.url)) }
                if (usable.isEmpty()) { banned.clear(); usable = fresh }
                if (usable.isNotEmpty()) chans = withFallback(usable)
                lastBytes = written.get()
                lastTs = System.currentTimeMillis()
                ema = 0.0
                continue
            }
            if (allDone()) break

            round++
            if (round > 8) break
            // 还有没下完的：重新探路，换一批能用的通道再来
            try { Thread.sleep(minOf(2000L, 400L * round)) } catch (_: Exception) { }
            val fresh = probe(force = true)
            if (fresh.isNotEmpty()) chans = withFallback(fresh)
            lastBytes = written.get()
            lastTs = System.currentTimeMillis()
            ema = 0.0
        }

        if (allDone()) {
            if (complete()) return Result.DONE
            // 多条通道拼出来的分片校验不过（镜像缓存旧版本）：清空重来，这回只走最快那一条
            if (usedHosts.size > 1 && !singleChannelRetry) {
                singleChannelRetry = true
                resetAll()
                error = ""
                phase = "校验不过，换单通道重下"
                val one = probe().ifEmpty { chans }
                chans = ArrayList(one.take(1))
                saveState()
                return multi(chans, onTick)
            }
            return Result.FAILED
        }
        return if (allDone()) {
            if (complete()) Result.DONE else Result.FAILED
        } else {
            error = "有分片没下完（通道暂时都不通" +
                (lastProblem?.let { "，最后一条：" + it } ?: "") +
                "）。已下的部分都保留，网络好了点「继续」接着下"
            Result.FAILED
        }
    }

    private fun workerLoop(chans: ArrayList<Chan>, home: Int) {
        var ci = home
        while (true) {
            if (stop || pause || rotateNow) return
            val s = takeNext() ?: return
            var ok = false
            var zero = 0
            // 一次连多少：连接被掐断多半是「下到某个量就断」，把窗口缩小就能一点点啃过去
            var win = WINDOW
            while (!ok && !stop && !pause) {
                ci = pickChanHome(chans, home, ci)
                val ch = if (chans.isEmpty()) null else chans[ci % chans.size]
                if (ch == null) break
                val t0 = System.currentTimeMillis()
                val got = fetchOnce(s, ch, win)
                val dt = (System.currentTimeMillis() - t0).coerceAtLeast(1)
                val kb = got / 1024.0 / (dt / 1000.0)
                ch.ewma = if (!ch.measured) { ch.measured = true; kb } else ch.ewma * 0.35 + kb * 0.65
                if (got > 0) {
                    zero = 0
                    win = WINDOW
                    // 成功后继续用同一条通道：以前每下完一段就 ci++ 轮换，
                    // 结果同一个文件的分片来自好几家镜像的缓存（版本可能不同），拼出来长度对、SHA 不对
                    if (s.written >= s.length) ok = true
                } else {
                    ch.fails++
                    ch.lastFail = System.currentTimeMillis()
                    zero++
                    win = (win / 2).coerceAtLeast(128L shl 10)
                    // 所有通道都在连续失败：别再耗着，交回外层重新探路
                    if (zero >= 10 || chans.all { now() - it.lastFail < 3000 }) break
                    retrying = true
                    try { Thread.sleep(minOf(800L, 150L * zero)) } catch (_: Exception) { }
                    ci++
                }
            }
            retrying = false
            synchronized(segLock) {
                s.taken = false
                if (ok || s.written >= s.length) {
                    s.done = true
                    s.written = s.length
                    ok = true
                } else if (!stop && !pause) {
                    s.fails++
                }
            }
            if (ok) saveState()
        }
    }

    /** 按实测速度挑通道：刚失败的 3 秒内不选，避免在同一条死路上来回撞 */
    /**
     * 每个 worker 固定一条「主场通道」，按实测速度分配：
     * 直连 1.2MB/s + 镜像 0.6MB/s，16 路就是 11 路直连、5 路镜像，两边的带宽同时吃满。
     */
    private fun workerPlan(chans: ArrayList<Chan>, workers: Int): IntArray {
        if (chans.isEmpty()) return IntArray(workers)
        val w = chans.map { (if (it.measured && it.ewma > 0) it.ewma else 1.0).coerceAtLeast(1.0) }
        val total = w.sum()
        val out = IntArray(workers)
        if (singleChannelRetry) { for (i in 0 until workers) out[i] = 0; return out }
        var assigned = 0
        for (i in chans.indices) {
            val n = if (i == chans.lastIndex) workers - assigned
            else ((workers * (w[i] / total)).toInt()).coerceAtLeast(if (workers >= chans.size) 1 else 0)
            for (k in 0 until n) { if (assigned < workers) out[assigned++] = i }
        }
        for (i in assigned until workers) out[i] = 0
        return out
    }

    private fun isBanned(name: String): Boolean {
        val until = banned[name] ?: return false
        if (System.currentTimeMillis() > until) { banned.remove(name); return false }
        return true
    }

    /** 主场通道健康就走主场；主场被掐了才退回全局最好的那条 */
    private fun pickChanHome(chans: ArrayList<Chan>, home: Int, ci: Int): Int {
        if (chans.isEmpty()) return ci
        val h = chans.getOrNull(home)
        if (h != null && h.fails < 3 && System.currentTimeMillis() - h.lastFail > 3000 &&
            !isBanned(shortName(h.url))
        ) return home
        return pickChan(chans, ci)
    }

    private fun pickChan(chans: ArrayList<Chan>, ci: Int): Int {
        if (chans.isEmpty()) return ci
        val now = System.currentTimeMillis()
        var best = -1
        var bestScore = Double.NEGATIVE_INFINITY
        var fallback = -1
        var fallbackTs = Long.MAX_VALUE
        for (i in chans.indices) {
            val c = chans[i]
            if (isBanned(shortName(c.url))) continue
            val cooling = now - c.lastFail < 3000
            if (cooling) {
                if (c.lastFail < fallbackTs) { fallbackTs = c.lastFail; fallback = i }
                continue
            }
            if (c.score > bestScore) { bestScore = c.score; best = i }
        }
        if (best >= 0) return best
        if (fallback >= 0) return fallback
        return ci % chans.size
    }

    private fun now(): Long = System.currentTimeMillis()

    private fun takeNext(): Seg? = synchronized(segLock) {
        for (s in segs) {
            if (!s.done && !s.taken && s.fails < 60) {
                s.taken = true
                return s
            }
        }
        null
    }

    private fun allDone(): Boolean = synchronized(segLock) { segs.all { it.done } }

    /**
     * 取一段：最多取 maxLen 字节，返回这一次真正写盘的字节数。
     * 返回 0 表示这条连接一个字节都没拿到（要换通道 / 缩小窗口重试）。
     */
    private fun fetchOnce(s: Seg, ch: Chan, maxLen: Long): Long {
        val from = s.start + s.written
        if (from > s.end) return 0
        channel = shortName(ch.url)
        usedHosts.add(shortName(ch.url))
        val to = minOf(s.end, from + maxLen - 1)

        val b = Request.Builder().url(ch.url)
            .header("User-Agent", Hx.UA)
            .header("Accept-Encoding", "identity")
            .header("Range", "bytes=$from-$to")
        val call = track(dlClient.newCall(b.build()))
        val startedAt = System.currentTimeMillis()
        val startWritten = s.written

        try {
            call.execute().use { resp ->
                if (!resp.isSuccessful || resp.code != 206) return 0
                if (Hx.isHtmlError(resp.header("Content-Type"), ch.url)) return 0
                val cr = resp.header("Content-Range") ?: return 0
                if (!cr.contains("bytes", true)) return 0
                val body = resp.body ?: return 0
                val input = body.byteStream()
                val buf = ByteArray(128 * 1024)
                var pos = from
                var lastFlush = s.written
                while (pos <= to) {
                    if (stop || pause) break
                    val want = minOf(buf.size.toLong(), to - pos + 1).toInt()
                    val n = try { input.read(buf, 0, want) } catch (e: Exception) { break }
                    if (n <= 0) break
                    fc?.write(java.nio.ByteBuffer.wrap(buf, 0, n), pos)
                    pos += n
                    s.written += n
                    written.addAndGet(n.toLong())

                    if (maxBps > 0) {
                        val allowed = (s.written - startWritten) * 1000 / maxBps
                        val spent = System.currentTimeMillis() - startedAt
                        if (allowed > spent) Thread.sleep(minOf(200L, allowed - spent))
                    }
                    if (s.written - lastFlush >= 2L shl 20) {
                        lastFlush = s.written
                        saveState()
                    }
                }
                return s.written - startWritten
            }
        } catch (e: Exception) {
            return s.written - startWritten
        } finally {
            untrack(call)
            try { call.cancel() } catch (_: Exception) { }
        }
    }

    // ------------------------------------------------------------------ 单连接兜底

    private fun streamOnce(onTick: (Long, Long, Double) -> Unit): Result {
        for (src in sources) {
            if (stop) return Result.STOPPED
            if (pause) return Result.PAUSED
            var pos = 0L
            var total = -1L
            var ema = 0.0
            var broken = false
            val call = track(dlClient.newCall(
                Request.Builder().url(src)
                    .header("User-Agent", Hx.UA)
                    .header("Accept-Encoding", "identity")
                    .build()
            ))
            try {
                raf?.setLength(0)
                val resp = call.execute()
                if (!resp.isSuccessful || Hx.isHtmlError(resp.header("Content-Type"), src)) {
                    try { resp.close() } catch (_: Exception) { }
                    continue
                }
                val body = resp.body
                if (body == null) {
                    try { resp.close() } catch (_: Exception) { }
                    continue
                }
                total = body.contentLength()
                channel = shortName(src)
                val input = body.byteStream()
                val buf = ByteArray(128 * 1024)
                var lastBytes = 0L
                var lastTs = System.currentTimeMillis()
                while (true) {
                    if (stop || pause) break
                    val n = try { input.read(buf) } catch (e: Exception) { broken = true; break }
                    if (n <= 0) break
                    fc?.write(java.nio.ByteBuffer.wrap(buf, 0, n), pos)
                    pos += n
                    written.set(pos)
                    val ts = System.currentTimeMillis()
                    val dt = (ts - lastTs).coerceAtLeast(1)
                    val inst = (pos - lastBytes) * 1000.0 / dt
                    ema = if (ema <= 0.0) inst else ema * 0.6 + inst * 0.4
                    lastBytes = pos
                    lastTs = ts
                    onTick(pos, if (total > 0) total else -1, ema)
                }
                try { resp.close() } catch (_: Exception) { }
            } catch (_: Exception) {
                broken = true
            } finally {
                untrack(call)
                try { call.cancel() } catch (_: Exception) { }
            }
            if (stop) return Result.STOPPED
            if (pause) { saveState(); return Result.PAUSED }
            if (broken) continue
            if (total > 0 && pos < total) continue
            size = pos
            return if (complete()) Result.DONE else Result.FAILED
        }
        phase = ""
        error = if (lastProblem != null)
            "所有通道都没通，最后一条：" + lastProblem +
                "。去「设置 → 加速通道」测个速，把最快的放到第一条再点继续"
        else
            "所有通道都连不上，检查网络或换一条通道"
        return Result.FAILED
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
            phase = "校验文件"
            val got = sha256(partFile)
            phase = ""
            if (!got.equals(expectedSha, ignoreCase = true)) {
                // 校验不过也别删：字节数是齐的，文件可能真的能用（公共镜像缓存了旧版本是常见原因）。
                // 落地给用户自己试，装不上再删，别替他做决定。
                try {
                    if (saveFile.exists()) saveFile.delete()
                    if (!partFile.renameTo(saveFile)) {
                        partFile.copyTo(saveFile, overwrite = true)
                        partFile.delete()
                    }
                    stateFile.delete()
                    error = "SHA256 和 GitHub 公布的不一致（公共镜像缓存旧版本时会出现）。文件已保存完，可以强行安装试试"
                } catch (e: Exception) {
                    error = "SHA256 校验不通过（" + (e.message ?: "") + "）"
                }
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
        private const val WINDOW = 2L shl 20

        /** 探路结果缓存 10 分钟：同一仓库连着下好几个文件时，不用每个文件都重新探一遍（开头那几秒 0 B 就是它） */
        private const val PROBE_TTL_MS = 10 * 60 * 1000L
        private val probeCache = java.util.Collections.synchronizedMap(
            HashMap<String, Pair<Long, List<Pair<String, Double>>>>()
        )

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
