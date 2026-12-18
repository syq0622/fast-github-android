# 极速 GitHub 一键打包脚本
# 用法：powershell -ExecutionPolicy Bypass -File build\build.ps1 [-Version 4.5]
# 产物：dist\FastGitHub-<ver>-portable.exe / -portable.zip / -setup.exe
param([string]$Version = '4.5')
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot          # 仓库根目录
$ver  = $Version.TrimStart('v','V')
$csc  = Join-Path $env:WINDIR 'Microsoft.NET\Framework64\v4.0.30319\csc.exe'
if (-not (Test-Path $csc)) { $csc = Join-Path $env:WINDIR 'Microsoft.NET\Framework\v4.0.30319\csc.exe' }
$dist = Join-Path $root 'dist'
New-Item -ItemType Directory -Force -Path $dist | Out-Null

$refs = @('/r:System.dll','/r:System.Core.dll','/r:System.Drawing.dll','/r:System.Windows.Forms.dll',
          '/r:System.Web.Services.dll','/r:System.Web.Extensions.dll','/r:System.Xml.dll','/r:Microsoft.CSharp.dll')
$src  = @('Api.cs','Engine.cs','Extra.cs','Ui.cs','Cli.cs','Version.cs') | ForEach-Object { Join-Path $root "src\$_" }

# 版本号注入：生成一份带 AssemblyInformationalVersion 的临时源码，
# 界面上的版本（AppInfo）和安装器显示的版本都来自同一个 -Version 参数，不会再各写各的。
$verSrc = Join-Path $dist 'version.tmp.cs'
@"
using System.Reflection;
[assembly: AssemblyVersion("$ver.0")]
[assembly: AssemblyFileVersion("$ver.0")]
[assembly: AssemblyInformationalVersion("$ver")]
"@ | Set-Content $verSrc -Encoding UTF8
$src = $src + $verSrc

# ---------- 1. 免安装版（单文件） ----------
$portable = Join-Path $dist "FastGitHub-$ver-portable.exe"
& $csc /nologo /target:winexe /codepage:65001 /optimize+ "/out:$portable" `
    "/win32icon:$(Join-Path $root 'res\app.ico')" "/win32manifest:$(Join-Path $root 'res\app.manifest')" `
    @refs $src
if ($LASTEXITCODE -ne 0) { throw 'portable build failed' }

# ---------- 2. 免安装版压缩包（exe + 通道表 + 说明） ----------
$zipDir = Join-Path $dist 'zip'
Remove-Item $zipDir -Recurse -Force -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force -Path $zipDir | Out-Null
Copy-Item $portable (Join-Path $zipDir '极速GitHub.exe')
Copy-Item (Join-Path $root 'res\mirrors.txt') $zipDir
Copy-Item (Join-Path $root 'docs\使用说明.txt') $zipDir
$zip = Join-Path $dist "FastGitHub-$ver-portable.zip"
Remove-Item $zip -Force -ErrorAction SilentlyContinue
Compress-Archive -Path (Join-Path $zipDir '*') -DestinationPath $zip -Force

# ---------- 3. 安装版（内嵌上面三个文件的自解压安装程序） ----------
Add-Type -AssemblyName System.Drawing
$stage = Join-Path $dist 'stage'
Remove-Item $stage -Recurse -Force -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force -Path $stage | Out-Null
Copy-Item $portable (Join-Path $stage '极速GitHub.exe')
Copy-Item (Join-Path $root 'res\mirrors.txt') $stage
Copy-Item (Join-Path $root 'docs\使用说明.txt') $stage
$setupIco = Join-Path $dist 'setup.ico'
Copy-Item (Join-Path $root 'res\app.ico') $setupIco -Force

$setup = Join-Path $dist "FastGitHub-$ver-setup.exe"
# 用临时副本替换安装器里的版本号，源码本身不写死版本
$instSrc = Join-Path $dist 'installer.tmp.cs'
(Get-Content (Join-Path $root 'build\installer.cs') -Raw -Encoding UTF8) `
    -replace 'public const string Version = "[^"]*";', ('public const string Version = "' + $ver + '";') |
    Set-Content $instSrc -Encoding UTF8
& $csc /nologo /target:winexe /codepage:65001 /optimize+ "/out:$setup" `
    "/win32icon:$setupIco" `
    "/resource:$(Join-Path $stage '极速GitHub.exe'),app/极速GitHub.exe" `
    "/resource:$(Join-Path $stage 'mirrors.txt'),app/mirrors.txt" `
    "/resource:$(Join-Path $stage '使用说明.txt'),app/使用说明.txt" `
    @refs $instSrc
if ($LASTEXITCODE -ne 0) { throw 'setup build failed' }

Remove-Item $zipDir,$stage,$setupIco,$instSrc,$verSrc -Recurse -Force -ErrorAction SilentlyContinue

Get-ChildItem $dist | Select-Object Name, @{n='MB';e={[math]::Round($_.Length/1MB,2)}} | Format-Table -AutoSize
Write-Host "OK -> $dist" -ForegroundColor Green
