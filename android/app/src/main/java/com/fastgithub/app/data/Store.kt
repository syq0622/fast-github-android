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

    // ------------------------------------------------------------ 订阅 / 体检存档 / 离线缓存

    /** fullName -> 已提醒过的 tag */
    fun subs(): Map<String, String> = synchronized(lock) {
        lines("subs.txt").mapNotNull { line ->
            val p = line.split("|")
            if (p.size >= 2) p[0] to p[1] else null
        }.toMap()
    }

    fun setSub(full: String, tag: String) = synchronized(lock) {
        val l = lines("subs.txt").filterNot { it.split("|").firstOrNull().equals(full, true) }.toMutableList()
        l.add(0, "$full|$tag")
        write("subs.txt", l.take(300))
    }

    /** 安装包档案：包名 -> 上次见过的版本/签名/SHA */
    data class ApkRecord(val pkg: String, val versionCode: Long, val sig: String, val sha: String, val time: String)

    fun apkRecords(): Map<String, ApkRecord> = synchronized(lock) {
        lines("apks.txt").mapNotNull { line ->
            val p = line.split("|")
            if (p.size >= 5) p[0] to ApkRecord(p[0], p[1].toLongOrNull() ?: 0L, p[2], p[3], p[4]) else null
        }.toMap()
    }

    fun saveApkRecord(r: ApkRecord) = synchronized(lock) {
        val l = lines("apks.txt").filterNot { it.split("|").firstOrNull() == r.pkg }.toMutableList()
        l.add(0, listOf(r.pkg, r.versionCode.toString(), r.sig, r.sha, r.time).joinToString("|"))
        write("apks.txt", l.take(200))
    }

    /** 离线速查：上一次抓到的榜单，断网时也能翻 */
    fun saveOfflineTrend(items: List<Repo>) = synchronized(lock) {
        write(
            "offline.txt",
            items.take(60).map {
                listOf(
                    it.fullName,
                    it.stars.toString(),
                    it.forks.toString(),
                    it.lang,
                    it.updated,
                    it.desc.replace("\n", " ").replace("|", "/")
                ).joinToString("|")
            }
        )
    }

    data class OfflineRow(val repo: Repo)

    fun offlineTrend(): List<Repo> = synchronized(lock) {
        lines("offline.txt").mapNotNull { line ->
            val p = line.split("|")
            if (p.size >= 6) {
                val full = p[0]
                Repo(
                    fullName = full,
                    owner = full.substringBefore("/"),
                    name = full.substringAfter("/"),
                    desc = p[5],
                    stars = p[1].toIntOrNull() ?: 0,
                    forks = p[2].toIntOrNull() ?: 0,
                    lang = p[3],
                    updated = p[4],
                    htmlUrl = "https://github.com/$full"
                )
            } else null
        }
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

    fun removeInstalled(full: String) = synchronized(lock) {
        val l = lines("installed.txt").filterNot { line ->
            line.split('\t').firstOrNull().orEmpty().equals(full, ignoreCase = true)
        }
        write("installed.txt", l)
    }

    fun clearInstalled() = synchronized(lock) { write("installed.txt", emptyList()) }

    // ------------------------------------------------------------ 安装包位置 / 收藏分组

    /** 包名 -> (仓库, 本地 APK 路径)，用来在「已装」里直接跳应用信息并删包 */
    data class ApkLoc(val pkg: String, val full: String, val path: String)

    fun saveApkLoc(pkg: String, full: String, path: String) = synchronized(lock) {
        val l = lines("apkloc.txt").filterNot { it.split("|").firstOrNull() == pkg }.toMutableList()
        l.add(0, "$pkg|$full|$path")
        write("apkloc.txt", l.take(200))
    }

    fun apkLocs(): List<ApkLoc> = synchronized(lock) {
        lines("apkloc.txt").mapNotNull { line ->
            val p = line.split("|")
            if (p.size >= 3) ApkLoc(p[0], p[1], p[2]) else null
        }
    }

    fun removeApkLoc(pkg: String) = synchronized(lock) {
        write("apkloc.txt", lines("apkloc.txt").filterNot { it.split("|").firstOrNull() == pkg })
    }

    /** 收藏分组：group\tfullName；没有记录的就是“未分组” */
    fun favGroups(): Map<String, String> = synchronized(lock) {
        lines("groups.txt").mapNotNull { line ->
            val p = line.split('\t')
            if (p.size >= 2) p[1] to p[0] else null
        }.toMap()
    }

    fun setFavGroup(full: String, group: String) = synchronized(lock) {
        val l = lines("groups.txt").filterNot { it.split('\t').getOrNull(1).equals(full, true) }.toMutableList()
        if (group.isNotBlank()) l.add(0, "$group\t$full")
        write("groups.txt", l)
    }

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
