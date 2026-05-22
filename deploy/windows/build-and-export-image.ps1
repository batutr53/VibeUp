$ErrorActionPreference = "Stop"

$imageTag = "vibeup-api:windows-ltsc2019-20260522"
$tarPath = "artifacts\vibeup-api_windows_ltsc2019_20260522.tar"

Write-Host "Building Windows Server 2019 container image: $imageTag"
docker build --build-arg DOTNET_VERSION=10.0-preview -t $imageTag .

Write-Host "Creating tar export: $tarPath"
if (-not (Test-Path "artifacts")) {
    New-Item -ItemType Directory -Path "artifacts" | Out-Null
}

docker save -o $tarPath $imageTag

Write-Host "Done."
Write-Host "Image: $imageTag"
Write-Host "Tar: $tarPath"
