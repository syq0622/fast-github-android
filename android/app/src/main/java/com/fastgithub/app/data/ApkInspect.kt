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

    /** 一条「它可能会做的事」，按风险分级 */
    data class Behavior(val title: String, val detail: String, val risk: Int)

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
        val err: String = "",
        val behaviors: List<Behavior> = emptyList(),
        val components: String = ""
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
        val flags = PackageManager.GET_PERMISSIONS or PackageManager.GET_SIGNATURES or
                PackageManager.GET_ACTIVITIES or PackageManager.GET_SERVICES or
                PackageManager.GET_RECEIVERS or PackageManager.GET_PROVIDERS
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
        val acts = pi.activities?.size ?: 0
        val svcs = pi.services?.size ?: 0
        val recs = pi.receivers?.size ?: 0
        val provs = pi.providers?.size ?: 0
        val compText = "Activity $acts · Service $svcs · Receiver $recs · Provider $provs"

        val behaviors = ArrayList<Behavior>()
        fun has(p: String) = perms.any { it == "android.permission.$p" }
        fun hasRaw(p: String) = perms.any { it == p }

        if (has("RECEIVE_BOOT_COMPLETED")) {
            behaviors.add(Behavior("开机自动启动", "手机开机后它会被系统拉起，不需要你点开", 1))
        }
        if (has("FOREGROUND_SERVICE")) {
            behaviors.add(Behavior("常驻前台服务", "会在通知栏挂一条常驻通知，用来跑后台任务", 0))
        }
        if (has("SYSTEM_ALERT_WINDOW")) {
            behaviors.add(Behavior("悬浮窗", "可以在其他应用上面盖一层窗口", 2))
        }
        if (has("MANAGE_EXTERNAL_STORAGE")) {
            behaviors.add(Behavior("管理全部文件", "能读写你手机上几乎所有文件，权限极高", 2))
        }
        if (has("QUERY_ALL_PACKAGES")) {
            behaviors.add(Behavior("读取已装应用列表", "知道你手机里装了哪些应用", 1))
        }
        if (has("SCHEDULE_EXACT_ALARM") || has("USE_EXACT_ALARM") || has("SET_ALARM")) {
            behaviors.add(Behavior("定时唤醒", "可以按精确时间把自己叫起来", 1))
        }
        if (has("REQUEST_INSTALL_PACKAGES")) {
            behaviors.add(Behavior("安装其他应用", "能引导安装别的 APK，更新自己就靠它", 1))
        }
        if (has("READ_CLIPBOARD") || has("READ_CLIPBOARD_IN_BACKGROUND")) {
            behaviors.add(Behavior("读取剪贴板", "可能读取你复制的内容", 2))
        }
        if (has("BIND_ACCESSIBILITY_SERVICE")) {
            behaviors.add(Behavior("无障碍服务", "能读取屏幕内容并代替你点击，权限等于“看和操作你的手机”", 2))
        }
        // 无障碍/输入法/通知监听这类是靠组件声明的，不体现在 requestedPermissions
        val svcList = pi.services ?: emptyArray()
        for (sv in svcList) {
            val n = (sv.name ?: "").lowercase()
            val perm = sv.permission ?: ""
            if (perm.contains("BIND_ACCESSIBILITY_SERVICE") || n.contains("accessibility")) {
                behaviors.add(Behavior("声明了无障碍服务", "可以读屏并模拟操作，属于最高等级的权限", 2))
            }
            if (perm.contains("BIND_NOTIFICATION_LISTENER") || n.contains("notificationlistener")) {
                behaviors.add(Behavior("读取通知", "可以读取所有应用的通知内容", 2))
            }
            if (perm.contains("BIND_INPUT_METHOD") || n.contains("inputmethod")) {
                behaviors.add(Behavior("输入法", "接管键盘输入，能看到你打的每一个字", 2))
            }
        }
        val recList = pi.receivers ?: emptyArray()
        for (re in recList) {
            if ((re.permission ?: "").contains("BIND_DEVICE_ADMIN")) {
                behaviors.add(Behavior("设备管理器", "能被授予锁屏、清数据的权限", 2))
            }
        }
        // 高危权限再兜一层
        for (p in perms) {
            when (p) {
                "android.permission.READ_SMS", "android.permission.RECEIVE_SMS" ->
                    behaviors.add(Behavior("读取短信", "能读你的短信内容", 2))
                "android.permission.READ_CONTACTS" ->
                    behaviors.add(Behavior("读取通讯录", "能读你的联系人", 2))
                "android.permission.RECORD_AUDIO" ->
                    behaviors.add(Behavior("录音", "能使用麦克风", 2))
                "android.permission.CAMERA" ->
                    behaviors.add(Behavior("摄像头", "能拍照/录像", 1))
                "android.permission.ACCESS_FINE_LOCATION" ->
                    behaviors.add(Behavior("精确定位", "能获取你的精确位置", 1))
            }
        }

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
            expected = expectedSha,
            behaviors = behaviors.distinctBy { it.title + it.detail }.sortedByDescending { it.risk },
            components = compText
        )
    }
}
