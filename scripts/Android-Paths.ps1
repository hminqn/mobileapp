function Get-AndroidAppBuildDirectory {
    param([Parameter(Mandatory)][string]$ProjectRoot)
    if ($env:OS -eq 'Windows_NT' -and $ProjectRoot -match '[^\x00-\x7F]') {
        $hasher = [Security.Cryptography.SHA256]::Create()
        try { $bytes = $hasher.ComputeHash([Text.Encoding]::UTF8.GetBytes($ProjectRoot)) }
        finally { $hasher.Dispose() }
        $workspaceKey = [BitConverter]::ToString($bytes).Replace('-', '').Substring(0, 12).ToLowerInvariant()
        return Join-Path $env:LOCALAPPDATA "Android\builds\TroThongMinh-$workspaceKey\app"
    }
    return Join-Path $ProjectRoot 'app\build'
}
