$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot
New-Item -ItemType Directory -Path '.\backups' -Force | Out-Null
$stamp = Get-Date -Format 'yyyyMMdd_HHmmss'
$dest = Join-Path $PSScriptRoot "backups\sigmalab_$stamp.dump"
& docker compose exec -T db pg_dump -U sigmalab -d sigmalab -Fc -f /tmp/sigmalab-backup.dump
if ($LASTEXITCODE -ne 0) { throw 'Fallo pg_dump.' }
& docker compose cp db:/tmp/sigmalab-backup.dump $dest
if ($LASTEXITCODE -ne 0) { throw 'No se pudo copiar el respaldo.' }
& docker compose exec -T db rm /tmp/sigmalab-backup.dump
Write-Host "Respaldo creado: $dest"
Write-Host 'Conserva una copia fuera de este equipo. El archivo contiene datos privados.'
