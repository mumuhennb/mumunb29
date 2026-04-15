$ErrorActionPreference = "Stop"
Set-StrictMode -Version Latest

# Resolve repository root from this script path: docs/kb/scripts -> repo root
$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$repoRoot = Resolve-Path (Join-Path $scriptDir "..\..\..")
$indexesDir = Join-Path $repoRoot "docs\kb\indexes"

if (-not (Test-Path (Join-Path $repoRoot ".git"))) {
  throw "Git repository not found at: $repoRoot"
}

Write-Host "[kb] rebuilding indexes in $indexesDir"

$repoFileIndex = Join-Path $indexesDir "repo-file-index.txt"
$commitIndex = Join-Path $indexesDir "git-commit-index.txt"

Push-Location $repoRoot
try {
  git ls-files | Set-Content -Path $repoFileIndex -Encoding utf8
  git log --date=short -n 200 --pretty=format:"%h | %ad | %an | %s" | Set-Content -Path $commitIndex -Encoding utf8
}
finally {
  Pop-Location
}

Write-Host "[kb] done"
Write-Host "[kb] updated: $repoFileIndex"
Write-Host "[kb] updated: $commitIndex"
