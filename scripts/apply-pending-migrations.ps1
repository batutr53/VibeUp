param(
    [string]$ProjectRoot = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path,
    [string]$ConnectionString = $env:VIBEUP_CONNECTION_STRING
)

$apiProject = Join-Path $ProjectRoot "src\VibeUp.Api\VibeUp.Api.csproj"
$persistenceProject = Join-Path $ProjectRoot "src\VibeUp.Persistence\VibeUp.Persistence.csproj"

Write-Host "Checking EF CLI..."
$efVersion = & dotnet ef --version 2>$null
if (-not $efVersion) {
    Write-Host "Installing dotnet-ef tool..."
    dotnet tool install dotnet-ef --global | Out-Null
}

Write-Host "Building solution..."
dotnet build $apiProject
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host "Listing migrations..."
dotnet ef migrations list --project $persistenceProject --startup-project $apiProject

if ($ConnectionString) {
    Write-Host "Applying pending migrations..."
    dotnet ef database update --project $persistenceProject --startup-project $apiProject --connection $ConnectionString
} else {
    $devSettingsPath = Join-Path $ProjectRoot "src\VibeUp.Api\secrets\development.local.json"
    if (Test-Path $devSettingsPath) {
        $devSettings = Get-Content $devSettingsPath -Raw | ConvertFrom-Json
        $fallbackConnection = $devSettings.ConnectionStrings.DefaultConnection
        if ($fallbackConnection) {
            Write-Host "VIBEUP_CONNECTION_STRING yok; secrets/development.local.json kullaniliyor."
            dotnet ef database update --project $persistenceProject --startup-project $apiProject --connection $fallbackConnection
            if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
        } else {
            Write-Host "Set VIBEUP_CONNECTION_STRING to apply migrations to a database."
        }
    } else {
        Write-Host "Set VIBEUP_CONNECTION_STRING to apply migrations to a database."
    }
    Write-Host "Manual SQL for pending migrations is available via:"
    Write-Host "  dotnet ef migrations script 20260529105654_AddPremiumSystem --project $persistenceProject --startup-project $apiProject"
}
