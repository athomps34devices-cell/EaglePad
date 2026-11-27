$OriginalErrorActionPreference = $ErrorActionPreference
$OldJavaHome = $env:JAVA_HOME
$OldPath = $env:PATH

$ErrorActionPreference = "Continue"

$Root = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $Root

$Jdk25 = Join-Path $Root ".tools\jdk-25\jdk-25.0.5+8"
$Jdk21 = Join-Path $Root ".tools\jdk-21\jdk-21.0.13.1+2"
$Dist = Join-Path $Root "dist"
$BuildLog = Join-Path $Root "eaglepad-all-loaders-build.log"

$RootBuildFailed = $false
$NilLoaderBuildFailed = $false

try {
    if (-not (Test-Path (Join-Path $Root "gradlew.bat"))) {
        throw "Root Gradle wrapper was not found."
    }

    if (-not (Test-Path (Join-Path $Jdk25 "bin\java.exe"))) {
        throw "JDK 25 was not found at $Jdk25"
    }

    if (-not (Test-Path (Join-Path $Jdk21 "bin\java.exe"))) {
        throw "JDK 21 was not found at $Jdk21"
    }

    $RootCleanTasks = @(
        ":common:clean",
        ":loaders:bta:clean",
        ":loaders:fabric:clean",
        ":loaders:forge:clean",
        ":loaders:neoforge:clean",
        ":loaders:ornithe:clean",
        ":loaders:quilt:clean",
        ":loaders:liteloader:clean"
    )

    $RootBuildTasks = @(
        ":common:build",
        ":loaders:bta:build",
        ":loaders:fabric:build",
        ":loaders:forge:build",
        ":loaders:neoforge:build",
        ":loaders:ornithe:build",
        ":loaders:quilt:build",
        ":loaders:liteloader:build"
    )

    $env:JAVA_HOME = $Jdk25
    $env:PATH = (Join-Path $Jdk25 "bin") + ";" + $OldPath

    Write-Host "`n=== Cleaning seven root loader projects ===" -ForegroundColor Cyan

    & (Join-Path $Root "gradlew.bat") --no-daemon @RootCleanTasks 2>&1 |
        Tee-Object -FilePath $BuildLog

    $ExitCode = $LASTEXITCODE

    if ($ExitCode -ne 0) {
        Write-Host "Root clean failed. Root builds will be skipped." -ForegroundColor Red
        $RootBuildFailed = $true
    }
    else {
        Write-Host "`n=== Building seven root loader projects ===" -ForegroundColor Cyan

        & (Join-Path $Root "gradlew.bat") --no-daemon --continue --stacktrace @RootBuildTasks 2>&1 |
            Tee-Object -FilePath $BuildLog -Append

        $ExitCode = $LASTEXITCODE

        if ($ExitCode -ne 0) {
            Write-Host "One or more root loader builds failed." -ForegroundColor Red
            $RootBuildFailed = $true
        }
    }

    Write-Host "`n=== Building standalone NilLoader project ===" -ForegroundColor Cyan

    $NilLoaderDir = Join-Path $Root "loaders\nilloader"

    if (-not (Test-Path (Join-Path $NilLoaderDir "gradlew.bat"))) {
        throw "NilLoader Gradle wrapper was not found."
    }

    Push-Location $NilLoaderDir

    try {
        $env:JAVA_HOME = $Jdk21
        $env:PATH = (Join-Path $Jdk21 "bin") + ";" + $OldPath

        & ".\gradlew.bat" --no-daemon --stacktrace clean 2>&1 |
            Tee-Object -FilePath $BuildLog -Append

        $ExitCode = $LASTEXITCODE

        if ($ExitCode -ne 0) {
            Write-Host "NilLoader clean failed. Its build will be skipped." -ForegroundColor Red
            $NilLoaderBuildFailed = $true
        }
        else {
            & ".\gradlew.bat" --no-daemon --stacktrace build 2>&1 |
                Tee-Object -FilePath $BuildLog -Append

            $ExitCode = $LASTEXITCODE

            if ($ExitCode -ne 0) {
                Write-Host "NilLoader build failed." -ForegroundColor Red
                $NilLoaderBuildFailed = $true
            }
        }
    }
    finally {
        Pop-Location
    }

    if ($RootBuildFailed -or $NilLoaderBuildFailed) {
        throw "At least one build failed. No distribution folder was created. Review $BuildLog"
    }

    Write-Host "`n=== Collecting and renaming loader artifacts ===" -ForegroundColor Cyan

    $LoaderArtifacts = @(
        [PSCustomObject]@{
            Name = "bta"
            Version = "b1.4.7"
            Directory = "loaders\bta\build\libs"
        },
        [PSCustomObject]@{
            Name = "fabric"
            Version = "26.3"
            Directory = "loaders\fabric\build\libs"
        },
        [PSCustomObject]@{
            Name = "forge"
            Version = "26.3"
            Directory = "loaders\forge\build\libs"
        },
        [PSCustomObject]@{
            Name = "neoforge"
            Version = "26.3"
            Directory = "loaders\neoforge\build\libs"
        },
        [PSCustomObject]@{
            Name = "ornithe"
            Version = "1.14.4"
            Directory = "loaders\ornithe\build\libs"
        },
        [PSCustomObject]@{
            Name = "quilt"
            Version = "26.3"
            Directory = "loaders\quilt\build\libs"
        },
        [PSCustomObject]@{
            Name = "liteloader"
            Version = "1.12.2"
            Directory = "loaders\liteloader\build\libs"
        },
        [PSCustomObject]@{
            Name = "nilloader"
            Version = "1.4.7"
            Directory = "loaders\nilloader\build\libs"
        }
    )

    $CollectedArtifacts = @()

    foreach ($Loader in $LoaderArtifacts) {
        $FullDir = Join-Path $Root $Loader.Directory

        if (-not (Test-Path $FullDir)) {
            throw "Expected artifact directory was not created: $FullDir"
        }

        $Files = @(
            Get-ChildItem -Path $FullDir -File |
                Where-Object {
                    ($_.Extension -eq ".jar" -or $_.Extension -eq ".litemod") -and
                    $_.Name -notmatch "-sources\.jar$" -and
                    $_.Name -notmatch "-javadoc\.jar$"
                }
        )

        if ($Files.Count -ne 1) {
            throw "Expected exactly one distributable artifact for $($Loader.Name), but found $($Files.Count) in $FullDir"
        }

        $Artifact = $Files[0]
        $NewName = "eaglepad-v1.0-pre-1-$($Loader.Name)+$($Loader.Version)$($Artifact.Extension)"

        $CollectedArtifacts += [PSCustomObject]@{
            Source = $Artifact.FullName
            Name = $NewName
        }
    }

    if ($CollectedArtifacts.Count -ne 8) {
        throw "Expected eight loader artifacts, but found $($CollectedArtifacts.Count)."
    }

    if (Test-Path $Dist) {
        Remove-Item $Dist -Recurse -Force
    }

    New-Item -ItemType Directory -Path $Dist | Out-Null

    foreach ($Artifact in $CollectedArtifacts) {
        $Destination = Join-Path $Dist $Artifact.Name

        Copy-Item -LiteralPath $Artifact.Source -Destination $Destination
    }

    $Manifest = Join-Path $Dist "BUILD-RESULTS.txt"

    @(
        "EaglePad loader build results"
        "All eight loader builds completed successfully."
        ""
        "Version: v1.0-pre-1"
        ""
        "Artifacts:"
    ) + ($CollectedArtifacts | ForEach-Object { $_.Name }) |
        Set-Content -Path $Manifest -Encoding UTF8

    Write-Host "`nSUCCESS: all eight loader builds completed." -ForegroundColor Green
    Write-Host "Artifacts copied and renamed in: $Dist" -ForegroundColor Green

    Get-ChildItem -Path $Dist -File |
        Select-Object Name, Length
}
finally {
    $env:JAVA_HOME = $OldJavaHome
    $env:PATH = $OldPath
    $ErrorActionPreference = $OriginalErrorActionPreference
}