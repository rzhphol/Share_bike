$ErrorActionPreference = 'Stop'
$root = $PSScriptRoot
$pidFile = Join-Path $root '.runtime/app.pid'
if (Test-Path $pidFile) {
    $appProcess = Get-Process -Id ([int](Get-Content $pidFile)) -ErrorAction SilentlyContinue
    if ($null -ne $appProcess -and $appProcess.ProcessName -eq 'java') { Stop-Process -Id $appProcess.Id }
    Remove-Item -LiteralPath $pidFile
}
$pg = Join-Path $root '.runtime/pgsql/bin/pg_ctl.exe'
$data = Join-Path $root '.runtime/pgdata'
& $pg -D $data status *> $null
if ($LASTEXITCODE -eq 0) {
    & $pg -D $data -m fast -w stop
    if ($LASTEXITCODE -ne 0) { throw 'Database shutdown failed.' }
}
Write-Host 'Share Bike stopped. Database files are preserved.'
