param([switch]$NoBrowser)

$ErrorActionPreference = "Stop"

$ProjectRoot = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot "..")).Path
$RuntimeRoot = "C:\Users\11753\Documents\deepseek-harness\default-workspace\work\lab-tools"
if ($env:LABFLOW_RUNTIME) {
    $RuntimeRoot = $env:LABFLOW_RUNTIME
}

# MySQL also needs a writable temp directory; use the project tool tmp folder
$tmp = Join-Path $RuntimeRoot "tmp"
New-Item -ItemType Directory -Force $tmp | Out-Null
$env:TEMP = $tmp
$env:TMP = $tmp

function Test-PortOpen {
    param([int]$Port)
    $listener = Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue
    return [bool]$listener
}

function Wait-PortOpen {
    param([int]$Port, [int]$Seconds)
    for ($i = 0; $i -lt $Seconds; $i++) {
        if (Test-PortOpen -Port $Port) { return $true }
        Start-Sleep -Seconds 1
    }
    return $false
}

function Fail([string]$Message) {
    Write-Host ""
    Write-Host ("启动失败：" + $Message) -ForegroundColor Red
    exit 1
}

try {
    Write-Host ""
    Write-Host "==========================================" -ForegroundColor DarkGreen
    Write-Host "  My LabFlow 正在启动..." -ForegroundColor Green
    Write-Host "==========================================" -ForegroundColor DarkGreen

    if (-not (Test-Path -LiteralPath $RuntimeRoot)) {
        Fail ("找不到运行工具目录：" + $RuntimeRoot)
    }

    # 1. MySQL
    if (Test-PortOpen -Port 3306) {
        Write-Host "[1/4] MySQL 已在运行" -ForegroundColor Gray
    } else {
        Write-Host "[1/4] 正在启动 MySQL..." -ForegroundColor Cyan
        $mysqlHome = Join-Path $RuntimeRoot "runtime\mysql\mysql-8.0.44-winx64"
        $mysqlData = Join-Path $RuntimeRoot "data\mysql-data"
        $mysqlOut = Join-Path $RuntimeRoot "mysql.out.log"
        $mysqlErr = Join-Path $RuntimeRoot "mysql.err.log"
        $mysqlArgs = @(
            "--basedir=$mysqlHome",
            "--datadir=$mysqlData",
            "--port=3306",
            "--bind-address=127.0.0.1",
            "--tmpdir=$tmp",
            "--character-set-server=utf8mb4",
            "--collation-server=utf8mb4_0900_ai_ci",
            "--mysqlx=OFF",
            "--console"
        )
        Start-Process -FilePath (Join-Path $mysqlHome "bin\mysqld.exe") -ArgumentList $mysqlArgs -WindowStyle Hidden -RedirectStandardOutput $mysqlOut -RedirectStandardError $mysqlErr | Out-Null
        if (-not (Wait-PortOpen -Port 3306 -Seconds 35)) {
            Fail ("MySQL 启动超时。请查看日志：" + $mysqlErr)
        }
        Write-Host "      MySQL 已就绪" -ForegroundColor Green
    }

    # 2. Redis
    if (Test-PortOpen -Port 6379) {
        Write-Host "[2/4] Redis 已在运行" -ForegroundColor Gray
    } else {
        Write-Host "[2/4] 正在启动 Redis..." -ForegroundColor Cyan
        $redisHome = Join-Path $RuntimeRoot "runtime\redis-cygwin\Redis-7.2.8-Windows-x64-cygwin"
        $redisOut = Join-Path $RuntimeRoot "redis.out.log"
        $redisErr = Join-Path $RuntimeRoot "redis.err.log"
        Start-Process -FilePath (Join-Path $redisHome "redis-server.exe") -ArgumentList @("redis.conf", "--port", "6379", "--bind", "127.0.0.1") -WorkingDirectory $redisHome -WindowStyle Hidden -RedirectStandardOutput $redisOut -RedirectStandardError $redisErr | Out-Null
        if (-not (Wait-PortOpen -Port 6379 -Seconds 15)) {
            Fail ("Redis 启动超时。请查看日志：" + $redisErr)
        }
        Write-Host "      Redis 已就绪" -ForegroundColor Green
    }

    # 3. Backend
    if (Test-PortOpen -Port 8081) {
        Write-Host "[3/4] 后端 8081 已在运行" -ForegroundColor Gray
    } else {
        Write-Host "[3/4] 正在启动后端服务（大约需要 10 秒）..." -ForegroundColor Cyan
        $env:JAVA_HOME = Join-Path $RuntimeRoot "runtime\jdk21\jdk21.0.13_1"
        $tmp = Join-Path $RuntimeRoot "tmp"
        New-Item -ItemType Directory -Force $tmp | Out-Null
        $env:TEMP = $tmp
        $env:TMP = $tmp
        $env:JAVA_TOOL_OPTIONS = "-Djava.io.tmpdir=$tmp -Duser.timezone=Asia/Shanghai"

        $backend = Join-Path $ProjectRoot "backend"
        $jar = Join-Path $backend "target\my-labflow-backend.jar"
        if (-not (Test-Path -LiteralPath $jar)) {
            Fail ("找不到后端 JAR：" + $jar)
        }
        $java = Join-Path $env:JAVA_HOME "bin\java.exe"
        Start-Process -FilePath $java -ArgumentList @("-jar", $jar) -WorkingDirectory $backend -WindowStyle Hidden -RedirectStandardOutput (Join-Path $backend "backend.out.log") -RedirectStandardError (Join-Path $backend "backend.err.log") | Out-Null
        if (-not (Wait-PortOpen -Port 8081 -Seconds 60)) {
            Fail ("后端启动超时。请查看日志：" + (Join-Path $backend "backend.err.log"))
        }
        Write-Host "      后端已就绪" -ForegroundColor Green
    }

    # 4. Nginx
    if (Test-PortOpen -Port 8089) {
        Write-Host "[4/4] Nginx 8089 已在运行" -ForegroundColor Gray
    } else {
        Write-Host "[4/4] 正在启动 Nginx..." -ForegroundColor Cyan
        $nginxRoot = Join-Path $RuntimeRoot "runtime\nginx\nginx-1.28.0"
        $nginxExe = Join-Path $nginxRoot "nginx.exe"
        $nginxRunDir = Join-Path $RuntimeRoot "nginx-run"
        New-Item -ItemType Directory -Force $nginxRunDir | Out-Null
        $prefix = Join-Path $ProjectRoot "deploy\nginx"
        $prefixUnix = ($prefix -replace "\\", "/") + "/"
        if (-not (Test-Path -LiteralPath (Join-Path $prefix "conf\nginx.conf"))) {
            Fail "找不到 Nginx 配置文件"
        }
        Start-Process -FilePath $nginxExe -ArgumentList @("-p", $prefixUnix, "-c", "conf/nginx.conf") -WorkingDirectory $nginxRoot -WindowStyle Hidden | Out-Null
        if (-not (Wait-PortOpen -Port 8089 -Seconds 15)) {
            $errLog = Join-Path $prefix "logs\error.log"
            Fail ("Nginx 启动超时。请查看日志：" + $errLog)
        }
        Write-Host "      Nginx 已就绪" -ForegroundColor Green
    }

    # 5. Health check through Nginx
    $health = $null
    for ($i = 0; $i -lt 20; $i++) {
        try {
            $resp = Invoke-WebRequest -Uri "http://127.0.0.1:8089/api/health" -UseBasicParsing -TimeoutSec 3
            $health = $resp.Content | ConvertFrom-Json
            if ($health.status -eq "UP" -and $health.database -eq "UP" -and $health.cache -eq "UP") { break }
        } catch { }
        Start-Sleep -Seconds 1
    }

    if (-not $health -or $health.database -ne "UP" -or $health.cache -ne "UP") {
        Fail "健康检查未通过，请检查后端日志和 Nginx 日志"
    }

    Write-Host ""
    Write-Host "==========================================" -ForegroundColor DarkGreen
    Write-Host "  My LabFlow 全部启动成功！" -ForegroundColor Green
    Write-Host "  database=UP  cache=UP" -ForegroundColor Green
    Write-Host "==========================================" -ForegroundColor DarkGreen
    Write-Host "  PC 管理后台: http://127.0.0.1:8089/"
    Write-Host "  学生 H5:     http://127.0.0.1:8089/h5/"
    Write-Host ""
    Write-Host "  管理员账号: liluyao / 2024211717"
    Write-Host "  学生账号:   student01 / Student@123456"
    Write-Host ""

    if (-not $NoBrowser) {
        try {
            Start-Process "http://127.0.0.1:8089/"
        } catch { }
    }

    exit 0
} catch {
    Write-Host ""
    Write-Host ("启动异常：" + $_.Exception.Message) -ForegroundColor Red
    exit 1
}
