# 极速 GitHub（FastGitHub）

Windows 单文件绿色版 GitHub 工具：**仓库搜索 / 中文翻译 / 多通道加速下载**。
一个 exe，不装依赖、不写系统目录，双击即用。

![界面预览](docs/screenshots/界面预览.png)

## 它能干什么

- **搜索**：按关键词、星标、语言、更新时间筛 GitHub 仓库，列表直接显示中文简介；右侧看详情、README（渲染成真正的 Markdown，图片自动走中转）
- **排行榜**：按语言 + 今日 / 本周 / 本月看热门，逻辑同 GitHub Trending
- **下载**：粘 GitHub 或 releases 地址自动解析版本与文件，多线程分片 + 分片级断点续传（已下完的分片重启不重下）；一条通道慢就自动换，下载完比对官方 SHA256
- **翻译**：DeepL / 百度 / 免费引擎四选一 + 自动降级，列表和详情都能译，译文本地缓存不重复扣额度
- **同步**：登录 GitHub 后把收藏、下载记录、浏览记录、搜索记录写进你自己的私有 Gist，换电脑一键恢复
- **顺手**：下载队列、内置解压、全局限速、托盘 + 全局热键 `Ctrl+Alt+G`、剪贴板监听、单实例链接转发、通道一键诊断、检查全部更新、深/浅/跟随系统主题、强调色、字号档位

## 下载哪个版本

| 版本 | 文件 | 适合谁 |
|---|---|---|
| 免安装版（单文件） | `FastGitHub-4.5-portable.exe` | 只想双击试一下，配置存在 exe 同目录，整个文件夹拷走就能换机器 |
| 免安装版（压缩包） | `FastGitHub-4.5-portable.zip` | 想连通道表 `mirrors.txt` 和说明书一起带走 |
| 安装版 | `FastGitHub-4.5-setup.exe` | 想装进「应用和功能」、有桌面和开始菜单快捷方式、能像普通软件一样卸载 |

安装版装到 `%LOCALAPPDATA%\Programs\FastGitHub`，**不写 Program Files，不需要管理员权限**；
卸载走「设置 → 应用 → 极速 GitHub」，或运行安装目录里的 `卸载.exe`。
安装包也支持命令行：`setup.exe /S` 静默安装，`setup.exe /uninstall` 卸载。

## 自己编译

需要 Windows + .NET Framework 4.x（系统自带，不用装 SDK），然后一条命令：

```powershell
powershell -ExecutionPolicy Bypass -File build\build.ps1
```

产物在 `dist\`：免安装 exe、免安装 zip、安装版 setup。脚本用系统自带的 `csc.exe` 编译，不需要 Visual Studio。
版本号用参数指定，会同时决定产物文件名和安装器里显示的版本：`build\build.ps1 -Version 4.5`。

### 自动发布（GitHub Actions）

推一个 tag 就会自动编译三个版本、生成 `SHA256SUMS.txt`、发到 Release：

```bash
git tag v4.5 && git push origin v4.5
```

流程写在 `.github/workflows/build-release.yml`。也可以在 Actions 页面手动 Run workflow，那样只出构建产物，不进 Release。

手动编译单文件版：

```powershell
csc /target:winexe /codepage:65001 /optimize+ /out:极速GitHub.exe ^
    /win32icon:res\app.ico /win32manifest:res\app.manifest ^
    /r:System.dll /r:System.Core.dll /r:System.Drawing.dll /r:System.Windows.Forms.dll ^
    /r:System.Web.Services.dll /r:System.Web.Extensions.dll ^
    src\Engine.cs src\Api.cs src\Extra.cs src\Ui.cs src\Cli.cs src\Version.cs
```


### 本机一键发布（不走 CI）

```powershell
$env:GH_TOKEN="ghp_xxx"      # 需要 repo 权限
powershell -ExecutionPolicy Bypass -File build\release.ps1 -Version 4.5
```

编译三件套 + 生成 SHA256SUMS.txt + 建/更新 Release 并在 Release 里挂上文件，全程走 api.github.com，适合访问不了 github.com 网页但有 token 的情况。
## 目录结构

```
src/      Api.cs（GitHub / 翻译 / 设备码登录）Engine.cs（网络、镜像、下载器、入口）
          Extra.cs（主题增强、Markdown 渲染、更新说明/检查更新窗口）Ui.cs（自绘界面）Cli.cs（命令行）
res/      app.ico、app.manifest、mirrors.txt（加速通道列表，可自己加一行一个）
build/    build.ps1（一键打包）、installer.cs（安装程序源码）
docs/     使用说明.txt、截图
dist/     打包产物（不纳入版本库）
```

## 配置与密钥（重要）

程序**不内置任何密钥**，所有 key 都在 exe 同目录的 `config.ini` 里，首次保存设置时自动生成：

| 键 | 说明 |
|---|---|
| `deeplKey` | DeepL 密钥，`xxxxxxxx-xxxx-…:fx` 形式，免费版每月 50 万字符 |
| `baiduId` / `baiduKey` | 百度翻译开放平台 AppID / 密钥，个人版免费 5 万字符/月，国内直连最快 |
| `ghToken` | GitHub Token（要同步记录只勾 `gist` 一个权限就够，不需要 repo） |
| `ghClient` | **可选**：你自己的 OAuth App Client ID，填了才能用「设备码登录」 |

不填也能用：翻译会自动降级到免密钥引擎，GitHub 未登录时也能搜（限流约每分钟 10 次）。

> 作者本人的 key 和 OAuth App 都不会出现在这个仓库和发布包里。

## 用到的第三方

- [GitHub REST API](https://docs.github.com/rest) 与 OAuth Device Flow
- 加速通道：`gh-proxy.com`、`ghfast.top`、`ghproxy.net` 等公共反代（见 `res/mirrors.txt`，可自行替换）
- 翻译：DeepL API、百度翻译开放平台、MyMemory 免费接口
- UI 全部自绘，只依赖 .NET Framework 自带的 WinForms，没有第三方库

## 许可

[MIT](LICENSE)。公共加速通道和翻译接口各有各的使用条款，商用前请自行确认。
