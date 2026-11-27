$ErrorActionPreference = "Stop"

# ============================================================
# EAGLEPAD PROJECT CONFIGURATION
# ============================================================

$ProjectRoot = Split-Path -Parent $PSScriptRoot

$JDK25 = Join-Path $ProjectRoot ".tools\jdk-25\jdk-25.0.5+8"
$JDK21 = Join-Path $ProjectRoot ".tools\jdk-21\jdk-21.0.13.1+2"

$MainGradle = Join-Path $ProjectRoot "gradlew.bat"

$NilLoaderRoot = Join-Path $ProjectRoot "loaders\nilloader"
$NilLoaderGradle = Join-Path $NilLoaderRoot "gradlew.bat"

$LogDirectory = Join-Path $ProjectRoot ".verification-logs"

New-Item -ItemType Directory -Force -Path $LogDirectory | Out-Null

$Timestamp = Get-Date -Format "yyyy-MM-dd_HH-mm-ss"

$MainLog = Join-Path $LogDirectory "main-$Timestamp.log"
$NilLog = Join-Path $LogDirectory "nilloader-$Timestamp.log"
$ScanLog = Join-Path $LogDirectory "scan-$Timestamp.log"

$OriginalJavaHome = $env:JAVA_HOME
$OriginalPath = $env:Path

$Failed = $false
$Issues = 0
$MainSuccess = $false
$NilSuccess = $false

# ============================================================
# DISPLAY FUNCTIONS
# ============================================================

function Write-Section {
    param([string]$Title)

    Write-Host ""
    Write-Host "==================================================" -ForegroundColor Cyan
    Write-Host " $Title" -ForegroundColor Cyan
    Write-Host "==================================================" -ForegroundColor Cyan
}

# ============================================================
# GRADLE BUILD FUNCTION
# ============================================================

function Invoke-GradleBuild {
    param(
        [string]$Name,
        [string]$Directory,
        [string]$Wrapper,
        [string]$JavaHome,
        [string]$LogFile
    )

    Write-Section "BUILDING $Name"

    if (!(Test-Path $Wrapper)) {
        Write-Host "Gradle wrapper not found: $Wrapper" -ForegroundColor Red
        return $false
    }

    if (!(Test-Path $JavaHome)) {
        Write-Host "JDK not found: $JavaHome" -ForegroundColor Red
        return $false
    }

    if (!(Test-Path (Join-Path $JavaHome "bin\java.exe"))) {
        Write-Host "Java executable not found in: $JavaHome" -ForegroundColor Red
        return $false
    }

    $env:JAVA_HOME = $JavaHome
    $env:Path = "$JavaHome\bin;$script:OriginalPath"

    Write-Host "Project: $Directory"
    Write-Host "Java: $JavaHome"
    Write-Host "Command: clean build"
    Write-Host ""

    try {
        $ProcessInfo = New-Object System.Diagnostics.ProcessStartInfo

        $ProcessInfo.FileName = $env:ComSpec
        $ProcessInfo.Arguments = '/d /c ""' + $Wrapper + '" build > "' + $LogFile + '" 2>&1"'
        $ProcessInfo.WorkingDirectory = $Directory
        $ProcessInfo.UseShellExecute = $false
        $ProcessInfo.CreateNoWindow = $true

        $Process = New-Object System.Diagnostics.Process
        $Process.StartInfo = $ProcessInfo

        [void]$Process.Start()
        $Process.WaitForExit()

        $BuildExitCode = $Process.ExitCode

        if (Test-Path $LogFile) {
            Get-Content $LogFile | ForEach-Object {
                Write-Host "$_"
            }
        }

        if ($BuildExitCode -ne 0) {
            Write-Host ""
            Write-Host "$Name BUILD FAILED! Exit code: $BuildExitCode" -ForegroundColor Red
            Write-Host "Log: $LogFile" -ForegroundColor Yellow
            return $false
        }

        Write-Host ""
        Write-Host "$Name BUILD PASSED!" -ForegroundColor Green

        return $true
    }
    catch {
        Write-Host "Could not execute Gradle: $_" -ForegroundColor Red
        return $false
    }
}

# ============================================================
# MAIN VERIFICATION
# ============================================================

try {

    Write-Section "EAGLEPAD FULL PROJECT VERIFICATION"

    Write-Host "Project: $ProjectRoot"
    Write-Host "Started: $(Get-Date)"

    # --------------------------------------------------------
    # STATIC FILE SCAN
    # --------------------------------------------------------

    Write-Section "SCANNING PROJECT FILES"

    $ExcludedDirectories = @(
        ".git",
        ".gradle",
        ".tools",
        "build",
        "node_modules",
        ".verification-logs"
    )

    $Extensions = @(
        ".java",
        ".gradle",
        ".kts",
        ".properties",
        ".json",
        ".xml",
        ".yml",
        ".yaml",
        ".toml",
        ".ps1",
        ".bat",
        ".md",
        ".txt"
    )

    $Files = @(
        Get-ChildItem -Path $ProjectRoot -Recurse -File |
        Where-Object {
            $RelativePath = $_.FullName.Substring($ProjectRoot.Length).TrimStart([char[]]@('\', '/'))
            $PathParts = $RelativePath -split '[\\/]'

            ($Extensions -contains $_.Extension) -and
            !($PathParts | Where-Object {
                $ExcludedDirectories -contains $_
            })
        }
    )

    foreach ($File in $Files) {

        if ($File.Length -eq 0 -and $File.Extension -eq ".java") {
            Write-Host "[EMPTY JAVA] $($File.FullName)" -ForegroundColor Red
            $Issues++
        }

        $ConflictMatches = Select-String `
            -Path $File.FullName `
            -Pattern '^(<<<<<<< |=======\s*$|>>>>>>> )' `
            -ErrorAction SilentlyContinue

        foreach ($Conflict in $ConflictMatches) {
            Write-Host "[MERGE CONFLICT] $($File.FullName):$($Conflict.LineNumber)" -ForegroundColor Red
            $Issues++
        }
    }

    "EAGLEPAD STATIC SCAN" | Set-Content $ScanLog
    "Files scanned: $($Files.Count)" | Add-Content $ScanLog
    "Issues found: $Issues" | Add-Content $ScanLog

    Write-Host ""
    Write-Host "Files scanned: $($Files.Count)"
    Write-Host "Static scan issues: $Issues"

    if ($Issues -eq 0) {
        Write-Host "STATIC SCAN PASSED!" -ForegroundColor Green
    }
    else {
        Write-Host "STATIC SCAN FOUND POSSIBLE PROBLEMS." -ForegroundColor Yellow
    }

    # --------------------------------------------------------
    # MAIN EAGLEPAD BUILD
    # --------------------------------------------------------

    $MainSuccess = Invoke-GradleBuild `
        -Name "MAIN EAGLEPAD" `
        -Directory $ProjectRoot `
        -Wrapper $MainGradle `
        -JavaHome $JDK25 `
        -LogFile $MainLog

    if (!$MainSuccess) {
        $Failed = $true
    }

    # --------------------------------------------------------
    # NILLOADER BUILD
    # --------------------------------------------------------

    $NilSuccess = Invoke-GradleBuild `
        -Name "NILLOADER" `
        -Directory $NilLoaderRoot `
        -Wrapper $NilLoaderGradle `
        -JavaHome $JDK21 `
        -LogFile $NilLog

    if (!$NilSuccess) {
        $Failed = $true
    }

    # --------------------------------------------------------
    # FINAL REPORT
    # --------------------------------------------------------

    Write-Section "FINAL RESULTS"

    Write-Host "Files scanned: $($Files.Count)"
    Write-Host "Static scan issues: $Issues"

    if ($MainSuccess) {
        Write-Host "Main EaglePad: PASSED" -ForegroundColor Green
    }
    else {
        Write-Host "Main EaglePad: FAILED" -ForegroundColor Red
    }

    if ($NilSuccess) {
        Write-Host "NilLoader: PASSED" -ForegroundColor Green
    }
    else {
        Write-Host "NilLoader: FAILED" -ForegroundColor Red
    }

    Write-Host ""
    Write-Host "Logs saved in: $LogDirectory"

    if ($Failed) {
        Write-Host ""
        Write-Host "VERIFICATION FAILED!" -ForegroundColor Red
    }
    elseif ($Issues -gt 0) {
        Write-Host ""
        Write-Host "BUILDS PASSED, BUT STATIC SCAN FOUND ISSUES." -ForegroundColor Yellow
    }
    else {
        Write-Host ""
        Write-Host "ALL CHECKS PASSED!" -ForegroundColor Green
    }
}
catch {
    Write-Host ""
    Write-Host "VERIFICATION SCRIPT ERROR:" -ForegroundColor Red
    Write-Host $_ -ForegroundColor Red
}
finally {
    $env:JAVA_HOME = $OriginalJavaHome
    $env:Path = $OriginalPath
}