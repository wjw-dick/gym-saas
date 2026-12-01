﻿# 停止本地开发服务（仅停止由 start-dev.ps1 拉起的进程）
$ErrorActionPreference = 'SilentlyContinue'
$root = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$pidsFile = Join-Path $root '.runtime\pids.json'

if (-not (Test-Path $pidsFile)) {
    Write-Host '未找到 .runtime\pids.json，可能尚未通过 start-dev.ps1 启动。'
    exit 0
}

$pids = Get-Content $pidsFile -Raw | ConvertFrom-Json
foreach ($name in @('site', 'h5', 'web', 'backend', 'mysql')) {
    $processId = $pids.$name
    if ($null -ne $processId -and $processId -ne 0) {
        Write-Host "停止 $name (PID $processId)..."
        & taskkill.exe /PID $processId /T /F | Out-Null
    }
}
Remove-Item $pidsFile -Force
Write-Host '开发服务已停止。'
