# JARVIS — Zero-Investment Personal AI Companion Ecosystem

JARVIS is a greenfield, local-first personal AI companion for Android paired with a static official APK distribution portal hosted at ₹0 mandatory cost via GitHub Pages and GitHub Releases.

## Repository Layout

- `android/` — Modular Kotlin + Jetpack Compose + Room + Keystore + WorkManager application (`com.jarvis.personalassistant`).
- `src/` — Static React + TypeScript + Vite official distribution portal and release verifier.
- `.github/workflows/` — Automated CI (`android-ci.yml`), signed APK release (`release.yml`), and GitHub Pages deployment (`website-deploy.yml`).
- `docs/` — Architecture, configuration inventory, security policy, privacy policy, and APK release guide.

## Zero-Cost Principle

- **Free Local Core**: Room database with FTS4 search, Android Keystore credential vault, Action Registry, WorkManager reminders, Android SpeechRecognizer/TTS, and offline rule fallback require no API keys and no backend server.
- **Free Quota APIs**: Optional user-configured AI provider (e.g., Gemini API free tier) and public GitHub Releases API for APK distribution/update checks.
- **No Mandatory Paid Services**: No subscriptions, no ads, no analytics SDKs, no paid database or hosting.

## Running the Website Portal Locally

```bash
npm install
npm run lint
npm run build
```

## Building the Android Foundation

Requires JDK 17 and Android SDK Platform 35 (API 35). Open `android/` in Android Studio or generate the Gradle wrapper (`gradle wrapper`) and run:

```bash
cd android
./gradlew testDebugUnitTest assembleDebug
```

## Important Honest Constraints

- Continuous background wake-word listening on Android requires an explicit user-started **foreground service** with a persistent notification (`FOREGROUND_SERVICE_MICROPHONE`). Aggressive OEM battery managers may still pause it; push-to-talk always remains available as a reliable fallback.
- Never commit release keystores (`*.jks`, `*.keystore`) or API keys.
