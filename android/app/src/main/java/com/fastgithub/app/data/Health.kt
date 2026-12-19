package com.fastgithub.app.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 仓库体检：给一句人话结论 + 几条可核对的事实。
 * 目的很实在——国内用户从榜单/搜索里点进一个项目，
 * 最怕装到一个两年没提交、作者已归档、fork 比 star 还多的搬运仓库。
 * 这里只用公开字段算，不臆造数据，结论旁边永远带着依据。
 */
object Health {

    const val LEVEL_OK = 0
    const val LEVEL_WARN = 1
    const val LEVEL_BAD = 2

    data class Report(
        val level: Int,
        val verdict: String,
        val facts: List<String>
    )

    fun daysSince(date: String): Int {
        if (date.length < 10) return -1
        return try {
            val f = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val d = f.parse(date.take(10))?.time ?: return -1
            ((System.currentTimeMillis() - d) / 86400000L).toInt()
        } catch (_: Exception) {
            -1
        }
    }

    val QUALITY_OPTIONS = listOf("全部", "隐藏停更", "隐藏归档", "只看健康")

    /** 列表筛选：把明显不该用的先挡在外面 */
    fun pass(r: Repo, quality: String): Boolean = when (quality) {
        "隐藏停更" -> {
            val d = daysSince(r.updated)
            d in 0..365 || d < 0
        }
        "隐藏归档" -> !r.archived
        "只看健康" -> of(r).level == LEVEL_OK
        else -> true
    }

    fun of(r: Repo): Report {
        val facts = ArrayList<String>()
        var level = LEVEL_OK

        val days = daysSince(r.updated)
        when {
            days < 0 -> facts.add("更新时间未知")
            days <= 30 -> facts.add("${days} 天前有提交，很活跃")
            days <= 90 -> facts.add("${days} 天前有提交")
            days <= 365 -> {
                facts.add("$days 天没提交了，节奏放缓")
                level = maxOf(level, LEVEL_WARN)
            }
            days <= 730 -> {
                facts.add("$days 天没提交，接近停更")
                level = maxOf(level, LEVEL_WARN)
            }
            else -> {
                facts.add("$days 天没提交，基本弃坑")
                level = LEVEL_BAD
            }
        }

        if (r.archived) {
            facts.add("仓库已归档，作者明确不再维护")
            level = LEVEL_BAD
        }

        if (r.stars > 500 && r.forks > r.stars * 1.5) {
            facts.add("fork（${shortNum(r.forks)}）远多于 star（${shortNum(r.stars)}），像镜像或搬运")
            level = maxOf(level, LEVEL_WARN)
        }

        if (r.license.isBlank()) {
            facts.add("没写许可证，商用/二次分发要谨慎")
        } else {
            facts.add("许可证 ${r.license}")
        }

        if (r.sizeKb > 0) {
            val mb = r.sizeKb / 1024.0
            if (mb >= 300) facts.add("仓库体积约 ${String.format("%.0f", mb)} MB，克隆会比较慢")
        }

        if (r.stars in 1..49) {
            facts.add("star 仅 ${r.stars}，几乎没人验证过")
            level = maxOf(level, LEVEL_WARN)
        }

        if (r.stars >= 1000 && r.openIssues > r.stars * 0.5) {
            facts.add("未关闭 issue ${shortNum(r.openIssues)} 个，问题积压明显")
            level = maxOf(level, LEVEL_WARN)
        }

        val verdict = when (level) {
            LEVEL_BAD -> "不建议直接投入生产"
            LEVEL_WARN -> "可以用，先看最后提交时间"
            else -> "维护正常，可以放心用"
        }
        return Report(level, verdict, facts)
    }
}
