$ErrorActionPreference = "Continue"

$ProjectRoot = Split-Path -Parent $PSScriptRoot
$Timestamp = Get-Date -Format "yyyyMMdd-HHmmss"
$OutputZip = Join-Path $ProjectRoot "eaglepad-diagnostics-$Timestamp.zip"
$TempRoot = Join-Path $env:TEMP "EaglePad-Diagnostics-$Timestamp"
$CollectedRoot = Join-Path $TempRoot "EaglePad"

Write-Host ""
Write-Host "==========================================" -ForegroundColor Cyan
Write-Host "       EAGLEPAD DIAGNOSTIC COLLECTOR"
Write-Host "==========================================" -ForegroundColor Cyan
Write-Host ""

if (!(Test-Path (Join-Path $ProjectRoot "settings.gradle"))) {
    Write-Host "Could not find settings.gradle." -ForegroundColor Red
    Write-Host "Make sure this script is inside EaglePad\tools."
    exit 1
}

New-Item -ItemType Directory -Path $CollectedRoot -Force | Out-Null
New-Item -ItemType Directory -Path (Join-Path $CollectedRoot "diagnostics") -Force | Out-Null

$LogFile = Join-Path $CollectedRoot "diagnostics\collection-log.txt"

function Write-Log {
    param([string]$Message)

    Write-Host $Message
    Add-Content -Path $LogFile -Value $Message
}

Write-Log "EaglePad diagnostic collection"
Write-Log "Date: $(Get-Date)"
Write-Log "Project: $ProjectRoot"
Write-Log ""

# Collect project source and configuration files.
Write-Log "Collecting project files..."

$AllowedExtensions = @(
    ".java",
    ".gradle",
    ".properties",
    ".json",
    ".toml",
    ".xml",
    ".yml",
    ".yaml",
    ".mf",
    ".txt",
    ".md",
    ".cfg",
    ".accesswidener",
    ".mixins"
)

$SpecialFiles = @(
    "settings.gradle",
    "settings.gradle.kts",
    "build.gradle",
    "build.gradle.kts",
    "gradle.properties",
    "gradlew",
    "gradlew.bat",
    "LICENSE"
)

$ExcludedDirectories = @(
    ".gradle",
    ".git",
    ".tools",
    "build",
    "out",
    "bin",
    "node_modules",
    ".idea"
)

$Files = Get-ChildItem -Path $ProjectRoot -Recurse -File -ErrorAction SilentlyContinue |
    Where-Object {
        $File = $_
        $Relative = $File.FullName.Substring($ProjectRoot.Length).TrimStart('\')

        $Excluded = $false

        foreach ($Directory in $ExcludedDirectories) {
            if ($Relative -match "(^|\\)$([regex]::Escape($Directory))(\\|$)") {
                $Excluded = $true
                break
            }
        }

        !$Excluded -and (
            $AllowedExtensions -contains $File.Extension.ToLowerInvariant() -or
            $SpecialFiles -contains $File.Name
        )
    }

foreach ($File in $Files) {
    $Relative = $File.FullName.Substring($ProjectRoot.Length).TrimStart('\')
    $Destination = Join-Path $CollectedRoot $Relative
    $DestinationDirectory = Split-Path -Parent $Destination

    New-Item -ItemType Directory -Path $DestinationDirectory -Force | Out-Null

    try {
        Copy-Item -LiteralPath $File.FullName -Destination $Destination -Force
    }
    catch {
        Write-Log "Could not copy: $Relative"
    }
}

Write-Log "Collected $($Files.Count) project files."
Write-Log ""

# Collect VS Code workspace configuration.
$VSCodeDirectory = Join-Path $ProjectRoot ".vscode"

if (Test-Path $VSCodeDirectory) {
    Write-Log "Collecting VS Code workspace settings..."

    Copy-Item -Path $VSCodeDirectory `
        -Destination (Join-Path $CollectedRoot ".vscode") `
        -Recurse -Force
}

# Collect Java and Gradle environment information.
Write-Log "Collecting environment information..."

$EnvironmentLog = Join-Path $CollectedRoot "diagnostics\environment.txt"

@(
    "DATE: $(Get-Date)"
    "POWERSHELL: $($PSVersionTable.PSVersion)"
    ""
    "JAVA VERSION:"
    (& java -version 2>&1 | Out-String)
    ""
    "JAVA HOME: $env:JAVA_HOME"
    ""
    "GRADLE VERSION:"
) | Out-File -FilePath $EnvironmentLog -Encoding utf8

$Gradle = Join-Path $ProjectRoot ".tools\gradle-9.9.1\bin\gradle.bat"

if (!(Test-Path $Gradle)) {
    Write-Log "Portable Gradle was not found."
    $Gradle = "gradle"
}

# Run compilation diagnostics across the project.
Write-Log "Running Gradle compilation diagnostics..."
Write-Log "This may take several minutes."

$BuildLog = Join-Path $CollectedRoot "diagnostics\gradle-compilation.txt"

$Tasks = @(
    ":common:compileJava",
    ":loaders:fabric:compileJava",
    ":loaders:forge:compileJava",
    ":loaders:neoforge:compileJava",
    ":loaders:quilt:compileJava",
    ":loaders:liteloader:compileJava",
    ":loaders:ornithe:compileJava",
    ":loaders:nilloader:compileJava",
    ":loaders:bta:compileJava"
)

Push-Location $ProjectRoot

try {
    & $Gradle --no-daemon --continue @Tasks *> $BuildLog
    $BuildExitCode = $LASTEXITCODE

    Add-Content $BuildLog "`r`nGRADLE EXIT CODE: $BuildExitCode"
}
catch {
    Add-Content $BuildLog "`r`nGRADLE EXECUTION ERROR: $_"
}
finally {
    Pop-Location
}

Write-Log "Gradle diagnostics finished."
Write-Log ""

# Collect existing diagnostic logs.
Write-Log "Collecting existing project logs..."

$ExistingLogs = Get-ChildItem -Path $ProjectRoot -Recurse -File -ErrorAction SilentlyContinue |
    Where-Object {
        $_.Extension -eq ".log" -and
        $_.FullName -notmatch '\\(\.gradle|\.git|\.tools|build)\\'
    }

$LogDestination = Join-Path $CollectedRoot "diagnostics\existing-logs"
New-Item -ItemType Directory -Path $LogDestination -Force | Out-Null

foreach ($File in $ExistingLogs) {
    try {
        Copy-Item -LiteralPath $File.FullName -Destination $LogDestination -Force
    }
    catch {
        Write-Log "Could not copy log: $($File.Name)"
    }
}

Write-Log "Collected $($ExistingLogs.Count) existing logs."
Write-Log ""

# Create ZIP archive.
Write-Log "Creating diagnostic ZIP..."

if (Test-Path $OutputZip) {
    Remove-Item $OutputZip -Force
}

Compress-Archive `
    -Path (Join-Path $CollectedRoot "*") `
    -DestinationPath $OutputZip `
    -CompressionLevel Optimal

Write-Log ""
Write-Log "=========================================="
Write-Log "COLLECTION COMPLETE"
Write-Log "=========================================="
Write-Log "Output: $OutputZip"
Write-Log ""

Remove-Item $TempRoot -Recurse -Force -ErrorAction SilentlyContinue

Write-Host "Your diagnostic ZIP is ready:" -ForegroundColor Green
Write-Host $OutputZip -ForegroundColor Cyan
Write-Host ""
Write-Host "Upload that ZIP file here."