param([string]$Maven = 'mvn', [string]$JavaHome = $env:JAVA_HOME, [string]$Destination = 'dist-v1.5')
$ErrorActionPreference = 'Stop'
if (-not $JavaHome) { throw 'Set JAVA_HOME to the Java 21 JDK.' }
$root = $PSScriptRoot
Push-Location -LiteralPath $root
try {
    & $Maven clean verify
    if ($LASTEXITCODE -ne 0) { throw 'Maven failed.' }
    $inputFolder = Join-Path $root 'target\package-input'
    New-Item -ItemType Directory -Path $inputFolder -Force | Out-Null
    Copy-Item -LiteralPath (Join-Path $root 'target\corex-1.5.0.jar') -Destination $inputFolder
    $dist = Join-Path $root $Destination
    if (Test-Path -LiteralPath (Join-Path $dist 'COREX')) { throw 'Choose a fresh -Destination for the app image.' }
    New-Item -ItemType Directory -Path $dist -Force | Out-Null
    & (Join-Path $JavaHome 'bin\jpackage.exe') --type app-image --name COREX --app-version 1.5.0 --input $inputFolder --main-jar corex-1.5.0.jar --main-class corex.app.CorexApp --icon (Join-Path $root 'branding\COREX.ico') --vendor 'COREX' --dest $dist --add-modules java.desktop,java.logging,java.sql,jdk.unsupported
    if ($LASTEXITCODE -ne 0) { throw 'jpackage failed.' }
    Compress-Archive -LiteralPath (Join-Path $dist 'COREX') -DestinationPath (Join-Path $dist 'COREX-Windows-x64.zip') -Force
} finally { Pop-Location }
