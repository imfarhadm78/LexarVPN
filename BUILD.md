# LexarVPN Build Guide

This guide covers setting up CI/CD with GitHub Actions and preparing WireGuard configs for secure embedding.

## Prerequisites

- Python 3.8+ with `cryptography` library
- JDK 17
- GitHub account with repository created

---

## 1. Generate Keystore

If you don't have a keystore yet, create one:

```bash
keytool -genkey -v \
  -keystore lexar-vpn-release.jks \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000 \
  -alias lexar
```

You'll be prompted for:
- Keystore password (remember this!)
- Key password (can be same as keystore)
- Certificate details (name, organization, etc.)

**IMPORTANT:** Never commit the `.jks` file to git!

---

## 2. Configure GitHub Secrets

Go to your repository: **Settings → Secrets and variables → Actions**

Add these secrets:

| Secret Name | Value |
|-------------|-------|
| `KEYSTORE_BASE64` | Base64-encoded keystore file |
| `KEYSTORE_PASSWORD` | Your keystore password |
| `KEY_ALIAS` | Key alias (e.g., `lexar`) |
| `KEY_PASSWORD` | Your key password |
| `CONFIG_ENCRYPTION_PASSWORD` | Password for encrypting WireGuard configs |

### Encode Keystore to Base64

**Windows (PowerShell):**
```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("lexar-vpn-release.jks"))
```

**Linux/Mac:**
```bash
base64 -i lexar-vpn-release.jks
```

Copy the entire output and paste it as the `KEYSTORE_BASE64` secret value.

---

## 3. Encrypt WireGuard Configs

Before pushing to GitHub, encrypt your `.conf` files:

### Install Python Dependencies

```bash
pip install cryptography
```

### Run Encryption Script

```bash
python scripts/encrypt-configs.py --password YOUR_PASSWORD
```

Or set an environment variable:

```bash
export CONFIG_ENCRYPTION_PASSWORD=YOUR_PASSWORD
python scripts/encrypt-configs.py
```

This will:
1. Read `Configwireguard2026-7-7_1-01.conf` and `Configwireguard2026-7-7_1-01 (1).conf`
2. Encrypt them with AES-256-GCM
3. Save encrypted files to `app/src/main/assets/configs/`

**Note:** The encrypted files are in `.gitignore` and won't be committed. The CI pipeline re-encrypts them during build.

---

## 4. Push to GitHub

```bash
git init
git add .
git commit -m "Initial commit"
git remote add origin https://github.com/YOUR_USERNAME/LexarVPN.git
git push -u origin main
```

The workflow will automatically:
- Encrypt configs using your secret password
- Build debug and release APKs
- Upload APKs as build artifacts

---

## 5. Create a Release

To create a GitHub Release with downloadable APK:

```bash
git tag v1.0.0
git push origin v1.0.0
```

This triggers the release job which:
- Downloads the release APK
- Creates a GitHub Release
- Attaches the APK as a downloadable asset

---

## 6. Download APK

### From Actions Tab
1. Go to **Actions** tab
2. Click on the latest workflow run
3. Scroll to **Artifacts** section
4. Download `debug-apk` or `release-apk`

### From Releases Tab
1. Go to **Releases** tab
2. Click on the version you want
3. Download the APK file under **Assets**

---

## 7. Local Development

### Build Without Signing (Debug)

```bash
./gradlew assembleDebug
```

### Build With Signing (Release)

Set environment variables:
```bash
export KEYSTORE_BASE64=$(base64 -i your-keystore.jks)
export KEYSTORE_PASSWORD=your_password
export KEY_ALIAS=your_alias
export KEY_PASSWORD=your_key_password
```

Then:
```bash
./gradlew assembleRelease
```

---

## Troubleshooting

### "No such file: configs/configs.json"
Run the encryption script first:
```bash
python scripts/encrypt-configs.py --password YOUR_PASSWORD
```

### Build Fails with Signing Error
- Verify all 4 signing secrets are set in GitHub
- Check keystore base64 is complete (no line breaks)

### Config Not Appearing in App
- Ensure encrypted files exist in `app/src/main/assets/configs/`
- Check `configs.json` metadata matches your config files

---

## Security Notes

- Raw `.conf` files are in `.gitignore` - never committed
- Keystore files (`.jks`) are in `.gitignore` - never committed
- Config encryption password is only in GitHub Secrets
- Encrypted configs use AES-256-GCM with PBKDF2 key derivation
- Build logs never expose raw config content
