# ==============================================================================
# ElectroMeublePro -- Desktop & Backend Launcher
# ==============================================================================
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
Set-Location $PSScriptRoot

# Electro-specific DB name: set BEFORE the loader (which never overrides
# existing variables), so .env secrets still load (DB_PASSWORD/JWT_SECRET).
$env:DB_NAME = "electrofurniture"
$devEnvLoader = Join-Path (Split-Path $PSScriptRoot -Parent) 'init-dev-env.ps1'
$sharedCommercialEnv = Join-Path (Split-Path $PSScriptRoot -Parent) 'QuincailleriePro\.env'
if (Test-Path $devEnvLoader) {
    if (Test-Path $sharedCommercialEnv) { . $devEnvLoader -EnvFile $sharedCommercialEnv }
    else { . $devEnvLoader }
} else { Write-Warning "init-dev-env.ps1 not found at $devEnvLoader" }

Write-Host "========================================================" -ForegroundColor Cyan
Write-Host "   ELECTROMEUBLE PRO -- RETAIL DESKTOP & BACKEND        " -ForegroundColor Cyan
Write-Host "========================================================" -ForegroundColor Cyan
Write-Host ""

# 1. Check if Backend is already active on port 8085
$backendRunning = $false
try {
    $res = Invoke-RestMethod -Uri "http://localhost:8085/actuator/health" -TimeoutSec 2 -ErrorAction SilentlyContinue
    if ($res.status -eq "UP") { $backendRunning = $true }
} catch {}

if (-not $backendRunning) {
    Write-Host "[1/2] Starting ElectroMeublePro Backend on port 8085..." -ForegroundColor Yellow
    $jarPath = Join-Path $PSScriptRoot "backend\target\retail-backend-1.0.0-SNAPSHOT.jar"
    if (Test-Path $jarPath) {
        $backendCmd = "/c title ElectroMeublePro Backend & cd /d `"$PSScriptRoot\backend`" && java -jar `"$jarPath`""
    } else {
        $backendCmd = "/c title ElectroMeublePro Backend & cd /d `"$PSScriptRoot\backend`" && mvn spring-boot:run"
    }
    Start-Process -FilePath "cmd.exe" -ArgumentList $backendCmd -WindowStyle Minimized

    $attempts = 0
    while (-not $backendRunning -and $attempts -lt 40) {
        Start-Sleep -Seconds 1
        $attempts++
        Write-Host "." -NoNewline -ForegroundColor Yellow
        try {
            $check = Invoke-RestMethod -Uri "http://localhost:8085/actuator/health" -TimeoutSec 2 -ErrorAction SilentlyContinue
            if ($check.status -eq "UP") { $backendRunning = $true }
        } catch {}
    }
    Write-Host ""
}

if ($backendRunning) {
    Write-Host "[1/2] Backend service is active on http://localhost:8085." -ForegroundColor Green
} else {
    Write-Host "[!] Warning: Backend is still starting up..." -ForegroundColor Yellow
}

# 2. Launch Desktop JavaFX
Write-Host "[2/2] Launching ElectroMeublePro Desktop Application..." -ForegroundColor Green
cd "$PSScriptRoot\desktop"
mvn javafx:run
