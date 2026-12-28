$ErrorActionPreference = "Continue"

$ProjectRoot = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot "..")).Path
$RuntimeRoot = "C:\Users\11753\Documents\deepseek-harness\default-workspace\work\lab-tools"
if ($env:LABFLOW_RUNTIME) {
    $RuntimeRoot = $env:LABFLOW_RUNTIME
}

function Test-PortOpen {
    param([int]$Port)
    $listener = Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue
    return [bool]$listener
}

Write-Host ""
Write-Host "==========================================" -ForegroundColor DarkYellow
Write-Host "  My LabFlow 正在关闭..." -ForegroundColor Yellow
Write-Host "==========================================" -ForegroundColor DarkYellow

# 1. Stop Nginx
if (Test-PortOpen -Port 8089) {
    $nginxRoot = Join-Path $RuntimeRoot "runtime\nginx\nginx-1.28.0"
    $nginxExe = Join-Path $nginxRoot "nginx.exe"
    $prefix = Join-Path $ProjectRoot "deploy\nginx"
    $prefixUnix = ($prefix -replace "\\", "/") + "/"
    if (Test-Path -LiteralPath $nginxExe) {
        & $nginxExe -p $prefixUnix -c conf/nginx.conf -s quit 2>$null | Out-Null
    }
    Start-Sleep -Seconds 2
    if (Test-PortOpen -Port 8089) {
        $nginxProcesses = Get-CimInstance Win32_Process -Filter "Name='nginx.exe'" -ErrorAction SilentlyContinue | Where-Object { $_.CommandLine -like "*my-labflow-diy*" -and $_.CommandLine -like "*conf/nginx.conf*" }
        foreach ($item in $nginxProcesses) {
            Stop-Process -Id $item.ProcessId -Force -ErrorAction SilentlyContinue
        }
        Start-Sleep -Seconds 1
    }
    if (Test-PortOpen -Port 8089) {
        Write-Host "  [警告] Nginx 8089 仍在监听" -ForegroundColor Yellow
    } else {
        Write-Host "  [完成] Nginx 已停止" -ForegroundColor Green
    }
} else {
    Write-Host "  [跳过] Nginx 未运行" -ForegroundColor Gray
}

# 2. Stop backend
if (Test-PortOpen -Port 8081) {
    Get-NetTCPConnection -LocalPort 8081 -State Listen -ErrorAction SilentlyContinue |
        Select-Object -ExpandProperty OwningProcess -Unique |
        ForEach-Object { Stop-Process -Id $_ -Force -ErrorAction SilentlyContinue }
    Start-Sleep -Seconds 2
    if (Test-PortOpen -Port 8081) {
        Write-Host "  [警告] 后端 8081 仍在监听" -ForegroundColor Yellow
    } else {
        Write-Host "  [完成] 后端 8081 已停止" -ForegroundColor Green
    }
} else {
    Write-Host "  [跳过] 后端 8081 未运行" -ForegroundColor Gray
}

# 3. Stop Redis
if (Test-PortOpen -Port 6379) {
    $redisCli = Join-Path $RuntimeRoot "runtime\redis-cygwin\Redis-7.2.8-Windows-x64-cygwin\redis-cli.exe"
    if (Test-Path -LiteralPath $redisCli) {
        & $redisCli -h 127.0.0.1 -p 6379 shutdown nosave 2>$null | Out-Null
    }
    Start-Sleep -Seconds 2
    if (Test-PortOpen -Port 6379) {
        Get-NetTCPConnection -LocalPort 6379 -State Listen -ErrorAction SilentlyContinue |
            Select-Object -ExpandProperty OwningProcess -Unique |
            ForEach-Object { Stop-Process -Id $_ -Force -ErrorAction SilentlyContinue }
        Start-Sleep -Seconds 1
    }
    if (Test-PortOpen -Port 6379) {
        Write-Host "  [警告] Redis 6379 仍在监听" -ForegroundColor Yellow
    } else {
        Write-Host "  [完成] Redis 已停止" -ForegroundColor Green
    }
} else {
    Write-Host "  [跳过] Redis 未运行" -ForegroundColor Gray
}

# 4. Stop MySQL (do not force-kill; ask mysqld to shut down cleanly)
if (Test-PortOpen -Port 3306) {
    $mysqlAdmin = Join-Path $RuntimeRoot "runtime\mysql\mysql-8.0.44-winx64\bin\mysqladmin.exe"
    if (Test-Path -LiteralPath $mysqlAdmin) {
        & $mysqlAdmin -h 127.0.0.1 -P 3306 -u root shutdown 2>$null | Out-Null
    }
    for ($i = 0; $i -lt 30; $i++) {
        if (-not (Test-PortOpen -Port 3306)) { break }
        Start-Sleep -Seconds 1
    }
    if (Test-PortOpen -Port 3306) {
        Write-Host "  [警告] MySQL 仍在关闭中，请不要强制结束进程；稍等几秒再检查 3306" -ForegroundColor Yellow
    } else {
        Write-Host "  [完成] MySQL 已停止" -ForegroundColor Green
    }
} else {
    Write-Host "  [跳过] MySQL 未运行" -ForegroundColor Gray
}

Write-Host ""
Write-Host "==========================================" -ForegroundColor DarkYellow
Write-Host "  My LabFlow 已关闭，下次双击 启动系统.cmd" -ForegroundColor Yellow
Write-Host "==========================================" -ForegroundColor DarkYellow
exit 0
