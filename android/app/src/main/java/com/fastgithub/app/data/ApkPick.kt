package com.fastgithub.app.data

import android.os.Build

/**
 * 从 release 资产里挑出「这台机器能装、最值得装」的那一个 APK。
 * 市面上的 GitHub 客户端基本只给一串文件名，这里替用户做掉这层判断：
 *  · ABI 匹配：arm64-v8a > armeabi-v7a > universal/fat > x86_64 > x86
 *  · 排除 debug / source / symbols 之类的非安装包
 *  · 同分时取体积大的（通常包含更多 ABI，装错概率低）
 */
object ApkPick {

    fun isApk(name: String): Boolean = name.endsWith(".apk", true)

    private val abiOrder = listOf("arm64-v8a", "armeabi-v7a", "armeabi", "x86_64", "x86")

    private fun deviceAbi(): String {
        val abis = Build.SUPPORTED_ABIS
        return abis.firstOrNull { it in abiOrder } ?: "arm64-v8a"
    }

    private fun score(name: String): Int {
        val n = name.lowercase()
        if (!isApk(n)) return Int.MIN_VALUE
        if (listOf("debug", "source", "sources", "symbols", "mapping", "test").any { n.contains(it) }) {
            return Int.MIN_VALUE
        }
        var s = 0
        val dev = deviceAbi()
        when {
            n.contains(dev) -> s += 100
            n.contains("universal") || n.contains("all") || n.contains("fat") -> s += 60
            else -> {
                // 名字里没写 ABI：可能是通用包，也可能是不兼容的第三方 ABI
                val other = abiOrder.filter { it != dev }.firstOrNull { n.contains(it.replace("-", "")) || n.contains(it) }
                s += if (other == null) 55 else 5
            }
        }
        if (n.contains("release") || n.contains("signed")) s += 5
        if (dev == "arm64-v8a" && (n.contains("x86") || n.contains("x64"))) s -= 40
        return s
    }

    /** 最推荐装的那个；没有能用的 APK 返回 null */
    fun best(assets: List<Asset>): Asset? =
        assets.filter { isApk(it.name) && score(it.name) > Int.MIN_VALUE }
            .maxWithOrNull(compareBy<Asset>({ score(it.name) }, { it.size }))

    /** 该资产是不是本机首选 */
    fun isBest(asset: Asset, assets: List<Asset>): Boolean = best(assets)?.url == asset.url
}
