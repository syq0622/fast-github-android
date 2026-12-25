package com.fastgithub.app.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import okhttp3.Request

/**
 * README 里的图片：自己抓、自己解码、内存里留最近 24 张。
 * 不引图片库，避免为了几张截图把包体积顶上去。
 */
object ImgCache {

    /** 最多 24 张，同时压住总字节，防止大图把内存吃爆 */
    private const val MAX_COUNT = 24
    private const val MAX_BYTES = 32L * 1024 * 1024

    private val map = object : LinkedHashMap<String, Bitmap>(MAX_COUNT, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Bitmap>?): Boolean {
            if (size <= MAX_COUNT) return false
            return true
        }
    }

    private fun bytesOf(): Long {
        var sum = 0L
        synchronized(map) { for (b in map.values) sum += b.byteCount }
        return sum
    }

    private fun trimToBytes() {
        synchronized(map) {
            while (map.size > 1 && bytesOf() > MAX_BYTES) {
                val it = map.entries.iterator()
                if (it.hasNext()) { it.next(); it.remove() } else break
            }
        }
    }

    fun get(url: String): Bitmap? = synchronized(map) { map[url] }

    /** 设置里的「清缓存」：内存里的图全丢掉，下次进详情重新抓 */
    fun clear() {
        synchronized(map) { map.clear() }
    }

    /** 当前占用的字节数，用来在设置页显示一个真实的数字 */
    fun usedBytes(): Long = bytesOf()

    /** 阻塞抓取并解码；失败返回 null */
    fun load(url: String): Bitmap? {
        synchronized(map) { map[url] }?.let { return it }
        return try {
            val req = Request.Builder().url(url).header("User-Agent", Hx.UA).build()
            Hx.client().newCall(req).execute().use { r ->
                if (!r.isSuccessful) return null
                val bytes = r.body?.bytes() ?: return null
                if (bytes.size > 6 * 1024 * 1024) return null
                val opt = BitmapFactory.Options().apply { inSampleSize = 2 }
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opt) ?: return null
                synchronized(map) { map[url] = bmp }
                trimToBytes()
                bmp
            }
        } catch (_: Exception) {
            null
        }
    }

    /** 从 markdown/HTML 里抠出图片地址，相对路径补成 raw 直链 */
    fun imagesOf(markdown: String, owner: String, name: String): List<String> {
        val out = LinkedHashSet<String>()
        val md = Regex("!\\[[^\\]]*]\\(\\s*<?([^)\\s>]+)")
        val html = Regex("<img[^>]+src=[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE)
        for (r in listOf(md, html)) {
            for (m in r.findAll(markdown)) {
                var u = m.groupValues[1].trim()
                if (u.startsWith("<")) u = u.substring(1)
                if (u.isBlank()) continue
                if (!u.startsWith("http")) {
                    u = if (u.startsWith("/")) {
                        "https://raw.githubusercontent.com/$owner/$name/HEAD$u"
                    } else {
                        "https://raw.githubusercontent.com/$owner/$name/HEAD/$u"
                    }
                }
                val low = u.lowercase()
                if (!(low.contains(".png") || low.contains(".jpg") || low.contains(".jpeg") ||
                            low.contains(".gif") || low.contains(".webp"))) continue
                if (low.contains("shields.io") || low.contains("badge") || low.contains("travis")) continue
                out.add(u)
                if (out.size >= 12) return out.toList()
            }
        }
        return out.toList()
    }
}
