# VibeUp

VibeUp, Android Jetpack Compose mobil uygulamasına bağlanmak için tasarlanmış etkinlik, takım, saha/mekân ve rezervasyon odaklı JSON API backend projesidir.

## Teknolojiler

- .NET 10 LTS Preview
- ASP.NET Core Web API
- C# 14
- PostgreSQL
- Entity Framework Core
- JWT Bearer Authentication
- Refresh Token
- FluentValidation
- Mapster
- Serilog
- Swagger/OpenAPI
- Docker / Docker Compose
- Clean Architecture yaklaşımı
- Modular Monolith

## Proje Yapısı

```text
src/
  VibeUp.Api
  VibeUp.Application
  VibeUp.Contracts
  VibeUp.Domain
  VibeUp.Infrastructure
  VibeUp.Persistence
tests/
  VibeUp.Tests
```

## Local Setup

```bash
dotnet restore
dotnet build
dotnet run --project src/VibeUp.Api
```

## Docker Compose ile Çalıştırma

```bash
docker compose up -d --build
```

API `http://localhost:8080` adresinde açılır.

## Migration Komutları

```bash
dotnet ef migrations add InitialCreate -p src/VibeUp.Persistence -s src/VibeUp.Api
dotnet ef database update -p src/VibeUp.Persistence -s src/VibeUp.Api
```

Not: Uygulama başlangıcında `Migrate + Seed` çalışır. Migration dosyalarını ayrıca üretmek isterseniz yukarıdaki komutları kullanabilirsiniz.

## Seed Data

Seed edilen veriler:

- 1 admin user
- 1 normal user
- 1 venue owner user
- 9 kategori
- 8 sample event
- 4 sample team
- 5 sample venue
- venue başına 5 slot
- 2 sample reservation

## Swagger URL

- `http://localhost:8080/swagger`

## Test Kullanıcıları

- Admin: `admin@vibeup.local` / `Password123!`
- User: `batuhan@example.com` / `Password123!`
- Venue Owner: `owner@vibeup.local` / `Password123!`

## Mobil App Base URL

- Local: `http://10.0.2.2:8080`
- Docker: `http://10.0.2.2:8080`

## Örnek Login Request

```json
{
  "emailOrPhone": "batuhan@example.com",
  "password": "Password123!"
}
```

## Örnek Event List Response

```json
{
  "success": true,
  "message": "Liste getirildi",
  "data": {
    "items": [
      {
        "id": "00000000-0000-0000-0000-000000000000",
        "title": "Aksam Hali Saha",
        "categoryName": "Futbol",
        "categoryIconName": "sports_soccer",
        "organizerName": "Batuhan Turk",
        "organizerRating": 0,
        "city": "Istanbul",
        "district": "Kadikoy",
        "locationName": "Arena Hali Saha",
        "startDate": "2026-05-22T19:00:00Z",
        "endDate": "2026-05-22T21:00:00Z",
        "maxParticipants": 10,
        "currentParticipants": 2,
        "remainingParticipantCount": 8,
        "pricePerPerson": 250,
        "requiresApproval": true,
        "level": "Intermediate",
        "status": "Published",
        "isJoinedByCurrentUser": false
      }
    ],
    "page": 1,
    "pageSize": 20,
    "totalCount": 8,
    "totalPages": 1,
    "hasNextPage": false,
    "hasPreviousPage": false
  }
}
```

## Örnek Reservation Create Request

```json
{
  "venueId": "11111111-1111-1111-1111-111111111111",
  "slotId": "22222222-2222-2222-2222-222222222222",
  "eventId": null
}
```

## Komutlar

```bash
dotnet restore
dotnet build
dotnet ef migrations add InitialCreate -p src/VibeUp.Persistence -s src/VibeUp.Api
dotnet ef database update -p src/VibeUp.Persistence -s src/VibeUp.Api
docker compose up -d --build
```
