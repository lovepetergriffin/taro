<#
.SYNOPSIS
    一键启动「塔罗 + 六爻」占卜平台（Windows）。

.DESCRIPTION
    做四件事：
      1. 自动找到可用的 JDK 11+（PATH 上的 java 是 8，Maven 靠 JAVA_HOME，所以必须自己定位）
      2. 如果 8081 端口被上一次没关干净的服务占着，先把它停掉
      3. 在**新窗口**里启动后端（这样日志看得见，关掉那个窗口就是停止服务）
      4. 等端口起来后自动打开浏览器

.PARAMETER Stop
    只停止服务，不启动。

.PARAMETER NoBrowser
    启动后不打开浏览器。

.PARAMETER Port
    服务端口，默认 8081。

.EXAMPLE
    .\start.ps1              # 一键启动
    .\start.ps1 -Stop        # 停止服务
    .\start.ps1 -NoBrowser   # 启动但不开浏览器
#>
param(
    [switch]$Stop,
    [switch]$NoBrowser,
    [int]$Port = 8081
)

$ErrorActionPreference = 'Stop'

$root    = $PSScriptRoot
$backend = Join-Path $root 'tarot-backend'
$frontend = Join-Path $root 'tarot-frontend'

function Info($m) { Write-Host "  $m" }
function Ok($m)   { Write-Host "  [OK] $m"   -ForegroundColor Green }
function Warn($m) { Write-Host "  [!]  $m"   -ForegroundColor Yellow }
function Die($m)  { Write-Host "  [X]  $m"   -ForegroundColor Red; exit 1 }

function Get-ListeningPids([int]$p) {
    $pids = @()
    try {
        $pids = netstat -ano |
            Select-String -Pattern ":$p\s+.*LISTENING" |
            ForEach-Object { ($_.Line -split '\s+')[-1] } |
            Where-Object { $_ -match '^\d+$' } |
            Sort-Object -Unique
    } catch { }
    return $pids
}

function Stop-Server([int]$p) {
    $pids = Get-ListeningPids $p
    if (-not $pids) { return $false }
    foreach ($procId in $pids) {
        try {
            $proc = Get-Process -Id $procId -ErrorAction Stop
            Warn "端口 $p 被 PID=$procId ($($proc.Name)) 占用，正在停止…"
            Stop-Process -Id $procId -Force
        } catch {
            Warn "无法停止 PID=$procId：$($_.Exception.Message)"
        }
    }
    for ($i = 0; $i -lt 30; $i++) {
        Start-Sleep -Milliseconds 300
        if (-not (Get-ListeningPids $p)) { return $true }
    }
    return $false
}

function Get-MajorFromVersionString([string]$v) {
    if ([string]::IsNullOrWhiteSpace($v)) { return 0 }
    $v = $v.Trim()
    if ($v.StartsWith('1.')) { $v = $v.Substring(2) }   # 1.8.0_241 -> 8.0_241
    $head = ($v -split '[.\-_]')[0]
    $n = 0
    if ([int]::TryParse($head, [ref]$n)) { return $n }
    return 0
}

# 从 java.exe 读主版本号。
# 注意：java -version 的输出走 stderr，在本脚本全局 ErrorActionPreference='Stop' 的情况下
# 会被当成终止性错误抛出，所以这里必须临时降级错误策略，否则每个 JDK 都会被误判成版本 0。
function Get-JavaMajorFromExe([string]$javaExe) {
    if (-not (Test-Path -LiteralPath $javaExe)) { return 0 }
    $old = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    try {
        $out = (& $javaExe -version 2>&1 | Select-Object -First 1 | Out-String)
        if ($out -match 'version "([^"]+)"') { return (Get-MajorFromVersionString $Matches[1]) }
    } catch {
    } finally {
        $ErrorActionPreference = $old
    }
    return 0
}

# 优先读 JDK 自带的 release 文件（不启动进程，最稳），读不到再退回调用 java。
function Get-JavaMajorFromHome([string]$javaHome) {
    $releaseFile = Join-Path $javaHome 'release'
    if (Test-Path -LiteralPath $releaseFile) {
        $m = Select-String -LiteralPath $releaseFile -Pattern '^JAVA_VERSION="?([^"\r\n]+)' -ErrorAction SilentlyContinue |
            Select-Object -First 1
        if ($m -and $m.Matches.Count -gt 0) {
            $major = Get-MajorFromVersionString $m.Matches[0].Groups[1].Value
            if ($major -gt 0) { return $major }
        }
    }
    return (Get-JavaMajorFromExe (Join-Path $javaHome 'bin\java.exe'))
}

function Find-JavaHome {
    $candidates = New-Object System.Collections.ArrayList
    if ($env:JAVA_HOME) { [void]$candidates.Add($env:JAVA_HOME) }
    foreach ($d in @('E:\java\JDK11', 'E:\java\jdk-17.0.4.1', 'E:\java\JDK25', 'C:\Program Files\Java\latest')) {
        [void]$candidates.Add($d)
    }
    foreach ($base in @('E:\java', 'C:\Program Files\Java', 'C:\Program Files\Eclipse Adoptium', 'C:\Program Files\Microsoft')) {
        if (Test-Path -LiteralPath $base) {
            Get-ChildItem -LiteralPath $base -Directory -ErrorAction SilentlyContinue |
                ForEach-Object { [void]$candidates.Add($_.FullName) }
        }
    }

    foreach ($c in $candidates) {
        if ([string]::IsNullOrWhiteSpace($c)) { continue }
        if (-not (Test-Path -LiteralPath (Join-Path $c 'bin\java.exe'))) { continue }
        $major = Get-JavaMajorFromHome $c
        if ($major -ge 11) {
            return @{ Home = $c; Major = $major }
        }
    }
    return $null
}

Write-Host ''
Write-Host '===== 玄学占卜平台 · 一键启动 =====' -ForegroundColor Cyan
Write-Host "项目目录: $root"
Write-Host ''

# ---------- 只停止 ----------
if ($Stop) {
    if (Stop-Server $Port) { Ok "已停止端口 $Port 上的服务" } else { Info "端口 $Port 上本来就没有服务在跑" }
    Write-Host ''
    exit 0
}

# ---------- 1. 检查目录 ----------
Write-Host '[1/5] 检查目录'
if (-not (Test-Path -LiteralPath $backend))  { Die "找不到后端目录：$backend" }
if (-not (Test-Path -LiteralPath $frontend)) { Warn "找不到前端目录：$frontend（后端会照常启动，但页面打不开）" }

# ---------- 2. 定位 JDK ----------
Write-Host '[2/5] 定位 JDK 11+'
$java = Find-JavaHome
if (-not $java) { Die '没有找到 JDK 11 或更高版本。请装一个 JDK 11+，或设置环境变量 JAVA_HOME 指向它。' }
$env:JAVA_HOME = $java.Home
Ok "JDK $($java.Major)  ->  $($java.Home)"
$pathJava = (Get-Command java -ErrorAction SilentlyContinue).Source
if ($pathJava) {
    $pathMajor = Get-JavaMajorFromExe $pathJava
    if ($pathMajor -lt 11) {
        Warn "PATH 上的 java 是 $pathMajor 版（$pathJava），已通过 JAVA_HOME 覆盖，Maven 会用上面这个 JDK"
    }
}

# ---------- 3. 检查 Maven ----------
Write-Host '[3/5] 检查 Maven'
$mvn = Get-Command mvn -ErrorAction SilentlyContinue
if (-not $mvn) { Die 'PATH 上找不到 mvn。请安装 Maven 并把 bin 目录加入 PATH。' }
Ok "mvn  ->  $($mvn.Source)"
if (-not (Test-Path -LiteralPath (Join-Path $backend 'pom.xml'))) { Die "后端目录里没有 pom.xml：$backend" }

# ---------- 4. 清理旧进程 ----------
Write-Host '[4/5] 检查端口'
if (Get-ListeningPids $Port) {
    if (Stop-Server $Port) { Ok "已腾出端口 $Port" } else { Die "端口 $Port 被占用且无法停止，请手动处理后重试（.\start.ps1 -Stop）" }
} else {
    Ok "端口 $Port 空闲"
}

# ---------- 5. 启动后端 ----------
Write-Host '[5/5] 启动后端'
$url = "http://127.0.0.1:$Port/"

# 后台任务：轮询端口，起来之后再打开浏览器（探活用一种最不挑环境的方式）
$browserJob = $null
if (-not $NoBrowser) {
    $browserJob = Start-Job -ScriptBlock {
        param($p, $u)
        for ($i = 0; $i -lt 180; $i++) {
            $client = $null
            try {
                $client = New-Object System.Net.Sockets.TcpClient
                $client.Connect('127.0.0.1', $p)
                $client.Close()
                Start-Sleep -Milliseconds 1200
                Start-Process $u
                return
            } catch {
                if ($client) { $client.Close() }
            }
            Start-Sleep -Milliseconds 1000
        }
    } -ArgumentList $Port, $url
}

Write-Host ''
Write-Host '===== 正在启动 =====' -ForegroundColor Cyan
Write-Host "  首页      $url"
Write-Host "  塔罗      ${url}tarot.html"
Write-Host "  六爻      ${url}liuyao.html"
Write-Host ''
Write-Host '  服务就绪后会自动打开浏览器；下面就是后端日志' -ForegroundColor DarkGray
Write-Host '  停止服务：按 Ctrl + C，或另开一个窗口执行 .\start.ps1 -Stop' -ForegroundColor DarkGray
Write-Host ''

# 前台运行，Ctrl+C 能直接停掉服务（不用另开窗口，日志也在同一个窗口里）
Set-Location -LiteralPath $backend
try {
    & mvn spring-boot:run
    $exitCode = $LASTEXITCODE
} finally {
    if ($browserJob) {
        Stop-Job $browserJob -ErrorAction SilentlyContinue
        Remove-Job $browserJob -Force -ErrorAction SilentlyContinue
    }
}
exit $exitCode

