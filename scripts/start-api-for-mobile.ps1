param(
    [string]$ProjectRoot = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path,
    [int]$Port = 5023
)

$ErrorActionPreference = 'Stop'
& (Join-Path $PSScriptRoot "sync-mobile-api-host.ps1") -ProjectRoot $ProjectRoot
& (Join-Path $PSScriptRoot "sync-firebase-secrets.ps1") -ProjectRoot $ProjectRoot

$ruleName = "VibeUp API $Port"
$existingRule = Get-NetFirewallRule -DisplayName $ruleName -ErrorAction SilentlyContinue
if (-not $existingRule) {
    Write-Host "Windows Firewall kurali ekleniyor (TCP $Port)..."
    New-NetFirewallRule -DisplayName $ruleName -Direction Inbound -Action Allow -Protocol TCP -LocalPort $Port | Out-Null
}

$apiProject = Join-Path $ProjectRoot "src\VibeUp.Api\VibeUp.Api.csproj"
$env:ASPNETCORE_URLS = "http://0.0.0.0:$Port"
$env:ASPNETCORE_ENVIRONMENT = "Development"

Write-Host "API baslatiliyor: http://0.0.0.0:$Port"
Write-Host "Telefon ve PC ayni Wi-Fi aginda olmali."
dotnet run --project $apiProject --launch-profile http
