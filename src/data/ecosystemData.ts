export type CostTier = 'all' | 'free-local' | 'free-api' | 'optional-paid';

export interface CapabilityItem {
  id: string;
  name: string;
  subsystem: string;
  tier: Exclude<CostTier, 'all'>;
  summary: string;
  constraint: string;
}

export interface AndroidModuleSpec {
  id: string;
  path: string;
  title: string;
  layer: string;
  description: string;
  dependencies: string[];
  codeExcerpt: string;
}

export interface EnvVarSpec {
  name: string;
  purpose: string;
  requirement: 'Required for release' | 'Optional';
  cost: 'Free' | 'Free quota / optional paid';
  whereToObtain: string;
  storage: string;
  validation: string;
}

export interface PhaseItem {
  number: string;
  title: string;
  status: 'Foundation written' | 'Contract defined' | 'Requires Android SDK';
  notes: string;
}

export interface PermissionSpec {
  permission: string;
  purpose: string;
  runtime: boolean;
  optional: boolean;
}

export interface ActionSpec {
  id: string;
  description: string;
  confirmation: 'Always ask' | 'Automatic';
  permissions: string;
}

export const PORTAL_IMAGES = {
  heroDevice: '/src/assets/images/jarvis_hero_device_1797668641913.jpg',
  privacyCore: '/src/assets/images/jarvis_privacy_architecture_1797668641907.jpg',
  voiceCapsule: '/src/assets/images/jarvis_voice_acoustics_1797668640375.jpg',
} as const;

export const MIN_ANDROID_REQUIREMENTS = [
  { label: 'Minimum Android version', value: 'Android 8.0 Oreo (API 26)' },
  { label: 'Target SDK', value: 'Android 15 (API 35)' },
  { label: 'Package identifier', value: 'com.jarvis.personalassistant' },
  { label: 'Primary storage', value: 'On-device Room SQLite + FTS4' },
  { label: 'Distribution channel', value: 'Signed APK via GitHub Releases' },
  { label: 'Mandatory recurring cost', value: '₹0 (zero-investment architecture)' },
] as const;

export const CAPABILITY_ITEMS: CapabilityItem[] = [
  {
    id: 'memory-fts',
    name: 'Persistent memory and FTS4 search',
    subsystem: 'Memory engine',
    tier: 'free-local',
    summary: 'Stores personal facts, routines, goals, and project notes locally across restarts and provider switches.',
    constraint: 'Blocks accidental passwords, API keys, and OTP strings from ordinary memory tables.',
  },
  {
    id: 'vault-keystore',
    name: 'Hardware-backed credential vault',
    subsystem: 'Security',
    tier: 'free-local',
    summary: 'Encrypts optional user-supplied API keys with AES-256-GCM inside Android Keystore.',
    constraint: 'Excluded from cloud backups via allowBackup="false".',
  },
  {
    id: 'action-registry',
    name: 'Permission-checked Android actions',
    subsystem: 'Automation engine',
    tier: 'free-local',
    summary: 'Launches apps, prepares SMS drafts, opens the dialer, toggles flashlight, and saves tasks.',
    constraint: 'Never uses Accessibility Services to silently control the phone; asks before sensitive intents.',
  },
  {
    id: 'voice-android',
    name: 'Speech recognition and synthesis',
    subsystem: 'Voice engine',
    tier: 'free-local',
    summary: 'Supports English (en-IN, en-US), Hindi (hi-IN), and Hinglish via native Android speech APIs.',
    constraint: 'Continuous wake-word requires an explicit foreground service notification.',
  },
  {
    id: 'tasks-workmanager',
    name: 'Tasks, reminders, and boot rescheduling',
    subsystem: 'Organisation engine',
    tier: 'free-local',
    summary: 'Local Room persistence with WorkManager jobs and BOOT_COMPLETED / TIMEZONE_CHANGED receivers.',
    constraint: 'Exact alarms may require user permission on Android 12+.',
  },
  {
    id: 'offline-fallback',
    name: 'Deterministic offline assistant mode',
    subsystem: 'Intelligence engine',
    tier: 'free-local',
    summary: 'Answers with local memory hits and honest status messages whenever offline or without API keys.',
    constraint: 'Does not pretend to perform cloud reasoning when disconnected.',
  },
  {
    id: 'gemini-api',
    name: 'Gemini API provider adapter',
    subsystem: 'Intelligence engine',
    tier: 'free-api',
    summary: 'User-configured natural-language reasoning, tool selection, and summarization behind AiProvider.',
    constraint: 'Subject to Google AI Studio free-tier rate limits and daily quotas.',
  },
  {
    id: 'github-releases',
    name: 'GitHub Releases APK and update check',
    subsystem: 'Distribution',
    tier: 'free-api',
    summary: 'Static portal and Android UpdateChecker query public GitHub Releases JSON and SHA-256 sums.',
    constraint: 'Unauthenticated API requests are rate-limited to 60 requests/hour per IP.',
  },
  {
    id: 'pages-hosting',
    name: 'GitHub Pages / Cloudflare Pages',
    subsystem: 'Distribution',
    tier: 'free-api',
    summary: 'Zero-cost static website hosting over HTTPS on a free subdomain with automated CI deploys.',
    constraint: 'No server-side secrets allowed in static bundles.',
  },
  {
    id: 'high-volume-llm',
    name: 'Higher-quota cloud AI or web search',
    subsystem: 'Research engine',
    tier: 'optional-paid',
    summary: 'Optional external search, news, or higher-throughput model providers configured only by the user.',
    constraint: 'Never required for installation, memory, voice, or offline operation.',
  },
];

export const ANDROID_MODULES: AndroidModuleSpec[] = [
  {
    id: 'database',
    path: 'android/app/src/main/java/com/jarvis/personalassistant/core/database/JarvisDatabase.kt',
    title: 'Local Room database and FTS4 index',
    layer: 'Persistence',
    description: 'Defines MemoryEntity, MemoryFtsEntity, ConversationEntity, MessageEntity, TaskEntity, and ProjectEntity as the offline source of truth.',
    dependencies: ['androidx.room:room-runtime', 'androidx.room:room-ktx', 'ksp room-compiler'],
    codeExcerpt: `@Database(
  entities = [MemoryEntity::class, MemoryFtsEntity::class, ConversationEntity::class,
              MessageEntity::class, TaskEntity::class, ProjectEntity::class],
  version = 1,
  exportSchema = true
)
abstract class JarvisDatabase : RoomDatabase()`,
  },
  {
    id: 'security',
    path: 'android/app/src/main/java/com/jarvis/personalassistant/core/security/CredentialVault.kt',
    title: 'Android Keystore credential vault',
    layer: 'Security',
    description: 'Stores optional API keys encrypted via MasterKey AES-256-GCM and EncryptedSharedPreferences. Keeps secrets out of Room and backups.',
    dependencies: ['androidx.security:security-crypto'],
    codeExcerpt: `val masterKey = MasterKey.Builder(context.applicationContext)
  .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
  .build()`,
  },
  {
    id: 'memory',
    path: 'android/app/src/main/java/com/jarvis/personalassistant/core/memory/MemoryEngine.kt',
    title: 'Memory validator and search engine',
    layer: 'Memory',
    description: 'Blocks accidental passwords, OTPs, and API keys before persistence. Sanitizes user queries for safe SQLite FTS4 prefix matching.',
    dependencies: ['MemoryDao', 'java.util.UUID'],
    codeExcerpt: `if (MemoryValidator.containsSensitiveSecret(trimmed)) {
  return MemoryWriteResult.Rejected(
    "Potential credential detected. Use CredentialVault instead."
  )
}`,
  },
  {
    id: 'ai',
    path: 'android/app/src/main/java/com/jarvis/personalassistant/core/ai/AiProvider.kt',
    title: 'Provider-neutral intelligence contract',
    layer: 'Intelligence',
    description: 'Decouples conversation management from any specific AI vendor SDK. Includes deterministic OfflineRuleProvider fallback.',
    dependencies: ['Kotlin Coroutines'],
    codeExcerpt: `interface AiProvider {
  val providerId: String
  val requiresNetwork: Boolean
  val supportsStreaming: Boolean
  suspend fun generate(request: AiRequest): AiResult
}`,
  },
  {
    id: 'automation',
    path: 'android/app/src/main/java/com/jarvis/personalassistant/core/automation/ActionRegistry.kt',
    title: 'Central Android Action Registry',
    layer: 'Automation',
    description: 'Enforces required parameters, granted runtime permissions, and explicit user confirmation policies before any phone action executes.',
    dependencies: ['Android Intent APIs'],
    codeExcerpt: `if (def.confirmationPolicy == ConfirmationPolicy.ALWAYS_ASK && !userConfirmed) {
  return ActionResult.ConfirmationRequired(
    actionId = def.id,
    prompt = "Confirm before executing: \${def.description}"
  )
}`,
  },
  {
    id: 'voice',
    path: 'android/app/src/main/java/com/jarvis/personalassistant/core/voice/VoiceAndWakeWord.kt',
    title: 'Voice and transparent wake-word service',
    layer: 'Voice',
    description: 'Supports en-IN, hi-IN, and en-US locales. Optional wake-word runs only inside a user-started foreground service with an ongoing notification.',
    dependencies: ['Android Service API', 'NotificationChannel'],
    codeExcerpt: `enum class SupportedLanguage(val localeTag: String) {
  ENGLISH_INDIA("en-IN"),
  HINDI("hi-IN"),
  ENGLISH_US("en-US")
}`,
  },
  {
    id: 'update',
    path: 'android/app/src/main/java/com/jarvis/personalassistant/core/update/UpdateChecker.kt',
    title: 'Semantic version update comparator',
    layer: 'Updates',
    description: 'Compares installed versionName against latest stable GitHub Release tags. Never silently installs APKs without user approval.',
    dependencies: ['Pure Kotlin (unit-tested)'],
    codeExcerpt: `fun isNewer(current: String, candidate: String): Boolean =
  compare(current, candidate) < 0`,
  },
];

export const MEMORY_CATEGORIES = [
  'Personal information',
  'Preferences',
  'Education',
  'Career',
  'Family and relationships',
  'Projects',
  'Daily routines',
  'Goals',
  'Important dates',
  'Decisions',
  'Tasks',
  'User instructions',
] as const;

export const ACTION_SPECS: ActionSpec[] = [
  { id: 'app.open', description: 'Launch an installed Android application', confirmation: 'Automatic', permissions: 'None' },
  { id: 'phone.dial', description: 'Open dialer with a prepared phone number', confirmation: 'Always ask', permissions: 'None (intent)' },
  { id: 'message.draft_sms', description: 'Open SMS composer with drafted message', confirmation: 'Always ask', permissions: 'None (intent)' },
  { id: 'device.flashlight', description: 'Toggle device camera torch', confirmation: 'Automatic', permissions: 'CAMERA (runtime)' },
  { id: 'org.create_task', description: 'Save a local task in Room database', confirmation: 'Automatic', permissions: 'None' },
];

export const PERMISSION_SPECS: PermissionSpec[] = [
  { permission: 'RECORD_AUDIO', purpose: 'Voice commands, Hindi/English/Hinglish dictation, and optional wake-word service.', runtime: true, optional: true },
  { permission: 'FOREGROUND_SERVICE_MICROPHONE', purpose: 'Explicit user-enabled background wake-word listening with a persistent notification.', runtime: false, optional: true },
  { permission: 'POST_NOTIFICATIONS', purpose: 'Reminders, daily briefings, and foreground listener notification on Android 13+.', runtime: true, optional: true },
  { permission: 'RECEIVE_BOOT_COMPLETED', purpose: 'Re-schedule local reminders after device restart or timezone change.', runtime: false, optional: false },
  { permission: 'READ_CONTACTS / CALL_PHONE', purpose: 'Optional contact lookup and confirmation-gated call initiation.', runtime: true, optional: true },
  { permission: 'CAMERA', purpose: 'Optional flashlight toggle action only.', runtime: true, optional: true },
];

export const ENV_VAR_SPECS: EnvVarSpec[] = [
  {
    name: 'VITE_JARVIS_GITHUB_REPO',
    purpose: 'Default owner/repo queried by the website to display latest stable APK releases.',
    requirement: 'Optional',
    cost: 'Free',
    whereToObtain: 'Your GitHub repository slug',
    storage: 'Static build env / GitHub repo variable',
    validation: 'Matches ^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$',
  },
  {
    name: 'JARVIS_GITHUB_REPO',
    purpose: 'Repository slug injected into Android BuildConfig for release update checks.',
    requirement: 'Optional',
    cost: 'Free',
    whereToObtain: 'Set automatically from github.repository in Actions',
    storage: 'GitHub Actions environment',
    validation: 'Non-empty owner/repo string',
  },
  {
    name: 'JARVIS_KEYSTORE_BASE64',
    purpose: 'Base64-encoded release signing keystore used exclusively in CI release builds.',
    requirement: 'Required for release',
    cost: 'Free',
    whereToObtain: 'Local keytool -genkeypair + base64',
    storage: 'GitHub Actions encrypted Secret',
    validation: 'Decoded cleanly to JKS file in CI',
  },
  {
    name: 'JARVIS_KEYSTORE_PASSWORD',
    purpose: 'Password unlocking the release signing keystore during APK assembly.',
    requirement: 'Required for release',
    cost: 'Free',
    whereToObtain: 'Chosen during keytool creation',
    storage: 'GitHub Actions encrypted Secret',
    validation: 'Verified by Gradle signingConfigs.release',
  },
  {
    name: 'JARVIS_KEY_ALIAS',
    purpose: 'Alias identifying the production signing key inside the keystore.',
    requirement: 'Required for release',
    cost: 'Free',
    whereToObtain: 'Chosen during keytool -alias',
    storage: 'GitHub Actions encrypted Secret',
    validation: 'Present in keystore certificate table',
  },
  {
    name: 'JARVIS_KEY_PASSWORD',
    purpose: 'Key-specific password for signing the Android release APK.',
    requirement: 'Required for release',
    cost: 'Free',
    whereToObtain: 'Chosen during keytool creation',
    storage: 'GitHub Actions encrypted Secret',
    validation: 'Verified by Gradle release task',
  },
  {
    name: 'GEMINI_API_KEY',
    purpose: 'Optional cloud intelligence key configured inside the Android app (never stored in web bundles).',
    requirement: 'Optional',
    cost: 'Free quota / optional paid',
    whereToObtain: 'Google AI Studio API key dashboard',
    storage: 'On-device Android Keystore (CredentialVault)',
    validation: 'In-app connection check before saving active',
  },
];

export const IMPLEMENTATION_PHASES: PhaseItem[] = [
  { number: '01', title: 'Project initialization and architecture', status: 'Foundation written', notes: 'Greenfield layout separating android/, src/, docs/, and .github/workflows/.' },
  { number: '02', title: 'Android foundation and local database', status: 'Foundation written', notes: 'Gradle catalog, Room schema, FTS4 index, and Manifest privacy defaults created.' },
  { number: '03', title: 'AI provider abstraction and conversation engine', status: 'Contract defined', notes: 'Provider-neutral AiProvider interface and OfflineRuleProvider fallback implemented.' },
  { number: '04', title: 'Voice recognition and wake-word service', status: 'Contract defined', notes: 'en-IN/hi-IN/en-US enums and transparent WakeWordForegroundService defined.' },
  { number: '05', title: 'Persistent memory engine', status: 'Foundation written', notes: 'MemoryEngine with secret rejection, FTS4 sanitization, and 12 categories.' },
  { number: '06', title: 'Context-aware intelligence and project records', status: 'Contract defined', notes: 'ProjectEntity schema and memory-injection AiRequest contract established.' },
  { number: '07', title: 'Android automation and action registry', status: 'Foundation written', notes: 'ActionRegistry validates params, runtime permissions, and confirmation policies.' },
  { number: '08', title: 'Tasks, reminders, and boot rescheduling', status: 'Contract defined', notes: 'TaskEntity, TaskDao, and BootRescheduleReceiver wired.' },
  { number: '09', title: 'Research and opportunity intelligence', status: 'Contract defined', notes: 'Strictly separated into optional quota/rate-limited adapters.' },
  { number: '10', title: 'Security, privacy, and failure handling', status: 'Foundation written', notes: 'CredentialVault (Keystore), HTTPS-only config, allowBackup=false.' },
  { number: '11', title: 'Official download website', status: 'Foundation written', notes: 'Live static portal with real GitHub Releases resolver and zero fake APK links.' },
  { number: '12', title: 'APK build and GitHub release automation', status: 'Requires Android SDK', notes: 'CI/release workflows ready; requires local Gradle wrapper and signing secrets.' },
  { number: '13', title: 'Update checking protocol', status: 'Foundation written', notes: 'SemverComparator unit-tested in both Kotlin and TypeScript.' },
  { number: '14', title: 'End-to-end device audit and signing', status: 'Requires Android SDK', notes: 'Final signed APK publication happens after tagging v* with CI secrets.' },
];

export const INSTALL_STEPS = [
  {
    step: '01',
    title: 'Verify a published stable release exists',
    detail: 'Confirm this portal shows a signed .apk asset directly from GitHub Releases along with a SHA-256 checksum file. Never install unverified mirrors.',
  },
  {
    step: '02',
    title: 'Download the APK in your Android browser',
    detail: 'Tap the direct GitHub Releases link on an Android 8.0+ device. Wait until the download completes cleanly before opening the file.',
  },
  {
    step: '03',
    title: 'Allow browser installation once when prompted',
    detail: 'Android protects you by blocking unknown sources by default. Open Settings when prompted and toggle "Allow from this source" only for your browser.',
  },
  {
    step: '04',
    title: 'Install and review permissions inside JARVIS',
    detail: 'Tap Install. Microphone, notifications, contacts, and camera are optional and requested only when you enable the matching feature.',
  },
] as const;

export const KNOWN_LIMITATIONS = [
  'Background wake-word detection is restricted on newer Android releases and OEM battery savers (MIUI, One UI, ColorOS). Push-to-talk always works as an alternative.',
  'No signed APK binary is compiled inside this web sandbox because Android SDK 35 and the private release keystore belong on your local machine or GitHub Actions secrets.',
  'Unauthenticated GitHub Releases API requests are capped at 60 requests per hour per IP address by GitHub.',
  'Optional cloud AI features depend on third-party API availability and free-tier quotas; local memory and offline mode remain usable regardless.',
] as const;
