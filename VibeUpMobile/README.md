# VibeUp Mobile

Android Jetpack Compose istemcisidir.

## Calistirma

API host ayari `api-host.properties` dosyasindan veya `VIBEUP_API_BASE_URL` ortam degiskeninden okunur.

```powershell
cd VibeUpMobile
.\gradlew.bat testDebugUnitTest assembleDebug
.\gradlew.bat installDebug
```

APK:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Emulator

Android SDK emulator paketi kuruluysa iki cihazli test icin:

```powershell
emulator -avd VibeUp_API35_A -port 5554
emulator -avd VibeUp_API35_B -port 5556
adb devices -l
```

## Dis Yapilandirma

Harita ve push servislerinin gercek cihazda calismasi icin gelistirme makinesinde su dosya ve degerler gerekir:

- `MAPS_API_KEY`
- Firebase `google-services.json`

Bu bilgiler repoya commit edilmez.
