# ==============================================================================
# ElectroMeublePro -- Online Cloudflare Tunnel Launcher (Remote & Android Access)
# ==============================================================================
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
Set-Location $PSScriptRoot

Write-Host "==========================================================" -ForegroundColor Cyan
Write-Host "    ElectroMeublePro - Online Cloudflare Tunnel System   " -ForegroundColor Cyan
Write-Host "==========================================================" -ForegroundColor Cyan

$logDir = Join-Path $PSScriptRoot "logs"
if (!(Test-Path $logDir)) {
    New-Item -ItemType Directory -Path $logDir -Force | Out-Null
}

# 1. Verify Backend on port 8085
$backendRunning = $false
try {
    $res = Invoke-RestMethod -Uri "http://localhost:8085/actuator/health" -TimeoutSec 3 -ErrorAction SilentlyContinue
    if ($res.status -eq "UP") { $backendRunning = $true }
} catch {
    if ($_.Exception.Response.StatusCode.value__ -in @(401, 403, 200)) {
        $backendRunning = $true
    }
}

if (-not $backendRunning) {
    Write-Host "[1/3] Backend service is not active on port 8085. Starting service..." -ForegroundColor Yellow

    # Check if Windows Service exists
    $svc = Get-Service -Name "ElectroMeubleProBackend" -ErrorAction SilentlyContinue
    if ($svc) {
        try {
            Start-Service -Name "ElectroMeubleProBackend" -ErrorAction Stop
            Write-Host "Started Windows Service ElectroMeubleProBackend." -ForegroundColor Green
        } catch {
            Write-Host "Could not start service directly: $_" -ForegroundColor Yellow
        }
    } elseif (Test-Path "$PSScriptRoot\server\electromeuble-backend.jar") {
        $javaExe = "$PSScriptRoot\jre\bin\java.exe"
        if (-not (Test-Path $javaExe)) { $javaExe = "java.exe" }
        $jarPath = "$PSScriptRoot\server\electromeuble-backend.jar"
        Start-Process -FilePath $javaExe -ArgumentList "-Xmx512m -jar `"$jarPath`"" -WorkingDirectory "$PSScriptRoot\server" -WindowStyle Hidden
    } elseif (Test-Path "$PSScriptRoot\backend") {
        $backendCmd = "/c title ElectroMeublePro Backend & cd /d `"$PSScriptRoot\backend`" && mvn spring-boot:run"
        Start-Process -FilePath "cmd.exe" -ArgumentList $backendCmd -WindowStyle Minimized
    }

    $attempts = 0
    while (-not $backendRunning -and $attempts -lt 30) {
        Start-Sleep -Seconds 1
        $attempts++
        Write-Host "." -NoNewline -ForegroundColor Yellow
        try {
            $check = Invoke-RestMethod -Uri "http://localhost:8085/actuator/health" -TimeoutSec 2 -ErrorAction SilentlyContinue
            if ($check.status -eq "UP") { $backendRunning = $true }
        } catch {
            if ($_.Exception.Response.StatusCode.value__ -in @(401, 403, 200)) {
                $backendRunning = $true
            }
        }
    }
    Write-Host ""
}

if ($backendRunning) {
    Write-Host "[1/3] Backend is operational on http://localhost:8085" -ForegroundColor Green
} else {
    Write-Host "[!] Warning: Backend took longer than expected. Continuing tunnel startup..." -ForegroundColor Yellow
}

# 2. Locate cloudflared.exe
$cloudflaredCandidates = @(
    (Join-Path $PSScriptRoot "tools\tunnel\cloudflared.exe"),
    (Join-Path (Split-Path $PSScriptRoot -Parent) "DeveloperCenter\tools\tunnel\cloudflared.exe"),
    (Join-Path (Split-Path $PSScriptRoot -Parent) "QuincailleriePro\developer\tools\tunnel\cloudflared.exe")
)

$cloudflared = $null
foreach ($path in $cloudflaredCandidates) {
    if (Test-Path $path) {
        $cloudflared = $path
        break
    }
}

if (-not $cloudflared) {
    Write-Host "[ERROR] cloudflared.exe not found in search paths!" -ForegroundColor Red
    Write-Host "Searched:" -ForegroundColor Gray
    $cloudflaredCandidates | ForEach-Object { Write-Host " - $_" -ForegroundColor Gray }
    exit 1
}

Write-Host "[2/3] Using Cloudflare engine: $cloudflared" -ForegroundColor Gray

# Stop old cloudflared processes
Get-Process cloudflared -ErrorAction SilentlyContinue | Stop-Process -Force -ErrorAction SilentlyContinue

$tunnelLog = Join-Path $logDir "cloudflare-tunnel.log"
if (Test-Path $tunnelLog) {
    Remove-Item $tunnelLog -Force
}

Write-Host "[3/3] Establishing encrypted Cloudflare Tunnel to port 8085..." -ForegroundColor Cyan

Start-Process `
    -FilePath $cloudflared `
    -ArgumentList "tunnel --url http://localhost:8085 --logfile `"$tunnelLog`"" `
    -WindowStyle Hidden

# Poll for trycloudflare URL
$url = $null
for ($i = 0; $i -lt 30; $i++) {
    Start-Sleep -Seconds 1
    if (Test-Path $tunnelLog) {
        $content = Get-Content $tunnelLog -Raw -ErrorAction SilentlyContinue
        if ($content -match "https://[a-zA-Z0-9-]+\.trycloudflare\.com") {
            $url = $matches[0]
            break
        }
    }
}

if ($url) {
    Write-Host ""
    Write-Host "==========================================================" -ForegroundColor Green
    Write-Host "   TUNNEL IS ONLINE & SECURE! (TUNNEL ACTIVE)            " -ForegroundColor Green
    Write-Host "==========================================================" -ForegroundColor Green
    Write-Host " Public Cloud URL:" -ForegroundColor White
    Write-Host " $url" -ForegroundColor Yellow -BackgroundColor Black
    Write-Host ""
    Write-Host " -> Use this URL in the Android app or remote browser." -ForegroundColor Cyan
    Write-Host " -> Local Port: 8085 (ElectroMeublePro Backend)" -ForegroundColor Gray
    Write-Host " -> Log: $tunnelLog" -ForegroundColor Gray
    Write-Host "==========================================================" -ForegroundColor Green
    Write-Host "Press Enter to exit, or keep this window open to maintain tunnel." -ForegroundColor Gray
    Read-Host
} else {
    Write-Host "[ERROR] Failed to obtain Cloudflare public URL. Check $tunnelLog" -ForegroundColor Red
}
