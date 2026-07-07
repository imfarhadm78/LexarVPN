# Lexar VPN

Professional Android VPN application with WireGuard + AmneziaWG support, featuring glassmorphism UI and encrypted config storage.

## Features

- **Dual VPN Engine**: WireGuard + AmneziaWG (DPI bypass)
- **Encrypted Configs**: AES-256-GCM encryption via NDK/JNI with Android Keystore
- **Glassmorphism UI**: Purple/Violet theme with blur effects
- **QR Code Import**: Scan WireGuard/AmneziaWG configs
- **File Import**: Import .conf files directly
- **Split Tunneling**: Per-app VPN bypass
- **Particle Splash Animation**: Custom animated intro

## Requirements

- Android Studio Hedgehog (2023.1.1) or newer
- JDK 17
- Android SDK 36
- NDK (latest stable)
- CMake 3.22.1+

## Build Instructions

### 1. Install Android Studio

Download and install Android Studio from https://developer.android.com/studio

### 2. Install Required SDK Components

Open Android Studio → Settings → Appearance & Behavior → System Settings → Android SDK:

- **SDK Platforms**: Install Android 16 (API 36)
- **SDK Tools**: Install:
  - Android SDK Build-Tools 36
  - Android SDK Platform-Tools
  - NDK (Side by side) - latest stable
  - CMake - version 3.22.1

### 3. Open Project

1. Open Android Studio
2. Click "Open" or "Open an Existing Project"
3. Navigate to `C:\Users\FARHAD\Desktop\LexarVPN`
4. Click "OK"

### 4. Configure Signing (for Release Build)

1. Generate a keystore:
   ```bash
   keytool -genkey -v -keystore lexar-vpn-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias lexar
   ```

2. In Android Studio: Build → Generate Signed Bundle / APK

3. Select "APK" and click "Next"

4. Click "Create new" to create a new keystore:
   - Key store path: `C:\Users\FARHAD\Desktop\LexarVPN\lexar-vpn-release.jks`
   - Password: (your password)
   - Key alias: `lexar`
   - Key password: (your password)
   - Validity: 10000 days
   - Fill in certificate info

5. Click "OK" → "Next" → "Release" → "Finish"

### 5. Build APK

#### Debug Build
```bash
cd C:\Users\FARHAD\Desktop\LexarVPN
.\gradlew assembleDebug
```

APK output: `app\build\outputs\apk\debug\app-debug.apk`

#### Release Build
```bash
cd C:\Users\FARHAD\Desktop\LexarVPN
.\gradlew assembleRelease
```

APK output: `app\build\outputs\apk\release\app-release.apk`

### 6. Install on Device

```bash
adb install app\build\outputs\apk\debug\app-debug.apk
```

## Project Structure

```
app/src/main/
├── java/com/lexar/vpn/
│   ├── LexarVpnApp.kt          # Application class
│   ├── crypto/                   # Encryption (NDK + Keystore)
│   ├── data/                     # Room DB, Repository
│   ├── di/                       # Hilt DI modules
│   ├── domain/                   # Use cases
│   ├── ui/                       # Compose UI
│   │   ├── addserver/            # QR + Manual import
│   │   ├── components/           # Glass components
│   │   ├── main/                 # Main screen
│   │   ├── servers/              # Server list
│   │   ├── settings/             # Split tunneling
│   │   ├── splash/               # Particle animation
│   │   └── theme/                # Purple/Violet theme
│   └── vpn/                      # VPN core
│       ├── core/                 # Tunnel abstraction
│       ├── wireguard/            # WireGuard engine
│       ├── amneziawg/            # AmneziaWG engine
│       └── service/              # VpnService
├── cpp/                          # Native AES-256-GCM
├── res/                          # Resources
└── AndroidManifest.xml
```

## Configuration

### Built-in Configs

Two placeholder configs are included. To replace them with real configs:

1. Edit `ConfigRepository.kt`
2. Replace `placeholderWireGuard` and `placeholderAmneziaWG` with your actual .conf content
3. Rebuild the app

### AmneziaWG Obfuscation Parameters

The AmneziaWG provider supports these DPI bypass parameters:

- `Jc`, `Jmin`, `Jmax`: Junk packet configuration
- `S1`, `S2`: Junk packet size range
- `H1`, `H2`, `H3`, `H4`: Magic header values

## Security Notes

- Configs are encrypted with AES-256-GCM using NDK
- Keys are stored in Android Keystore (hardware-backed when available)
- ProGuard/R8 obfuscation enabled for release builds
- No sensitive values logged in logcat
- **Note**: This hardens against extraction, not absolute prevention

## Dependencies

- [WireGuard Android](https://www.wireguard.com/) - VPN tunnel library
- [AmneziaWG](https://github.com/amnezia-vpn/amneziawg-android) - DPI bypass
- [Jetpack Compose](https://developer.android.com/jetpack/compose) - UI toolkit
- [Hilt](https://dagger.dev/hilt/) - Dependency injection
- [Room](https://developer.android.com/training/data-storage/room) - Database
- [ML Kit](https://developers.google.com/ml-kit) - Barcode scanning
- [CameraX](https://developer.android.com/media/camera/camerax) - Camera

## License

This project is for educational purposes. Ensure compliance with local VPN regulations.
