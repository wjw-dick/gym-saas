﻿# 健身房运动 SaaS 平台 · 本地一键启动脚本
# 用法：powershell -ExecutionPolicy Bypass -File scripts\dev\start-dev.ps1 [-Rebuild]
param(
    [switch]$Rebuild
)

$ErrorActionPreference = 'Stop'
$root = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$runtime = Join-Path $root '.runtime'
$logs = Join-Path $runtime 'logs'
$pidsFile = Join-Path $runtime 'pids.json'
New-Item -ItemType Directory -Force $logs | Out-Null

$jdkHome = 'D:\BtSoft\jdk\jdk17'
$maven = 'D:\soft\apache-maven-3.8.8\bin\mvn.cmd'
$mysqld = 'D:\BtSoft\mysql\MySQL8.0\bin\mysqld.exe'
$myIni = Join-Path $runtime 'mysql\my.ini'
$backendJar = Join-Path $root 'backend\target\gym-saas-backend.jar'

function Wait-Port([string]$name, [string]$hostName, [int]$port, [int]$timeoutSeconds = 60) {
    $deadline = (Get-Date).AddSeconds($timeoutSeconds)
    while ((Get-Date) -lt $deadline) {
        if (Test-NetConnection -ComputerName $hostName -Port $port -InformationLevel Quiet -WarningAction SilentlyContinue) {
            Write-Host "  [OK] $name 已就绪（$hostName`:$port）"
            return $true
        }
        Start-Sleep -Seconds 1
    }
    Write-Host "  [FAIL] $name 未在 $timeoutSeconds 秒内就绪（$hostName`:$port）"
    return $false
}

function Wait-Http([string]$name, [string]$url, [int]$timeoutSeconds = 90) {
    $deadline = (Get-Date).AddSeconds($timeoutSeconds)
    while ((Get-Date) -lt $deadline) {
        try {
            $response = Invoke-WebRequest -Uri $url -UseBasicParsing -TimeoutSec 3
            if ($response.StatusCode -ge 200 -and $response.StatusCode -lt 500) {
                Write-Host "  [OK] $name 健康检查通过（$url）"
                return $true
            }
        } catch {
            Start-Sleep -Seconds 1
        }
    }
    Write-Host "  [FAIL] $name 健康检查未通过（$url）"
    return $false
}

function Test-HttpQuick([string]$url) {
    try {
        $response = Invoke-WebRequest -Uri $url -UseBasicParsing -TimeoutSec 3
        return ($response.StatusCode -ge 200 -and $response.StatusCode -lt 500)
    } catch {
        return $false
    }
}

function Start-DetachedProcess([string]$commandLine, [string]$workingDirectory) {
    $result = Invoke-CimMethod -ClassName Win32_Process -MethodName Create -Arguments @{
        CommandLine      = $commandLine
        CurrentDirectory = $workingDirectory
    }
    if ($result.ReturnValue -ne 0) {
        throw "进程启动失败（ReturnValue=$($result.ReturnValue)）：$commandLine"
    }
    return [int]$result.ProcessId
}

Write-Host "==> 1/6 检查本地依赖"
if (-not (Test-Path $jdkHome)) { throw "未找到 JDK17：$jdkHome" }
if (-not (Test-Path $maven)) { throw "未找到 Maven：$maven" }
if (-not (Test-Path (Join-Path $root 'web-console\node_modules'))) {
    Write-Host "  安装控制台前端依赖..."
    Push-Location (Join-Path $root 'web-console')
    & npm install --registry=https://registry.npmmirror.com
    Pop-Location
}
if (-not (Test-Path (Join-Path $root 'web-h5\node_modules'))) {
    Write-Host "  安装会员 H5 依赖..."
    Push-Location (Join-Path $root 'web-h5')
    & npm install --registry=https://registry.npmmirror.com
    Pop-Location
}
if (-not (Test-Path (Join-Path $root 'web-site\node_modules'))) {
    Write-Host "  安装品牌官网依赖..."
    Push-Location (Join-Path $root 'web-site')
    & npm install --registry=https://registry.npmmirror.com
    Pop-Location
}

Write-Host "==> 2/6 启动独立 MySQL（3307）与检查 Redis（6379）"
$startedMysql = $false
if (-not (Test-NetConnection -ComputerName 127.0.0.1 -Port 3307 -InformationLevel Quiet -WarningAction SilentlyContinue)) {
    if (-not (Test-Path $myIni)) { throw "未找到 MySQL 配置：$myIni" }
    $mysqlOut = Join-Path $logs 'mysql.out.log'
    $mysqlErr = Join-Path $logs 'mysql.err.log'
    $mysqlCmd = "cmd.exe /c $mysqld --defaults-file=$myIni --console > $mysqlOut 2> $mysqlErr"
    $mysqlProcessId = Start-DetachedProcess $mysqlCmd (Join-Path $runtime 'mysql')
    $startedMysql = $true
    if (-not (Wait-Port 'MySQL' '127.0.0.1' 3307 90)) { throw "MySQL 启动失败，请查看 $mysqlErr" }
} else {
    Write-Host "  [OK] MySQL 已在运行（127.0.0.1:3307）"
}
if (-not (Test-NetConnection -ComputerName 127.0.0.1 -Port 6379 -InformationLevel Quiet -WarningAction SilentlyContinue)) {
    throw 'Redis 未运行，请先启动本地 Redis（127.0.0.1:6379）'
}
Write-Host "  [OK] Redis 已在运行（127.0.0.1:6379）"

Write-Host "==> 3/6 构建并启动后端（8080）"
$env:JAVA_HOME = $jdkHome
$env:Path = "$jdkHome\bin;" + $env:Path
$existingPids = $null
if (Test-Path $pidsFile) {
    try { $existingPids = Get-Content $pidsFile -Raw | ConvertFrom-Json } catch { $existingPids = $null }
}
$backendProcessId = $null
if (Test-HttpQuick 'http://127.0.0.1:8080/api/actuator/health') {
    Write-Host '  [OK] 后端已在运行，跳过启动'
    if ($null -ne $existingPids) { $backendProcessId = $existingPids.backend }
} else {
    if ($Rebuild -or -not (Test-Path $backendJar)) {
        Push-Location (Join-Path $root 'backend')
        & $maven -q -DskipTests package
        if ($LASTEXITCODE -ne 0) { Pop-Location; throw '后端构建失败' }
        Pop-Location
    }
    $backendOut = Join-Path $logs 'backend.out.log'
    $backendErr = Join-Path $logs 'backend.err.log'
    $javaExe = Join-Path $jdkHome 'bin\java.exe'
    $backendCmd = "cmd.exe /c $javaExe -jar $backendJar > $backendOut 2> $backendErr"
    $backendProcessId = Start-DetachedProcess $backendCmd (Join-Path $root 'backend')
    if (-not (Wait-Http '后端 API' 'http://127.0.0.1:8080/api/actuator/health' 120)) {
        Write-Host '---- 后端日志尾部 ----'
        Get-Content $backendOut -Tail 40 -ErrorAction SilentlyContinue
        Get-Content $backendErr -Tail 40 -ErrorAction SilentlyContinue
        throw '后端启动失败'
    }
}

Write-Host "==> 4/6 启动管理控制台（5173）"
$webDir = Join-Path $root 'web-console'
$webProcessId = $null
if (Test-HttpQuick 'http://127.0.0.1:5173/') {
    Write-Host '  [OK] 前端已在运行，跳过启动'
    if ($null -ne $existingPids) { $webProcessId = $existingPids.web }
} else {
    $nodeExe = (Get-Command node.exe -ErrorAction SilentlyContinue)
    if ($null -eq $nodeExe) { throw '未找到 node.exe' }
    $viteBin = Join-Path $webDir 'node_modules\vite\bin\vite.js'
    if (-not (Test-Path $viteBin)) { throw "未找到 Vite：$viteBin" }
    $webOut = Join-Path $logs 'web.out.log'
    $webErr = Join-Path $logs 'web.err.log'
    $webCmd = "cmd.exe /c $($nodeExe.Source) $viteBin --host 0.0.0.0 --port 5173 > $webOut 2> $webErr"
    $webProcessId = Start-DetachedProcess $webCmd $webDir
    if (-not (Wait-Http '前端控制台' 'http://127.0.0.1:5173/' 60)) {
        Get-Content $webOut -Tail 30 -ErrorAction SilentlyContinue
        Get-Content $webErr -Tail 30 -ErrorAction SilentlyContinue
        throw '前端启动失败'
    }
}

Write-Host "==> 5/6 启动会员 H5（5174）"
$h5Dir = Join-Path $root 'web-h5'
$h5ProcessId = $null
if (Test-HttpQuick 'http://127.0.0.1:5174/') {
    Write-Host '  [OK] 会员 H5 已在运行，跳过启动'
    if ($null -ne $existingPids) { $h5ProcessId = $existingPids.h5 }
} else {
    $nodeExe = (Get-Command node.exe -ErrorAction SilentlyContinue)
    if ($null -eq $nodeExe) { throw '未找到 node.exe' }
    $h5ViteBin = Join-Path $h5Dir 'node_modules\vite\bin\vite.js'
    if (-not (Test-Path $h5ViteBin)) { throw "未找到 H5 Vite：$h5ViteBin" }
    $h5Out = Join-Path $logs 'h5.out.log'
    $h5Err = Join-Path $logs 'h5.err.log'
    $h5Cmd = "cmd.exe /c $($nodeExe.Source) $h5ViteBin --host 0.0.0.0 --port 5174 > $h5Out 2> $h5Err"
    $h5ProcessId = Start-DetachedProcess $h5Cmd $h5Dir
    if (-not (Wait-Http '会员 H5' 'http://127.0.0.1:5174/' 60)) {
        Get-Content $h5Out -Tail 30 -ErrorAction SilentlyContinue
        Get-Content $h5Err -Tail 30 -ErrorAction SilentlyContinue
        throw '会员 H5 启动失败'
    }
}

Write-Host "==> 6/6 启动品牌官网（5177）"
$siteDir = Join-Path $root 'web-site'
$siteProcessId = $null
if (Test-HttpQuick 'http://127.0.0.1:5177/') {
    Write-Host '  [OK] 品牌官网已在运行，跳过启动'
    if ($null -ne $existingPids) { $siteProcessId = $existingPids.site }
} else {
    $nodeExe = (Get-Command node.exe -ErrorAction SilentlyContinue)
    if ($null -eq $nodeExe) { throw '未找到 node.exe' }
    $siteViteBin = Join-Path $siteDir 'node_modules\vite\bin\vite.js'
    if (-not (Test-Path $siteViteBin)) { throw "未找到官网 Vite：$siteViteBin" }
    $siteOut = Join-Path $logs 'site.out.log'
    $siteErr = Join-Path $logs 'site.err.log'
    $siteCmd = "cmd.exe /c $($nodeExe.Source) $siteViteBin --host 0.0.0.0 --port 5177 > $siteOut 2> $siteErr"
    $siteProcessId = Start-DetachedProcess $siteCmd $siteDir
    if (-not (Wait-Http '品牌官网' 'http://127.0.0.1:5177/' 60)) {
        Get-Content $siteOut -Tail 30 -ErrorAction SilentlyContinue
        Get-Content $siteErr -Tail 30 -ErrorAction SilentlyContinue
        throw '品牌官网启动失败'
    }
}

$pids = @{
    mysql   = if ($startedMysql) { $mysqlProcessId } else { $null }
    backend = $backendProcessId
    web     = $webProcessId
    h5      = $h5ProcessId
    site    = $siteProcessId
}
$pids | ConvertTo-Json | Set-Content -Path $pidsFile -Encoding UTF8

Write-Host ''
Write-Host '============================================================'
Write-Host ' 健身房运动 SaaS 平台已启动'
Write-Host '------------------------------------------------------------'
Write-Host ' 租户后台    http://localhost:5173/tenant/login'
Write-Host ' 平台运营端  http://localhost:5173/platform/login'
Write-Host ' 会员 H5     http://localhost:5174/'
Write-Host ' 品牌官网    http://localhost:5177/'
Write-Host ' 后端健康    http://localhost:8080/api/actuator/health'
Write-Host ' 接口文档    http://localhost:8080/api/swagger-ui.html'
Write-Host '------------------------------------------------------------'
Write-Host ' 演示账号'
Write-Host ' 平台：admin / Admin@123'
Write-Host ' 租户：demo / admin / Admin@123'
Write-Host ' 会员：13800000001 / 短信验证码 123456'
Write-Host '------------------------------------------------------------'
Write-Host " 日志目录：$logs"
Write-Host ' 停止服务：powershell -ExecutionPolicy Bypass -File scripts\dev\stop-dev.ps1'
Write-Host '============================================================'
