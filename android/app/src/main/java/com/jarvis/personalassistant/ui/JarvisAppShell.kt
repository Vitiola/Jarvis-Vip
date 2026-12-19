package com.jarvis.personalassistant.ui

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jarvis.personalassistant.core.automation.ActionDefinition
import com.jarvis.personalassistant.ui.components.AssistantState
import com.jarvis.personalassistant.ui.components.JarvisOrb
import com.jarvis.personalassistant.ui.theme.JarvisPalette

enum class JarvisDestination(val label: String) {
    HOME("Home"),
    CONVERSATIONS("Memory"),
    ACTIONS("Actions"),
    REMINDERS("Reminders"),
    SETTINGS("Settings")
}

data class ConversationLine(val isAssistant: Boolean, val text: String, val timestamp: String)

@Composable
fun JarvisAppShell(
    versionName: String,
    registeredActions: List<ActionDefinition>,
    hasConfiguredProvider: Boolean,
    wakeWordRunning: Boolean = false
) {
    var destination by remember { mutableStateOf(JarvisDestination.HOME) }
    var assistantState by remember { mutableStateOf(AssistantState.IDLE) }
    var transcript by remember { mutableStateOf("") }
    var conversationLines by remember {
        mutableStateOf(
            listOf(
                ConversationLine(
                    isAssistant = true,
                    text = "Local core initialized. Tap the microphone to begin a voice session in English, Hindi, or Hinglish.",
                    timestamp = "Ready"
                )
            )
        )
    }

    Scaffold(
        containerColor = JarvisPalette.Obsidian,
        bottomBar = {
            MinimalBottomBar(
                current = destination,
                onSelect = { destination = it }
            )
        },
        floatingActionButton = {
            if (destination == JarvisDestination.HOME) {
                FloatingActionButton(
                    onClick = {
                        when (assistantState) {
                            AssistantState.IDLE, AssistantState.ERROR -> {
                                assistantState = AssistantState.LISTENING
                                transcript = "Listening for speech input..."
                            }
                            AssistantState.LISTENING -> {
                                assistantState = AssistantState.THINKING
                                transcript = "Checking local Room memory..."
                            }
                            AssistantState.THINKING -> {
                                assistantState = AssistantState.SPEAKING
                                transcript = "Offline fallback ready — configure a provider key in Settings for cloud reasoning."
                            }
                            AssistantState.SPEAKING, AssistantState.PROCESSING -> {
                                // Immediate user interruption returns cleanly to Idle
                                assistantState = AssistantState.IDLE
                                transcript = ""
                            }
                        }
                    },
                    containerColor = if (assistantState == AssistantState.SPEAKING) {
                        JarvisPalette.SurfaceElevated
                    } else {
                        JarvisPalette.Cobalt
                    },
                    contentColor = JarvisPalette.Platinum,
                    shape = CircleShape,
                    modifier = Modifier
                        .size(60.dp)
                        .semantics {
                            contentDescription = when (assistantState) {
                                AssistantState.LISTENING -> "Stop listening"
                                AssistantState.SPEAKING -> "Interrupt assistant speech"
                                else -> "Start voice interaction"
                            }
                        }
                ) {
                    Text(
                        text = when (assistantState) {
                            AssistantState.SPEAKING -> "Stop"
                            AssistantState.LISTENING -> "Done"
                            else -> "Mic"
                        },
                        style = MaterialTheme.typography.labelMedium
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
                        colors = listOf(
                            JarvisPalette.Surface,
                            JarvisPalette.Obsidian,
                            JarvisPalette.Obsidian
                        )
                    )
                )
                .padding(padding)
        ) {
            AnimatedContent(targetState = destination, label = "destinationSwitch") { tab ->
                when (tab) {
                    JarvisDestination.HOME -> HomeOrbScreen(
                        state = assistantState,
                        transcript = transcript,
                        wakeWordRunning = wakeWordRunning,
                        onSelectState = { assistantState = it }
                    )
                    JarvisDestination.CONVERSATIONS -> ConversationsMemoryScreen(
                        lines = conversationLines,
                        onClearTranscript = {
                            conversationLines = conversationLines.take(1)
                        }
                    )
                    JarvisDestination.ACTIONS -> ActionsScreen(actions = registeredActions)
                    JarvisDestination.REMINDERS -> RemindersScreen()
                    JarvisDestination.SETTINGS -> SettingsPermissionsScreen(
                        versionName = versionName,
                        hasConfiguredProvider = hasConfiguredProvider,
                        wakeWordRunning = wakeWordRunning
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeOrbScreen(
    state: AssistantState,
    transcript: String,
    wakeWordRunning: Boolean,
    onSelectState: (AssistantState) -> Unit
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
            text = "Personal AI Companion",
            style = MaterialTheme.typography.bodySmall,
            color = JarvisPalette.SlateMuted
        )

        Spacer(modifier = Modifier.weight(1f))

        JarvisOrb(
            state = state,
            audioLevel = if (state == AssistantState.SPEAKING) 0.55f else 0.25f,
            size = 264.dp
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = state.label,
            style = MaterialTheme.typography.headlineSmall,
            color = JarvisPalette.Platinum
        )
        Text(
            text = if (transcript.isNotBlank()) transcript else state.detail,
            style = MaterialTheme.typography.bodyMedium,
            color = JarvisPalette.SlateMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp, start = 12.dp, end = 12.dp)
        )

        Spacer(modifier = Modifier.weight(1f))

        // Honest wake-word disclosure — never claims silent background listening
        Text(
            text = if (wakeWordRunning) {
                "Foreground wake-word service active · Notification visible"
            } else {
                "Push-to-talk active · Background wake-word requires foreground service"
            },
            style = MaterialTheme.typography.bodySmall,
            color = JarvisPalette.SlateMuted,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            listOf(AssistantState.IDLE, AssistantState.LISTENING, AssistantState.THINKING).forEach { target ->
                val selected = target == state
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .border(
                            width = 1.dp,
                            color = if (selected) JarvisPalette.Sapphire else JarvisPalette.Hairline,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .background(
                            if (selected) JarvisPalette.SurfaceElevated else JarvisPalette.Obsidian
                        )
                        .clickable(role = Role.Button) { onSelectState(target) }
                        .padding(vertical = 8.dp)
                ) {
                    Text(
                        text = target.label,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (selected) JarvisPalette.Platinum else JarvisPalette.SlateMuted
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(64.dp))
    }
}

@Composable
private fun ConversationsMemoryScreen(
    lines: List<ConversationLine>,
    onClearTranscript: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Conversations & Memory", style = MaterialTheme.typography.headlineSmall)
            Button(
                onClick = onClearTranscript,
                colors = ButtonDefaults.buttonColors(
                    containerColor = JarvisPalette.SurfaceElevated,
                    contentColor = JarvisPalette.Platinum
                )
            ) {
                Text("Clear", style = MaterialTheme.typography.labelMedium)
            }
        }
        Text(
            text = "Stored locally in Room SQLite with FTS4 search. Secrets are rejected automatically.",
            style = MaterialTheme.typography.bodySmall,
            color = JarvisPalette.SlateMuted,
            modifier = Modifier.padding(top = 6.dp, bottom = 16.dp)
        )
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(lines) { line ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (line.isAssistant) JarvisPalette.Surface else JarvisPalette.SurfaceElevated
                        )
                        .border(1.dp, JarvisPalette.Hairline, RoundedCornerShape(12.dp))
                        .padding(14.dp)
                ) {
                    Text(
                        text = if (line.isAssistant) "JARVIS · ${line.timestamp}" else "You · ${line.timestamp}",
                        style = MaterialTheme.typography.bodySmall,
                        color = JarvisPalette.SlateMuted
                    )
                    Text(
                        text = line.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = JarvisPalette.Platinum,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionsScreen(actions: List<ActionDefinition>) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {
        Text("Phone Actions", style = MaterialTheme.typography.headlineSmall)
        Text(
            text = "Registered actions enforce runtime permissions and confirmation before execution.",
            style = MaterialTheme.typography.bodySmall,
            color = JarvisPalette.SlateMuted,
            modifier = Modifier.padding(top = 6.dp, bottom = 16.dp)
        )
        LazyColumn {
            items(actions) { action ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                ) {
                    Text(action.description, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${action.id} · ${action.confirmationPolicy.name.replace('_', ' ').lowercase()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = JarvisPalette.SlateMuted,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                HorizontalDivider(color = JarvisPalette.Hairline)
            }
        }
    }
}

@Composable
private fun RemindersScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Notifications & Reminders", style = MaterialTheme.typography.headlineSmall)
        Text(
            text = "Scheduled locally with Room and WorkManager. Boot and timezone receivers restore active reminders after restarts.",
            style = MaterialTheme.typography.bodyMedium,
            color = JarvisPalette.SlateMuted
        )
    }
}

@Composable
private fun SettingsPermissionsScreen(
    versionName: String,
    hasConfiguredProvider: Boolean,
    wakeWordRunning: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Settings & Permissions", style = MaterialTheme.typography.headlineSmall)
        SettingRow("Application version", "v$versionName")
        SettingRow("Cloud AI credential", if (hasConfiguredProvider) "Configured in Keystore" else "Not configured (Offline mode)")
        SettingRow("Wake-word service", if (wakeWordRunning) "Active foreground notification" else "Stopped (Push-to-talk ready)")
        SettingRow("Backup policy", "Disabled (allowBackup=false)")
        SettingRow("Network policy", "HTTPS only")
    }
}

@Composable
private fun SettingRow(label: String, value: String) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = JarvisPalette.SlateMuted)
            Text(value, style = MaterialTheme.typography.bodyMedium, color = JarvisPalette.Platinum)
        }
        HorizontalDivider(color = JarvisPalette.Hairline)
    }
}

@Composable
private fun MinimalBottomBar(
    current: JarvisDestination,
    onSelect: (JarvisDestination) -> Unit
) {
    Surface(color = JarvisPalette.Surface, tonalElevation = 0.dp) {
        Column {
            HorizontalDivider(color = JarvisPalette.Hairline)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                JarvisDestination.entries.forEach { dest ->
                    val selected = dest == current
                    Text(
                        text = dest.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) JarvisPalette.Sapphire else JarvisPalette.SlateMuted,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(role = Role.Tab) { onSelect(dest) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}
