param(
    [string]$ProjectRoot = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path,
    [int]$Port = 5023,
    [switch]$SkipMobile,
    [switch]$SkipAdmin,
    [switch]$InstallMobile
)

$ErrorActionPreference = 'Stop'

function Stop-VibeUpApi {
    $connections = Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue
    foreach ($connection in $connections) {
        if ($connection.OwningProcess -gt 0) {
            Write-Host "Port $Port dinleyen surec durduruluyor (PID $($connection.OwningProcess))..."
            Stop-Process -Id $connection.OwningProcess -Force -ErrorAction SilentlyContinue
        }
    }

    Get-Process -Name "VibeUp.Api" -ErrorAction SilentlyContinue | ForEach-Object {
        Write-Host "VibeUp.Api durduruluyor (PID $($_.Id))..."
        Stop-Process -Id $_.Id -Force -ErrorAction SilentlyContinue
    }

    Start-Sleep -Seconds 2
}

Write-Host "=== VibeUp dev stack yenileniyor ==="

Stop-VibeUpApi

& (Join-Path $PSScriptRoot "sync-mobile-api-host.ps1") -ProjectRoot $ProjectRoot
& (Join-Path $PSScriptRoot "apply-pending-migrations.ps1") -ProjectRoot $ProjectRoot

$apiProject = Join-Path $ProjectRoot "src\VibeUp.Api\VibeUp.Api.csproj"
Write-Host "API derleniyor..."
dotnet build $apiProject
if ($LASTEXITCODE -ne 0) {
    throw "API derlemesi basarisiz."
}

if (-not $SkipAdmin) {
    $adminDir = Join-Path $ProjectRoot "VibeUpAdmin"
    if (Test-Path $adminDir) {
        Write-Host "Admin panel derleniyor..."
        Push-Location $adminDir
        npm run build
        if ($LASTEXITCODE -ne 0) {
            Pop-Location
            throw "Admin derlemesi basarisiz."
        }
        Pop-Location
    }
}

if (-not $SkipMobile) {
    $mobileDir = Join-Path $ProjectRoot "VibeUpMobile"
    if (Test-Path $mobileDir) {
        Write-Host "Mobil uygulama derleniyor..."
        Push-Location $mobileDir
        .\gradlew.bat assembleDebug --quiet
        if ($LASTEXITCODE -ne 0) {
            Pop-Location
            throw "Mobil derlemesi basarisiz."
        }

        if ($InstallMobile) {
            $adb = Get-Command adb -ErrorAction SilentlyContinue
            if ($adb) {
                $devices = & adb devices | Select-String "device$"
                if ($devices) {
                    Write-Host "Mobil uygulama cihaza yukleniyor..."
                    .\gradlew.bat installDebug --quiet
                    if ($LASTEXITCODE -ne 0) {
                        Pop-Location
                        throw "Mobil yukleme basarisiz."
                    }
                } else {
                    Write-Host "Bagli cihaz yok; APK derlendi, yukleme atlandi."
                }
            } else {
                Write-Host "adb bulunamadi; APK derlendi, yukleme atlandi."
            }
        }

        Pop-Location
        Write-Host "APK: VibeUpMobile\app\build\outputs\apk\debug\app-debug.apk"
    }
}

$ruleName = "VibeUp API $Port"
if (-not (Get-NetFirewallRule -DisplayName $ruleName -ErrorAction SilentlyContinue)) {
    try {
        Write-Host "Windows Firewall kurali ekleniyor (TCP $Port)..."
        New-NetFirewallRule -DisplayName $ruleName -Direction Inbound -Action Allow -Protocol TCP -LocalPort $Port -ErrorAction Stop | Out-Null
    } catch {
        Write-Warning "Firewall kurali eklenemedi (devam ediliyor): $($_.Exception.Message)"
    }
}

Write-Host "API arka planda baslatiliyor: http://0.0.0.0:$Port"
$env:ASPNETCORE_URLS = "http://0.0.0.0:$Port"
$env:ASPNETCORE_ENVIRONMENT = "Development"
Start-Process -FilePath "dotnet" -ArgumentList @("run", "--project", $apiProject, "--launch-profile", "http", "--no-build") -WorkingDirectory $ProjectRoot -WindowStyle Hidden

Start-Sleep -Seconds 8

try {
    $health = Invoke-RestMethod -Uri "http://localhost:$Port/api/categories" -TimeoutSec 15
    if ($health.success) {
        Write-Host "API hazir: http://localhost:$Port"
    } else {
        Write-Warning "API yanit verdi ancak beklenen formatta degil."
    }
} catch {
    Write-Warning "API saglik kontrolu basarisiz: $($_.Exception.Message)"
}

Write-Host "=== Dev stack yenileme tamamlandi ==="
