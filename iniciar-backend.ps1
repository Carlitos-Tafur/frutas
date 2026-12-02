$ErrorActionPreference = 'Stop'
$backendDirectory = Join-Path $PSScriptRoot 'backend'
$dataDirectory = Join-Path $backendDirectory '.local\mysql'
$mysqlDirectory = 'C:\xampp\mysql\bin'
New-Item -ItemType Directory -Force "$backendDirectory\.local" | Out-Null
if (!(Test-Path "$backendDirectory\.env")) {
    Copy-Item "$backendDirectory\.env.example" "$backendDirectory\.env"
}
if (!(Test-Path "$dataDirectory\my.ini")) {
    & "$mysqlDirectory\mariadb-install-db.exe" "--datadir=$dataDirectory" '--port=3307'
    if ($LASTEXITCODE -ne 0) { throw 'No se pudo preparar MySQL.' }
}
$databaseRunning = Get-NetTCPConnection -LocalPort 3307 -State Listen -ErrorAction SilentlyContinue
if (!$databaseRunning) {
    Start-Process -FilePath "$mysqlDirectory\mysqld.exe" -ArgumentList "--defaults-file=$dataDirectory\my.ini",'--bind-address=127.0.0.1','--port=3307' -WindowStyle Hidden
    $ready = $false
    for ($attempt = 0; $attempt -lt 20; $attempt++) {
        & "$mysqlDirectory\mysqladmin.exe" --no-defaults -h 127.0.0.1 -P 3307 -u root ping --silent 2>$null
        if ($LASTEXITCODE -eq 0) { $ready = $true; break }
        Start-Sleep -Milliseconds 500
    }
    if (!$ready) { throw 'MySQL no inició en el puerto 3307.' }
}
Push-Location $backendDirectory
try {
    if (!(Test-Path node_modules)) {
        npm.cmd ci
        if ($LASTEXITCODE -ne 0) { throw 'No se pudieron instalar las dependencias.' }
    }
    npm.cmd run setup
    if ($LASTEXITCODE -ne 0) { throw 'No se pudo preparar el catálogo.' }
    $serverRunning = Get-NetTCPConnection -LocalPort 3100 -State Listen -ErrorAction SilentlyContinue
    if (!$serverRunning) {
        Start-Process -FilePath (Get-Command node.exe).Source -ArgumentList 'src/server.js' -WorkingDirectory $backendDirectory -WindowStyle Hidden -RedirectStandardOutput "$backendDirectory\.local\server.stdout.log" -RedirectStandardError "$backendDirectory\.local\server.stderr.log"
    }
    Write-Output 'Backend local: http://127.0.0.1:3100/health. Android emulador: 10.0.2.2:3100.'
} finally { Pop-Location }
