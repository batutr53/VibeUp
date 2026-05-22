$ErrorActionPreference = "Stop"

$tarPath = "artifacts\vibeup-api_windows_ltsc2019_20260522.tar"

Write-Host "Loading image from tar: $tarPath"
docker load -i $tarPath

Write-Host "Deploying docker stack"
docker stack deploy -c docker-stack.yml vibeup

Write-Host "Done."
