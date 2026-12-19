package com.jarvis.personalassistant.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.jarvis.personalassistant.JarvisApplication
import com.jarvis.personalassistant.core.ai.AiMessage
import com.jarvis.personalassistant.core.ai.AiRequest
import com.jarvis.personalassistant.core.ai.AiResult
import com.jarvis.personalassistant.core.ai.GeminiApiProvider
import com.jarvis.personalassistant.core.database.ConversationEntity
import com.jarvis.personalassistant.core.database.MessageEntity
import com.jarvis.personalassistant.core.database.OpportunityEntity
import com.jarvis.personalassistant.core.database.StudyItemEntity
import com.jarvis.personalassistant.core.database.TaskEntity
import com.jarvis.personalassistant.core.scheduler.ReminderScheduler
import com.jarvis.personalassistant.core.security.CredentialVault
import com.jarvis.personalassistant.core.voice.JarvisVoiceEngine
import com.jarvis.personalassistant.core.voice.VoiceCallbacks
import com.jarvis.personalassistant.core.voice.WakeWordForegroundService
import com.jarvis.personalassistant.ui.components.AssistantState
import com.jarvis.personalassistant.ui.components.JarvisOrb
import com.jarvis.personalassistant.ui.screens.AboutScreen
import com.jarvis.personalassistant.ui.screens.AiSettingsScreen
import com.jarvis.personalassistant.ui.screens.ConversationsScreen
import com.jarvis.personalassistant.ui.screens.ExamAssistantScreen
import com.jarvis.personalassistant.ui.screens.JarvisCard
import com.jarvis.personalassistant.ui.screens.MemoryScreen
import com.jarvis.personalassistant.ui.screens.NotificationsScreen
import com.jarvis.personalassistant.ui.screens.OpportunitiesScreen
import com.jarvis.personalassistant.ui.screens.PhoneActionsScreen
import com.jarvis.personalassistant.ui.screens.PrivacyPermissionsScreen
import com.jarvis.personalassistant.ui.screens.TasksRemindersScreen
import com.jarvis.personalassistant.ui.theme.JarvisPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID

enum class JarvisDestination(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Rounded.Home),
    ASSISTANT("Assistant", Icons.Rounded.AutoAwesome),
    MEMORY("Memory", Icons.Rounded.Psychology),
    ACTIONS("Actions", Icons.Rounded.Bolt),
    MORE("More", Icons.Rounded.Menu),
    EXAMS("Exams & Study", Icons.Rounded.School),
    CONVERSATIONS("Conversations", Icons.Rounded.Forum),
    NOTIFICATIONS("Notifications", Icons.Rounded.Notifications),
    TASKS("Tasks & Reminders", Icons.Rounded.TaskAlt),
    OPPORTUNITIES("Opportunities", Icons.Rounded.Public),
    AI_SETTINGS("AI Settings", Icons.Rounded.Settings),
    PRIVACY("Privacy & Permissions", Icons.Rounded.Security),
    ABOUT("About JARVIS", Icons.Rounded.Info)
}

private val PRIMARY_TABS = listOf(
    JarvisDestination.HOME,
    JarvisDestination.ASSISTANT,
    JarvisDestination.MEMORY,
    JarvisDestination.ACTIONS,
    JarvisDestination.MORE
)

@Composable
fun JarvisAppShell(
    app: JarvisApplication,
    versionName: String,
    applicationId: String,
    githubRepo: String,
    sharedText: String?,
    onConsumeSharedText: () -> Unit,
    permissionTick: Int,
    onRequestPermission: (String) -> Unit,
    onRequestCorePermissions: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var destination by remember { mutableStateOf(JarvisDestination.HOME) }
    var assistantState by remember { mutableStateOf(AssistantState.IDLE) }
    var statusText by remember { mutableStateOf("") }
    var audioLevel by remember { mutableFloatStateOf(0f) }
    var activeConversationId by remember { mutableStateOf("default-session") }
    var configRevision by remember { mutableStateOf(0) }
    var speakReplies by remember { mutableStateOf(true) }
    var continuousVoiceLoop by remember { mutableStateOf(false) }

    val memories by app.memoryEngine.observeAll().collectAsState(initial = emptyList())
    val conversations by app.database.conversationDao().observeAll().collectAsState(initial = emptyList())
    val messages by app.database.messageDao().observeAll().collectAsState(initial = emptyList())
    val tasks by app.database.taskDao().observeAll().collectAsState(initial = emptyList())
    val notificationLogs by app.database.notificationLogDao().observeRecent().collectAsState(initial = emptyList())
    val opportunities by app.database.opportunityDao().observeAll().collectAsState(initial = emptyList())
    val studyItems by app.database.studyItemDao().observeAll().collectAsState(initial = emptyList())
    val wakeWordRunning by WakeWordForegroundService.isRunning.collectAsState()

    val hasApiKey = remember(configRevision) { !app.vault.getApiKey("gemini").isNullOrBlank() }

    val voiceEngineRef = remember { arrayOfNulls<JarvisVoiceEngine>(1) }
    val continuousRef = remember { mutableStateOf(false) }
    val activeScreenRef = remember { mutableStateOf(JarvisDestination.HOME) }
    continuousRef.value = continuousVoiceLoop
    activeScreenRef.value = destination

    fun sendPrompt(rawText: String, fromVoice: Boolean) {
        val text = rawText.trim()
        if (text.isEmpty()) return

        scope.launch {
            assistantState = AssistantState.THINKING
            statusText = "Checking local memories and preparing response..."
            val now = System.currentTimeMillis()
            app.database.conversationDao().upsert(
                ConversationEntity(
                    id = activeConversationId,
                    title = text.take(40),
                    summary = null,
                    createdAt = now,
                    updatedAt = now
                )
            )
            app.database.messageDao().upsert(
                MessageEntity(
                    id = UUID.randomUUID().toString(),
                    conversationId = activeConversationId,
                    role = "user",
                    content = text,
                    providerId = if (fromVoice) "voice" else "text",
                    createdAt = now
                )
            )

            val recent = app.database.messageDao().getRecent(activeConversationId, 12).reversed()
            val relevantMemories = runCatching {
                app.memoryEngine.search(text, limit = 5).map { "[${it.category}] ${it.content}" }
            }.getOrDefault(emptyList())

            val languageTag = app.vault.getSetting(
                CredentialVault.KEY_LANGUAGE_TAG,
                CredentialVault.DEFAULT_LANGUAGE_TAG
            )
            val request = AiRequest(
                messages = recent.map { AiMessage(role = it.role, content = it.content) },
                relevantMemories = relevantMemories,
                systemPrompt = GeminiApiProvider.DEFAULT_SYSTEM_PROMPT,
                languageTag = languageTag
            )

            val aiResult = if (!app.vault.getApiKey("gemini").isNullOrBlank()) {
                app.geminiProvider.generate(request)
            } else {
                app.offlineProvider.generate(request)
            }

            val (replyText, providerLabel, errorOccurred) = when (aiResult) {
                is AiResult.Success -> Triple(aiResult.text, aiResult.providerId, false)
                is AiResult.RateLimited -> Triple(
                    "Gemini rate limit reached${aiResult.retryAfterSeconds?.let { " (retry in ${it}s)" } ?: ""}. Try again shortly.",
                    "rate-limit",
                    true
                )
                is AiResult.Unavailable -> Triple(aiResult.reason, "offline-local", true)
                is AiResult.Failure -> Triple(aiResult.message, "error", true)
            }

            app.database.messageDao().upsert(
                MessageEntity(
                    id = UUID.randomUUID().toString(),
                    conversationId = activeConversationId,
                    role = "assistant",
                    content = replyText,
                    providerId = providerLabel,
                    createdAt = System.currentTimeMillis()
                )
            )

            statusText = replyText
            if (errorOccurred) {
                assistantState = AssistantState.ERROR
            } else if (speakReplies) {
                assistantState = AssistantState.SPEAKING
                voiceEngineRef[0]?.speak(replyText)
            } else {
                assistantState = AssistantState.IDLE
            }
        }
    }

    val voiceEngine = remember {
        JarvisVoiceEngine(
            context = context,
            callbacks = VoiceCallbacks(
                onListeningStarted = {
                    assistantState = AssistantState.LISTENING
                    statusText = "Listening — speak now..."
                },
                onPartialTranscript = { partial ->
                    statusText = partial
                },
                onFinalTranscript = { finalText ->
                    statusText = finalText
                    sendPrompt(finalText, fromVoice = true)
                },
                onAudioLevel = { level -> audioLevel = level },
                onSpeakingChanged = { speaking ->
                    if (!speaking && assistantState == AssistantState.SPEAKING) {
                        assistantState = AssistantState.IDLE
                        if (continuousRef.value && activeScreenRef.value == JarvisDestination.ASSISTANT) {
                            scope.launch {
                                delay(500)
                                if (continuousRef.value &&
                                    activeScreenRef.value == JarvisDestination.ASSISTANT &&
                                    ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                ) {
                                    voiceEngineRef[0]?.startListening()
                                }
                            }
                        }
                    } else if (speaking) {
                        assistantState = AssistantState.SPEAKING
                    }
                },
                onError = { message ->
                    assistantState = AssistantState.ERROR
                    statusText = message
                }
            )
        ).also { voiceEngineRef[0] = it }
    }

    LaunchedEffect(configRevision) {
        voiceEngine.setLanguage(
            app.vault.getSetting(CredentialVault.KEY_LANGUAGE_TAG, CredentialVault.DEFAULT_LANGUAGE_TAG)
        )
    }

    LaunchedEffect(sharedText) {
        if (!sharedText.isNullOrBlank()) {
            destination = JarvisDestination.ASSISTANT
            sendPrompt("Please help with this shared text:\n$sharedText", fromVoice = false)
            onConsumeSharedText()
        }
    }

    DisposableEffect(Unit) {
        onDispose { voiceEngine.release() }
    }

    fun handleMicTap() {
        when (assistantState) {
            AssistantState.LISTENING -> voiceEngine.stopListening()
            AssistantState.SPEAKING -> {
                voiceEngine.stopSpeaking()
                assistantState = AssistantState.IDLE
                statusText = "Speech stopped."
            }
            AssistantState.THINKING, AssistantState.PROCESSING -> Unit
            AssistantState.IDLE, AssistantState.ERROR -> {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) {
                    statusText = "Microphone permission is required for voice input."
                    onRequestCorePermissions()
                } else {
                    voiceEngine.startListening()
                }
            }
        }
    }

    Scaffold(
        containerColor = JarvisPalette.Obsidian,
        topBar = {
            if (destination !in PRIMARY_TABS) {
                Surface(color = JarvisPalette.Surface, tonalElevation = 0.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { destination = JarvisDestination.MORE }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                        Text(destination.label, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        },
        bottomBar = {
            JarvisBottomBar(
                current = if (destination in PRIMARY_TABS) destination else JarvisDestination.MORE,
                onSelect = { destination = it }
            )
        },
        floatingActionButton = {
            if (destination == JarvisDestination.HOME) {
                FloatingActionButton(
                    onClick = { handleMicTap() },
                    containerColor = when (assistantState) {
                        AssistantState.LISTENING -> JarvisPalette.Sapphire
                        AssistantState.SPEAKING -> JarvisPalette.Rose
                        else -> JarvisPalette.Cobalt
                    },
                    contentColor = JarvisPalette.Platinum,
                    shape = CircleShape,
                    modifier = Modifier.size(62.dp)
                ) {
                    Icon(
                        imageVector = when (assistantState) {
                            AssistantState.SPEAKING, AssistantState.LISTENING -> Icons.Rounded.Stop
                            else -> Icons.Rounded.Mic
                        },
                        contentDescription = when (assistantState) {
                            AssistantState.LISTENING -> "Stop listening"
                            AssistantState.SPEAKING -> "Stop speaking"
                            else -> "Start voice input"
                        }
                    )
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(JarvisPalette.Surface, JarvisPalette.Obsidian, JarvisPalette.Obsidian)
                    )
                )
                .padding(padding)
        ) {
            AnimatedContent(targetState = destination, label = "screenTransition") { tab ->
                when (tab) {
                    JarvisDestination.HOME -> HomeScreen(
                        state = assistantState,
                        audioLevel = audioLevel,
                        statusText = statusText,
                        hasApiKey = hasApiKey,
                        wakeWordRunning = wakeWordRunning,
                        onOpenAssistant = { destination = JarvisDestination.ASSISTANT },
                        onOpenExams = { destination = JarvisDestination.EXAMS },
                        onOpenActions = { destination = JarvisDestination.ACTIONS },
                        onMicTap = { handleMicTap() }
                    )
                    JarvisDestination.ASSISTANT -> LiveAssistantScreen(
                        state = assistantState,
                        statusText = statusText,
                        messages = messages,
                        hasApiKey = hasApiKey,
                        speakReplies = speakReplies,
                        continuousLoop = continuousVoiceLoop,
                        onToggleSpeak = { speakReplies = !speakReplies },
                        onToggleLoop = {
                            continuousVoiceLoop = !continuousVoiceLoop
                            if (!continuousVoiceLoop && assistantState == AssistantState.LISTENING) {
                                voiceEngine.stopListening()
                            }
                        },
                        onMicTap = { handleMicTap() },
                        onStopSpeaking = {
                            continuousVoiceLoop = false
                            voiceEngine.stopSpeaking()
                            assistantState = AssistantState.IDLE
                        },
                        onSendText = { sendPrompt(it, fromVoice = false) },
                        onOpenSettings = { destination = JarvisDestination.AI_SETTINGS }
                    )
                    JarvisDestination.MEMORY -> MemoryScreen(
                        memories = memories,
                        onSaveMemory = { cat, content -> app.memoryEngine.save(cat, content) },
                        onUpdateMemory = { id, cat, content -> app.memoryEngine.update(id, cat, content) },
                        onDeleteMemory = { id -> scope.launch { app.memoryEngine.delete(id) } }
                    )
                    JarvisDestination.ACTIONS -> PhoneActionsScreen(
                        executor = app.actionExecutor,
                        onRequestPermission = onRequestPermission,
                        onCreateTask = { title ->
                            scope.launch {
                                app.database.taskDao().upsert(
                                    TaskEntity(
                                        id = UUID.randomUUID().toString(),
                                        title = title,
                                        notes = "Created from Phone Actions",
                                        dueAt = null,
                                        recurrenceRule = null,
                                        completed = false,
                                        createdAt = System.currentTimeMillis()
                                    )
                                )
                            }
                        }
                    )
                    JarvisDestination.MORE -> MoreMenuScreen(
                        onNavigate = { destination = it }
                    )
                    JarvisDestination.EXAMS -> ExamAssistantScreen(
                        context = context,
                        vault = app.vault,
                        executor = app.actionExecutor,
                        items = studyItems,
                        onAddStudyItem = { kind, title, subject, dueDate, uri, notes ->
                            scope.launch {
                                app.database.studyItemDao().upsert(
                                    StudyItemEntity(
                                        id = UUID.randomUUID().toString(),
                                        kind = kind,
                                        title = title,
                                        subject = subject,
                                        dueDate = dueDate,
                                        uri = uri,
                                        completed = false,
                                        notes = notes,
                                        createdAt = System.currentTimeMillis()
                                    )
                                )
                            }
                        },
                        onToggleComplete = { id, done ->
                            scope.launch { app.database.studyItemDao().setCompleted(id, done) }
                        },
                        onDeleteItem = { id ->
                            scope.launch { app.database.studyItemDao().deleteById(id) }
                        }
                    )
                    JarvisDestination.CONVERSATIONS -> ConversationsScreen(
                        conversations = conversations,
                        messages = messages,
                        onOpenAssistant = { destination = JarvisDestination.ASSISTANT },
                        onClearHistory = {
                            scope.launch {
                                app.database.messageDao().clearAll()
                                app.database.conversationDao().clearAll()
                            }
                        }
                    )
                    JarvisDestination.NOTIFICATIONS -> NotificationsScreen(
                        context = context,
                        executor = app.actionExecutor,
                        vault = app.vault,
                        logs = notificationLogs,
                        permissionTick = permissionTick,
                        onClearLogs = { scope.launch { app.database.notificationLogDao().clearAll() } }
                    )
                    JarvisDestination.TASKS -> TasksRemindersScreen(
                        tasks = tasks,
                        onAddTask = { title, notes, delayMins ->
                            scope.launch {
                                val now = System.currentTimeMillis()
                                val entity = TaskEntity(
                                    id = UUID.randomUUID().toString(),
                                    title = title,
                                    notes = notes,
                                    dueAt = delayMins?.let { now + it * 60_000L },
                                    recurrenceRule = null,
                                    completed = false,
                                    createdAt = now
                                )
                                app.database.taskDao().upsert(entity)
                                if (entity.dueAt != null) {
                                    ReminderScheduler.schedule(context, entity)
                                }
                            }
                        },
                        onToggleComplete = { id, done ->
                            scope.launch {
                                app.database.taskDao().setCompleted(id, done)
                                if (done) ReminderScheduler.cancel(context, id)
                            }
                        },
                        onDeleteTask = { id ->
                            scope.launch {
                                ReminderScheduler.cancel(context, id)
                                app.database.taskDao().deleteById(id)
                            }
                        }
                    )
                    JarvisDestination.OPPORTUNITIES -> OpportunitiesScreen(
                        executor = app.actionExecutor,
                        opportunities = opportunities,
                        onAddOpportunity = { title, category, org, published, deadline, url ->
                            scope.launch {
                                app.database.opportunityDao().upsert(
                                    OpportunityEntity(
                                        id = UUID.randomUUID().toString(),
                                        title = title,
                                        category = category,
                                        organization = org,
                                        publishedDate = published,
                                        deadlineDate = deadline,
                                        sourceUrl = url,
                                        notes = "",
                                        createdAt = System.currentTimeMillis()
                                    )
                                )
                            }
                        },
                        onDeleteOpportunity = { id ->
                            scope.launch { app.database.opportunityDao().deleteById(id) }
                        }
                    )
                    JarvisDestination.AI_SETTINGS -> AiSettingsScreen(
                        context = context,
                        vault = app.vault,
                        executor = app.actionExecutor,
                        versionName = versionName,
                        githubRepo = githubRepo,
                        wakeWordRunning = wakeWordRunning,
                        onLanguageChanged = { voiceEngine.setLanguage(it) },
                        onRequestMicPermission = onRequestCorePermissions,
                        onConfigUpdated = { configRevision += 1 }
                    )
                    JarvisDestination.PRIVACY -> PrivacyPermissionsScreen(
                        context = context,
                        permissionTick = permissionTick,
                        onRequestPermission = onRequestPermission,
                        onOpenNotificationSettings = {
                            app.actionExecutor.execute("settings.open", mapOf("section" to "notifications"), true)
                        },
                        onWipeAllData = {
                            scope.launch {
                                app.memoryEngine.clearAll()
                                app.database.messageDao().clearAll()
                                app.database.conversationDao().clearAll()
                                app.database.taskDao().clearAll()
                                app.database.notificationLogDao().clearAll()
                                app.database.opportunityDao().clearAll()
                                app.database.studyItemDao().clearAll()
                                app.vault.clearAll()
                                configRevision += 1
                                statusText = "All local data removed."
                            }
                        }
                    )
                    JarvisDestination.ABOUT -> AboutScreen(
                        versionName = versionName,
                        applicationId = applicationId,
                        githubRepo = githubRepo,
                        executor = app.actionExecutor
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(
    state: AssistantState,
    audioLevel: Float,
    statusText: String,
    hasApiKey: Boolean,
    wakeWordRunning: Boolean,
    onOpenAssistant: () -> Unit,
    onOpenExams: () -> Unit,
    onOpenActions: () -> Unit,
    onMicTap: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "J.A.R.V.I.S.",
            style = MaterialTheme.typography.titleMedium.copy(
                letterSpacing = 4.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = JarvisPalette.Platinum
        )
        Text(
            text = if (hasApiKey) "Gemini AI Connected" else "Offline Local Mode",
            style = MaterialTheme.typography.bodySmall,
            color = if (hasApiKey) JarvisPalette.Emerald else JarvisPalette.SlateMuted
        )

        Spacer(modifier = Modifier.weight(1f))

        Box(modifier = Modifier.clickable { onMicTap() }) {
            JarvisOrb(state = state, audioLevel = audioLevel, size = 244.dp)
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(state.label, style = MaterialTheme.typography.headlineSmall)
        Text(
            text = if (statusText.isNotBlank()) statusText.take(160) else state.detail,
            style = MaterialTheme.typography.bodyMedium,
            color = JarvisPalette.SlateMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp)
        )

        Spacer(modifier = Modifier.weight(1f))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            QuickTile("Chat", Modifier.weight(1f), onOpenAssistant)
            QuickTile("Study", Modifier.weight(1f), onOpenExams)
            QuickTile("Actions", Modifier.weight(1f), onOpenActions)
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = if (wakeWordRunning) {
                "Foreground voice notification active"
            } else {
                "Tap the orb or mic button to speak (EN / HI / Hinglish)"
            },
            style = MaterialTheme.typography.bodySmall,
            color = JarvisPalette.SlateMuted,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(64.dp))
    }
}

@Composable
private fun QuickTile(label: String, modifier: Modifier, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(JarvisPalette.Surface)
            .border(1.dp, JarvisPalette.Hairline, RoundedCornerShape(10.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 10.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = JarvisPalette.Platinum)
    }
}

@Composable
private fun LiveAssistantScreen(
    state: AssistantState,
    statusText: String,
    messages: List<MessageEntity>,
    hasApiKey: Boolean,
    speakReplies: Boolean,
    continuousLoop: Boolean,
    onToggleSpeak: () -> Unit,
    onToggleLoop: () -> Unit,
    onMicTap: () -> Unit,
    onStopSpeaking: () -> Unit,
    onSendText: (String) -> Unit,
    onOpenSettings: () -> Unit
) {
    var input by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Live Assistant", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = if (hasApiKey) state.label else "Offline mode · Add Gemini key for cloud AI",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (state == AssistantState.ERROR) JarvisPalette.Rose else JarvisPalette.SlateMuted
                )
            }
            Row {
                if (!hasApiKey) {
                    TextButton(onClick = onOpenSettings) { Text("Setup") }
                }
                TextButton(onClick = onToggleLoop) {
                    Text(
                        text = if (continuousLoop) "Loop On" else "Loop Off",
                        color = if (continuousLoop) JarvisPalette.Emerald else JarvisPalette.SlateMuted
                    )
                }
                TextButton(onClick = onToggleSpeak) {
                    Text(if (speakReplies) "TTS On" else "TTS Off")
                }
            }
        }

        if (state == AssistantState.SPEAKING) {
            TextButton(onClick = onStopSpeaking) {
                Text("Interrupt speaking", color = JarvisPalette.Rose)
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    JarvisCard {
                        Text(
                            text = statusText.ifBlank {
                                "Ask JARVIS in English, Hindi, or Hinglish using voice or text below."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = JarvisPalette.SlateMuted
                        )
                    }
                }
            }
            items(messages, key = { it.id }) { msg ->
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = if (msg.role == "assistant") Alignment.CenterStart else Alignment.CenterEnd
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth(0.88f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (msg.role == "assistant") JarvisPalette.Surface else JarvisPalette.SurfaceElevated
                            )
                            .border(1.dp, JarvisPalette.Hairline, RoundedCornerShape(14.dp))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = if (msg.role == "assistant") "JARVIS" else "You",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (msg.role == "assistant") JarvisPalette.Sapphire else JarvisPalette.SlateMuted
                        )
                        Text(
                            text = msg.content,
                            style = MaterialTheme.typography.bodyMedium,
                            color = JarvisPalette.Platinum,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(onClick = onMicTap) {
                Icon(
                    imageVector = if (state == AssistantState.LISTENING) Icons.Rounded.Stop else Icons.Rounded.Mic,
                    contentDescription = "Voice input",
                    tint = if (state == AssistantState.LISTENING) JarvisPalette.Rose else JarvisPalette.Sapphire
                )
            }
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Ask anything...") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = {
                if (input.isNotBlank()) {
                    onSendText(input)
                    input = ""
                }
            }) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send message", tint = JarvisPalette.Sapphire)
            }
        }
    }
}

@Composable
private fun MoreMenuScreen(onNavigate: (JarvisDestination) -> Unit) {
    val entries = listOf(
        JarvisDestination.EXAMS to "CCSHAU exams, syllabus, PYQs, PDFs & revision",
        JarvisDestination.CONVERSATIONS to "Saved local chat sessions",
        JarvisDestination.NOTIFICATIONS to "Opt-in notification listener log",
        JarvisDestination.TASKS to "Room tasks and WorkManager alerts",
        JarvisDestination.OPPORTUNITIES to "Official exams, agri & scholarship portals",
        JarvisDestination.AI_SETTINGS to "Gemini API key, model, voice & updates",
        JarvisDestination.PRIVACY to "Live Android permissions & data wipe",
        JarvisDestination.ABOUT to "Version, ID, repo & cost transparency"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("JARVIS Controls", style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(6.dp))
        }
        items(entries) { (dest, subtitle) ->
            JarvisCard(modifier = Modifier.clickable(role = Role.Button) { onNavigate(dest) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(dest.icon, contentDescription = null, tint = JarvisPalette.Sapphire)
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(dest.label, style = MaterialTheme.typography.titleMedium)
                        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = JarvisPalette.SlateMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun JarvisBottomBar(
    current: JarvisDestination,
    onSelect: (JarvisDestination) -> Unit
) {
    Surface(color = JarvisPalette.Surface, tonalElevation = 0.dp) {
        Column {
            HorizontalDivider(color = JarvisPalette.Hairline)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                PRIMARY_TABS.forEach { dest ->
                    val selected = dest == current
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(role = Role.Tab) { onSelect(dest) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = dest.icon,
                            contentDescription = dest.label,
                            tint = if (selected) JarvisPalette.Sapphire else JarvisPalette.SlateMuted,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = dest.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) JarvisPalette.Sapphire else JarvisPalette.SlateMuted
                        )
                    }
                }
            }
        }
    }
}
