$ErrorActionPreference = "Continue"
$Root = Split-Path -Parent $PSScriptRoot

function Show-File {
    param([string]$RelativePath)

    $Path = Join-Path $Root $RelativePath

    Write-Output ""
    Write-Output "=================================================="
    Write-Output "FILE: $RelativePath"
    Write-Output "=================================================="

    if (Test-Path $Path) {
        Get-Content $Path
    }
    else {
        Write-Output "FILE NOT FOUND"
    }
}

Write-Output "EAGLEPAD ERROR INSPECTION"
Write-Output "PROJECT: $Root"

Show-File "loaders\forge\build.gradle"
Show-File "loaders\forge\src\main\java\org\nerdssociety\eaglepad\ForgeEaglePad.java"

Show-File "loaders\quilt\build.gradle"
Show-File "loaders\quilt\src\main\java\org\nerdssociety\eaglepad\QuiltEaglePad.java"

Show-File "loaders\fabric\build.gradle"

Write-Output ""
Write-Output "=================================================="
Write-Output "FORGE EVENTBUS CLASS LOCATIONS"
Write-Output "=================================================="

$EventBusJar = Get-ChildItem "$env:USERPROFILE\.gradle\caches\modules-2\files-2.1\net.minecraftforge\eventbus\7.0.6" -Recurse -Filter "*.jar" |
    Select-Object -First 1 -ExpandProperty FullName

if ($EventBusJar) {
    Write-Output "JAR: $EventBusJar"

    & "$Root\.tools\jdk-25\jdk-25.0.5+8\bin\jar.exe" tf $EventBusJar |
        Select-String "SubscribeEvent|EventPriority"
}
else {
    Write-Output "EventBus JAR not found."
}

Write-Output ""
Write-Output "=================================================="
Write-Output "JAVA SOURCE FILE LOCATIONS"
Write-Output "=================================================="

Get-ChildItem "$Root\loaders" -Recurse -Filter "*.java" |
    ForEach-Object {
        $_.FullName.Substring($Root.Length + 1)
    }

Write-Output ""
Write-Output "INSPECTION COMPLETE"