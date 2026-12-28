$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
docker compose down
Write-Host 'Containers stopped. PostgreSQL and uploaded images preserved in Docker volumes.'
