param([string[]]$Tasks = @('assembleDebug'))

$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
if (-not $env:JAVA_HOME) {
    $env:JAVA_HOME = [Environment]::GetEnvironmentVariable('JAVA_HOME', 'User')
}
if (-not $env:ANDROID_HOME) {
    $env:ANDROID_HOME = [Environment]::GetEnvironmentVariable('ANDROID_HOME', 'User')
}
if (-not $env:ANDROID_HOME) {
    $env:ANDROID_HOME = Join-Path $env:LOCALAPPDATA 'Android\Sdk'
}
if (-not $env:JAVA_HOME -or -not (Test-Path (Join-Path $env:JAVA_HOME 'bin\java.exe'))) {
    throw 'Khong tim thay JDK. Hay cau hinh JAVA_HOME.'
}
if (-not (Test-Path $env:ANDROID_HOME)) { throw 'Khong tim thay Android SDK.' }
$sdkProperty = 'sdk.dir=' + $env:ANDROID_HOME.Replace('\', '/') + "`n"
[IO.File]::WriteAllText((Join-Path $projectRoot 'local.properties'), $sdkProperty, [Text.UTF8Encoding]::new($false))
$nativeProjectRoot = $projectRoot
if ($projectRoot -match '[^\x00-\x7F]') {
    # NTFS's existing short path points to the same files; no copy or move is needed.
    $shortRoot = (& cmd.exe /d /c ('for %I in ("{0}") do @echo %~sI' -f $projectRoot) | Select-Object -Last 1).Trim()
    if ($shortRoot -and $shortRoot -notmatch '[^\x00-\x7F]' -and (Test-Path $shortRoot)) {
        $nativeProjectRoot = $shortRoot
    }
}
Push-Location -LiteralPath $nativeProjectRoot
try {
    # Invoke Java directly: cmd.exe can mangle Vietnamese characters in the workspace path.
    & (Join-Path $env:JAVA_HOME 'bin\java.exe') '-Dfile.encoding=UTF-8' '-cp' `
        'gradle\wrapper\gradle-wrapper.jar' `
        'org.gradle.wrapper.GradleWrapperMain' @Tasks
    if ($LASTEXITCODE -ne 0) { throw "Gradle failed: $LASTEXITCODE" }
} finally { Pop-Location }
