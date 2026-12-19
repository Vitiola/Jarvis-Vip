# Security, Privacy & Configuration Inventory

## Privacy Principles

- Local-first Room storage (`android:allowBackup="false"`).
- HTTPS-only network policy (`cleartextTrafficPermitted="false"`).
- Zero advertising SDKs, zero third-party analytics, zero Accessibility Service abuse.
- Memory engine blocks accidental storage of API keys, passwords, OTPs, and bearer tokens.

## Environment & Configuration Inventory

| Variable | Purpose | Required | Cost | Storage |
| --- | --- | --- | --- | --- |
| `VITE_JARVIS_GITHUB_REPO` | Default `owner/repo` queried by the static website for APK releases | Optional | Free | Static build env / GitHub repo variable |
| `JARVIS_GITHUB_REPO` | Repository slug embedded in Android `BuildConfig` for update checks | Optional | Free | GitHub Actions env |
| `JARVIS_KEYSTORE_BASE64` | Base64-encoded release signing keystore | Required for release APK | Free | GitHub Actions Secret |
| `JARVIS_KEYSTORE_PASSWORD` | Release keystore password | Required for release APK | Free | GitHub Actions Secret |
| `JARVIS_KEY_ALIAS` | Signing key alias | Required for release APK | Free | GitHub Actions Secret |
| `JARVIS_KEY_PASSWORD` | Signing key password | Required for release APK | Free | GitHub Actions Secret |
| User Gemini API Key | Optional cloud AI intelligence inside Android app | Optional | Free quota / optional paid | Android Keystore (`CredentialVault`) |

## External Data Transfers

When optional cloud AI or search is enabled by the user, only the prompt and selected relevant memory snippets leave the device over HTTPS directly to the user-chosen provider. Offline mode transfers zero bytes.
