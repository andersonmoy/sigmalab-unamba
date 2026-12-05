$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot
if (-not (Test-Path '.\.env')) { throw 'Primero ejecuta Iniciar-SIGMALAB.ps1.' }
$portLine = Get-Content '.\.env' | Where-Object { $_ -match '^APP_PORT=\d+$' } | Select-Object -First 1
$portNumber = if ($portLine) { [int]($portLine -replace '^APP_PORT=', '') } else { 8095 }
$url = "http://localhost:$portNumber"
$r = Invoke-WebRequest "$url/" -UseBasicParsing -TimeoutSec 10
if ($r.StatusCode -ne 200 -or $r.Content -notmatch 'SIGMALAB') { throw 'La pagina inicial no responde correctamente.' }
$c = Invoke-RestMethod "$url/api/v1/auth/csrf" -TimeoutSec 10
if (-not $c.token) { throw 'No se obtuvo proteccion CSRF.' }
$denied = $false
try { Invoke-WebRequest "$url/api/v1/admin/users" -UseBasicParsing -TimeoutSec 10 | Out-Null }
catch { if ($_.Exception.Response -and [int]$_.Exception.Response.StatusCode -eq 401) { $denied = $true } else { throw } }
if (-not $denied) { throw 'La API no rechazo el acceso anonimo.' }
& docker compose exec -T db pg_isready -U sigmalab -d sigmalab
if ($LASTEXITCODE -ne 0) { throw 'PostgreSQL no esta listo.' }
Write-Host 'OK: interfaz, API, CSRF, rechazo anonimo y PostgreSQL.' -ForegroundColor Green
Write-Host 'Esta verificacion rapida no reemplaza las pruebas de integracion del backend.'
