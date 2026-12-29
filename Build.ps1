[CmdletBinding()]
param(
    [switch]$Offline,
    [string]$VerifySignedApk
)

$ErrorActionPreference = 'Stop'
Set-StrictMode -Version Latest
Push-Location $PSScriptRoot
try {
    if (-not $env:ANDROID_HOME) {
        $env:ANDROID_HOME = Join-Path $env:LOCALAPPDATA 'Android\Sdk'
    }
    $tools = Join-Path $env:ANDROID_HOME 'build-tools\35.0.0'
    $tasks = @('--console=plain', '--dependency-verification', 'strict',
               ':app:testReleaseUnitTest', ':app:lintRelease', ':app:assembleRelease')
    if ($Offline) { $tasks += '--offline' }

    & python -I -B tools/check_inputs.py
    if ($LASTEXITCODE) { throw 'Build input verification failed.' }
    & .\gradlew.bat @tasks
    if ($LASTEXITCODE) { throw 'Gradle checks or build failed.' }
    $unsigned = 'app\build\outputs\apk\release\app-release-unsigned.apk'
    & python -I -B tools/verify.py $unsigned
    if ($LASTEXITCODE) { throw 'APK structure check failed.' }
    & (Join-Path $tools 'zipalign.exe') -c -P 16 4 $unsigned
    if ($LASTEXITCODE) { throw 'APK alignment check failed.' }
    Write-Output "Unsigned APK at $unsigned"

    if ($VerifySignedApk) {
        $signed = (Resolve-Path -LiteralPath $VerifySignedApk).Path
        if ((Get-FileHash -LiteralPath $signed -Algorithm SHA256).Hash -ne
            '27d31dd51c603f85d7745c0d34fc774bb2118d6aeb7c1be07f78a990a13d947a') {
            throw 'Expected the tested 1.0.0-experimental APK.'
        }
        & java -jar (Join-Path $tools 'lib\apksigner.jar') verify --verbose --print-certs $signed
        if ($LASTEXITCODE) { throw 'Android signature verification failed.' }
        & python -I -B tools/verify.py $signed
        if ($LASTEXITCODE) { throw 'Signed artifact structure check failed.' }
    }
} finally {
    Pop-Location
}
