$ErrorActionPreference = 'Stop'

function Find-RedisServer {
  $candidates = @()
  $candidates += Get-ChildItem -Path ".tools/redis" -Recurse -Filter "redis-server.exe" -ErrorAction SilentlyContinue | Select-Object -ExpandProperty FullName
  $candidates += "$env:ProgramFiles\Redis\redis-server.exe"
  $candidates += "$env:ProgramFiles\Memurai\redis-server.exe"
  $candidates += "$env:ProgramFiles\Memurai\memurai.exe"
  foreach ($path in $candidates | Select-Object -Unique) {
    if ($path -and (Test-Path $path)) {
      return $path
    }
  }
  return $null
}

function Test-RedisPort {
  $conn = Get-NetTCPConnection -LocalPort 6379 -State Listen -ErrorAction SilentlyContinue
  return $null -ne $conn
}

if (Test-RedisPort) {
  Write-Host "Redis already listening on 6379"
  exit 0
}

$redisExe = Find-RedisServer
if (-not $redisExe) {
  Write-Host "redis-server.exe not found."
  Write-Host "Put Redis binaries under .tools/redis, then run this script again."
  exit 1
}

Write-Host "Starting Redis with: $redisExe"
$workdir = Split-Path -Parent $redisExe

if ($redisExe.ToLower().EndsWith("memurai.exe")) {
  Start-Process -FilePath $redisExe -WorkingDirectory $workdir | Out-Null
} else {
  Start-Process -FilePath $redisExe -ArgumentList "--port 6379" -WorkingDirectory $workdir | Out-Null
}

Start-Sleep -Seconds 2

if (Test-RedisPort) {
  Write-Host "Redis started successfully on 6379"
  exit 0
}

Write-Host "Redis failed to start. Check process logs or run redis-server manually."
exit 1
