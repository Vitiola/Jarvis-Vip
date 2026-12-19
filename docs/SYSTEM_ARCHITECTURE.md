# System Architecture

## Core Separation

1. **Android Application (`com.jarvis.personalassistant`)**: Self-contained personal assistant. Never depends on the website being online to open or operate locally.
2. **Official Download Website (`src/`)**: Static distribution and documentation portal. Not a second AI chatbot. Queries GitHub Releases strictly and refuses to show fake download links when no `.apk` asset exists.
3. **GitHub Releases**: Free storage and direct APK asset hosting with SHA-256 verification sums.

## Android Core Layers

- `core/database/JarvisDatabase.kt` — Room local source of truth (`memories`, `memories_fts`, `conversations`, `messages`, `tasks`, `projects`).
- `core/security/CredentialVault.kt` — Hardware-backed Android Keystore AES-256-GCM storage for user-configured API keys.
- `core/memory/MemoryEngine.kt` — Validates, rejects accidental credentials/secrets, sanitizes FTS4 queries, and manages persistent personal memory.
- `core/ai/AiProvider.kt` — Provider-neutral interface with deterministic `OfflineRuleProvider` fallback.
- `core/automation/ActionRegistry.kt` — Central registry enforcing required arguments, runtime Android permissions, and explicit confirmation policies.
- `core/voice/VoiceAndWakeWord.kt` — Supports English (`en-IN`, `en-US`) and Hindi/Hinglish (`hi-IN`) with an explicit `WakeWordForegroundService`.
- `core/update/UpdateChecker.kt` — Semantic version comparison against GitHub Releases. Never silently installs APKs.
