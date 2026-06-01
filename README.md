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

## Chat Modülü

VibeUp chat sistemi REST API + SignalR birlikte çalışacak şekilde tasarlanmıştır.

- Event oluşturulunca otomatik event chat room açılır.
- Organizatör otomatik olarak `Owner` rolüyle chat üyesi olur.
- Event `requiresApproval = false` ise kullanıcı join anında event chat'e eklenir.
- Event `requiresApproval = true` ise kullanıcı approve edildikten sonra event chat'e eklenir.
- Event'ten ayrılan kullanıcı için `LeftAt` set edilir ve `CanSendMessage = false` olur.
- Team oluşturulunca otomatik team chat room açılır.
- Takıma kabul edilen kullanıcı team chat'e otomatik eklenir.
- Yeni mesajlar REST API ile gönderilir, realtime dağıtım SignalR ile yapılır.

### Chat REST Endpointleri

- `GET /api/chats/my`
- `GET /api/chats/{chatRoomId}`
- `GET /api/chats/{chatRoomId}/messages`
- `POST /api/chats/{chatRoomId}/messages`
- `POST /api/chats/{chatRoomId}/mark-as-read`
- `POST /api/chats/{chatRoomId}/mute`
- `POST /api/chats/{chatRoomId}/unmute`
- `DELETE /api/chats/{chatRoomId}/messages/{messageId}`

### SignalR

- Hub URL: `/hubs/chat`
- Event adları:
- `ReceiveMessage`
- `MessageDeleted`
- `ChatRead`
- `UserTyping`
- `UserStoppedTyping`

### Chat Akışı

Event chat:

- Event create sonrası chat room oluşur.
- Join approved olursa kullanıcı room member olur.
- Cancel join sonrası kullanıcı read geçmişini korur ama mesaj gönderemez.

Team chat:

- Team create sonrası chat room oluşur.
- Approve member sonrası kullanıcı team room member olur.

Android entegrasyonu:

- SignalR bağlantısında `access_token` query string ile JWT gönderilir.
- Mesaj gönderme REST endpoint üzerinden yapılır.
- Yeni mesaj, silme ve typing olayları realtime olarak hub üzerinden dinlenir.

### Örnek Chat Liste Response

```json
{
  "success": true,
  "message": "Sohbetler listelendi",
  "data": [
    {
      "id": "7f9b5e71-2f5b-4e3d-98f1-111111111111",
      "type": "Event",
      "title": "Kadikoy Voleybol - Bugun 20:00",
      "eventId": "5a5b5c5d-1111-2222-3333-444444444444",
      "teamId": null,
      "reservationId": null,
      "lastMessageText": "Topu ben getiriyorum.",
      "lastMessageAt": "2026-05-22T18:20:00Z",
      "unreadCount": 3,
      "isMuted": false,
      "isReadOnly": false,
      "isActive": true
    }
  ]
}
```

### Örnek Mesaj Gönderme

Request:

```json
{
  "text": "Herkese selam, ben de geliyorum.",
  "replyToMessageId": null
}
```

Response:

```json
{
  "success": true,
  "message": "Mesaj gönderildi",
  "data": {
    "id": "9d9b5e71-2f5b-4e3d-98f1-222222222222",
    "chatRoomId": "7f9b5e71-2f5b-4e3d-98f1-111111111111",
    "senderUserId": "1a2b3c4d-1111-2222-3333-555555555555",
    "senderFullName": "Batuhan Turk",
    "senderAvatarUrl": null,
    "type": "Text",
    "text": "Herkese selam, ben de geliyorum.",
    "attachmentUrl": null,
    "replyToMessageId": null,
    "isMine": true,
    "isDeleted": false,
    "createdAt": "2026-05-22T18:25:00Z"
  }
}
```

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

## Guncel Gelistirme Durumu

`2026-06-01` itibariyla backend, Android uygulamasi ve admin panelinde su moduller bulunur:

- REST + SignalR chat, mesaj sabitleme gecmisi, medya galerisi, upload retry ve arama sonucu gezinme
- Motor surusu: rota, briefing, canli konum, geofence, admin operasyon paneli ve LiveKit sesli sohbet altyapisi
- Yuruyus / kosu: rota, briefing, canli konum, geofence, tamamlanma ozeti ve admin operasyon paneli
- Bildirim merkezi: tercihler, gecmis kontrolleri ve deep link navigasyonu
- Rezervasyon operasyonlari: no-show, manuel iade ve islem gecmisi
- Sosyal akis, moderasyon, profil fotografi ve kapak gorseli yukleme
- Premium plan ve entitlement kontrolleri

Runtime upload dosyalari `src/VibeUp.Api/uploads/` altinda tutulur ve Git'e eklenmez. Upload endpointleri boyut, MIME tipi, uzanti ve dosya imzasi dogrulamasi uygular.

## Gelistirme Dogrulamasi

```powershell
dotnet test VibeUp.slnx --no-restore
cd VibeUpAdmin
npm run build
cd ..\VibeUpMobile
.\gradlew.bat testDebugUnitTest assembleDebug
```

Migration, API, admin ve mobil build yenilemesi icin:

```powershell
.\scripts\restart-dev-stack.ps1 -InstallMobile
```

Local API:

- `http://localhost:5023/healthchecks`
- `http://localhost:5023/swagger`

## Dis Servis Yapilandirmalari

Bu degerler repoya eklenmez:

- Firebase service account ve mobil `google-services.json`
- `MAPS_API_KEY`
- LiveKit API key, secret ve server URL

Ornek dosyalar `src/VibeUp.Api/secrets/*.json.example` altindadir.
