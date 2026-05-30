param(
    [string]$ProjectRoot = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
)

$ErrorActionPreference = 'Stop'

$secretsDir = Join-Path $ProjectRoot "src\VibeUp.Api\secrets"
$target = Join-Path $secretsDir "vibeup-f9620-6e48c1ce1f26.json"
$altTarget = Join-Path $secretsDir "firebase-admin.json"

New-Item -ItemType Directory -Force -Path $secretsDir | Out-Null

if (Test-Path $target) {
    Write-Host "Firebase service account zaten mevcut: $target"
    exit 0
}

if (Test-Path $altTarget) {
    Copy-Item $altTarget $target -Force
    Write-Host "Firebase service account kopyalandi: $altTarget -> $target"
    exit 0
}

$sources = @(
    (Join-Path $ProjectRoot "VibeUpMobile\app\vibeup-f9620-6e48c1ce1f26.json"),
    (Join-Path $ProjectRoot "VibeUpMobile\app\firebase-admin.json"),
    (Join-Path $ProjectRoot "VibeUpMobile\firebase-admin.json"),
    (Join-Path $env:USERPROFILE "Downloads\vibeup-f9620-6e48c1ce1f26.json")
)

foreach ($source in $sources) {
    if (-not (Test-Path $source)) {
        continue
    }

    Copy-Item $source $target -Force
    Write-Host "Firebase service account bulundu ve kopyalandi: $source -> $target"
    exit 0
}

Write-Host "Firebase service account json bulunamadi."
Write-Host "Firebase Console > vibeup-f9620 > Service accounts > Generate new private key"
Write-Host "Indirilen dosyayi su konuma kaydedin: $target"
