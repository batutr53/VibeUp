$ErrorActionPreference = "Stop"

docker load -i .\artifacts\vibeup-api_linux_20260522.tar
docker compose up -d
docker ps
