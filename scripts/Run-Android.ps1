param([switch]$SkipBuild)

$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
. (Join-Path $PSScriptRoot 'Android-Paths.ps1')
$sdkRoot = [Environment]::GetEnvironmentVariable('ANDROID_HOME', 'User')
if (-not $sdkRoot) { $sdkRoot = Join-Path $env:LOCALAPPDATA 'Android\Sdk' }
$adb = Join-Path $sdkRoot 'platform-tools\adb.exe'
$emulator = Join-Path $sdkRoot 'emulator\emulator.exe'
$serial = 'emulator-5580'
$avdName = 'TroThongMinh_API35'
if (-not (Test-Path $adb) -or -not (Test-Path $emulator)) { throw 'Chua cai Android SDK va Emulator.' }
if (-not $SkipBuild) { & (Join-Path $PSScriptRoot 'Build-Android.ps1') }
$apk = Join-Path (Get-AndroidAppBuildDirectory -ProjectRoot $projectRoot) 'outputs\apk\debug\app-debug.apk'
if (-not (Test-Path $apk)) { throw 'Chua co APK debug. Hay build truoc.' }
$devices = & $adb devices
if (-not ($devices -match "^$serial\s+device$")) {
    if ($devices -match "^$serial\s+") { throw 'Cong 5580 dang co may ao chua san sang. Hay doi may ao khoi dong xong.' }
    if (-not ((& $emulator -list-avds) -contains $avdName)) { throw "Chua tao may ao $avdName." }
    # A visible window is intentional: the user is running the Android app interactively.
    Start-Process -FilePath $emulator -ArgumentList @('-avd', $avdName, '-port', '5580',
        '-memory', '2048', '-cores', '2', '-no-boot-anim', '-gpu', 'auto') -WindowStyle Normal | Out-Null
}
$deadline = (Get-Date).AddMinutes(4)
do {
    Start-Sleep -Seconds 2
    $boot = & $adb -s $serial shell getprop sys.boot_completed 2>$null
    if ((Get-Date) -gt $deadline) { throw 'May ao chua khoi dong xong sau 4 phut.' }
} until ($boot -eq '1')
Push-Location -LiteralPath (Split-Path $apk -Parent)
try {
    & $adb -s $serial install -r 'app-debug.apk'
    if ($LASTEXITCODE -ne 0) { throw 'Cai APK that bai.' }
} finally { Pop-Location }
& $adb -s $serial shell am start -W -n 'vn.quan.trothongminh/.MainActivity'
if ($LASTEXITCODE -ne 0) { throw 'Khong mo duoc ung dung.' }
Write-Output "Da mo Tro thong minh tren $avdName ($serial)."
