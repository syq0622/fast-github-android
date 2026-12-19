package com.fastgithub.app.data

import android.content.Context
import android.content.pm.PackageManager
import java.io.File
import java.security.MessageDigest

/**
 * 安装包体检：装之前先看清里面是什么。
 * 国内从 GitHub Release 拿 APK，风险不在「能不能装」，而在「装进来的是不是它说的东西」：
 *  · 包名和 versionCode 是否对得上仓库
 *  · 要了哪些权限，有没有和功能无关的敏感权限
 *  · 文件 SHA256 是否等于 Release 页公布的那一个
 */
object ApkInspect {

    data class Info(
        val path: String,
        val size: Long,
        val pkg: String = "",
        val versionName: String = "",
        val versionCode: Long = 0,
        val minSdk: Int = 0,
        val targetSdk: Int = 0,
        val signature: String = "",
        val perms: List<String> = emptyList(),
        val sha256: String = "",
        val expected: String = "",
        val err: String = ""
    ) {
        /** 与 Release 公布的 SHA256 是否一致；没有公布则为 null（无法判断） */
        val shaMatch: Boolean?
            get() = when {
                expected.isBlank() || sha256.isBlank() -> null
                else -> sha256.equals(expected, ignoreCase = true)
            }
    }

    /** 敏感权限的中文说明，出现在这里就是需要用户自己判断的 */
    private val sensitive = mapOf(
        "android.permission.READ_CONTACTS" to "读取通讯录",
        "android.permission.WRITE_CONTACTS" to "修改通讯录",
        "android.permission.READ_SMS" to "读取短信",
        "android.permission.SEND_SMS" to "发短信",
        "android.permission.READ_CALL_LOG" to "读取通话记录",
        "android.permission.CAMERA" to "使用摄像头",
        "android.permission.RECORD_AUDIO" to "录音",
        "android.permission.ACCESS_FINE_LOCATION" to "精确定位",
        "android.permission.ACCESS_BACKGROUND_LOCATION" to "后台定位",
        "android.permission.READ_PHONE_STATE" to "读取设备信息",
        "android.permission.CALL_PHONE" to "直接拨号",
        "android.permission.READ_EXTERNAL_STORAGE" to "读存储",
        "android.permission.WRITE_EXTERNAL_STORAGE" to "写存储",
        "android.permission.MANAGE_EXTERNAL_STORAGE" to "管理全部文件",
        "android.permission.REQUEST_INSTALL_PACKAGES" to "安装其他应用",
        "android.permission.SYSTEM_ALERT_WINDOW" to "悬浮窗",
        "android.permission.QUERY_ALL_PACKAGES" to "读取已装应用列表",
        "android.permission.POST_NOTIFICATIONS" to "发通知",
        "android.permission.RECEIVE_BOOT_COMPLETED" to "开机自启",
        "android.permission.READ_MEDIA_IMAGES" to "读相册"
    )

    fun label(perm: String): String {
        val short = perm.substringAfterLast('.')
        return sensitive[perm]?.let { "$it（$short）" } ?: short
    }

    fun isSensitive(perm: String): Boolean = sensitive.containsKey(perm)

    fun sha256Of(f: File): String = try {
        val md = MessageDigest.getInstance("SHA-256")
        f.inputStream().use { input ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                md.update(buf, 0, n)
            }
        }
        md.digest().joinToString("") { String.format("%02x", it) }
    } catch (_: Exception) {
        ""
    }

    fun inspect(ctx: Context, path: String, expectedSha: String = ""): Info {
        val f = File(path)
        if (!f.exists()) return Info(path, 0, err = "文件不在了，可能已被清理")
        val flags = PackageManager.GET_PERMISSIONS or PackageManager.GET_SIGNATURES
        val pm = ctx.packageManager
        val pi = try {
            @Suppress("DEPRECATION")
            pm.getPackageArchiveInfo(path, flags)
        } catch (_: Exception) {
            null
        }
        val sha = sha256Of(f)
        if (pi == null) {
            return Info(
                path = path,
                size = f.length(),
                sha256 = sha,
                expected = expectedSha,
                err = "不是有效的 APK，或者文件没下完整"
            )
        }
        val ai = pi.applicationInfo
        val sig = try {
            @Suppress("DEPRECATION")
            pi.signatures?.firstOrNull()?.toByteArray()?.let {
                MessageDigest.getInstance("SHA-256").digest(it)
                    .joinToString("") { b -> String.format("%02x", b) }.take(16)
            } ?: ""
        } catch (_: Exception) {
            ""
        }
        val perms = (pi.requestedPermissions ?: emptyArray()).distinct().sortedWith(
            compareBy({ if (isSensitive(it)) 0 else 1 }, { it })
        )
        return Info(
            path = path,
            size = f.length(),
            pkg = pi.packageName ?: "",
            versionName = pi.versionName ?: "",
            versionCode = if (android.os.Build.VERSION.SDK_INT >= 28) pi.longVersionCode else 0L,
            minSdk = ai?.minSdkVersion ?: 0,
            targetSdk = ai?.targetSdkVersion ?: 0,
            signature = sig,
            perms = perms,
            sha256 = sha,
            expected = expectedSha
        )
    }
}
