package com.fastgithub.app.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat

/** 本地通知：仓库出新版本、装了个签名变了的包都从这里发 */
object Notify {

    private const val CH = "fastgithub_updates"

    fun ensure(ctx: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        try {
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(CH) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(CH, "更新与安全提醒", NotificationManager.IMPORTANCE_DEFAULT).apply {
                        description = "收藏的仓库发新版、安装包签名变化时提醒"
                    }
                )
            }
        } catch (_: Exception) { }
    }

    fun post(ctx: Context, id: Int, title: String, text: String) {
        try {
            ensure(ctx)
            val open = PendingIntent.getActivity(
                ctx, id,
                Intent(ctx, Class.forName("com.fastgithub.app.MainActivity"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val n = NotificationCompat.Builder(ctx, CH)
                .setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setAutoCancel(true)
                .setContentIntent(open)
                .build()
            (ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).notify(id, n)
        } catch (_: Exception) { }
    }
}
