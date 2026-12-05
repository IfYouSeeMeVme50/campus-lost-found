# 一键启动本地验收环境（Windows PowerShell）
# 用法：powershell -ExecutionPolicy Bypass -File scripts\start.ps1
param(
    [string]$Path = "C:\Users\he\Saved Games\毕设"
)

$ErrorActionPreference = "Stop"
Set-Location $Path

if (-not (Test-Path ".env")) {
    Copy-Item ".env.example" ".env"
    Write-Host "已生成 .env，可按需修改数据库密码" -ForegroundColor Yellow
}

Write-Host "开始构建并启动 Docker 服务（首次构建需要几分钟）..." -ForegroundColor Cyan
docker compose -f deploy/docker-compose.yml up -d --build

Write-Host ""
Write-Host "启动完成：" -ForegroundColor Green
Write-Host "  Web 学生端 / 管理端 : http://localhost:8081"
Write-Host "  后端 API / Swagger  : http://localhost:8080/swagger-ui.html"
Write-Host "  小程序 H5           : http://localhost:8082"
Write-Host "  演示账号            : admin/admin123、20230001/123456"
