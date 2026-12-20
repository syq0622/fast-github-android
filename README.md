# 极速 GitHub · 安卓版（FastGitHub for Android）

![version](https://img.shields.io/github/v/release/syq0622/fast-github-android?label=version&color=00b3a4)
![downloads](https://img.shields.io/github/downloads/syq0622/fast-github-android/total?label=downloads&color=00b3a4)
![stars](https://img.shields.io/github/stars/syq0622/fast-github-android?color=00b3a4)
![license](https://img.shields.io/github/license/syq0622/fast-github-android?color=00b3a4)
![android](https://img.shields.io/badge/Android-7.0%2B-3ddc84?logo=android&logoColor=white)

Kotlin + Jetpack Compose 写的 GitHub 客户端，**仓库搜索 / 中文翻译 / 多通道加速下载 / 排行榜**，和同项目的 Windows 端（[syq0622/fast-github](https://github.com/syq0622/fast-github)）共用一套功能思路，交互按手机重做。包名 `com.fastgithub.app`，minSdk 24（Android 7.0+），当前版本 **5.9.4**。

## 下载

到 [Releases](https://github.com/syq0622/fast-github-android/releases/latest) 下 `FastGitHub-android-release.apk`，手机上直接装（首次装需要允许「安装未知来源应用」）。

| 文件 | 说明 |
|---|---|
| `FastGitHub-android-release.apk` | 正式包，日常用这个 |
| `FastGitHub-android-debug.apk` | 调试包，排查问题用 |
| `SHA256SUMS.txt` | 校验值，用完对一下 |

实时下载量（徽章数据取自 GitHub Release 统计，会自己涨）：

![release](https://img.shields.io/github/downloads/syq0622/fast-github-android/FastGitHub-android-release.apk?label=release.apk&color=00b3a4)
![debug](https://img.shields.io/github/downloads/syq0622/fast-github-android/FastGitHub-android-debug.apk?label=debug.apk&color=00b3a4)
![total](https://img.shields.io/github/downloads/syq0622/fast-github-android/total?label=累计&color=00b3a4)
![latest](https://img.shields.io/github/downloads/syq0622/fast-github-android/latest/total?label=最新版&color=00b3a4)

> 安装前会校验包名与版本：包名不是 `com.fastgithub.app` 的 APK 拒绝安装，避免覆盖错应用。
> 也支持在 App 内「下载」页直接下 GitHub 上的 APK 并安装。

## 能干什么

**搜索**
- 关键词搜仓库，列表直接显示中文简介（自动翻译，本地缓存不重复扣额度）
- 筛选：语言、星标区间、更新时间、质量（隐藏停更 / 隐藏归档 / 只看健康），平台与分类可叠加
- 空态给「最近搜索」和「热门话题」，还有「不知道搜什么？说说你要干什么」直通按用途搜

**排行榜**
- 五档口径：今日 / 本周 / 本月 / **新晋**（近一个月新建、星标已过 50）/ **刚更新**（按最近推送排）
- 按语言、平台、分类过滤，支持翻页到搜索接口上限（最多 40 页）
- 列表行首带体检点：红＝已归档或两年没提交，黄＝一年多没提交，绿＝正常，不用点开就知道能不能用

**下载**
- 粘 GitHub 仓库或 releases 地址自动解析版本与文件；多通道自动切换、分片断点续传，一条慢就走下一条
- 下完可比对官方 SHA256；APK 可直接安装
- **下载量可见**：下载页顶部显示该仓库全部版本累计下载次数，每个文件后面跟着「已下载 N 次」，详情页还有一个「↓ 下载量」，一眼看出有多少人在用

**详情**
- README 渲染（清洗 HTML 与 Markdown 残留、图片走中转、折叠标题栏防透底）
- 版本时间线：每个版本的发布时间、文件数、体积、比上版胖了多少
- 平替：同语言、星标量级相近的替代品；收藏、屏蔽仓库、拉黑作者

**我的 / 设置**
- 登录 GitHub 后，收藏 / 下载 / 浏览 / 搜索记录写进你自己的私有 Gist，换手机一键恢复
- 深 / 浅 / 跟随系统主题、强调色、字号、并发数、代理、镜像通道

**内容安全**（默认开启）
- 仓库名 / 作者 / 简介命中违规词就整条隐藏，搜索词本身命中就不发请求，避免把违规内容拉回来
- 词库覆盖政治违规、色情低俗、赌博毒品、诈骗与黑产工具五类；命中词不展示，只显示「已过滤 N 条」
- 支持自定义屏蔽词、手动屏蔽仓库 / 作者，全部本机比对，不上传任何数据

## 自己编译

需要 JDK 17 + Android SDK（compileSdk 33、build-tools 33）。

```bash
cd android
./gradlew assembleRelease     # 产物：android/app/build/outputs/apk/release/app-release.apk
./gradlew assembleDebug       # 调试包
```

仓库根目录不提交 `local.properties`，自己写一行 `sdk.dir=/你的/Android/Sdk`（或设 `ANDROID_HOME`）。
签名沿用 debug keystore（个人工具，装得上就行）；要上架请换成自己的 keystore 并在 `app/build.gradle.kts` 里配置。

打一个 tag 会触发 GitHub Actions 自动编译并发布到 Release：

```bash
git tag v5.9.4 && git push origin v5.9.4
```

## 目录

```
android/                                  Gradle 工程
  app/src/main/java/com/fastgithub/app/
    MainActivity.kt   入口、导航、返回栈、手势切换
    AppVm.kt          全部状态与业务（搜索 / 榜单 / 下载 / 详情 / 账号）
    data/             GitHubApi、Http、Gist、Health（体检）、Filters、Safe（内容安全）、
                      Prefs、Diagnostics（网络诊断）、ApkInspect / ApkPick（装包校验）
    ui/               Screens（五个页面）、Components、Theme
  app/src/main/res/   图标、字符串、主题资源
docs/                 使用说明
CHANGELOG.md          逐版更新记录
```

## 和 Windows 端的关系

同一套功能清单，两端各自实现：

| 端 | 版本 | 差异 |
|---|---|---|
| 安卓 | 5.9.6 | 「我的」页工具改为入口列表 + 独立二级页（云同步 / 订阅更新 / 离线速查 / Star 增速），修点导航切页停在两页之间的卡顿；下载器重做（窗口式续传、通道按实测速度调度、真暂停）+ 界面统一整改：详情页版本与文件卡、更多弹层分组、下载队列状态行、我的页概览、二级页面补入口与反馈 |
| Windows | 4.7.1 | 桌面交互：托盘常驻、全局热键 `Ctrl+Alt+G`、剪贴板监听、多线程分片下载、安装版 |

## 常见问题

**搜不到东西 / 一直转圈？** 设置页做一次「网络诊断」，会分项测 DNS、GitHub API、镜像通道；榜单和搜索结果也支持离线回看。

**翻译额度用完了？** 设置里可以切引擎（DeepL / 百度 / 免费引擎），不填密钥就用免费引擎。

**装了新版打不开？** 先确认包名是 `com.fastgithub.app`；卸载旧版重装即可。

## 免责声明

本项目只做 GitHub 公开内容的检索、翻译与加速下载，不托管任何第三方内容。
内容安全过滤依赖本地词库，可能存在漏判，请自行判断仓库是否可用。

## License

[MIT](LICENSE)
