$ErrorActionPreference = "Stop"
$ProjectRoot = $PSScriptRoot
$LegacySource = Join-Path $ProjectRoot "src"
$LegacyMetadata = Join-Path $ProjectRoot "fabric.mod.json"
$BackupDirectory = Join-Path $env:TEMP ("EaglePad-legacy-backup-" + (Get-Date -Format "yyyyMMdd-HHmmss"))

if (-not (Test-Path (Join-Path $ProjectRoot "common\build.gradle"))) {
    throw "The common module is missing. Extract the complete EaglePad architecture update into the project root first."
}

if (-not (Test-Path (Join-Path $ProjectRoot "loaders\fabric\build.gradle"))) {
    throw "The Fabric integration is missing. Extract the complete EaglePad architecture update into the project root first."
}

$HasLegacyFiles = (Test-Path $LegacySource) -or (Test-Path $LegacyMetadata)
if ($HasLegacyFiles) {
    New-Item -ItemType Directory -Force -Path $BackupDirectory | Out-Null

    if (Test-Path $LegacySource) {
        $LegacyZip = Join-Path $BackupDirectory "legacy-src.zip"
        Compress-Archive -Path (Join-Path $LegacySource "*") -DestinationPath $LegacyZip -Force
        Remove-Item $LegacySource -Recurse -Force
    }

    if (Test-Path $LegacyMetadata) {
        Copy-Item $LegacyMetadata (Join-Path $BackupDirectory "legacy-fabric.mod.json") -Force
        Remove-Item $LegacyMetadata -Force
    }

    Write-Host "Legacy source backup: $BackupDirectory" -ForegroundColor Yellow
}

Write-Host "EaglePad architecture update applied." -ForegroundColor Green
Write-Host "The old Fabric source layout has been backed up outside the repository."
Write-Host "Next, run: .\tools\build.ps1"
