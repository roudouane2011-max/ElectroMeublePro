# ElectroMeublePro - Install as Windows Service (via WinSW)
# Usage: Run as Administrator
#   .\scripts\install-service.ps1

#Requires -RunAsAdministrator

$ErrorActionPreference = "Stop"
$ROOT = Split-Path -Parent $PSScriptRoot
$ROOT = (Resolve-Path $ROOT).Path

$SERVICE_NAME = "ElectroMeubleProBackend"
$SERVICE_DISPLAY = "ElectroMeublePro Backend Service"
$SERVICE_DESC = "Enterprise Retail & Installment Management Backend Service"
$JAR = Join-Path $ROOT "backend\target\retail-backend-1.0.0-SNAPSHOT.jar"
$WINSW_URL = "https://github.com/winsw/winsw/releases/download/v3.0.0-alpha.11/WinSW-x64.exe"
$WINSW_DIR = Join-Path $ROOT "deploy\service"
$WINSW_EXE = Join-Path $WINSW_DIR "ElectroMeubleService.exe"
$WINSW_XML = Join-Path $WINSW_DIR "ElectroMeubleService.xml"

# Check if JAR exists, else look in backend\target or build it
if (-not (Test-Path $JAR)) {
    $altJar = Get-ChildItem -Path (Join-Path $ROOT "backend\target") -Filter "*.jar" -Exclude "*sources*", "*javadoc*" -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($altJar) {
        $JAR = $altJar.FullName
    } else {
        Write-Host "JAR not found in backend\target. Building package..." -ForegroundColor Yellow
        Push-Location (Join-Path $ROOT "backend")
        & mvn package -DskipTests
        Pop-Location
    }
}

Write-Host "`n=== Installing ElectroMeublePro Windows Service ===" -ForegroundColor Cyan

New-Item -ItemType Directory -Path $WINSW_DIR -Force | Out-Null
New-Item -ItemType Directory -Path (Join-Path $ROOT "deploy\logs") -Force | Out-Null

if (-not (Test-Path $WINSW_EXE)) {
    # Check if WinSW exists in LibrairiePro deploy\service
    $cachedWinSw = Join-Path (Split-Path $ROOT -Parent) "LibrairiePro\deploy\service\LibrairieProService.exe"
    if (Test-Path $cachedWinSw) {
        Copy-Item $cachedWinSw $WINSW_EXE -Force
        Write-Host "Reused WinSW engine from LibrairiePro deploy." -ForegroundColor Green
    } else {
        Write-Host "Downloading WinSW..." -ForegroundColor Yellow
        Invoke-WebRequest -Uri $WINSW_URL -OutFile $WINSW_EXE -UseBasicParsing
    }
}

$javaPath = (Get-Command java).Source
Write-Host "Using Java: $javaPath" -ForegroundColor Gray

# XML Configuration
$xml = @"
<service>
  <id>$SERVICE_NAME</id>
  <name>$SERVICE_DISPLAY</name>
  <description>$SERVICE_DESC</description>
  <executable>$javaPath</executable>
  <arguments>-jar "$JAR"</arguments>
  <workingdirectory>$ROOT</workingdirectory>
  <logmode>rotate</logmode>
  <logpath>$ROOT\deploy\logs</logpath>
  <onfailure action="restart" delay="10 sec"/>
  <onfailure action="restart" delay="30 sec"/>
  <startmode>Automatic</startmode>
  <delayedAutoStart>true</delayedAutoStart>
</service>
"@
Set-Content -Path $WINSW_XML -Value $xml -Encoding UTF8

Write-Host "Stopping existing service (if any)..." -ForegroundColor Gray
& $WINSW_EXE stop 2>$null | Out-Null
& $WINSW_EXE uninstall 2>$null | Out-Null
Start-Sleep -Seconds 2

Write-Host "Installing service..." -ForegroundColor Cyan
& $WINSW_EXE install
Start-Sleep -Seconds 2

Write-Host "Starting service..." -ForegroundColor Cyan
& $WINSW_EXE start
Start-Sleep -Seconds 5

$svc = Get-Service -Name $SERVICE_NAME -ErrorAction SilentlyContinue
if ($svc) {
    Write-Host "`nService installed successfully: $($svc.Status)" -ForegroundColor Green
} else {
    Write-Host "`nService installation check failed." -ForegroundColor Red
}

Write-Host "`nDone! ElectroMeublePro Backend will auto-start with Windows." -ForegroundColor Green
Write-Host "To stop:   deploy\service\ElectroMeubleService.exe stop" -ForegroundColor Gray
Write-Host "To start:  deploy\service\ElectroMeubleService.exe start" -ForegroundColor Gray
Write-Host "To remove: .\scripts\uninstall-service.ps1" -ForegroundColor Gray
