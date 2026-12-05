$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot
& docker compose stop
if ($LASTEXITCODE -ne 0) { throw 'No se pudo detener SIGMALAB.' }
Write-Host 'SIGMALAB detenido. Los datos se conservaron.'
