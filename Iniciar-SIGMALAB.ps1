param([ValidateRange(1024,65535)][int]$Puerto = 8095)
$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot
$dockerCommand = Get-Command docker.exe -ErrorAction SilentlyContinue
if (-not $dockerCommand) { throw 'Instala Docker Desktop y activalo antes de continuar.' }
New-Item -ItemType Directory -Path '.\logs' -Force | Out-Null
function Invoke-DockerLogged {
    param([string[]]$DockerArguments, [string]$LogName)
    $stdout = Join-Path $PSScriptRoot "logs\$LogName.log"
    $stderr = Join-Path $PSScriptRoot "logs\$LogName.stderr.log"
    # Docker escribe progreso normal en stderr. No convertirlo en errores de PowerShell 5.1.
    $process = Start-Process -FilePath $dockerCommand.Source -ArgumentList $DockerArguments -WorkingDirectory $PSScriptRoot -NoNewWindow -Wait -PassThru -RedirectStandardOutput $stdout -RedirectStandardError $stderr
    return $process.ExitCode
}
if ((Invoke-DockerLogged -DockerArguments @('info') -LogName 'docker-info') -ne 0) { throw 'Abre Docker Desktop y espera a que el motor este listo. Revisa logs\docker-info.stderr.log.' }
if ((Invoke-DockerLogged -DockerArguments @('compose', 'version') -LogName 'compose-version') -ne 0) { throw 'Se necesita Docker Compose incluido en Docker Desktop.' }
$primeraVez = -not (Test-Path -LiteralPath '.\.env')
function New-Secret {
    $bytes = New-Object byte[] 24
    $rng = [Security.Cryptography.RandomNumberGenerator]::Create()
    try { $rng.GetBytes($bytes) } finally { $rng.Dispose() }
    return ([BitConverter]::ToString($bytes)).Replace('-', '').ToLowerInvariant()
}
if ($primeraVez) {
    $dbSecret = New-Secret
    $initialSecret = New-Secret
    @("DB_PASSWORD=$dbSecret", "BOOTSTRAP_PASSWORD=$initialSecret", "APP_PORT=$Puerto") | Set-Content -LiteralPath '.\.env' -Encoding ASCII
} else {
    $portLine = Get-Content -LiteralPath '.\.env' | Where-Object { $_ -match '^APP_PORT=\d+$' } | Select-Object -First 1
    if ($portLine) { $Puerto = [int]($portLine -replace '^APP_PORT=', '') }
}
Write-Host 'Construyendo SIGMALAB. La primera ejecucion descarga dependencias; puede tardar varios minutos.'
Write-Host 'El progreso se guarda en logs\inicio.log y logs\inicio.stderr.log.'
$buildExitCode = Invoke-DockerLogged -DockerArguments @('compose', 'up', '-d', '--build') -LogName 'inicio'
if ($buildExitCode -ne 0) {
    Write-Host 'No se pudo iniciar. Ultimas lineas:'
    Get-Content -LiteralPath '.\logs\inicio.log' -Tail 20
    Get-Content -LiteralPath '.\logs\inicio.stderr.log' -Tail 20
    throw "Docker termino con codigo $buildExitCode. Revisa logs\inicio.log y logs\inicio.stderr.log. No se borraron datos."
}
$ready = $false
for ($attempt = 0; $attempt -lt 60; $attempt++) {
    try {
        $response = Invoke-WebRequest -Uri "http://localhost:$Puerto/api/v1/auth/csrf" -UseBasicParsing -TimeoutSec 3
        if ($response.StatusCode -eq 200) { $ready = $true; break }
    } catch { Start-Sleep -Seconds 2 }
}
if (-not $ready) {
    $null = Invoke-DockerLogged -DockerArguments @('compose', 'logs', '--tail', '80', 'app') -LogName 'app-error'
    throw 'La aplicacion no respondio. Revisa logs\app-error.log, logs\app-error.stderr.log y docker compose ps.'
}
Write-Host "SIGMALAB disponible: http://localhost:$Puerto" -ForegroundColor Green
Write-Host 'Usuario inicial: admin'
# La clave se muestra solo en esta terminal local, no se envia a servicios externos.
if ($primeraVez) { Write-Host "Clave inicial: $initialSecret"; Write-Host 'Al ingresar debes cambiar esta clave.' }
else { Write-Host 'Usa tu clave actual. Si aun no ingresaste, BOOTSTRAP_PASSWORD en .env contiene la clave inicial.' }
Write-Host 'Los datos se conservan en el volumen Docker sigmalab_database.'
Start-Process "http://localhost:$Puerto"
