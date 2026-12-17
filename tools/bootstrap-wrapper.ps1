$ErrorActionPreference = 'Stop'
$wrapperVersion = '8.10.2'
$wrapperJarUrl = "https://raw.githubusercontent.com/gradle/gradle/v$wrapperVersion/gradle/wrapper/gradle-wrapper.jar"
$target = Join-Path $PSScriptRoot '..\gradle\wrapper\gradle-wrapper.jar'
$target = [System.IO.Path]::GetFullPath($target)
New-Item -ItemType Directory -Force -Path (Split-Path $target) | Out-Null
Write-Host "Downloading the official Gradle $wrapperVersion wrapper JAR..."
Invoke-WebRequest -Uri $wrapperJarUrl -OutFile $target
if ((Get-Item $target).Length -lt 10000) { throw 'Downloaded wrapper JAR looks invalid.' }
Write-Host 'Gradle Wrapper bootstrap complete.'
