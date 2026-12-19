# APK Build & Release Guide

## 1. Create a Release Keystore (One Time)

Generate a signing key locally and **back it up safely offline**. Losing it prevents seamless in-place updates for existing users.

```bash
keytool -genkeypair -v -keystore jarvis-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias jarvis
```

Never commit `jarvis-release.jks` to Git.

## 2. Configure GitHub Secrets

Encode the keystore (`base64 -w0 jarvis-release.jks`) and add these repository secrets:

- `JARVIS_KEYSTORE_BASE64`
- `JARVIS_KEYSTORE_PASSWORD`
- `JARVIS_KEY_ALIAS`
- `JARVIS_KEY_PASSWORD`

## 3. Publish a Release

Tag a commit with semantic versioning (for example `v0.1.0`) and push:

```bash
git tag v0.1.0
git push origin v0.1.0
```

`.github/workflows/release.yml` runs unit tests, builds the signed APK, generates `SHA256SUMS.txt`, and publishes both assets to GitHub Releases. The official website immediately detects the new stable release and exposes a verified direct download link.
