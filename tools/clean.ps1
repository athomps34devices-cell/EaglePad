$ErrorActionPreference = "Stop"
$ProjectRoot = Split-Path -Parent $PSScriptRoot

$BuildDirectories = Get-ChildItem -Path $ProjectRoot -Directory -Recurse -Force -ErrorAction SilentlyContinue |
    Where-Object {
        $_.Name -eq "build" -and
        $_.FullName -notlike (Join-Path $ProjectRoot ".tools*")
    } |
    Sort-Object { $_.FullName.Length } -Descending

foreach ($Directory in $BuildDirectories) {
    if (Test-Path $Directory.FullName) {
        Remove-Item $Directory.FullName -Recurse -Force
    }
}

Write-Host "EaglePad build outputs cleaned." -ForegroundColor Green
