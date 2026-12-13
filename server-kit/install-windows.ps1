$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
$api = 'https://fill.papermc.io/v3/projects/paper/versions/26.3/builds'
$userAgent = 'AbyssalRelics/1.2.0 (https://github.com/Waldas1981/shhesawfawfawfafwagehswhs)'
$server = Join-Path $PSScriptRoot 'server'

Write-Host ''
Write-Host '=== Abyssal Relics | Paper 26.3 installer ===' -ForegroundColor Magenta
Write-Host 'Checking Java 25...'
try {
    $versionText = (& java -version 2>&1 | Out-String)
} catch {
    throw 'Java was not found. Install a 64-bit Java 25 runtime, reopen this installer, and try again.'
}
if ($versionText -notmatch '"25(?:\.|"|\+)') {
    Write-Host $versionText
    throw 'This server needs Java 25. Install Java 25, then run this installer again.'
}
if (Test-Path $server) {
    throw "A folder already exists at '$server'. To protect your files, this installer will not overwrite it. Rename or move that folder first, then run the installer again."
}

Write-Host 'Finding the latest stable Paper 26.3 build...'
$headers = @{ 'User-Agent' = $userAgent; 'Accept' = 'application/json' }
$builds = Invoke-RestMethod -Uri $api -Headers $headers -TimeoutSec 30
$build = $builds | Where-Object { $_.channel -eq 'STABLE' } | Sort-Object -Property id -Descending | Select-Object -First 1
if (-not $build) { throw 'PaperMC did not return a stable Paper 26.3 build. Try again later.' }
$download = $build.downloads.'server:default'
if (-not $download.url -or -not $download.checksums.sha256) { throw 'PaperMC did not provide a download URL and SHA-256 checksum.' }

$payload = Join-Path $PSScriptRoot 'payload'
$plugin = Join-Path $payload 'AbyssalRelics.jar'
$pack = Join-Path $payload 'abyssal_relics'
if (-not (Test-Path $plugin) -or -not (Test-Path (Join-Path $pack 'pack.mcmeta'))) {
    throw 'The installer payload is incomplete. Re-extract the entire server-kit ZIP before running this installer.'
}

$tempJar = Join-Path $env:TEMP ("abyssal-paper-26.3-" + [guid]::NewGuid().ToString() + '.jar')
try {
    Write-Host "Downloading Paper 26.3 build $($build.id)..."
    Invoke-WebRequest -Uri $download.url -Headers @{ 'User-Agent' = $userAgent } -OutFile $tempJar -TimeoutSec 180
    $actualHash = (Get-FileHash -Path $tempJar -Algorithm SHA256).Hash.ToLowerInvariant()
    if ($actualHash -ne $download.checksums.sha256.ToLowerInvariant()) { throw 'The Paper download checksum did not match. The server folder has not been changed.' }

    New-Item -ItemType Directory -Force -Path (Join-Path $server 'plugins'), (Join-Path $server 'world\datapacks\abyssal_relics') | Out-Null
    Move-Item -Force $tempJar (Join-Path $server 'paper.jar')
    Copy-Item -Force $plugin (Join-Path $server 'plugins\AbyssalRelics.jar')
    Copy-Item -Recurse -Force (Join-Path $pack '*') (Join-Path $server 'world\datapacks\abyssal_relics')

    @'
# Minecraft EULA: set to true only after reading and accepting https://aka.ms/MinecraftEULA
# The installer asks for your consent before changing this setting.
eula=false
'@ | Set-Content -Encoding ascii (Join-Path $server 'eula.txt')

    @'
# Abyssal Relics — Paper 26.3 starter settings
level-name=world
gamemode=survival
difficulty=normal
hardcore=false
pvp=true
online-mode=true
server-port=25565
max-players=10
view-distance=8
simulation-distance=6
spawn-protection=16
motd=\u00A75Abyssal Relics \u00A78| \u00A7dPaper 26.3
'@ | Set-Content -Encoding ascii (Join-Path $server 'server.properties')

    @'
@echo off
cd /d "%~dp0"
findstr /i /c:"eula=true" eula.txt >nul
if errorlevel 1 (
  echo EULA not accepted. Read https://aka.ms/MinecraftEULA and set eula=true in eula.txt only if you agree.
  pause
  exit /b 1
)
java -Xms1G -Xmx2G -jar paper.jar --nogui
pause
'@ | Set-Content -Encoding ascii (Join-Path $server 'START-Windows.bat')

    @'
#!/bin/sh
cd "$(dirname "$0")"
if ! grep -Eiq '^eula=true' eula.txt; then
  echo 'EULA not accepted. Read https://aka.ms/MinecraftEULA and set eula=true in eula.txt only if you agree.'
  exit 1
fi
exec java -Xms1G -Xmx2G -jar paper.jar --nogui
'@ | Set-Content -Encoding ascii (Join-Path $server 'start-unix.sh')
    Write-Host "`nPaper 26.3 build $($build.id) downloaded and verified. Plugin and world datapack installed." -ForegroundColor Green
    Write-Host "Installed server: $server"
    $answer = Read-Host 'Have you read and do you agree to the Minecraft EULA at https://aka.ms/MinecraftEULA? Type Y to accept, or press Enter to leave the server stopped'
    if ($answer -match '^(y|yes)$') {
        (Get-Content (Join-Path $server 'eula.txt') -Raw).Replace('eula=false', 'eula=true') | Set-Content -Encoding ascii (Join-Path $server 'eula.txt')
        Write-Host 'EULA acceptance saved. Double-click server\START-Windows.bat to create and start your world.' -ForegroundColor Green
    } else {
        Write-Host 'Server is safely stopped. If you later accept the EULA, edit server\eula.txt and change eula=false to eula=true.' -ForegroundColor Yellow
    }
} catch {
    if (Test-Path $tempJar) { Remove-Item -Force $tempJar -ErrorAction SilentlyContinue }
    Write-Host "Setup stopped: $($_.Exception.Message)" -ForegroundColor Red
    throw
}
