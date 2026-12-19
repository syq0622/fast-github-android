package com.fastgithub.app.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

/**
 * 把仓库体检结果画成一张竖版卡片，直接分享到微信/群里。
 * 不引任何绘图库，纯 Canvas 手绘，字体用系统默认，保证在任何机器上都不会糊。
 */
object ShareCard {

    private const val W = 900
    private const val PAD = 56f

    fun render(ctx: Context, repo: Repo, report: Health.Report): File? {
        return try {
            val bg = Color.parseColor("#11151A")
            val card = Color.parseColor("#1A2029")
            val fg = Color.parseColor("#E8EDF2")
            val sub = Color.parseColor("#98A4B2")
            val accent = when (report.level) {
                Health.LEVEL_BAD -> Color.parseColor("#E5544B")
                Health.LEVEL_WARN -> Color.parseColor("#E0A32E")
                else -> Color.parseColor("#2FBF71")
            }
            val levelText = when (report.level) {
                Health.LEVEL_BAD -> "慎用"
                Health.LEVEL_WARN -> "留意"
                else -> "健康"
            }

            val title = Paint().apply {
                isAntiAlias = true
                color = fg
                textSize = 44f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val big = Paint().apply {
                isAntiAlias = true
                color = accent
                textSize = 34f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val body = Paint().apply {
                isAntiAlias = true
                color = fg
                textSize = 27f
            }
            val small = Paint().apply {
                isAntiAlias = true
                color = sub
                textSize = 24f
            }
            val foot = Paint().apply {
                isAntiAlias = true
                color = sub
                textSize = 21f
            }

            val wrapWidth = W - PAD * 2 - 36f
            val nameLines = wrap(repo.fullName, title, wrapWidth)
            val factLines = report.facts.flatMap { wrap("· $it", body, wrapWidth - 28f) }

            val h = (PAD + 50 + 18 + nameLines.size * 54 + 26 + 34 + 40 +
                    factLines.size * 42 + 40 + 60 + 60).toInt()

            val bmp = Bitmap.createBitmap(W, h, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            c.drawColor(bg)

            // 顶部结论条
            val bar = Paint().apply { color = accent }
            val round = RectF(PAD, PAD - 24, W - PAD, PAD + 6)
            c.drawRoundRect(round, 8f, 8f, bar)

            var y = PAD + 52f
            for (l in nameLines) {
                c.drawText(l, PAD, y, title)
                y += 54f
            }
            y += 6f
            c.drawText("体检 · $levelText", PAD, y + 30f, big)
            val pillW = 90f
            c.drawRoundRect(
                RectF(W - PAD - pillW - 150f, y + 2f, W - PAD, y + 48f),
                24f, 24f,
                Paint().apply { color = accent; alpha = 38 }
            )
            c.drawText(repo.updated.ifBlank { "-" }, W - PAD - pillW - 130f, y + 38f, small)
            y += 64f

            // 关键数字
            c.drawText("★ ${shortNum(repo.stars)}", PAD, y + 26f, body)
            c.drawText("⑂ ${shortNum(repo.forks)}", PAD + 200f, y + 26f, body)
            if (repo.lang.isNotBlank()) c.drawText(repo.lang, PAD + 400f, y + 26f, small)
            y += 56f

            // 卡片体
            val bodyTop = y
            val bodyHeight = factLines.size * 42 + 110
            c.drawRoundRect(
                RectF(PAD - 12, bodyTop, W - PAD + 12, bodyTop + bodyHeight),
                20f, 20f,
                Paint().apply { color = card }
            )
            y += 46f
            c.drawText(report.verdict, PAD + 8, y, Paint(body).apply {
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textSize = 29f
            })
            y += 44f
            for (l in factLines) {
                c.drawText(l, PAD + 8, y, small)
                y += 42f
            }

            // 底部
            val bottom = bodyTop + bodyHeight + 52
            c.drawText("极速 GitHub · 仓库体检", PAD, bottom, foot)
            c.drawText("数据来自 GitHub 公开字段，可自行核对", PAD, bottom + 30, foot)

            val out = File(File(ctx.cacheDir, "share").apply { mkdirs() }, "health-" + repo.name + ".png")
            FileOutputStream(out).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bmp.recycle()
            out
        } catch (_: Throwable) {
            null
        }
    }

    /** 任意文件走系统发送面板（台账 CSV 用） */
    fun shareFile(ctx: Context, f: File, mime: String, chooser: String) {
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", f)
        val i = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        ctx.startActivity(Intent.createChooser(i, chooser).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun share(ctx: Context, f: File) {
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", f)
        val i = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        ctx.startActivity(Intent.createChooser(i, "分享体检卡片").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private fun wrap(text: String, p: Paint, maxW: Float): List<String> {
        val out = ArrayList<String>()
        val sb = StringBuilder()
        for (ch in text) {
            sb.append(ch)
            if (p.measureText(sb.toString()) > maxW) {
                sb.deleteCharAt(sb.length - 1)
                if (sb.isNotEmpty()) out.add(sb.toString())
                sb.setLength(0)
                sb.append(ch)
            }
        }
        if (sb.isNotEmpty()) out.add(sb.toString())
        return if (out.isEmpty()) listOf("") else out
    }
}
