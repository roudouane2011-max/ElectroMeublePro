# ==============================================================================
# ElectroMeublePro -- Prepare Package & Build Inno Setup Installer
# ==============================================================================
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
Set-Location $PSScriptRoot

$ROOT = Split-Path -Parent $PSScriptRoot
$INSTALLER_DIR = $PSScriptRoot
$PACKAGE_DIR = Join-Path $INSTALLER_DIR "package"
$ASSETS_DIR = Join-Path $INSTALLER_DIR "assets"
$OUTPUT_DIR = Join-Path $INSTALLER_DIR "Output"

Write-Host "==========================================================" -ForegroundColor Cyan
Write-Host "   ElectroMeublePro -- Setup Packaging & Build System     " -ForegroundColor Cyan
Write-Host "==========================================================" -ForegroundColor Cyan

# 1. Directories
New-Item -ItemType Directory -Path $PACKAGE_DIR -Force | Out-Null
New-Item -ItemType Directory -Path $ASSETS_DIR -Force | Out-Null
New-Item -ItemType Directory -Path $OUTPUT_DIR -Force | Out-Null
New-Item -ItemType Directory -Path (Join-Path $PACKAGE_DIR "server") -Force | Out-Null
New-Item -ItemType Directory -Path (Join-Path $PACKAGE_DIR "desktop") -Force | Out-Null
New-Item -ItemType Directory -Path (Join-Path $ROOT "tools\tunnel") -Force | Out-Null

# 2. Copy cloudflared.exe if needed
$devCenterCf = Join-Path (Split-Path $ROOT -Parent) "DeveloperCenter\tools\tunnel\cloudflared.exe"
$localCf = Join-Path $ROOT "tools\tunnel\cloudflared.exe"
if ((Test-Path $devCenterCf) -and -not (Test-Path $localCf)) {
    Copy-Item $devCenterCf $localCf -Force
    Write-Host "[1/4] Copied Cloudflare Tunnel binary to tools\tunnel\cloudflared.exe" -ForegroundColor Green
}

# 3. Locate & Copy Backend JAR
$backendJar = Join-Path $ROOT "backend\target\retail-backend-1.0.0-SNAPSHOT.jar"
if (-not (Test-Path $backendJar)) {
    Write-Host "[2/5] Packaging backend JAR..." -ForegroundColor Yellow
    Push-Location (Join-Path $ROOT "backend")
    & mvn package -DskipTests
    Pop-Location
}

if (Test-Path $backendJar) {
    Copy-Item $backendJar (Join-Path $PACKAGE_DIR "retail-backend-1.0.0-SNAPSHOT.jar") -Force
    Copy-Item $backendJar (Join-Path $PACKAGE_DIR "server\electromeuble-backend.jar") -Force
    Write-Host "[2/5] Backend JAR bundled successfully." -ForegroundColor Green
} else {
    Write-Warning "Backend JAR not found at $backendJar"
}

# 4. Build Desktop Shaded Fat JAR and Compile Native C# Launcher
Write-Host "[3/5] Packaging Desktop Client & Native Launcher..." -ForegroundColor Yellow
Push-Location (Join-Path $ROOT "desktop")
& mvn package -DskipTests "-Dhttps.protocols=TLSv1.2" "-Dhttp.keepAlive=false"
Pop-Location
$desktopJar = Join-Path $ROOT "desktop\target\electromeuble-desktop.jar"
if (Test-Path $desktopJar) {
    Copy-Item $desktopJar (Join-Path $PACKAGE_DIR "desktop\electromeuble-desktop.jar") -Force
    Write-Host "[3/5] Desktop JAR bundled successfully." -ForegroundColor Green
}

$launcherSrc = Join-Path $INSTALLER_DIR "launcher\AppLauncher.cs"
$iconPath = Join-Path $ASSETS_DIR "ElectroMeublePro.ico"
$launcherOut = Join-Path $PACKAGE_DIR "desktop\ElectroMeublePro.exe"
$csc = "C:\Windows\Microsoft.NET\Framework64\v4.0.30319\csc.exe"
if ((Test-Path $launcherSrc) -and (Test-Path $csc)) {
    & $csc /target:winexe /win32icon:"$iconPath" /out:"$launcherOut" /reference:System.dll,System.Windows.Forms.dll,System.Drawing.dll "$launcherSrc" | Out-Null
    Write-Host "[3/5] Native ElectroMeublePro.exe launcher compiled successfully." -ForegroundColor Green
}

# Copy app.ico
if (Test-Path $iconPath) {
    Copy-Item $iconPath (Join-Path $PACKAGE_DIR "app.ico") -Force
}

# JRE runtime sync
$jreDest = Join-Path $PACKAGE_DIR "jre"
if (-not (Test-Path $jreDest)) {
    $jreSrc = Join-Path (Split-Path $ROOT -Parent) "LibrairiePro\LibrairiePro-Installer\package\jre"
    if (Test-Path $jreSrc) {
        Write-Host "Syncing embedded JRE 21..." -ForegroundColor Yellow
        Copy-Item -Path $jreSrc -Destination $jreDest -Recurse -Force
    }
}

# 5. Build with Inno Setup Compiler if available
$isccCandidates = @(
    "D:\Inno Setup 7\ISCC.exe",
    "C:\Program Files (x86)\Inno Setup 6\ISCC.exe",
    "C:\Program Files\Inno Setup 6\ISCC.exe",
    "C:\Program Files (x86)\Inno Setup 7\ISCC.exe",
    "C:\Program Files\Inno Setup 7\ISCC.exe",
    (Get-Command ISCC.exe -ErrorAction SilentlyContinue | Select-Object -ExpandProperty Source -ErrorAction SilentlyContinue)
)

$iscc = $null
foreach ($c in $isccCandidates) {
    if ($c -and (Test-Path $c)) {
        $iscc = $c
        break
    }
}

if ($iscc) {
    Write-Host "[4/4] Compiling Installer using Inno Setup ($iscc)..." -ForegroundColor Cyan
    $issFile = Join-Path $INSTALLER_DIR "ElectroMeublePro-Modern-Setup.iss"
    & $iscc $issFile
    if ($LASTEXITCODE -eq 0) {
        Write-Host ""
        Write-Host "==========================================================" -ForegroundColor Green
        Write-Host "   INSTALLER COMPILED SUCCESSFULLY!                       " -ForegroundColor Green
        Write-Host "   Output: $OUTPUT_DIR\ElectroMeublePro-Setup-1.0.0.exe   " -ForegroundColor Green
        Write-Host "==========================================================" -ForegroundColor Green
    }
} else {
    Write-Host "[4/4] Inno Setup compiler (ISCC.exe) not in standard paths." -ForegroundColor Yellow
    Write-Host "      You can compile '$INSTALLER_DIR\ElectroMeublePro-Modern-Setup.iss' via Inno Setup GUI anytime." -ForegroundColor Gray
}
