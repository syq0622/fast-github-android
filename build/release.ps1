# 一键发布：本机编译 + 打 SHA256 + 建/更新 GitHub Release 并上传三个产物
# 用法：
#   $env:GH_TOKEN="ghp_xxx"                       # 需要 repo 权限的 token
#   powershell -ExecutionPolicy Bypass -File build\release.ps1 -Version 4.5
# 可选：-Repo owner/name（默认 syq0622/fast-github）  -Draft（发草稿）
param(
    [string]$Version = '4.5',
    [string]$Repo = 'syq0622/fast-github',
    [string]$Token = $env:GH_TOKEN,
    [switch]$Draft
)
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$dist = Join-Path $root 'dist'
if (-not $Token) { throw '缺 token：先设置 $env:GH_TOKEN（需要 repo 权限）' }
$ver = $Version.TrimStart('v','V')
$tag = "v$ver"
$H = @{ Authorization = "Bearer $Token"; 'User-Agent' = 'FastGitHub-Release'; Accept = 'application/vnd.github+json' }

# 1. 编译
& (Join-Path $PSScriptRoot 'build.ps1') -Version $ver

# 2. 校验文件
$lines = Get-ChildItem $dist -File | Where-Object { $_.Extension -in '.exe','.zip' } | Sort-Object Name |
         ForEach-Object { "{0}  {1}" -f (Get-FileHash $_.FullName -Algorithm SHA256).Hash.ToLower(), $_.Name }
$lines | Set-Content (Join-Path $dist 'SHA256SUMS.txt') -Encoding ascii
$lines

# 3. 建或取 release
$rel = $null
try { $rel = Invoke-RestMethod "https://api.github.com/repos/$Repo/releases/tags/$tag" -Headers $H } catch { }
if (-not $rel) {
    $body = @{ tag_name = $tag; name = "极速 GitHub $tag"; draft = [bool]$Draft; prerelease = $false; target_commitish = 'main'; generate_release_notes = $true }
    $rel = Invoke-RestMethod "https://api.github.com/repos/$Repo/releases" -Method Post -Headers $H -ContentType 'application/json' -Body ($body | ConvertTo-Json)
    Write-Host "已创建 Release $tag"
} else {
    Write-Host "Release $tag 已存在，覆盖上传"
}

# 4. 上传（同名资产先删）
$assets = Invoke-RestMethod "https://api.github.com/repos/$Repo/releases/$($rel.id)/assets" -Headers $H
$files = @(Get-ChildItem $dist -File | Where-Object { $_.Extension -in '.exe','.zip' }) + @(Get-Item (Join-Path $dist 'SHA256SUMS.txt'))
foreach ($f in $files) {
    $old = $assets | Where-Object { $_.name -eq $f.Name }
    if ($old) { Invoke-RestMethod "https://api.github.com/repos/$Repo/releases/assets/$($old.id)" -Method Delete -Headers $H }
    $up = "https://uploads.github.com/repos/$Repo/releases/$($rel.id)/assets?name=$([uri]::EscapeDataString($f.Name))"
    $r = Invoke-RestMethod $up -Method Post -Headers @{ Authorization = "Bearer $Token"; 'User-Agent' = 'FastGitHub-Release'; 'Content-Type' = 'application/octet-stream' } -InFile $f.FullName -TimeoutSec 300
    Write-Host ("  上传 {0} ({1} KB)" -f $r.name, [math]::Round($r.size / 1KB))
}
Write-Host "发布页 https://github.com/$Repo/releases/tag/$tag" -ForegroundColor Green
