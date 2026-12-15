param([switch]$OpenBrowser)
$ErrorActionPreference = 'Stop'
$root = $PSScriptRoot
$pg = Join-Path $root '.runtime/pgsql/bin/pg_ctl.exe'
$data = Join-Path $root '.runtime/pgdata'
$logs = Join-Path $root 'logs'
New-Item -ItemType Directory -Force $logs | Out-Null
& $pg -D $data status *> $null
if ($LASTEXITCODE -ne 0) {
    & $pg -D $data -l (Join-Path $logs 'postgresql.log') -o '-h 127.0.0.1 -p 55432' -w start
    if ($LASTEXITCODE -ne 0) { throw 'Database startup failed. See logs/postgresql.log.' }
}
$pidFile = Join-Path $root '.runtime/app.pid'
$running = $false
if (Test-Path $pidFile) {
    $appProcess = Get-Process -Id ([int](Get-Content $pidFile)) -ErrorAction SilentlyContinue
    $running = $null -ne $appProcess -and $appProcess.ProcessName -eq 'java'
}
if (!$running) {
    $java = (Get-Command java.exe -ErrorAction Stop).Source
    $jar = Join-Path $root 'deploy/share-bike.jar'
    $config = 'file:' + ((Join-Path $root '.runtime/application-local.yml') -replace '\\','/')
    $appProcess = Start-Process -FilePath $java -ArgumentList @('-Xms128m','-Xmx512m','-jar', ('"' + $jar + '"'), ('"--spring.config.additional-location=' + $config + '"')) -WorkingDirectory $root -WindowStyle Hidden -RedirectStandardOutput (Join-Path $logs 'app.log') -RedirectStandardError (Join-Path $logs 'app-error.log') -PassThru
    $appProcess.Id | Set-Content $pidFile
}
$ready = $false
for ($i = 0; $i -lt 45; $i++) {
    try {
        $response = Invoke-WebRequest 'http://127.0.0.1:8080/regions?page=1&pageSize=1' -TimeoutSec 2 -UseBasicParsing
        if (($response.Content | ConvertFrom-Json).code -eq 1) { $ready = $true; break }
    } catch { Start-Sleep -Seconds 1 }
}
if (!$ready) { throw 'Application startup failed. See logs/app.log and logs/app-error.log.' }
Write-Host 'Share Bike is ready: http://127.0.0.1:8080'
if ($OpenBrowser) { Start-Process 'http://127.0.0.1:8080' }
