# 一键启动本地验收环境（Windows PowerShell）
# 用法：powershell -ExecutionPolicy Bypass -File scripts\start.ps1
param(
    [string]$Path = ""
)

$ErrorActionPreference = "Stop"
if ([string]::IsNullOrWhiteSpace($Path)) {
    $Path = Split-Path -Parent $PSScriptRoot
}
Set-Location $Path

if (-not (Get-Command docker -ErrorAction SilentlyContinue)) {
    Write-Host "未检测到 Docker，请先安装并启动 Docker Desktop。" -ForegroundColor Red
    exit 1
}
docker info | Out-Null
if ($LASTEXITCODE -ne 0) {
    Write-Host "Docker daemon 未运行，请启动 Docker Desktop 后重试。" -ForegroundColor Red
    exit 1
}

if (-not (Test-Path ".env")) {
    Copy-Item ".env.example" ".env"
    Write-Host "已生成 .env，可按需修改数据库密码" -ForegroundColor Yellow
}

Write-Host "开始构建并启动 Docker 服务（首次构建需要几分钟）..." -ForegroundColor Cyan
# Compose v2 默认从 compose 文件所在目录读取 .env，这里显式指定仓库根目录的 .env
docker compose --env-file ".env" -f deploy/docker-compose.yml up -d --build

Write-Host ""
Write-Host "启动完成：" -ForegroundColor Green
Write-Host "  Web 学生端 / 管理端 : http://localhost:8081"
Write-Host "  后端 API / Swagger  : http://localhost:8080/swagger-ui.html"
Write-Host "  小程序 H5           : http://localhost:8082"
Write-Host "  演示账号            : admin/admin123、20230001/123456"
