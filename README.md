# 极速 GitHub · 安卓版（FastGitHub for Android）

Kotlin + Jetpack Compose 写的 GitHub 客户端，和同项目的 Windows 端（C# / WinForms）共用一套功能思路，交互按手机重做。
包名 `com.fastgithub.app`，minSdk 24（Android 7.0+），当前版本 **5.5**。

## 能干什么

- **搜索**：关键词搜仓库，中文简介、星标 / 语言 / 更新时间 / 质量筛选（隐藏停更、隐藏归档、只看健康）；空态给「最近搜索 / 热门话题」，还有「不知道搜什么？说说你要干什么」直通按用途搜
- **榜单**：按语言 + 今日 / 本周 / 本月看趋势，逻辑同 GitHub Trending，列表带体检点（红＝归档或停更、黄＝一年多没提交）
- **下载**：粘 GitHub / releases 地址解析版本与文件，多通道自动切换、分片断点续传，下载完可比对官方 SHA256；已下好的 APK 可直接安装（自动校验包名与版本）
- **详情**：README 渲染（清洗 HTML 与 Markdown 残留、图片走中转）、版本时间线、同量级平替、收藏 / 屏蔽仓库 / 拉黑作者
- **我的 / 设置**：登录后收藏与浏览、下载、搜索记录走私有 Gist 跨设备同步；深 / 浅 / 跟随系统主题、强调色、字号
- **内容安全**（默认开启）：仓库名 / 作者 / 简介命中违规词整条隐藏，搜索词本身命中就不发请求；词库覆盖政治违规、色情低俗、赌博毒品、诈骗与黑产工具五类，全部本机比对，不上传任何数据
- **顺手**：底部五页导航 + 手势切换、返回键逐级回退、手势导航条适配、检查全部更新、网络诊断

## 自己编译

需要 JDK 17 + Android SDK（compileSdk 33）。

```bash
cd android
./gradlew assembleRelease
```

产物在 `android/app/build/outputs/apk/release/`。

## 目录

```
android/                                   Gradle 工程（app/src/main/java/com/fastgithub/app/…）
  data/    Api、Http、Gist、Health、Filters、Safe（内容安全）、Prefs、Diagnostics、ApkInspect
  ui/      Compose 组件、主题
  res/     图标、字符串、主题资源
docs/     使用说明
CHANGELOG.md   逐版更新记录
```

## 版本对应

| 端 | 版本 | 说明 |
|---|---|---|
| 安卓 | 5.5 | 内容安全过滤、体检、质量筛选、版本时间线、按用途搜、平替、Gist 同步 |
| Windows | 4.7.1 | 同一套能力 + 桌面专属：托盘热键、剪贴板监听、多线程分片下载、安装版 |
