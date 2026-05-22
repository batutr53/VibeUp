$ErrorActionPreference = "Stop"

$imageTag = "vibeup-api:windows-ltsc2019-20260522"
$tarPath = "artifacts\vibeup-api_windows_ltsc2019_20260522.tar"

Write-Host "Loading image from tar: $tarPath"
docker load -i $tarPath

Write-Host "Starting service with docker compose"
docker compose up -d

Write-Host "Running containers:"
docker ps --filter "name=vibeup-api"
