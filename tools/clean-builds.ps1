[CmdletBinding(SupportsShouldProcess = $true, ConfirmImpact = 'Medium')]
param()

$ErrorActionPreference = "Stop"

$ProjectRoot = Split-Path -Parent $PSScriptRoot

$GradlePath = Join-Path $ProjectRoot ".tools\gradle-9.9.1\bin\gradle.bat"

$BuildDirectories = @(
    "build",
    "common\build",
    "loaders\fabric\build",
    "loaders\forge\build",
    "loaders\neoforge\build",
    "loaders\quilt\build",
    "loaders\liteloader\build",
    "loaders\ornithe\build",
    "loaders\nilloader\build",
    "loaders\bta\build"
)

$Deleted = 0
$Missing = 0
$Failed = 0

Write-Host ""
Write-Host "==========================================" -ForegroundColor Cyan
Write-Host "       EAGLEPAD BUILD CLEANER" -ForegroundColor Cyan
Write-Host "==========================================" -ForegroundColor Cyan
Write-Host ""
Write-Host "Project: $ProjectRoot"
Write-Host ""

if (Test-Path $GradlePath) {
    Write-Host "[Gradle] Stopping Gradle daemons..." -ForegroundColor Yellow

    try {
        & $GradlePath --stop

        if ($LASTEXITCODE -ne 0) {
            Write-Warning "Gradle daemon shutdown returned exit code $LASTEXITCODE."
        }
    }
    catch {
        Write-Warning "Could not stop Gradle daemons: $_"
    }
}
else {
    Write-Warning "Portable Gradle installation was not found. Skipping daemon shutdown."
}

Write-Host ""
Write-Host "[Cleanup] Processing build directories..." -ForegroundColor Yellow
Write-Host ""

foreach ($RelativePath in $BuildDirectories) {

    $FullPath = Join-Path $ProjectRoot $RelativePath

    if (-not (Test-Path -LiteralPath $FullPath)) {
        Write-Host "[SKIP] $RelativePath (does not exist)" -ForegroundColor DarkGray
        $Missing++
        continue
    }

    if (-not $PSCmdlet.ShouldProcess($FullPath, "Delete generated build directory")) {
        continue
    }

    $Removed = $false

    for ($Attempt = 1; $Attempt -le 3; $Attempt++) {

        try {
            Remove-Item -LiteralPath $FullPath -Recurse -Force -ErrorAction Stop

            if (-not (Test-Path -LiteralPath $FullPath)) {
                Write-Host "[DELETED] $RelativePath" -ForegroundColor Green
                $Deleted++
                $Removed = $true
                break
            }
        }
        catch {
            Write-Warning "Attempt $Attempt failed for $RelativePath"

            if ($Attempt -lt 3) {
                Start-Sleep -Seconds 2
            }
        }
    }

    if (-not $Removed) {
        Write-Host "[FAILED] $RelativePath" -ForegroundColor Red
        $Failed++
    }
}

Write-Host ""
Write-Host "==========================================" -ForegroundColor Cyan
Write-Host "             CLEANUP SUMMARY" -ForegroundColor Cyan
Write-Host "==========================================" -ForegroundColor Cyan
Write-Host ""
Write-Host "Deleted:  $Deleted" -ForegroundColor Green
Write-Host "Missing:  $Missing" -ForegroundColor DarkGray
Write-Host "Failed:   $Failed" -ForegroundColor Red
Write-Host ""

if ($Failed -gt 0) {
    Write-Warning "Some folders could not be deleted. Close VS Code and pause OneDrive before retrying."
}
else {
    Write-Host "EaglePad build cleanup completed!" -ForegroundColor Green
}

Write-Host ""