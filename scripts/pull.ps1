# 拉取 / 更新最新代码到本地部署目录
# 用法：右键“使用 PowerShell 运行”，或执行：
#   powershell -ExecutionPolicy Bypass -File scripts\pull.ps1
param(
    [string]$Path = ""
)

$ErrorActionPreference = "Stop"
$Repo = "https://github.com/IfYouSeeMeVme50/campus-lost-found.git"
if ([string]::IsNullOrWhiteSpace($Path)) {
    $Path = Split-Path -Parent $PSScriptRoot
}

if (-not (Get-Command git -ErrorAction SilentlyContinue)) {
    Write-Host "未检测到 Git，请先安装：https://git-scm.com/download/win" -ForegroundColor Red
    exit 1
}

if (Test-Path (Join-Path $Path ".git")) {
    Write-Host "检测到已有仓库，正在拉取最新代码..." -ForegroundColor Cyan
    git -C $Path pull --ff-only
} else {
    Write-Host "首次拉取，正在克隆仓库..." -ForegroundColor Cyan
    if (-not (Test-Path $Path)) {
        New-Item -ItemType Directory -Path $Path -Force | Out-Null
    }
    git clone $Repo $Path
}

Write-Host ""
Write-Host "最新代码已就绪：$Path" -ForegroundColor Green
Write-Host "网页端预览：进入目录后执行  docker compose --env-file .env -f deploy/docker-compose.yml up -d --build"
Write-Host "访问地址：http://localhost:8081   后端：http://localhost:8080"
Write-Host "若只想看开发进度，可查看 docs\进度看板.md"
