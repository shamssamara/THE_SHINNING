# Windows quick start: creates random dev-only credentials if backend/.env is absent.
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
if (!(Get-Command docker -ErrorAction SilentlyContinue)) {
    throw 'Docker Desktop was not found. Install/open Docker Desktop first.'
}
if (-not (Test-Path '.env')) {
    # Compatible with built-in Windows PowerShell 5.1 (.NET Framework) and PowerShell 7.
    $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    $jwtBytes = New-Object byte[] 48
    $dbBytes = New-Object byte[] 18
    $rng.GetBytes($jwtBytes)
    $rng.GetBytes($dbBytes)
    $rng.Dispose()
    $jwt = [System.BitConverter]::ToString($jwtBytes).Replace('-', '')
    $db = [System.BitConverter]::ToString($dbBytes).Replace('-', '')
    $content = "JWT_SECRET=$jwt`nDB_PASSWORD=$db`nSEED_DEMO=true`n"
    [System.IO.File]::WriteAllText((Join-Path $PSScriptRoot '.env'), $content, (New-Object System.Text.UTF8Encoding($false)))
    Write-Host 'Created backend/.env with random JWT and database passwords (development only).'
}
docker compose up --build -d
if ($LASTEXITCODE -ne 0) { throw 'Docker Compose failed' }
Write-Host 'Backend startup requested. Check http://localhost:8000/health and http://localhost:8000/docs'
Write-Host 'If Docker is still preparing the database, run: docker compose logs -f api'
