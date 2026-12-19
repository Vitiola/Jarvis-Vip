# Android Release Signing, Backup & Play Console Guide

This guide explains how to sign **JARVIS** (`com.jarvis.personalassistant`) with your own permanent private release key, keep that key safely backed up, understand Google Play Protect warnings honestly, and prepare for Google Play Console testing.

---

## 1. Generate a Permanent Release Keystore (One Time)

You only need to do this **once** for the lifetime of the app. Losing this keystore means future releases cannot update an already-installed copy in place.

### Option A — Free from your Android phone (no laptop needed)
1. Install **Termux** (from F-Droid) or open **GitHub Codespaces** in mobile Chrome on your private workspace.
2. Install OpenJDK 17 if `keytool` is missing:
   - Termux: `pkg install openjdk-17`
   - Codespaces: `keytool` is pre-installed.
3. Generate the keystore:

```bash
keytool -genkeypair -v \
  -keystore jarvis-release.jks \
  -storetype JKS \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000 \
  -alias jarvis
```

Choose strong, unique passwords and save them in a reputable password manager (Bitwarden, Google Password Manager, or KeePass).

### Option B — On a desktop computer
Run the same `keytool` command above in your terminal.

**Never commit `jarvis-release.jks` to GitHub, paste it in chat, or email it to yourself in plaintext.**

---

## 2. Back Up Your Keystore Safely Offline

Store at least **two** encrypted copies outside the device that generated it:
- Copy 1: Encrypted USB drive or SD card kept in a safe place.
- Copy 2: Password manager attachment or an encrypted archive (`7z` / `age` / `gpg`) stored in your private cloud backup.
- Also save the **SHA-256 certificate fingerprint** so you can verify future APKs belong to you:

```bash
keytool -list -v -keystore jarvis-release.jks -alias jarvis
```

After uploading the base64 copy to GitHub Secrets (Step 3), delete temporary unencrypted copies from shared downloads or Codespaces.

---

## 3. Add GitHub Actions Repository Secrets

Convert the keystore to a single-line base64 string:

```bash
base64 -w0 jarvis-release.jks
```

(On macOS: `base64 -i jarvis-release.jks | tr -d '\n'`)

Open `Vitiola/Jarvis-Vip` → **Settings → Secrets and variables → Actions → New repository secret** and add all four:

- `JARVIS_KEYSTORE_BASE64` — exact single-line base64 output
- `JARVIS_KEYSTORE_PASSWORD` — keystore password you chose
- `JARVIS_KEY_ALIAS` — `jarvis` (or the alias you chose)
- `JARVIS_KEY_PASSWORD` — key password you chose

---

## 4. Build, Verify & Publish a Signed Release

Either push a semantic version tag (`v0.1.0`) **or** run it manually from your phone:
1. Open `Vitiola/Jarvis-Vip` → **Actions → Release APK → Run workflow**.
2. Enter the tag (for example `v0.1.0`) and tap **Run workflow**.

The workflow automatically:
1. Refuses to run if any of the 4 signing secrets are missing.
2. Runs unit tests (`testDebugUnitTest`).
3. Builds both the **signed release APK** (`assembleRelease`, minified & non-debuggable) and the **Play Console App Bundle** (`bundleRelease`, `.aab`).
4. Verifies the APK signature with `apksigner verify --verbose --print-certs`.
5. Verifies package name `com.jarvis.personalassistant`, `minSdkVersion`, `targetSdkVersion`, permissions, and confirms `application-debuggable` is absent using `aapt2 dump badging`.
6. Verifies the `.aab` signature with `jarsigner -verify -strict`.
7. Generates `SHA256SUMS.txt` covering both files and publishes them to GitHub Releases.
8. Deletes the decoded temporary keystore inside an `if: always()` cleanup step.

---

## 5. About Google Play Protect (Honest Guidance)

Never disable Google Play Protect or try to bypass Android security warnings.

Why Play Protect can warn about sideloaded personal APKs:
- Newly built APKs signed with a brand-new key have **zero global install reputation** until distributed broadly or through Google Play.
- Debug-signed APKs (like `v0.1.0-test`) are intentionally treated with extra caution by Android.
- Apps requesting sensitive capabilities (`RECORD_AUDIO`, `CAMERA` torch, `FOREGROUND_SERVICE_MICROPHONE`, optional `NotificationListenerService`) receive closer review when installed outside the Play Store.

Legitimate ways to improve trustworthiness:
- Always install your **release-signed** APK rather than debug test builds.
- Keep permissions minimal (`READ_CONTACTS` has been removed; cleartext HTTP is disabled; cloud backup/device transfer is excluded for private data).
- If you want independent review, submit your verified `.aab` to **Google Play Console** (Internal or Closed Testing first). Do not assume Play Protect clearance unless independently verified on your phone or in Play Console.

---

## 6. Google Play Console Testing Checklist

Before uploading `JARVIS-vX.Y.Z.aab` to Play Console:
- Enable **Play App Signing** and upload your `.aab` signed with your permanent upload key.
- Complete the **Data Safety** form (local Room database, optional user-supplied Gemini API key sent directly to Google Gemini over HTTPS, zero ads, zero third-party trackers, zero background telemetry).
- Provide a **Foreground Service declaration** for `microphone` (`WakeWordForegroundService`) explaining that it starts only after explicit user tap and displays a persistent notification with a Stop button.
- Provide a **Privacy Policy URL** hosted via GitHub Pages.
- Verify sensitive permissions are only triggered on user action (`RECORD_AUDIO`, `POST_NOTIFICATIONS`, `CAMERA`, optional `NotificationListenerService`).
- Note: Google Play Developer registration requires a one-time fee (currently USD $25), so personal sideloading via your signed GitHub Release remains the ₹0 option.
