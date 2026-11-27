$ErrorActionPreference = "Stop"
$ProjectRoot = Split-Path -Parent $PSScriptRoot
$ToolsRoot = Join-Path $ProjectRoot ".tools"
$JdkRoot = Join-Path $ToolsRoot "jdk-21"
$GradleHome = Join-Path $env:USERPROFILE ".gradle"
$GradleVersion = "8.14.8"

function Find-JavaHome {
    if (Test-Path $JdkRoot) {
        $java = Get-ChildItem $JdkRoot -Filter java.exe -Recurse -ErrorAction SilentlyContinue |
            Where-Object { $_.FullName -match '\\bin\\java\.exe$' } | Select-Object -First 1
        if ($java) { return (Split-Path (Split-Path $java.FullName -Parent) -Parent) }
    }
    return $null
}

$JavaHome = Find-JavaHome
if (-not $JavaHome) {
    New-Item -ItemType Directory -Force -Path $JdkRoot | Out-Null
    $zip = Join-Path $ToolsRoot "jdk21.zip"
    $url = "https://api.adoptium.net/v3/binary/latest/21/ga/windows/x64/jdk/hotspot/normal/eclipse"
    Write-Host "[NilLoader] Downloading portable JDK 21..."
    Invoke-WebRequest -Uri $url -OutFile $zip
    Expand-Archive -Path $zip -DestinationPath $JdkRoot -Force
    Remove-Item $zip -Force
    $JavaHome = Find-JavaHome
    if (-not $JavaHome) { throw "Could not locate JDK 21 after extraction." }
}

$env:JAVA_HOME = $JavaHome
$env:Path = (Join-Path $JavaHome "bin") + ";" + $env:Path
Write-Host "[NilLoader] Java: $JavaHome" -ForegroundColor Cyan
& (Join-Path $JavaHome "bin\java.exe") -version
if ($LASTEXITCODE -ne 0) { throw "Java check failed." }

Push-Location $PSScriptRoot
try {
    .\gradlew.bat --no-daemon --no-parallel --no-configuration-cache build
    if ($LASTEXITCODE -ne 0) { throw "NilLoader Gradle build failed with exit code $LASTEXITCODE." }
} finally {
    Pop-Location
}
Write-Host ""
Write-Host "[NilLoader] Artifact:" -ForegroundColor Green
Get-ChildItem (Join-Path $PSScriptRoot "build\libs") -Filter *.jar | Select-Object Name,Length
