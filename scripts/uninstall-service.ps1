# ElectroMeublePro - Uninstall Windows Service
# Usage: Run as Administrator

#Requires -RunAsAdministrator

$ErrorActionPreference = "Stop"
$ROOT = Split-Path -Parent $PSScriptRoot
$ROOT = (Resolve-Path $ROOT).Path

$WINSW_EXE = Join-Path $ROOT "deploy\service\ElectroMeubleService.exe"

Write-Host "`n=== Uninstalling ElectroMeublePro Windows Service ===" -ForegroundColor Yellow

if (Test-Path $WINSW_EXE) {
    & $WINSW_EXE stop 2>$null | Out-Null
    & $WINSW_EXE uninstall 2>$null | Out-Null
    Write-Host "Service uninstalled successfully." -ForegroundColor Green
} else {
    Write-Host "ElectroMeubleService.exe not found." -ForegroundColor Red
}
