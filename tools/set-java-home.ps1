$ErrorActionPreference = "Stop"

$ProjectRoot = Split-Path -Parent $PSScriptRoot
$JavaHome = Join-Path $ProjectRoot ".tools\jdk-25\jdk-25.0.5+8"
$JavaExe = Join-Path $JavaHome "bin\java.exe"

if (!(Test-Path $JavaExe)) {
    Write-Host "[ERROR] Java was not found at:"
    Write-Host $JavaExe -ForegroundColor Red
    exit 1
}

$env:JAVA_HOME = $JavaHome
$env:Path = "$JavaHome\bin;$env:Path"

Write-Host ""
Write-Host "EaglePad Java Environment" -ForegroundColor Cyan
Write-Host "JAVA_HOME: $env:JAVA_HOME" -ForegroundColor Green
Write-Host ""

& $JavaExe -version

Write-Host ""
Write-Host "[SUCCESS] JAVA_HOME configured for this PowerShell session." -ForegroundColor Green