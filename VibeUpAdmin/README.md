# VibeUp Admin Panel

React + Vite ile yazılmış VibeUp yönetim panelidir. Backend ve mobil projeden bağımsızdır; tüm kodlar `VibeUpAdmin` klasörü altındadır.

## Özellikler

- Admin login ve oturum saklama
- Access token süresi yaklaşınca refresh token ile yenileme
- Kullanıcı, mekan, etkinlik ve rezervasyon listeleri
- Mekan onaylama/reddetme
- Kullanıcı bloklama
- Dashboard metrikleri
- Responsive masaüstü/tablet/mobil arayüz

## Kurulum

```bash
npm install
```

Gerekirse `.env` oluşturup API adresini değiştirin:

```bash
VITE_API_BASE_URL=http://localhost:5023
```

## Çalıştırma

```bash
npm run dev
```

Paneli çakışmasız çalıştırmak için:

```bash
npm run dev -- --host 0.0.0.0 --port 5180 --strictPort
```

Panel `http://localhost:5180` adresinde açılır.

## Build

```bash
npm run build
```

## Test Admin

Seed bilgisine göre:

```text
admin@vibeup.local / Password123!
```
