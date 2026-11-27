$ErrorActionPreference = "Stop"

$ProjectRoot = Split-Path -Parent $PSScriptRoot
$ToolsRoot = Join-Path $ProjectRoot ".tools"
$JavaRoot = Join-Path $ToolsRoot "jdk-25"
$GradleVersion = "9.9.1"
$GradleRoot = Join-Path $ToolsRoot "gradle-$GradleVersion"
$GradleExe = Join-Path $GradleRoot "bin\gradle.bat"
$CommandPrompt = $env:ComSpec

function Find-JavaHome {
    if (Test-Path $JavaRoot) {
        $JavaExe = Get-ChildItem $JavaRoot -Filter java.exe -Recurse -ErrorAction SilentlyContinue |
            Where-Object { $_.FullName -match '\\bin\\java\.exe$' } |
            Select-Object -First 1

        if ($JavaExe) {
            return (Split-Path (Split-Path $JavaExe.FullName -Parent) -Parent)
        }
    }

    return $null
}

New-Item -ItemType Directory -Force -Path $ToolsRoot | Out-Null

$JavaHome = Find-JavaHome

if (-not $JavaHome) {
    Write-Host "[EaglePad] Downloading portable JDK 25..."

    $JavaZip = Join-Path $ToolsRoot "jdk25.zip"
    $JdkUrl = "https://api.adoptium.net/v3/binary/latest/25/ga/windows/x64/jdk/hotspot/normal/eclipse"

    Invoke-WebRequest -Uri $JdkUrl -OutFile $JavaZip

    New-Item -ItemType Directory -Force -Path $JavaRoot | Out-Null
    Expand-Archive -Path $JavaZip -DestinationPath $JavaRoot -Force
    Remove-Item $JavaZip -Force

    $JavaHome = Find-JavaHome

    if (-not $JavaHome) {
        throw "Could not locate Java after extraction."
    }
}

$env:JAVA_HOME = $JavaHome
$env:Path = (Join-Path $JavaHome "bin") + ";" + $env:Path

if (-not (Test-Path $GradleExe)) {
    Write-Host "[EaglePad] Downloading Gradle $GradleVersion..."

    $GradleZip = Join-Path $ToolsRoot "gradle-$GradleVersion-bin.zip"

    Invoke-WebRequest -Uri "https://services.gradle.org/distributions/gradle-$GradleVersion-bin.zip" -OutFile $GradleZip

    Expand-Archive -Path $GradleZip -DestinationPath $ToolsRoot -Force
    Remove-Item $GradleZip -Force
}

if (-not (Test-Path $GradleExe)) {
    throw "Gradle executable not found."
}

Write-Host ""
Write-Host "========== EAGLEPAD v1.0-pre-1 MULTI-LOADER BUILD ==========" -ForegroundColor Cyan
Write-Host "Java: $JavaHome"
Write-Host "Gradle: $GradleVersion"

Write-Host ""
Write-Host "[EaglePad] Checking Java version..."

$JavaExe = Join-Path $JavaHome "bin\java.exe"
& $CommandPrompt /d /c "`"$JavaExe`" -version 2>&1"

if ($LASTEXITCODE -ne 0) {
    throw "Java version check failed."
}

Push-Location $ProjectRoot

try {
    Write-Host ""
    Write-Host "[EaglePad] Stopping existing Gradle daemons..."
    & $CommandPrompt /d /c "`"$GradleExe`" --stop"

    Write-Host ""
    Write-Host "[EaglePad] Building seven loaders in the main Gradle build..."
    Write-Host "[EaglePad] Parallel execution disabled."
    Write-Host "[EaglePad] Existing build outputs will be reused where possible."
    Write-Host ""

    & $CommandPrompt /d /c "`"$GradleExe`" --no-daemon --no-parallel --no-configuration-cache build 2>&1"

    $GradleExitCode = $LASTEXITCODE

    if ($GradleExitCode -ne 0) {
        throw "Main Gradle build failed with exit code $GradleExitCode"
    }

    Write-Host ""
    Write-Host "[EaglePad] Building NilLoader separately with its compatible Gradle/JDK setup..."
    $NilBuildScript = Join-Path $ProjectRoot "loaders\nilloader-standalone\build-nilloader.ps1"
    & powershell.exe -NoProfile -ExecutionPolicy Bypass -File $NilBuildScript
    if ($LASTEXITCODE -ne 0) {
        throw "NilLoader standalone build failed."
    }
}
finally {
    Pop-Location
}

Write-Host ""
Write-Host "========== BUILD ARTIFACTS ==========" -ForegroundColor Cyan

$LoaderDirectories = @(
    "fabric",
    "forge",
    "neoforge",
    "quilt",
    "liteloader",
    "ornithe",
    "bta",
    "nilloader-standalone"
)

foreach ($Loader in $LoaderDirectories) {
    $OutputDirectory = Join-Path $ProjectRoot "loaders\$Loader\build\libs"

    if (Test-Path $OutputDirectory) {
        $Artifacts = Get-ChildItem $OutputDirectory -File |
            Where-Object { $_.Extension -in @(".jar", ".litemod") }

        if ($Artifacts) {
            Write-Host ""
            Write-Host "$($Loader.ToUpper()) ARTIFACTS" -ForegroundColor Cyan
            $Artifacts | Format-Table Name, Length
        }
    }
}

Write-Host ""
Write-Host "BUILD COMPLETE" -ForegroundColor Green
Write-Host "Compilation and packaging do not replace in-game testing."
Write-Host "See BUILD_STATUS.md for adapter verification status."
