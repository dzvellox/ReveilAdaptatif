$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
Set-Location -LiteralPath $PSScriptRoot
$root = Join-Path $env:LOCALAPPDATA 'ReveilAdaptatif-Build'
New-Item -ItemType Directory -Force -Path $root | Out-Null

function Install-Zip($url, $name, $dest) {
    $archive = Join-Path $root "$name.zip"
    Write-Host "Telechargement : $name"
    Invoke-WebRequest -UseBasicParsing -Uri $url -OutFile $archive
    $staging = "$dest.tmp"
    if (Test-Path $staging) { Remove-Item -Recurse -Force -LiteralPath $staging }
    Expand-Archive -LiteralPath $archive -DestinationPath $staging -Force
    if (Test-Path $dest) { Remove-Item -Recurse -Force -LiteralPath $dest }
    Move-Item -LiteralPath $staging -Destination $dest
    Remove-Item -LiteralPath $archive
}

try {
    $jdk = Join-Path $root 'java17'
    $java = Get-ChildItem -LiteralPath $jdk -Directory -ErrorAction SilentlyContinue | Where-Object { Test-Path (Join-Path $_.FullName 'bin\java.exe') } | Select-Object -First 1
    if (-not $java) {
        Install-Zip 'https://api.adoptium.net/v3/binary/latest/17/ga/windows/x64/jdk/hotspot/normal/eclipse?project=jdk' 'JDK17' $jdk
        $java = Get-ChildItem -LiteralPath $jdk -Directory | Where-Object { Test-Path (Join-Path $_.FullName 'bin\java.exe') } | Select-Object -First 1
    }
    if (-not $java) { throw 'JDK 17 introuvable.' }
    $env:JAVA_HOME = $java.FullName
    $env:Path = "$env:JAVA_HOME\bin;$env:Path"
    $sdk = Join-Path $root 'android-sdk'
    $cli = Join-Path $sdk 'cmdline-tools\latest'
    $sdkmanager = Join-Path $cli 'bin\sdkmanager.bat'
    if (-not (Test-Path $sdkmanager)) {
        $toolZip = Join-Path $root 'android-tools'
        Install-Zip 'https://dl.google.com/android/repository/commandlinetools-win-11076708_latest.zip' 'Android-tools' $toolZip
        New-Item -ItemType Directory -Force -Path (Split-Path $cli) | Out-Null
        if (Test-Path $cli) { Remove-Item -Recurse -Force -LiteralPath $cli }
        Move-Item -LiteralPath (Join-Path $toolZip 'cmdline-tools') -Destination $cli
    }
    $env:ANDROID_HOME = $sdk
    $env:ANDROID_SDK_ROOT = $sdk
    Write-Host 'Installation des composants Android SDK 35...'
    # The Android SDK license must be accepted by the user before downloading SDK packages.
    & $sdkmanager "--sdk_root=$sdk" --licenses
    if ($LASTEXITCODE -ne 0) { throw 'Echec de la validation des licences Android.' }
    & $sdkmanager "--sdk_root=$sdk" 'platforms;android-35' 'build-tools;35.0.0' 'platform-tools'
    if ($LASTEXITCODE -ne 0) { throw 'Echec de l installation du SDK.' }
    $gradleRoot = Join-Path $root 'gradle'
    $gradle = Join-Path $gradleRoot 'gradle-8.9\bin\gradle.bat'
    if (-not (Test-Path $gradle)) {
        Install-Zip 'https://services.gradle.org/distributions/gradle-8.9-bin.zip' 'Gradle-8.9' $gradleRoot
    }
    Write-Host 'Compilation de Reveil Adaptatif...'
    & $gradle --no-daemon :app:assembleDebug
    if ($LASTEXITCODE -ne 0) { throw 'Echec de compilation Gradle.' }
    $apk = Join-Path $PSScriptRoot 'app\build\outputs\apk\debug\app-debug.apk'
    if (-not (Test-Path $apk)) { throw 'APK de sortie introuvable.' }
    $output = Join-Path $PSScriptRoot 'ReveilAdaptatif.apk'
    Copy-Item -LiteralPath $apk -Destination $output -Force
    Write-Host "`nAPK genere : $output" -ForegroundColor Green
    exit 0
} catch {
    Write-Host "`nERREUR : $_" -ForegroundColor Red
    exit 1
}
