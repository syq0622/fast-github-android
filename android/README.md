# 极速 GitHub · Android 版

和 Windows 版同一套记录格式（`favorites.txt` / `installed.txt` / `history.txt`），
通过同一个私有 Gist 可以在手机和电脑之间同步收藏与记录。

## 现在能干什么

- **搜索**：关键词 + 语言 / 星标 / 排序筛选，列表可逐条把简介译成中文
- **榜单**：按语言 + 今日 / 本周 / 本月，逻辑同 GitHub Trending
- **下载**：粘仓库或 releases 地址自动解析版本和文件；多通道分片、失败自动换路、分片级断点续传、下完比对官方 SHA256；前台服务跑队列，退到后台继续下
- **翻译**：DeepL / 百度 / MyMemory 三引擎自动降级，译文本地缓存
- **我的**：收藏、已装、下载 / 浏览 / 搜索记录，私有 Gist 上传与恢复
- **设置**：深色 / 浅色 / 跟随系统、三档强调色、字号、并发分片、通道表、翻译密钥

## 编译

需要 JDK 17 + Android SDK（compileSdk 33、build-tools 33.0.2）。本机没有 SDK 时直接交给 CI：

```bash
cd android
./gradlew assembleDebug        # 产物 app/build/outputs/apk/debug/app-debug.apk
```

推一个 tag（或手动 Run workflow）会由 `.github/workflows/android-apk.yml` 自动编译并挂到 Release。

## 和桌面版的差别

| 能力 | 桌面版 | Android |
|---|---|---|
| 搜索 / 榜单 / 下载 / 翻译 | ✅ | ✅ |
| 收藏 / 已装 / 记录 | 本地文件 + Gist | 本地文件 + Gist（同格式） |
| 通道测速与一键诊断 | ✅ | 未做（按通道表顺序失败切换） |
| 托盘 / 全局热键 | ✅ | 不适用（前台服务 + 通知） |
| 内置解压 | ✅ | 未做（下完用系统文件管理器打开） |
| 检查全部更新 | ✅ | 单仓库检查更新 |

## 下载文件放在哪

`Android/data/com.fastgithub.app/files/FastGitHub/`，下完点「打开」会调用系统安装器 / 解压工具。
APK 安装需要允许「安装未知应用」。
