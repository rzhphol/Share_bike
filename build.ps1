$ErrorActionPreference = 'Stop'
$root = $PSScriptRoot
$frontend = Join-Path $root 'Share_bike-main/bikeManagePublic-frontend'
$backend = Join-Path $root 'Share_bike-main/bikeManagePublic'
Push-Location $frontend
try {
    if (!(Test-Path 'node_modules')) {
        & npm.cmd ci --no-audit --no-fund --cache (Join-Path $root '.runtime/npm-cache')
        if ($LASTEXITCODE -ne 0) { throw 'Dependency installation failed.' }
    }
    & npm.cmd run build
    if ($LASTEXITCODE -ne 0) { throw 'Frontend build failed.' }
    Copy-Item 'dist/*' (Join-Path $backend 'src/main/resources/static') -Recurse -Force
    New-Item -ItemType Directory -Force (Join-Path $backend 'src/main/resources/static/data') | Out-Null
    Copy-Item (Join-Path $root 'data/rides-demo.csv') (Join-Path $backend 'src/main/resources/static/data/rides-demo.csv') -Force
} finally { Pop-Location }
$javaPath = (Get-Command javac.exe -ErrorAction Stop).Source
$env:JAVA_HOME = Split-Path (Split-Path $javaPath)
& (Join-Path $root '.runtime/apache-maven-3.9.9/bin/mvn.cmd') -s (Join-Path $root '.runtime/maven-settings.xml') ("-Dmaven.repo.local=" + (Join-Path $root '.runtime/m2')) -f (Join-Path $backend 'pom.xml') package -DskipTests -B -q
if ($LASTEXITCODE -ne 0) { throw 'Backend build failed.' }
if (Test-Path (Join-Path $root '.runtime/app.pid')) {
    $appProcess = Get-Process -Id ([int](Get-Content (Join-Path $root '.runtime/app.pid'))) -ErrorAction SilentlyContinue
    if ($appProcess -and $appProcess.ProcessName -eq 'java') { throw 'Build succeeded. Stop the application before replacing deploy/share-bike.jar, then run build.ps1 again.' }
}
Copy-Item (Join-Path $backend 'target/bikeManagePublic-0.0.1-SNAPSHOT.jar') (Join-Path $root 'deploy/share-bike.jar') -Force
Write-Host 'Build succeeded. Run start.cmd to start the application.'
