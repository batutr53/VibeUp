# VibeUp AI Handoff

## 2026-06-01 Stabilizasyon Notu

Bu bolum dosyanin altindaki eski roadmap maddelerinden daha gunceldir.

Tamamlanan kontroller:

- `dotnet test VibeUp.slnx --no-restore`: 60 test basarili
- `VibeUpAdmin`: `npm run build` basarili
- `VibeUpMobile`: `.\gradlew.bat testDebugUnitTest assembleDebug` basarili
- EF migration listesi kontrol edildi; veritabani guncel
- `/healthchecks`, `/swagger` ve login smoke testleri basarili
- Iki Android API 35 emulator kuruldu: `VibeUp_API35_A`, `VibeUp_API35_B`
- APK iki emulatore kuruldu; iki cihazda login ve ana ekran yuklemesi dogrulandi
- Iki kullanicili SignalR testi basarili: `UserPresenceChanged`, `UserTyping`, `ReceiveMessage`
- LiveKit motor ses akisi runtime testi basarili: start, join, JWT token uretimi, leave, end
- Yuruyus/kosu ve motor surusu runtime lifecycle testi basarili: create, join profile, briefing, start, location ping, live status, complete

Bu turda duzeltilen sorunlar:

- Upload endpointlerine boyut, MIME, uzanti ve dosya imzasi dogrulamasi eklendi.
- Storage dosya uzantisini istemciden kopyalamak yerine dogrulanmis MIME tipinden uretir.
- `src/VibeUp.Api/uploads/` Git disina alindi.
- `EventInvitationResponse` JSON property cakismasi giderildi: gorunen ad `invitedByFullName`, kullanici adi `invitedByUsername`.
- Yeni etkinliklerde organizator icin onayli `EventParticipant` kaydi olusturulur.
- Eski rota etkinliklerinde organizator profili acilirken eksik participant kaydi geriye donuk tamamlanir.

Bekleyen dis girdiler:

- Firebase service account ve mobil `google-services.json`
- Gercek `MAPS_API_KEY`
- Production LiveKit secret yonetimi

Bilinen dusuk oncelikli teknik borclar:

- EF Core global query filter iliski uyarilari
- Android deprecated icon, `Locale` ve Compose `menuAnchor` uyarilari
- Upload storage production ortaminda object storage / CDN'e tasinmali

Bu dosya, projeyi başka bir AI'nın hızlı ve güvenli biçimde devralması için hazırlanmıştır. README genel tanıtım içerir; bu doküman ise mevcut gerçek durum, yapılan geliştirmeler, kritik dosyalar, çalışma akışı, known issue'lar ve sıradaki iş listesini içerir.

## 1. Proje Nedir?

`VibeUp`, sosyal/spor etkinlikleri, takım kurma, venue/mekan yönetimi, slot bazlı rezervasyon ve grup chat odaklı bir üründür.

İki ana parça vardır:

- `src/` altında .NET backend
- `VibeUpMobile/` altında Android Jetpack Compose mobil uygulama

Ana ürün alanları:

- Auth / profile
- Categories
- Events
- Teams
- Venues
- Reservations
- Notifications
- Chat (REST + SignalR)
- Venue owner operasyon paneli
- Motor sürüş modülü (F1–F4): oluşturma, profil, brifing, canlı takip, geofence, admin panel

### Motor sürüş modülü (2026-05)

Backend:
- `MotorRideService`, `MotorRideController` (`/api/events/{id}/motor-ride/*`)
- Admin: `/api/admin/motor-rides/*` (stats, liste, live, participants, pings, geofence, complete, cancel)
- SignalR: `/hubs/motor-ride` (`LocationUpdated`, `SessionStatusChanged`)
- Migration: `20260530122107_AddMotorRideModuleComplete`

Mobile:
- `CreateMotorRideScreen`, `MotorRideLiveScreen`, `MotorRideJoinSheet`, `MotorRideTrackingService`
- Keşfet → **Motor** filtresi; push deep link → canlı sürüş ekranı

Admin (`VibeUpAdmin`):
- **Motor Sürüşleri** sayfası, dashboard metriği, geofence/ping replay

Dev yenileme: `scripts/restart-dev-stack.ps1 -InstallMobile`

## 2. Mimari

### Backend

Teknoloji:

- .NET 10 preview
- ASP.NET Core Web API
- PostgreSQL
- EF Core
- JWT Bearer + refresh token
- FluentValidation
- Serilog
- SignalR
- Clean Architecture
- Modular monolith

Katmanlar:

- `src/VibeUp.Api`
- `src/VibeUp.Application`
- `src/VibeUp.Contracts`
- `src/VibeUp.Domain`
- `src/VibeUp.Infrastructure`
- `src/VibeUp.Persistence`

### Mobile

Teknoloji:

- Kotlin
- Jetpack Compose
- Retrofit / OkHttp
- DataStore
- SignalR Java client
- Coil
- Google Maps entegrasyon altyapısı

Ana klasör:

- `VibeUpMobile/app/src/main/java/com/example/...`

## 3. Çalışma Ortamı

### Backend local URL

Şu an local geliştirme için:

- HTTPS: `https://localhost:7053`
- HTTP: `http://localhost:5023`

### Android emulator API URL

Mobil uygulama şu anda local backend'e bağlanacak şekilde ayarlı:

- `http://10.0.2.2:5023/`
- SignalR hub: `http://10.0.2.2:5023/hubs/chat`

Kaynak dosya:

- [ApiConfig.kt](C:\Users\maste\Desktop\VibeUp\VibeUpMobile\app\src\main\java\com\example\data\api\ApiConfig.kt)

### Database

Development config şu anda bu connection string'i içeriyor:

```text
Host=31.42.127.25;Port=5432;Database=postgres;Username=postgres;Password=postgres
```

Kaynak:

- [appsettings.Development.json](C:\Users\maste\Desktop\VibeUp\src\VibeUp.Api\appsettings.Development.json)

Not:

- Geçmişte DB auth uyuşmazlığı yaşandı.
- Son migration komutunda DB up-to-date sonucu alındı.
- Runtime bağlantı durumu yeniden doğrulanmalı; yeni AI ilk iş health + swagger + login smoke test yapmalı.

## 4. Şu Anda Tamamlanmış Büyük Modüller

### 4.1 Core API

Var olan ana modüller:

- Auth
- Profile
- Categories
- Events
- Teams
- Venues
- Reservations
- Reviews
- Complaints
- Notifications
- Admin

Temel altyapılar:

- Standard `ApiResponse<T>`
- `PagedResponse<T>`
- JWT + refresh token
- Soft delete
- Audit alanları
- Seed data
- Swagger
- Global exception middleware
- Serilog request logging
- Request/response logging middleware

### 4.2 Chat Modülü

Backend chat özellikleri:

- Event create sonrası otomatik event chat room
- Team create sonrası otomatik team chat room
- Organizer/captain otomatik owner member
- Join/approve sonrası otomatik chat member ekleme
- Cancel/leave sonrası `LeftAt` + `CanSendMessage = false`
- Chat messages REST ile gönderiliyor
- SignalR realtime dağıtım yapıyor

Chat endpointleri:

- `GET /api/chats/my`
- `GET /api/chats/{chatRoomId}`
- `GET /api/chats/{chatRoomId}/messages`
- `POST /api/chats/{chatRoomId}/messages`
- `POST /api/chats/{chatRoomId}/attachments`
- `POST /api/chats/{chatRoomId}/announcements`
- `PUT /api/chats/{chatRoomId}/messages/{messageId}`
- `POST /api/chats/{chatRoomId}/mark-as-read`
- `POST /api/chats/{chatRoomId}/mute`
- `POST /api/chats/{chatRoomId}/unmute`
- `POST /api/chats/{chatRoomId}/pin-message/{messageId}`
- `DELETE /api/chats/{chatRoomId}/pin-message`
- `DELETE /api/chats/{chatRoomId}/messages/{messageId}`

SignalR eventleri:

- `ReceiveMessage`
- `MessageUpdated`
- `MessageDeleted`
- `ChatRead`
- `PinnedMessageChanged`
- `UserTyping`
- `UserStoppedTyping`

Chat’te şu gelişmiş özellikler mevcut:

- reply
- message edit
- image attachment
- announcement
- pinned message
- unread count
- message search
- realtime read event
- typing indicator
- muted rooms

### 4.3 Event Geliştirmeleri

- Waitlist eklendi
- Event invitation sistemi eklendi
- Organizer kullanıcı arayıp davet gönderebiliyor
- Mobil event detail ekranında organizer invite akışı mevcut

### 4.4 Venue Owner Paneli

Owner dashboard artık ciddi seviyede genişletildi.

Backend tarafında:

- `GET /api/venue-owner/dashboard`
- `GET /api/venue-owner/reservations`
- `GET /api/venue-owner/calendar`
- `GET /api/venue-owner/venues/{venueId}/slots`
- `POST /api/venue-owner/venues/{venueId}/slots`
- `POST /api/venue-owner/slots/{slotId}/availability`
- `POST /api/venue-owner/reservations/{id}/cancel`
- `POST /api/venue-owner/reservations/{id}/collect-remaining-payment`
- `POST /api/venue-owner/reservations/{id}/complete`

Owner dashboard özellikleri:

- venue sayısı
- aktif slot sayısı
- today / upcoming reservation sayıları
- confirmed / pending payment / cancelled breakdown
- revenue trend
- top venue
- occupancy rate
- reservation operasyon listesi
- takvim özeti
- slot operasyon ekranı
- slot availability toggle
- owner cancel / collect payment / complete reservation

### 4.5 Harita / Yakın Keşif

Var olanlar:

- event ve venue liste response’larında `distanceKm`
- latitude / longitude desteği
- near query desteği
- mobilde discover map mode
- event + venue marker’ları
- marker alt kartı
- radius seçimi
- “bu bölgede ara” akışı

### 4.6 Push Altyapısı

Kod altyapısı hazır, production config eksik.

Hazır olanlar:

- device token register/remove endpointleri
- push notification sender abstraction
- mobil FCM service iskeleti

Eksik olanlar:

- gerçek Firebase config
- `google-services.json`
- server key veya FCM v1 service account entegrasyonu

## 5. Mobil Uygulamada Yapılmış Büyük Düzeltmeler

Başlangıçta mobil app backend ile tam uyumlu değildi. Büyük ölçüde düzeltildi.

Düzeltilen ana alanlar:

- fake repository’lerin kaldırılması
- Retrofit kontratlarının backend ile eşlenmesi
- auth/login/register/refresh/logout akışı
- events / teams / venues / reservations gerçek API entegrasyonu
- chat REST + SignalR entegrasyonu
- event/team/venue detail ekranlarının gerçek detail endpointlerinden beslenmesi
- home / discover / owner dashboard UX düzenlemeleri

Chat ekranında mevcut mobil UX:

- arama modu
- pinned banner
- image preview
- announcement gönderme
- reply
- edit
- unread separator
- read receipt summary

## 6. Son Chat Turunda Tam Olarak Ne Yapıldı?

Bu son turda chat üzerinde şunlar yapıldı:

### Backend

- `ChatMessagesQuery` içine `search` eklendi
- `ChatRoomDetailResponse` içine:
  - `unreadCount`
  - `currentUserLastReadMessageId`
  eklendi
- `GetMessagesAsync` search destekler hale geldi
- `GetChatRoomDetailAsync` unread state döner hale geldi
- nullability warning temizlendi

Ana backend dosyalar:

- [ChatRequests.cs](C:\Users\maste\Desktop\VibeUp\src\VibeUp.Contracts\Requests\ChatRequests.cs)
- [ChatResponses.cs](C:\Users\maste\Desktop\VibeUp\src\VibeUp.Contracts\Responses\ChatResponses.cs)
- [CommonValidators.cs](C:\Users\maste\Desktop\VibeUp\src\VibeUp.Application\Validators\CommonValidators.cs)
- [ChatServices.cs](C:\Users\maste\Desktop\VibeUp\src\VibeUp.Application\Services\ChatServices.cs)

### Mobile

- `ChatApi` ve `ChatRepository` kontratları search destekler hale getirildi
- `ChatMapper` unread alanlarını map’liyor
- `SignalRChatClient` artık `ChatRead` payload’ını roomId string yerine zengin event olarak işliyor
- `ChatDetailViewModel`:
  - debounced search
  - unread state reset
  - mark-as-read sonrası state update
  - daha doğru read receipt update
- `ChatDetailScreen`:
  - search bar
  - sonuç özet kartı
  - unread separator
  - pinned banner tıklayınca ilgili mesaja scroll
  - full screen image preview
  - read info dialog
- `ChatComponents`:
  - search highlight
  - image click preview hook
  - read info click

Ana mobil dosyalar:

- [ChatApi.kt](C:\Users\maste\Desktop\VibeUp\VibeUpMobile\app\src\main\java\com\example\data\api\ChatApi.kt)
- [ChatMapper.kt](C:\Users\maste\Desktop\VibeUp\VibeUpMobile\app\src\main\java\com\example\data\mapper\ChatMapper.kt)
- [SignalRChatClient.kt](C:\Users\maste\Desktop\VibeUp\VibeUpMobile\app\src\main\java\com\example\data\signalr\SignalRChatClient.kt)
- [ChatRepository.kt](C:\Users\maste\Desktop\VibeUp\VibeUpMobile\app\src\main\java\com\example\domain\repository\ChatRepository.kt)
- [Models.kt](C:\Users\maste\Desktop\VibeUp\VibeUpMobile\app\src\main\java\com\example\domain\model\Models.kt)
- [ChatDetailViewModel.kt](C:\Users\maste\Desktop\VibeUp\VibeUpMobile\app\src\main\java\com\example\presentation\viewmodel\ChatDetailViewModel.kt)
- [ChatComponents.kt](C:\Users\maste\Desktop\VibeUp\VibeUpMobile\app\src\main\java\com\example\presentation\screens\chat\ChatComponents.kt)
- [ChatDetailScreen.kt](C:\Users\maste\Desktop\VibeUp\VibeUpMobile\app\src\main\java\com\example\presentation\screens\chat\ChatDetailScreen.kt)

## 7. Build Durumu

Son doğrulanan komutlar:

### Backend

```powershell
dotnet build VibeUp.slnx
```

Durum:

- başarılı
- sadece mevcut `NU1903` dependency uyarıları var

### Mobile

```powershell
cd VibeUpMobile
.\gradlew.bat assembleDebug
```

Durum:

- başarılı
- birkaç deprecated icon / `Locale` uyarısı var
- build’i kırmıyor

## 8. Migration Durumu

Bilinen migration’lar:

- `InitialCreate`
- `AddChatModule`
- `AddEventWaitlistAndEditableChatMessages`
- `AddEngagementAndInvitationFeatures`
- `AddChatAttachmentsAndPinnedAnnouncements`

Son bilinen `database update` sonucu:

- `No migrations were applied. The database is already up to date.`

Not:

- Bu son chat geliştirme turu schema değiştirmedi.
- Yeni migration gerektirmedi.

## 9. Bilinen Açık Konular / Riskler

### 9.1 Runtime DB erişimi tekrar doğrulanmalı

Geçmişte birkaç turda PostgreSQL auth problemi görüldü.

Bu yüzden yeni AI ilk olarak şunları test etmeli:

1. local API kalkıyor mu?
2. `/healthchecks` dönüyor mu?
3. `/swagger` açılıyor mu?
4. login çalışıyor mu?

### 9.2 Firebase config eksik

Push production-ready değil.

Eksik girdiler:

- `google-services.json`
- `MAPS_API_KEY` gerçek değer
- backend `PushNotifications` gerçek config

### 9.3 Emulator bağlı olmayabilir

Bu oturumun son kısmında `adb devices` boş döndü.

Bu yüzden:

- APK build başarılı
- ama yeniden kurulum doğrulanmadı

## 10. Başka AI İçin İlk Kontrol Listesi

Projeyi devralan AI önce bunları yapmalı:

1. `dotnet build VibeUp.slnx`
2. `cd VibeUpMobile && .\\gradlew.bat assembleDebug`
3. Backend’i çalıştır:
   - `dotnet run --project src/VibeUp.Api`
4. Health ve swagger test et:
   - `https://localhost:7053/healthchecks`
   - `https://localhost:7053/swagger`
5. Login smoke test
6. Emulator bağlıysa APK kur:
   - `adb install -r app-debug.apk`
7. Chat smoke test:
   - login
   - chat listesi
   - message send
   - search
   - pinned message
   - image preview

## 11. Sıradaki En Mantıklı Geliştirmeler

### Chat

En mantıklı devam işleri:

- pinned message history / archive
- attachment upload progress + retry
- search içinde çoklu eşleşme gezinme
- read receipt’i kullanıcı isimleriyle zenginleştirme
- unread separator persistence daha da güçlendirme

### Product

- gerçek Firebase push entegrasyonu
- venue owner analytics v3/v4 daha derin grafikler
- reservation no-show / manual refund / operation history
- moderation queue
- avatar / venue gallery / event cover upload

## 12. Faydalı Dosyalar

Genel başlangıç:

- [README.md](C:\Users\maste\Desktop\VibeUp\README.md)

Backend entry:

- [Program.cs](C:\Users\maste\Desktop\VibeUp\src\VibeUp.Api\Program.cs)

Backend config:

- [appsettings.json](C:\Users\maste\Desktop\VibeUp\src\VibeUp.Api\appsettings.json)
- [appsettings.Development.json](C:\Users\maste\Desktop\VibeUp\src\VibeUp.Api\appsettings.Development.json)

Mobile API config:

- [ApiConfig.kt](C:\Users\maste\Desktop\VibeUp\VibeUpMobile\app\src\main\java\com\example\data\api\ApiConfig.kt)

Chat ana dosyaları:

- [ChatsController.cs](C:\Users\maste\Desktop\VibeUp\src\VibeUp.Api\Controllers\ChatsController.cs)
- [ChatServices.cs](C:\Users\maste\Desktop\VibeUp\src\VibeUp.Application\Services\ChatServices.cs)
- [ChatRealtimeNotifier.cs](C:\Users\maste\Desktop\VibeUp\src\VibeUp.Infrastructure\Services\ChatRealtimeNotifier.cs)
- [SignalRChatClient.kt](C:\Users\maste\Desktop\VibeUp\VibeUpMobile\app\src\main\java\com\example\data\signalr\SignalRChatClient.kt)
- [ChatDetailViewModel.kt](C:\Users\maste\Desktop\VibeUp\VibeUpMobile\app\src\main\java\com\example\presentation\viewmodel\ChatDetailViewModel.kt)
- [ChatDetailScreen.kt](C:\Users\maste\Desktop\VibeUp\VibeUpMobile\app\src\main\java\com\example\presentation\screens\chat\ChatDetailScreen.kt)

## 13. Kısa Özet

Bu repo artık sadece temel CRUD API değil.

Mevcut durumda:

- backend ve mobile birlikte çalışan bir ürün tabanı var
- event/team/chat/venue/reservation owner operasyonları güçlü
- chat artık üretim hissi veren bir noktada
- push tarafı config bekliyor
- runtime DB ve smoke test tekrar doğrulanmalı

Başka AI’nın en güvenli devam yolu:

1. build doğrulaması
2. runtime smoke test
3. chat advanced roadmap
4. Firebase config geldiğinde gerçek push teslimi
