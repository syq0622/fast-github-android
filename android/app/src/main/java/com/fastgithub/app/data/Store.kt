package com.fastgithub.app.data

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 收藏 / 已装 / 三类记录。
 * 文件格式和桌面版完全一致（favorites.txt / installed.txt / history.txt），
 * 这样手机和 PC 通过同一个私有 Gist 同步时能直接互认，不需要转换。
 */
object Store {

    private var dir: File? = null
    private val lock = Any()

    fun init(ctx: Context) {
        dir = ctx.filesDir
    }

    private fun file(name: String): File = File(dir, name)

    private fun lines(name: String): MutableList<String> {
        val out = ArrayList<String>()
        try {
            val f = file(name)
            if (f.exists()) {
                f.readLines(Charsets.UTF_8).forEach { if (it.trim().isNotEmpty()) out.add(it.trim()) }
            }
        } catch (_: Exception) { }
        return out
    }

    private fun write(name: String, list: List<String>) {
        try {
            file(name).writeText(list.joinToString("\n"), Charsets.UTF_8)
        } catch (_: Exception) { }
    }

    // ------------------------------------------------------------ Star 快照

    private fun today(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    /** 记一天一次：同一个仓库当天只留最新一条 */
    fun recordStars(list: List<Pair<String, Int>>) {
        if (list.isEmpty()) return
        synchronized(lock) {
            val d = today()
            val keep = lines("stars.txt").filterNot { line ->
                val p = line.split(",")
                p.size >= 2 && p[0] == d && list.any { it.first.equals(p[1], true) }
            }.toMutableList()
            for ((full, stars) in list) {
                if (stars <= 0) continue
                keep.add("$d,$full,$stars")
            }
            // 只留最近 60 天的数据，文件不会无限长
            write("stars.txt", keep.takeLast(4000))
        }
    }

    /** 返回 (日期, star 数)，按日期升序 */
    fun starHistory(full: String): List<Pair<String, Int>> = synchronized(lock) {
        lines("stars.txt").mapNotNull { line ->
            val p = line.split(",")
            if (p.size >= 3 && p[1].equals(full, true)) {
                val v = p[2].toIntOrNull()
                if (v != null) p[0] to v else null
            } else null
        }.sortedBy { it.first }
    }

    fun allStars(): Map<String, List<Pair<String, Int>>> = synchronized(lock) {
        val map = LinkedHashMap<String, MutableList<Pair<String, Int>>>()
        for (line in lines("stars.txt")) {
            val p = line.split(",")
            if (p.size >= 3) {
                val v = p[2].toIntOrNull() ?: continue
                map.getOrPut(p[1]) { ArrayList() }.add(p[0] to v)
            }
        }
        map.mapValues { it.value.sortedBy { e -> e.first } }
    }

    // ------------------------------------------------------------ 收藏

    fun favorites(): List<String> = synchronized(lock) { lines("favorites.txt") }

    fun isFavorite(full: String): Boolean =
        favorites().any { it.equals(full, ignoreCase = true) }

    /** 返回切换后的状态：true = 已收藏 */
    fun toggleFavorite(full: String): Boolean = synchronized(lock) {
        val l = lines("favorites.txt")
        val i = l.indexOfFirst { it.equals(full, ignoreCase = true) }
        if (i >= 0) {
            l.removeAt(i)
            write("favorites.txt", l)
            false
        } else {
            l.add(0, full)
            write("favorites.txt", l)
            true
        }
    }

    fun clearFavorites() = synchronized(lock) { write("favorites.txt", emptyList()) }

    // ------------------------------------------------------------ 已装

    fun installed(): List<Installed> = synchronized(lock) {
        val out = ArrayList<Installed>()
        for (line in lines("installed.txt")) {
            val p = line.split('\t')
            if (p.size >= 2) out.add(Installed(p[0], p[1], 0))
        }
        out
    }

    fun installedTag(full: String): String? =
        installed().firstOrNull { it.fullName.equals(full, ignoreCase = true) }?.tag

    fun markInstalled(full: String, tag: String) = synchronized(lock) {
        val l = lines("installed.txt").filter { line ->
            !line.split('\t').firstOrNull().orEmpty().equals(full, ignoreCase = true)
        }.toMutableList()
        l.add(0, "$full\t$tag")
        write("installed.txt", l)
    }

    fun clearInstalled() = synchronized(lock) { write("installed.txt", emptyList()) }

    // ------------------------------------------------------------ 记录

    fun history(kind: String, max: Int = 200): List<HistEntry> = synchronized(lock) {
        val out = ArrayList<HistEntry>()
        for (line in lines("history.txt")) {
            val p = line.split('\t')
            if (p.size < 3) continue
            if (kind.isNotEmpty() && p[1] != kind) continue
            out.add(HistEntry(p[1], p[2], if (p.size > 3) p[3] else "", 0))
            if (out.size >= max) break
        }
        out
    }

    fun log(kind: String, a: String, b: String) = synchronized(lock) {
        val now = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA).format(Date())
        val line = now + "\t" + kind + "\t" + a.replace("\t", " ") + "\t" + b.replace("\t", " ")
        val l = lines("history.txt")
        if (l.isNotEmpty() && l[0] == line) return@synchronized
        l.add(0, line)
        while (l.size > 500) l.removeAt(l.size - 1)
        write("history.txt", l)
    }

    fun clearHistory() = synchronized(lock) { write("history.txt", emptyList()) }
}
