$ErrorActionPreference = "Stop"

Set-Location "$PSScriptRoot\frontend"
$env:NODE_USE_SYSTEM_CA = "1"
$env:REACT_APP_API_URL = "http://localhost:5000/api"

if (-not (Test-Path "node_modules")) {
    npm install --no-audit --no-fund
}

npm run dev -- --port 5173
