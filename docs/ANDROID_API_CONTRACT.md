# VibeUp Android API Contract

Bu doküman, Android Jetpack Compose uygulamasının `fake repository` katmanını kaldırıp gerçek VibeUp backend API'sine bağlanması için hazırlanmıştır. DTO alan adları, wrapper yapıları ve endpoint path'leri backend ile birebir uyumludur.

## 1. Base URL

Emulator:

```text
http://10.0.2.2:8080/
```

Gerçek cihaz aynı ağda:

```text
http://<LOCAL_IP>:8080/
```

Swagger:

```text
http://10.0.2.2:8080/swagger
```

## 2. Content Type ve Header'lar

Her request için:

```http
Content-Type: application/json
Accept: application/json
```

Authenticated endpoint'ler için ek:

```http
Authorization: Bearer <accessToken>
```

## 3. Auth Akışı

1. Kullanıcı `POST /api/auth/register` veya `POST /api/auth/login` ile giriş yapar.
2. Backend `ApiResponse<AuthResponse>` döner.
3. `accessToken`, `refreshToken`, `expiresAt` DataStore içinde saklanır.
4. Protected endpoint'lerde `Authorization: Bearer <accessToken>` gönderilir.
5. `401` alınırsa `POST /api/auth/refresh-token` çağrılır.
6. Yeni token gelirse eski token'lar güncellenir.
7. Logout için `POST /api/auth/logout` çağrılır ve local token'lar silinir.

## 4. Standard Response Contract

### 4.1 Success Single

```json
{
  "success": true,
  "message": "Kayit basarili",
  "data": {
    "accessToken": "jwt-token",
    "refreshToken": "refresh-token",
    "expiresAt": "2026-05-21T20:00:00Z",
    "user": {
      "id": "54f3a208-f1ce-4e70-a8b5-403c7a8457fa",
      "fullName": "Batuhan Turk",
      "email": "batuhan@example.com",
      "phone": "+905555555555",
      "avatarUrl": null,
      "trustScore": 80,
      "rating": 0,
      "joinedEventCount": 0,
      "createdEventCount": 0
    }
  }
}
```

### 4.2 Success List / Pagination

```json
{
  "success": true,
  "message": "Liste getirildi",
  "data": {
    "items": [],
    "page": 1,
    "pageSize": 20,
    "totalCount": 100,
    "totalPages": 5,
    "hasNextPage": true,
    "hasPreviousPage": false
  }
}
```

### 4.3 Error Response

```json
{
  "success": false,
  "message": "Validasyon hatasi",
  "errors": [
    "Email zaten kayitli."
  ],
  "data": null
}
```

## 5. Endpoint Listesi

| Grup | Method | Path | Auth | Response Data |
|---|---|---|---|---|
| Auth | POST | `/api/auth/register` | No | `AuthResponse` |
| Auth | POST | `/api/auth/login` | No | `AuthResponse` |
| Auth | POST | `/api/auth/refresh-token` | No | `AuthResponse` |
| Auth | POST | `/api/auth/logout` | Yes | `null` |
| Auth | GET | `/api/auth/me` | Yes | `UserResponse` |
| Profile | GET | `/api/profile/me` | Yes | `UserResponse` |
| Profile | PUT | `/api/profile/me` | Yes | `UserResponse` |
| Profile | GET | `/api/profile/{userId}` | No | `UserResponse` |
| Categories | GET | `/api/categories` | No | `List<CategoryResponse>` |
| Events | GET | `/api/events` | No | `PagedResponse<EventListItemResponse>` |
| Events | GET | `/api/events/{id}` | No | `EventDetailResponse` |
| Events | POST | `/api/events` | Yes | `EventDetailResponse` |
| Events | PUT | `/api/events/{id}` | Yes | `EventDetailResponse` |
| Events | DELETE | `/api/events/{id}` | Yes | `null` |
| Events | POST | `/api/events/{id}/join` | Yes | `EventParticipantResponse` |
| Events | POST | `/api/events/{id}/cancel-join` | Yes | `null` |
| Events | POST | `/api/events/{id}/approve-participant/{participantId}` | Yes | `EventParticipantResponse` |
| Events | POST | `/api/events/{id}/reject-participant/{participantId}` | Yes | `EventParticipantResponse` |
| Teams | GET | `/api/teams` | No | `PagedResponse<TeamListItemResponse>` |
| Teams | GET | `/api/teams/{id}` | No | `TeamDetailResponse` |
| Teams | POST | `/api/teams` | Yes | `TeamDetailResponse` |
| Teams | POST | `/api/teams/{id}/join-request` | Yes | `null` |
| Teams | POST | `/api/teams/{id}/approve-member/{requestId}` | Yes | `null` |
| Teams | POST | `/api/teams/{id}/reject-member/{requestId}` | Yes | `null` |
| Venues | GET | `/api/venues` | No | `PagedResponse<VenueListItemResponse>` |
| Venues | GET | `/api/venues/{id}` | No | `VenueDetailResponse` |
| Venues | POST | `/api/venues` | Yes | `VenueDetailResponse` |
| Venues | PUT | `/api/venues/{id}` | Yes | `VenueDetailResponse` |
| Venues | GET | `/api/venues/{id}/availability` | No | `List<VenueSlotResponse>` |
| Venues | POST | `/api/venues/{id}/slots` | Yes | `List<VenueSlotResponse>` |
| Reservations | GET | `/api/reservations/my` | Yes | `PagedResponse<ReservationResponse>` |
| Reservations | GET | `/api/reservations/{id}` | Yes | `ReservationResponse` |
| Reservations | POST | `/api/reservations` | Yes | `ReservationResponse` |
| Reservations | POST | `/api/reservations/{id}/cancel` | Yes | `ReservationResponse` |
| Reservations | POST | `/api/reservations/{id}/confirm-fake-payment` | Yes | `ReservationResponse` |
| Reviews | POST | `/api/reviews` | Yes | `ReviewResponse` |
| Reviews | GET | `/api/reviews/user/{userId}` | No | `List<ReviewResponse>` |
| Reviews | GET | `/api/reviews/venue/{venueId}` | No | `List<ReviewResponse>` |
| Complaints | POST | `/api/complaints` | Yes | `ComplaintResponse` |
| Notifications | GET | `/api/notifications/my` | Yes | `PagedResponse<NotificationResponse>` |
| Notifications | POST | `/api/notifications/{id}/mark-as-read` | Yes | `null` |
| Chats | GET | `/api/chats/my` | Yes | `List<ChatRoomListItemResponse>` |
| Chats | GET | `/api/chats/{chatRoomId}` | Yes | `ChatRoomDetailResponse` |
| Chats | GET | `/api/chats/{chatRoomId}/messages` | Yes | `PagedResponse<ChatMessageResponse>` |
| Chats | POST | `/api/chats/{chatRoomId}/messages` | Yes | `ChatMessageResponse` |
| Chats | POST | `/api/chats/{chatRoomId}/mark-as-read` | Yes | `null` |
| Chats | POST | `/api/chats/{chatRoomId}/mute` | Yes | `null` |
| Chats | POST | `/api/chats/{chatRoomId}/unmute` | Yes | `null` |
| Chats | DELETE | `/api/chats/{chatRoomId}/messages/{messageId}` | Yes | `null` |
| Admin | GET | `/api/admin/users` | Admin | `PagedResponse<UserResponse>` |
| Admin | GET | `/api/admin/events` | Admin | `PagedResponse<EventListItemResponse>` |
| Admin | GET | `/api/admin/venues` | Admin | `PagedResponse<VenueListItemResponse>` |
| Admin | GET | `/api/admin/reservations` | Admin | `PagedResponse<ReservationResponse>` |
| Admin | POST | `/api/admin/venues/{id}/approve` | Admin | `null` |
| Admin | POST | `/api/admin/users/{id}/block` | Admin | `null` |

## 6. Query Parametreleri

### Events

```text
page, pageSize, categoryId, city, district, dateFrom, dateTo, onlyAvailable, search, level
```

### Teams

```text
page, pageSize, sportType, city, district, level, isRecruiting, search
```

### Venues

```text
page, pageSize, type, city, district, minPrice, maxPrice, hasAvailableSlot, search
```

### Venue Availability

```text
date
```

### Reservations / Notifications / Admin Lists

```text
page, pageSize
```

### Chat Messages

```text
page, pageSize, beforeMessageId, beforeDate
```

## 7. Request JSON Örnekleri

### Register

`POST /api/auth/register`

```json
{
  "fullName": "Batuhan Turk",
  "email": "batuhan@example.com",
  "phone": "+905555555555",
  "password": "Password123!"
}
```

### Login

`POST /api/auth/login`

```json
{
  "emailOrPhone": "batuhan@example.com",
  "password": "Password123!"
}
```

### Refresh Token

`POST /api/auth/refresh-token`

```json
{
  "refreshToken": "stored-refresh-token"
}
```

### Update Profile

`PUT /api/profile/me`

```json
{
  "fullName": "Batuhan Turk",
  "phone": "+905555555555",
  "avatarUrl": "https://cdn.example.com/avatar.png"
}
```

### Create Event

`POST /api/events`

```json
{
  "categoryId": "11111111-1111-1111-1111-111111111111",
  "title": "Aksam Hali Saha",
  "description": "Kadikoy 5v5 mac",
  "city": "Istanbul",
  "district": "Kadikoy",
  "locationName": "Arena Hali Saha",
  "latitude": 41.015,
  "longitude": 29.031,
  "startDate": "2026-05-25T19:00:00Z",
  "endDate": "2026-05-25T21:00:00Z",
  "maxParticipants": 10,
  "pricePerPerson": 250,
  "requiresApproval": true,
  "level": "Intermediate",
  "sportDetails": {
    "matchType": "5v5",
    "missingPlayerCount": 3,
    "skillLevel": "Intermediate",
    "venueId": "22222222-2222-2222-2222-222222222222"
  }
}
```

### Update Event

`PUT /api/events/{id}`

```json
{
  "title": "Guncel Hali Saha",
  "description": "Mac saati guncellendi",
  "city": "Istanbul",
  "district": "Kadikoy",
  "locationName": "Arena Hali Saha",
  "latitude": 41.015,
  "longitude": 29.031,
  "startDate": "2026-05-25T20:00:00Z",
  "endDate": "2026-05-25T22:00:00Z",
  "maxParticipants": 12,
  "pricePerPerson": 300,
  "requiresApproval": true,
  "level": "Intermediate"
}
```

### Create Team

`POST /api/teams`

```json
{
  "name": "Moda FC",
  "description": "Hafta sonu futbol takimi",
  "logoUrl": "https://cdn.example.com/team.png",
  "sportType": "Futbol",
  "city": "Istanbul",
  "district": "Kadikoy",
  "level": "Intermediate",
  "maxPlayerCount": 12,
  "openPositions": "Kaleci, Defans"
}
```

### Team Join Request

`POST /api/teams/{id}/join-request`

```json
{
  "message": "Düzenli gelebilirim",
  "preferredPosition": "Forvet"
}
```

### Create Venue

`POST /api/venues`

```json
{
  "name": "Arena Hali Saha",
  "type": "FootballField",
  "description": "Kapali saha",
  "city": "Istanbul",
  "district": "Kadikoy",
  "address": "Moda Cad. 1",
  "latitude": 41.015,
  "longitude": 29.031,
  "imageUrl": "https://cdn.example.com/venue.jpg",
  "pricePerHour": 1200
}
```

### Create Venue Slot

`POST /api/venues/{id}/slots`

```json
{
  "startTime": "2026-05-25T18:00:00Z",
  "endTime": "2026-05-25T20:00:00Z",
  "price": 1200
}
```

### Create Reservation

`POST /api/reservations`

```json
{
  "venueId": "33333333-3333-3333-3333-333333333333",
  "slotId": "44444444-4444-4444-4444-444444444444",
  "eventId": null
}
```

### Create Review

`POST /api/reviews`

```json
{
  "reviewedUserId": "55555555-5555-5555-5555-555555555555",
  "venueId": null,
  "eventId": null,
  "rating": 5,
  "comment": "Gayet iyiydi"
}
```

### Create Complaint

`POST /api/complaints`

```json
{
  "targetUserId": "55555555-5555-5555-5555-555555555555",
  "eventId": null,
  "venueId": null,
  "reason": "Uygunsuz davranis",
  "description": "Etkinlikte sorun yasandi"
}
```

### Send Chat Message

`POST /api/chats/{chatRoomId}/messages`

```json
{
  "text": "Herkese selam, ben de geliyorum.",
  "replyToMessageId": null
}
```

### Mark Chat As Read

`POST /api/chats/{chatRoomId}/mark-as-read`

```json
{
  "lastReadMessageId": "66666666-6666-6666-6666-666666666666"
}
```

## 8. Response JSON Örnekleri

### Auth Success

```json
{
  "success": true,
  "message": "Giris basarili",
  "data": {
    "accessToken": "eyJhbGciOiJIUzI1NiIsInR...",
    "refreshToken": "zP4+2c8K...",
    "expiresAt": "2026-05-21T20:00:00Z",
    "user": {
      "id": "54f3a208-f1ce-4e70-a8b5-403c7a8457fa",
      "fullName": "Batuhan Turk",
      "email": "batuhan@example.com",
      "phone": "+905555555555",
      "avatarUrl": null,
      "trustScore": 80,
      "rating": 0,
      "joinedEventCount": 0,
      "createdEventCount": 0
    }
  }
}
```

### Category List

```json
{
  "success": true,
  "message": "Liste getirildi",
  "data": [
    {
      "id": "6635df52-6ad5-4736-acf6-13f4efcf7d5e",
      "name": "Futbol",
      "slug": "futbol",
      "type": "Sport",
      "iconName": "sports_soccer"
    }
  ]
}
```

### Event List

```json
{
  "success": true,
  "message": "Liste getirildi",
  "data": {
    "items": [
      {
        "id": "4b621c63-7b38-42f6-a45e-135f0f9f850e",
        "title": "Aksam Hali Saha",
        "categoryName": "Futbol",
        "categoryIconName": "sports_soccer",
        "organizerName": "Batuhan Turk",
        "organizerRating": 0,
        "city": "Istanbul",
        "district": "Kadikoy",
        "locationName": "Arena Hali Saha",
        "startDate": "2026-05-25T19:00:00Z",
        "endDate": "2026-05-25T21:00:00Z",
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

### Event Detail

```json
{
  "success": true,
  "message": "Detay getirildi",
  "data": {
    "id": "4b621c63-7b38-42f6-a45e-135f0f9f850e",
    "title": "Aksam Hali Saha",
    "description": "Kadikoy 5v5 mac",
    "category": {
      "id": "6635df52-6ad5-4736-acf6-13f4efcf7d5e",
      "name": "Futbol",
      "slug": "futbol",
      "type": "Sport",
      "iconName": "sports_soccer"
    },
    "organizer": {
      "id": "54f3a208-f1ce-4e70-a8b5-403c7a8457fa",
      "fullName": "Batuhan Turk",
      "email": "batuhan@example.com",
      "phone": "+905555555555",
      "avatarUrl": null,
      "trustScore": 80,
      "rating": 0,
      "joinedEventCount": 0,
      "createdEventCount": 1
    },
    "city": "Istanbul",
    "district": "Kadikoy",
    "locationName": "Arena Hali Saha",
    "latitude": 41.015,
    "longitude": 29.031,
    "startDate": "2026-05-25T19:00:00Z",
    "endDate": "2026-05-25T21:00:00Z",
    "maxParticipants": 10,
    "currentParticipants": 2,
    "pricePerPerson": 250,
    "requiresApproval": true,
    "level": "Intermediate",
    "status": "Published",
    "sportDetails": {
      "matchType": "5v5",
      "missingPlayerCount": 3,
      "skillLevel": "Intermediate",
      "venueId": "22222222-2222-2222-2222-222222222222",
      "venueName": "Arena Hali Saha"
    },
    "participants": [
      {
        "id": "fc6518e6-c5a0-4538-a8e8-b31895da86be",
        "userId": "99999999-9999-9999-9999-999999999999",
        "fullName": "VibeUp Venue Owner",
        "avatarUrl": null,
        "status": "Approved",
        "joinedAt": "2026-05-21T10:00:00Z"
      }
    ]
  }
}
```

### Team Detail

```json
{
  "success": true,
  "message": "Detay getirildi",
  "data": {
    "id": "7f1a64a6-c87d-4727-b722-f9327fdc104c",
    "name": "Moda FC",
    "description": "Hafta sonu futbol takimi",
    "logoUrl": "https://cdn.example.com/team.png",
    "sportType": "Futbol",
    "city": "Istanbul",
    "district": "Kadikoy",
    "captainName": "Batuhan Turk",
    "playerCount": 1,
    "maxPlayerCount": 12,
    "level": "Intermediate",
    "openPositions": "Kaleci, Defans",
    "members": [
      {
        "userId": "54f3a208-f1ce-4e70-a8b5-403c7a8457fa",
        "fullName": "Batuhan Turk",
        "avatarUrl": null,
        "role": "Captain",
        "joinedAt": "2026-05-21T10:00:00Z"
      }
    ],
    "isRecruiting": true
  }
}
```

### Venue Detail

```json
{
  "success": true,
  "message": "Detay getirildi",
  "data": {
    "id": "d64be9c2-aa50-4b6d-abca-1a0f25f89f72",
    "name": "Arena Hali Saha",
    "type": "FootballField",
    "description": "Kapali saha",
    "city": "Istanbul",
    "district": "Kadikoy",
    "address": "Moda Cad. 1",
    "latitude": 41.015,
    "longitude": 29.031,
    "imageUrl": "https://cdn.example.com/venue.jpg",
    "rating": 4.5,
    "pricePerHour": 1200,
    "availableSlots": [
      {
        "id": "44444444-4444-4444-4444-444444444444",
        "startTime": "2026-05-25T18:00:00Z",
        "endTime": "2026-05-25T20:00:00Z",
        "price": 1200,
        "isAvailable": true,
        "isReserved": false
      }
    ]
  }
}
```

### Reservation Response

```json
{
  "success": true,
  "message": "Rezervasyon olusturuldu",
  "data": {
    "id": "edcb9802-d95a-49ef-86d2-27f5487a6d22",
    "venueId": "d64be9c2-aa50-4b6d-abca-1a0f25f89f72",
    "venueName": "Arena Hali Saha",
    "slotId": "44444444-4444-4444-4444-444444444444",
    "startTime": "2026-05-25T18:00:00Z",
    "endTime": "2026-05-25T20:00:00Z",
    "totalAmount": 1200,
    "depositAmount": 240,
    "remainingAmount": 960,
    "status": "PendingPayment",
    "paymentStatus": "Pending"
  }
}
```

### Review Response

```json
{
  "success": true,
  "message": "Yorum olusturuldu",
  "data": {
    "id": "59fd4494-1b3f-4499-8e58-9fa9c5ca65bc",
    "reviewerUserId": "54f3a208-f1ce-4e70-a8b5-403c7a8457fa",
    "reviewerName": "Batuhan Turk",
    "rating": 5,
    "comment": "Gayet iyiydi",
    "createdAt": "2026-05-21T10:00:00Z"
  }
}
```

### Complaint Response

```json
{
  "success": true,
  "message": "Sikayet olusturuldu",
  "data": {
    "id": "f633c45e-1f16-4461-bdd0-77879cc753f2",
    "reason": "Uygunsuz davranis",
    "description": "Etkinlikte sorun yasandi",
    "status": "Open",
    "createdAt": "2026-05-21T10:00:00Z"
  }
}
```

### Notification Page

```json
{
  "success": true,
  "message": "Liste getirildi",
  "data": {
    "items": [
      {
        "id": "e60efc42-d768-459f-a867-fa347acaf21f",
        "title": "Hos geldin",
        "body": "Ilk etkinligini olustur.",
        "type": "Welcome",
        "isRead": false,
        "createdAt": "2026-05-21T10:00:00Z"
      }
    ],
    "page": 1,
    "pageSize": 20,
    "totalCount": 1,
    "totalPages": 1,
    "hasNextPage": false,
    "hasPreviousPage": false
  }
}
```

### Chat Room List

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

### Chat Message Send Response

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

## 9. Retrofit Service Interface Örnekleri

```kotlin
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface AuthApiService {
    @POST("api/auth/register")
    suspend fun register(@Body request: RegisterRequestDto): ApiResponseDto<AuthResponseDto>

    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequestDto): ApiResponseDto<AuthResponseDto>

    @POST("api/auth/refresh-token")
    suspend fun refreshToken(@Body request: RefreshTokenRequestDto): ApiResponseDto<AuthResponseDto>

    @POST("api/auth/logout")
    suspend fun logout(@Body request: RefreshTokenRequestDto): ApiResponseDto<Unit?>

    @GET("api/auth/me")
    suspend fun me(): ApiResponseDto<UserResponseDto>
}

interface ProfileApiService {
    @GET("api/profile/me")
    suspend fun getMyProfile(): ApiResponseDto<UserResponseDto>

    @PUT("api/profile/me")
    suspend fun updateMyProfile(@Body request: UpdateProfileRequestDto): ApiResponseDto<UserResponseDto>

    @GET("api/profile/{userId}")
    suspend fun getProfile(@Path("userId") userId: String): ApiResponseDto<UserResponseDto>
}

interface CategoryApiService {
    @GET("api/categories")
    suspend fun getCategories(): ApiResponseDto<List<CategoryResponseDto>>
}

interface EventApiService {
    @GET("api/events")
    suspend fun getEvents(
        @Query("page") page: Int = 1,
        @Query("pageSize") pageSize: Int = 20,
        @Query("categoryId") categoryId: String? = null,
        @Query("city") city: String? = null,
        @Query("district") district: String? = null,
        @Query("dateFrom") dateFrom: String? = null,
        @Query("dateTo") dateTo: String? = null,
        @Query("onlyAvailable") onlyAvailable: Boolean? = null,
        @Query("search") search: String? = null,
        @Query("level") level: String? = null
    ): ApiResponseDto<PagedResponseDto<EventListItemResponseDto>>

    @GET("api/events/{id}")
    suspend fun getEventDetail(@Path("id") id: String): ApiResponseDto<EventDetailResponseDto>

    @POST("api/events")
    suspend fun createEvent(@Body request: CreateEventRequestDto): ApiResponseDto<EventDetailResponseDto>

    @PUT("api/events/{id}")
    suspend fun updateEvent(@Path("id") id: String, @Body request: UpdateEventRequestDto): ApiResponseDto<EventDetailResponseDto>

    @DELETE("api/events/{id}")
    suspend fun deleteEvent(@Path("id") id: String): ApiResponseDto<Unit?>

    @POST("api/events/{id}/join")
    suspend fun joinEvent(@Path("id") id: String): ApiResponseDto<EventParticipantResponseDto>

    @POST("api/events/{id}/cancel-join")
    suspend fun cancelJoin(@Path("id") id: String): ApiResponseDto<Unit?>

    @POST("api/events/{id}/approve-participant/{participantId}")
    suspend fun approveParticipant(
        @Path("id") id: String,
        @Path("participantId") participantId: String
    ): ApiResponseDto<EventParticipantResponseDto>

    @POST("api/events/{id}/reject-participant/{participantId}")
    suspend fun rejectParticipant(
        @Path("id") id: String,
        @Path("participantId") participantId: String
    ): ApiResponseDto<EventParticipantResponseDto>
}

interface TeamApiService {
    @GET("api/teams")
    suspend fun getTeams(
        @Query("page") page: Int = 1,
        @Query("pageSize") pageSize: Int = 20,
        @Query("sportType") sportType: String? = null,
        @Query("city") city: String? = null,
        @Query("district") district: String? = null,
        @Query("level") level: String? = null,
        @Query("isRecruiting") isRecruiting: Boolean? = null,
        @Query("search") search: String? = null
    ): ApiResponseDto<PagedResponseDto<TeamListItemResponseDto>>

    @GET("api/teams/{id}")
    suspend fun getTeamDetail(@Path("id") id: String): ApiResponseDto<TeamDetailResponseDto>

    @POST("api/teams")
    suspend fun createTeam(@Body request: CreateTeamRequestDto): ApiResponseDto<TeamDetailResponseDto>

    @POST("api/teams/{id}/join-request")
    suspend fun createJoinRequest(
        @Path("id") id: String,
        @Body request: CreateTeamJoinRequestDto
    ): ApiResponseDto<Unit?>

    @POST("api/teams/{id}/approve-member/{requestId}")
    suspend fun approveMember(@Path("id") id: String, @Path("requestId") requestId: String): ApiResponseDto<Unit?>

    @POST("api/teams/{id}/reject-member/{requestId}")
    suspend fun rejectMember(@Path("id") id: String, @Path("requestId") requestId: String): ApiResponseDto<Unit?>
}

interface VenueApiService {
    @GET("api/venues")
    suspend fun getVenues(
        @Query("page") page: Int = 1,
        @Query("pageSize") pageSize: Int = 20,
        @Query("type") type: String? = null,
        @Query("city") city: String? = null,
        @Query("district") district: String? = null,
        @Query("minPrice") minPrice: Double? = null,
        @Query("maxPrice") maxPrice: Double? = null,
        @Query("hasAvailableSlot") hasAvailableSlot: Boolean? = null,
        @Query("search") search: String? = null
    ): ApiResponseDto<PagedResponseDto<VenueListItemResponseDto>>

    @GET("api/venues/{id}")
    suspend fun getVenueDetail(@Path("id") id: String): ApiResponseDto<VenueDetailResponseDto>

    @POST("api/venues")
    suspend fun createVenue(@Body request: CreateVenueRequestDto): ApiResponseDto<VenueDetailResponseDto>

    @PUT("api/venues/{id}")
    suspend fun updateVenue(@Path("id") id: String, @Body request: CreateVenueRequestDto): ApiResponseDto<VenueDetailResponseDto>

    @GET("api/venues/{id}/availability")
    suspend fun getAvailability(
        @Path("id") id: String,
        @Query("date") date: String? = null
    ): ApiResponseDto<List<VenueSlotResponseDto>>

    @POST("api/venues/{id}/slots")
    suspend fun createSlot(
        @Path("id") id: String,
        @Body request: CreateVenueSlotRequestDto
    ): ApiResponseDto<List<VenueSlotResponseDto>>
}

interface ReservationApiService {
    @GET("api/reservations/my")
    suspend fun getMyReservations(
        @Query("page") page: Int = 1,
        @Query("pageSize") pageSize: Int = 20
    ): ApiResponseDto<PagedResponseDto<ReservationResponseDto>>

    @GET("api/reservations/{id}")
    suspend fun getReservationDetail(@Path("id") id: String): ApiResponseDto<ReservationResponseDto>

    @POST("api/reservations")
    suspend fun createReservation(@Body request: CreateReservationRequestDto): ApiResponseDto<ReservationResponseDto>

    @POST("api/reservations/{id}/cancel")
    suspend fun cancelReservation(@Path("id") id: String): ApiResponseDto<ReservationResponseDto>

    @POST("api/reservations/{id}/confirm-fake-payment")
    suspend fun confirmFakePayment(@Path("id") id: String): ApiResponseDto<ReservationResponseDto>
}

interface ReviewApiService {
    @POST("api/reviews")
    suspend fun createReview(@Body request: CreateReviewRequestDto): ApiResponseDto<ReviewResponseDto>

    @GET("api/reviews/user/{userId}")
    suspend fun getUserReviews(@Path("userId") userId: String): ApiResponseDto<List<ReviewResponseDto>>

    @GET("api/reviews/venue/{venueId}")
    suspend fun getVenueReviews(@Path("venueId") venueId: String): ApiResponseDto<List<ReviewResponseDto>>
}

interface ComplaintApiService {
    @POST("api/complaints")
    suspend fun createComplaint(@Body request: CreateComplaintRequestDto): ApiResponseDto<ComplaintResponseDto>
}

interface NotificationApiService {
    @GET("api/notifications/my")
    suspend fun getMyNotifications(
        @Query("page") page: Int = 1,
        @Query("pageSize") pageSize: Int = 20
    ): ApiResponseDto<PagedResponseDto<NotificationResponseDto>>

    @POST("api/notifications/{id}/mark-as-read")
    suspend fun markAsRead(@Path("id") id: String): ApiResponseDto<Unit?>
}

interface ChatApiService {
    @GET("api/chats/my")
    suspend fun getMyChats(): ApiResponseDto<List<ChatRoomListItemResponseDto>>

    @GET("api/chats/{chatRoomId}")
    suspend fun getChatDetail(@Path("chatRoomId") chatRoomId: String): ApiResponseDto<ChatRoomDetailResponseDto>

    @GET("api/chats/{chatRoomId}/messages")
    suspend fun getMessages(
        @Path("chatRoomId") chatRoomId: String,
        @Query("page") page: Int = 1,
        @Query("pageSize") pageSize: Int = 30,
        @Query("beforeMessageId") beforeMessageId: String? = null,
        @Query("beforeDate") beforeDate: String? = null
    ): ApiResponseDto<PagedResponseDto<ChatMessageResponseDto>>

    @POST("api/chats/{chatRoomId}/messages")
    suspend fun sendMessage(
        @Path("chatRoomId") chatRoomId: String,
        @Body request: SendChatMessageRequestDto
    ): ApiResponseDto<ChatMessageResponseDto>

    @POST("api/chats/{chatRoomId}/mark-as-read")
    suspend fun markAsRead(
        @Path("chatRoomId") chatRoomId: String,
        @Body request: MarkChatAsReadRequestDto
    ): ApiResponseDto<Unit?>

    @POST("api/chats/{chatRoomId}/mute")
    suspend fun mute(@Path("chatRoomId") chatRoomId: String): ApiResponseDto<Unit?>

    @POST("api/chats/{chatRoomId}/unmute")
    suspend fun unmute(@Path("chatRoomId") chatRoomId: String): ApiResponseDto<Unit?>

    @DELETE("api/chats/{chatRoomId}/messages/{messageId}")
    suspend fun deleteMessage(
        @Path("chatRoomId") chatRoomId: String,
        @Path("messageId") messageId: String
    ): ApiResponseDto<Unit?>
}
```

## 10. Kotlin DTO Modelleri

```kotlin
data class ApiResponseDto<T>(
    val success: Boolean,
    val message: String,
    val data: T?,
    val errors: List<String>? = null
)

data class PagedResponseDto<T>(
    val items: List<T>,
    val page: Int,
    val pageSize: Int,
    val totalCount: Int,
    val totalPages: Int,
    val hasNextPage: Boolean,
    val hasPreviousPage: Boolean
)

data class RegisterRequestDto(
    val fullName: String,
    val email: String,
    val phone: String,
    val password: String
)

data class LoginRequestDto(
    val emailOrPhone: String,
    val password: String
)

data class RefreshTokenRequestDto(
    val refreshToken: String
)

data class UpdateProfileRequestDto(
    val fullName: String,
    val phone: String,
    val avatarUrl: String?
)

data class CreateEventSportDetailsRequestDto(
    val matchType: String,
    val missingPlayerCount: Int,
    val skillLevel: String,
    val venueId: String?
)

data class CreateEventRequestDto(
    val categoryId: String,
    val title: String,
    val description: String,
    val city: String,
    val district: String,
    val locationName: String,
    val latitude: Double,
    val longitude: Double,
    val startDate: String,
    val endDate: String,
    val maxParticipants: Int,
    val pricePerPerson: Double,
    val requiresApproval: Boolean,
    val level: String,
    val sportDetails: CreateEventSportDetailsRequestDto?
)

data class UpdateEventRequestDto(
    val title: String,
    val description: String,
    val city: String,
    val district: String,
    val locationName: String,
    val latitude: Double,
    val longitude: Double,
    val startDate: String,
    val endDate: String,
    val maxParticipants: Int,
    val pricePerPerson: Double,
    val requiresApproval: Boolean,
    val level: String
)

data class CreateTeamRequestDto(
    val name: String,
    val description: String,
    val logoUrl: String?,
    val sportType: String,
    val city: String,
    val district: String,
    val level: String,
    val maxPlayerCount: Int,
    val openPositions: String
)

data class CreateTeamJoinRequestDto(
    val message: String,
    val preferredPosition: String
)

data class CreateVenueRequestDto(
    val name: String,
    val type: String,
    val description: String,
    val city: String,
    val district: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val imageUrl: String?,
    val pricePerHour: Double
)

data class CreateVenueSlotRequestDto(
    val startTime: String,
    val endTime: String,
    val price: Double
)

data class CreateReservationRequestDto(
    val venueId: String,
    val slotId: String,
    val eventId: String?
)

data class CreateReviewRequestDto(
    val reviewedUserId: String?,
    val venueId: String?,
    val eventId: String?,
    val rating: Int,
    val comment: String
)

data class CreateComplaintRequestDto(
    val targetUserId: String?,
    val eventId: String?,
    val venueId: String?,
    val reason: String,
    val description: String
)

data class SendChatMessageRequestDto(
    val text: String,
    val replyToMessageId: String?
)

data class MarkChatAsReadRequestDto(
    val lastReadMessageId: String
)

data class AuthResponseDto(
    val accessToken: String,
    val refreshToken: String,
    val expiresAt: String,
    val user: UserResponseDto
)

data class UserResponseDto(
    val id: String,
    val fullName: String,
    val email: String,
    val phone: String,
    val avatarUrl: String?,
    val trustScore: Int,
    val rating: Double,
    val joinedEventCount: Int,
    val createdEventCount: Int
)

data class CategoryResponseDto(
    val id: String,
    val name: String,
    val slug: String,
    val type: String,
    val iconName: String
)

data class EventListItemResponseDto(
    val id: String,
    val title: String,
    val categoryName: String,
    val categoryIconName: String,
    val organizerName: String,
    val organizerRating: Double,
    val city: String,
    val district: String,
    val locationName: String,
    val startDate: String,
    val endDate: String,
    val maxParticipants: Int,
    val currentParticipants: Int,
    val remainingParticipantCount: Int,
    val pricePerPerson: Double,
    val requiresApproval: Boolean,
    val level: String,
    val status: String,
    val isJoinedByCurrentUser: Boolean
)

data class EventDetailResponseDto(
    val id: String,
    val title: String,
    val description: String,
    val category: CategoryResponseDto,
    val organizer: UserResponseDto,
    val city: String,
    val district: String,
    val locationName: String,
    val latitude: Double,
    val longitude: Double,
    val startDate: String,
    val endDate: String,
    val maxParticipants: Int,
    val currentParticipants: Int,
    val pricePerPerson: Double,
    val requiresApproval: Boolean,
    val level: String,
    val status: String,
    val sportDetails: SportDetailsResponseDto?,
    val participants: List<EventParticipantResponseDto>
)

data class SportDetailsResponseDto(
    val matchType: String,
    val missingPlayerCount: Int,
    val skillLevel: String,
    val venueId: String?,
    val venueName: String?
)

data class EventParticipantResponseDto(
    val id: String,
    val userId: String,
    val fullName: String,
    val avatarUrl: String?,
    val status: String,
    val joinedAt: String
)

data class TeamMemberResponseDto(
    val userId: String,
    val fullName: String,
    val avatarUrl: String?,
    val role: String,
    val joinedAt: String
)

data class TeamListItemResponseDto(
    val id: String,
    val name: String,
    val sportType: String,
    val city: String,
    val district: String,
    val captainName: String,
    val playerCount: Int,
    val maxPlayerCount: Int,
    val level: String,
    val openPositions: String,
    val logoUrl: String?,
    val isRecruiting: Boolean
)

data class TeamDetailResponseDto(
    val id: String,
    val name: String,
    val description: String,
    val logoUrl: String?,
    val sportType: String,
    val city: String,
    val district: String,
    val captainName: String,
    val playerCount: Int,
    val maxPlayerCount: Int,
    val level: String,
    val openPositions: String,
    val members: List<TeamMemberResponseDto>,
    val isRecruiting: Boolean
)

data class VenueSlotResponseDto(
    val id: String,
    val startTime: String,
    val endTime: String,
    val price: Double,
    val isAvailable: Boolean,
    val isReserved: Boolean
)

data class VenueListItemResponseDto(
    val id: String,
    val name: String,
    val type: String,
    val city: String,
    val district: String,
    val address: String,
    val imageUrl: String?,
    val rating: Double,
    val pricePerHour: Double,
    val hasAvailableSlotToday: Boolean
)

data class VenueDetailResponseDto(
    val id: String,
    val name: String,
    val type: String,
    val description: String,
    val city: String,
    val district: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val imageUrl: String?,
    val rating: Double,
    val pricePerHour: Double,
    val availableSlots: List<VenueSlotResponseDto>
)

data class ReservationResponseDto(
    val id: String,
    val venueId: String,
    val venueName: String,
    val slotId: String,
    val startTime: String,
    val endTime: String,
    val totalAmount: Double,
    val depositAmount: Double,
    val remainingAmount: Double,
    val status: String,
    val paymentStatus: String
)

data class ReviewResponseDto(
    val id: String,
    val reviewerUserId: String,
    val reviewerName: String,
    val rating: Int,
    val comment: String,
    val createdAt: String
)

data class ComplaintResponseDto(
    val id: String,
    val reason: String,
    val description: String,
    val status: String,
    val createdAt: String
)

data class NotificationResponseDto(
    val id: String,
    val title: String,
    val body: String,
    val type: String,
    val isRead: Boolean,
    val createdAt: String
)

data class ChatRoomListItemResponseDto(
    val id: String,
    val type: String,
    val title: String,
    val eventId: String?,
    val teamId: String?,
    val reservationId: String?,
    val lastMessageText: String?,
    val lastMessageAt: String?,
    val unreadCount: Int,
    val isMuted: Boolean,
    val isReadOnly: Boolean,
    val isActive: Boolean
)

data class ChatRoomDetailResponseDto(
    val id: String,
    val type: String,
    val title: String,
    val eventId: String?,
    val teamId: String?,
    val reservationId: String?,
    val isActive: Boolean,
    val isReadOnly: Boolean,
    val canSendMessage: Boolean,
    val members: List<ChatMemberResponseDto>,
    val lastMessageText: String?,
    val lastMessageAt: String?
)

data class ChatMemberResponseDto(
    val id: String,
    val userId: String,
    val fullName: String,
    val avatarUrl: String?,
    val role: String,
    val joinedAt: String,
    val leftAt: String?,
    val canSendMessage: Boolean
)

data class ChatMessageResponseDto(
    val id: String,
    val chatRoomId: String,
    val senderUserId: String?,
    val senderFullName: String?,
    val senderAvatarUrl: String?,
    val type: String,
    val text: String,
    val attachmentUrl: String?,
    val replyToMessageId: String?,
    val isMine: Boolean,
    val isDeleted: Boolean,
    val createdAt: String
)
```

## 11. NetworkResult Sealed Class

```kotlin
sealed class NetworkResult<out T> {
    data class Success<T>(val data: T) : NetworkResult<T>()
    data class Error(
        val message: String,
        val errors: List<String> = emptyList(),
        val code: Int? = null
    ) : NetworkResult<Nothing>()
    object Loading : NetworkResult<Nothing>()
}
```

## 12. Base Repository Call Örneği

```kotlin
suspend fun <T> safeApiCall(
    apiCall: suspend () -> ApiResponseDto<T>
): NetworkResult<T> {
    return try {
        val response = apiCall()
        if (response.success && response.data != null) {
            NetworkResult.Success(response.data)
        } else {
            NetworkResult.Error(
                message = response.message,
                errors = response.errors.orEmpty()
            )
        }
    } catch (e: retrofit2.HttpException) {
        NetworkResult.Error(
            message = e.message ?: "HTTP error",
            code = e.code()
        )
    } catch (e: Exception) {
        NetworkResult.Error(message = e.message ?: "Unknown error")
    }
}
```

## 13. Token Interceptor Örneği

```kotlin
class AuthTokenInterceptor(
    private val tokenProvider: TokenProvider
) : okhttp3.Interceptor {

    override fun intercept(chain: okhttp3.Interceptor.Chain): okhttp3.Response {
        val accessToken = tokenProvider.getAccessToken()
        val request = chain.request().newBuilder().apply {
            addHeader("Accept", "application/json")
            addHeader("Content-Type", "application/json")
            if (!accessToken.isNullOrBlank()) {
                addHeader("Authorization", "Bearer $accessToken")
            }
        }.build()

        return chain.proceed(request)
    }
}

interface TokenProvider {
    fun getAccessToken(): String?
}
```

## 14. OkHttp Authenticator ile Refresh Token Örneği

```kotlin
class TokenAuthenticator(
    private val tokenStorage: TokenStorage,
    private val authApiService: AuthApiService
) : okhttp3.Authenticator {

    override fun authenticate(route: okhttp3.Route?, response: okhttp3.Response): okhttp3.Request? {
        val refreshToken = tokenStorage.getRefreshTokenSync() ?: return null

        val refreshed = runCatching {
            kotlinx.coroutines.runBlocking {
                authApiService.refreshToken(
                    RefreshTokenRequestDto(refreshToken = refreshToken)
                )
            }
        }.getOrNull() ?: return null

        val data = refreshed.data ?: return null
        tokenStorage.saveTokensSync(
            accessToken = data.accessToken,
            refreshToken = data.refreshToken,
            expiresAt = data.expiresAt
        )

        return response.request.newBuilder()
            .header("Authorization", "Bearer ${data.accessToken}")
            .build()
    }
}
```

## 15. DataStore Token Saklama Örneği

```kotlin
import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking

private val Context.dataStore by preferencesDataStore(name = "vibeup_auth")

class TokenStorage(private val context: Context) : TokenProvider {

    private object Keys {
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        val EXPIRES_AT = stringPreferencesKey("expires_at")
    }

    val accessTokenFlow: Flow<String?> = context.dataStore.data.map { it[Keys.ACCESS_TOKEN] }
    val refreshTokenFlow: Flow<String?> = context.dataStore.data.map { it[Keys.REFRESH_TOKEN] }
    val expiresAtFlow: Flow<String?> = context.dataStore.data.map { it[Keys.EXPIRES_AT] }

    suspend fun saveTokens(
        accessToken: String,
        refreshToken: String,
        expiresAt: String
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ACCESS_TOKEN] = accessToken
            prefs[Keys.REFRESH_TOKEN] = refreshToken
            prefs[Keys.EXPIRES_AT] = expiresAt
        }
    }

    suspend fun clearTokens() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.ACCESS_TOKEN)
            prefs.remove(Keys.REFRESH_TOKEN)
            prefs.remove(Keys.EXPIRES_AT)
        }
    }

    override fun getAccessToken(): String? = runBlocking {
        accessTokenFlow.firstOrNull()
    }

    fun getRefreshTokenSync(): String? = runBlocking {
        refreshTokenFlow.firstOrNull()
    }

    fun saveTokensSync(
        accessToken: String,
        refreshToken: String,
        expiresAt: String
    ) = runBlocking {
        saveTokens(accessToken, refreshToken, expiresAt)
    }
}
```

## 15.1 SignalR Chat Bağlantı Örneği

```kotlin
val hubConnection = HubConnectionBuilder.create("${BASE_URL}hubs/chat")
    .withAccessTokenProvider(Single.defer {
        Single.just(tokenStorage.getAccessToken().orEmpty())
    })
    .build()

hubConnection.on(
    "ReceiveMessage",
    { payload: ChatSignalRMessagePayloadDto ->
        // yeni mesaj geldi
    },
    ChatSignalRMessagePayloadDto::class.java
)

hubConnection.on(
    "MessageDeleted",
    { payload: MessageDeletedSignalRPayloadDto ->
        // mesaj silindi
    },
    MessageDeletedSignalRPayloadDto::class.java
)

hubConnection.start().blockingAwait()
hubConnection.send("JoinRoom", chatRoomId)
```

```kotlin
data class ChatSignalRMessagePayloadDto(
    val chatRoomId: String,
    val message: ChatMessageResponseDto
)

data class MessageDeletedSignalRPayloadDto(
    val chatRoomId: String,
    val messageId: String,
    val deletedAt: String
)
```

## 16. Android Repository Kullanım Akışı

Login sonrası:

```kotlin
val result = safeApiCall {
    authApiService.login(
        LoginRequestDto(
            emailOrPhone = "batuhan@example.com",
            password = "Password123!"
        )
    )
}

when (result) {
    is NetworkResult.Success -> {
        tokenStorage.saveTokens(
            accessToken = result.data.accessToken,
            refreshToken = result.data.refreshToken,
            expiresAt = result.data.expiresAt
        )
    }
    is NetworkResult.Error -> {
        // uiState = error
    }
    NetworkResult.Loading -> Unit
}
```

Liste çağrısı:

```kotlin
val eventsResult = safeApiCall {
    eventApiService.getEvents(page = 1, pageSize = 20, city = "Istanbul")
}
```

## 17. Enum Kullanımı

Backend enum alanları JSON'da string döner. Android tarafında doğrudan `String` kullanmak en güvenli yöntemdir.

Örnek değerler:

```text
UserRole: User, VenueOwner, Admin
CategoryType: Sport, Social, Entertainment, Dating, Other
EventLevel: Beginner, Intermediate, Advanced, Competitive, Social
EventStatus: Draft, Published, Cancelled, Completed
VenueType: FootballField, TennisCourt, VolleyballCourt, BasketballCourt, TableTennis, Cafe, Cinema, Other
ReservationStatus: PendingPayment, Confirmed, Cancelled, Completed
PaymentStatus: Pending, Paid, Failed, Refunded
```

## 18. Google AI Studio İçin Kısa Talimat

Bu backend'e bağlanırken:

- Tüm fake repository'leri kaldır
- Retrofit base URL olarak `http://10.0.2.2:8080/` kullan
- Tüm response'ları `ApiResponseDto<T>` wrapper ile parse et
- Liste endpoint'lerinde `PagedResponseDto<T>` kullan
- JWT access token'ı `Authorization: Bearer <token>` header'ında gönder
- `401` durumunda refresh token endpoint'ini çağır
- Token'ları DataStore'da sakla
- Date alanlarını ISO-8601 string olarak taşı
- Null olabilen alanları nullable yap
