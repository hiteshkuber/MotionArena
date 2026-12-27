[CmdletBinding()]
param(
    [Parameter(Mandatory=$true)][string]$PhoneSerial,
    [Parameter(Mandatory=$true)][string]$WatchSerial,
    [string]$ApkDirectory
)
$ErrorActionPreference = 'Stop'
if ($PhoneSerial -eq $WatchSerial) { throw "Choose two different devices from adb devices -l." }
$adbCommand = Get-Command adb.exe -ErrorAction SilentlyContinue
if ($adbCommand) { $adbPath = $adbCommand.Source }
elseif ($env:ANDROID_HOME) { $adbPath = Join-Path $env:ANDROID_HOME 'platform-tools\adb.exe' }
else { $adbPath = Join-Path $env:LOCALAPPDATA 'Android\Sdk\platform-tools\adb.exe' }

function Assert-DeviceType([string]$Serial, [bool]$IsWatch) {
    $features = & $adbPath -s $Serial shell pm list features
    if ($LASTEXITCODE -ne 0 -or !($features -match '^feature:android\.hardware\.')) {
        throw "Cannot verify $Serial. Check adb devices -l and authorize debugging."
    }
    $wear = [bool]($features -match '^feature:android\.hardware\.type\.watch\s*$')
    if ($wear -ne $IsWatch) { throw "Unexpected device type for $Serial. Check the phone and watch serials." }
}
Assert-DeviceType $PhoneSerial $false
Assert-DeviceType $WatchSerial $true
if ($ApkDirectory) {
    $phone = Join-Path $ApkDirectory 'MotionArena-phone-debug.apk'
    $watch = Join-Path $ApkDirectory 'MotionArena-watch-debug.apk'
} else {
    Push-Location $PSScriptRoot
    try {
        & .\gradlew.bat :phoneApp:assembleDebug :watchApp:assembleDebug
        if ($LASTEXITCODE -ne 0) { throw "Build failed. No installs attempted." }
    } finally { Pop-Location }
    $phone = Join-Path $PSScriptRoot 'phoneApp\build\outputs\apk\debug\phoneApp-debug.apk'
    $watch = Join-Path $PSScriptRoot 'watchApp\build\outputs\apk\debug\watchApp-debug.apk'
}
if (!(Test-Path $phone) -or !(Test-Path $watch)) { throw "Both APKs are required." }
& $adbPath -s $PhoneSerial install -r $phone
if ($LASTEXITCODE -ne 0) { throw "Phone install failed. Check the signing key and installed version." }
& $adbPath -s $WatchSerial install -r $watch
if ($LASTEXITCODE -ne 0) { throw "Watch install failed. The phone was updated. Check signing keys and versions." }
Write-Host 'Both APKs installed. Open Motion Arena on both devices and calibrate the face guard.'
