package com.jarvis.personalassistant.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.jarvis.personalassistant.core.automation.ActionResult
import com.jarvis.personalassistant.core.automation.AndroidActionExecutor
import com.jarvis.personalassistant.core.database.ConversationEntity
import com.jarvis.personalassistant.core.database.MemoryCategory
import com.jarvis.personalassistant.core.database.MemoryEntity
import com.jarvis.personalassistant.core.database.MessageEntity
import com.jarvis.personalassistant.core.database.NotificationLogEntity
import com.jarvis.personalassistant.core.database.OpportunityEntity
import com.jarvis.personalassistant.core.database.TaskEntity
import com.jarvis.personalassistant.core.memory.MemoryWriteResult
import com.jarvis.personalassistant.core.notifications.JarvisNotificationListenerService
import com.jarvis.personalassistant.core.opportunities.OfficialOpportunityPortals
import com.jarvis.personalassistant.core.security.CredentialVault
import com.jarvis.personalassistant.core.update.GitHubReleaseChecker
import com.jarvis.personalassistant.core.update.UpdateCheckResult
import com.jarvis.personalassistant.core.voice.SupportedLanguage
import com.jarvis.personalassistant.core.voice.WakeWordForegroundService
import com.jarvis.personalassistant.ui.theme.JarvisPalette
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun formatTime(millis: Long): String {
    val fmt = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault())
    return fmt.format(Date(millis))
}

@Composable
fun JarvisCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(JarvisPalette.Surface)
            .border(1.dp, JarvisPalette.Hairline, RoundedCornerShape(14.dp))
            .padding(14.dp)
    ) {
        content()
    }
}

@Composable
fun ConversationsScreen(
    conversations: List<ConversationEntity>,
    messages: List<MessageEntity>,
    onOpenAssistant: () -> Unit,
    onClearHistory: () -> Unit
) {
    var confirmClear by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Conversations", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Stored locally in Room SQLite",
                    style = MaterialTheme.typography.bodySmall,
                    color = JarvisPalette.SlateMuted
                )
            }
            if (messages.isNotEmpty()) {
                OutlinedButton(onClick = { confirmClear = true }) {
                    Text("Clear")
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (messages.isEmpty()) {
            JarvisCard {
                Text("No conversations yet", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Start talking or typing in Live Assistant to save your history locally.",
                    style = MaterialTheme.typography.bodySmall,
                    color = JarvisPalette.SlateMuted,
                    modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                )
                Button(onClick = onOpenAssistant) {
                    Text("Open Live Assistant")
                }
            }
        } else {
            Text(
                "${conversations.size} session(s) · ${messages.size} message(s)",
                style = MaterialTheme.typography.bodySmall,
                color = JarvisPalette.SlateMuted,
                modifier = Modifier.padding(bottom = 10.dp)
            )
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(messages.reversed(), key = { it.id }) { msg ->
                    JarvisCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (msg.role == "assistant") "JARVIS (${msg.providerId})" else "You",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (msg.role == "assistant") JarvisPalette.Sapphire else JarvisPalette.Platinum
                            )
                            Text(
                                text = formatTime(msg.createdAt),
                                style = MaterialTheme.typography.bodySmall,
                                color = JarvisPalette.SlateMuted
                            )
                        }
                        Text(
                            text = msg.content,
                            style = MaterialTheme.typography.bodyMedium,
                            color = JarvisPalette.Platinum,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear conversation history?") },
            text = { Text("This permanently removes all saved local messages and sessions from Room.") },
            confirmButton = {
                TextButton(onClick = {
                    onClearHistory()
                    confirmClear = false
                }) { Text("Delete all", color = JarvisPalette.Rose) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun MemoryScreen(
    memories: List<MemoryEntity>,
    onSaveMemory: suspend (MemoryCategory, String) -> MemoryWriteResult,
    onUpdateMemory: suspend (String, MemoryCategory, String) -> MemoryWriteResult,
    onDeleteMemory: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var search by remember { mutableStateOf("") }
    var newMemoryText by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(MemoryCategory.PERSONAL) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var editingItem by remember { mutableStateOf<MemoryEntity?>(null) }
    var editText by remember { mutableStateOf("") }

    val filtered = remember(memories, search) {
        if (search.isBlank()) memories
        else memories.filter {
            it.content.contains(search, ignoreCase = true) ||
                it.category.contains(search, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(18.dp)
    ) {
        Text("Personal Memory", style = MaterialTheme.typography.headlineSmall)
        Text(
            "User-approved facts stored on-device. Passwords, OTPs, and API keys are automatically blocked.",
            style = MaterialTheme.typography.bodySmall,
            color = JarvisPalette.SlateMuted,
            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
        )

        OutlinedTextField(
            value = newMemoryText,
            onValueChange = { newMemoryText = it },
            label = { Text("Save a fact for JARVIS to remember") },
            modifier = Modifier.fillMaxWidth(),
            maxLines = 3
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(MemoryCategory.PERSONAL, MemoryCategory.PREFERENCE, MemoryCategory.GOALS).forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text(cat.name.lowercase().replaceFirstChar { it.uppercase() }) }
                )
            }
        }
        Button(
            onClick = {
                scope.launch {
                    val result = onSaveMemory(selectedCategory, newMemoryText)
                    when (result) {
                        is MemoryWriteResult.Saved -> {
                            newMemoryText = ""
                            feedback = "Saved locally to Room memory."
                        }
                        is MemoryWriteResult.Rejected -> feedback = result.reason
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Save Memory")
        }

        if (feedback != null) {
            Text(
                text = feedback.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = if (feedback!!.contains("Saved")) JarvisPalette.Emerald else JarvisPalette.Rose,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            label = { Text("Search memories") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(filtered, key = { it.id }) { item ->
                JarvisCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.category,
                            style = MaterialTheme.typography.labelMedium,
                            color = JarvisPalette.Sapphire
                        )
                        Row {
                            IconButton(onClick = {
                                editingItem = item
                                editText = item.content
                            }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit memory", tint = JarvisPalette.SlateMuted)
                            }
                            IconButton(onClick = { onDeleteMemory(item.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete memory", tint = JarvisPalette.Rose)
                            }
                        }
                    }
                    Text(
                        text = item.content,
                        style = MaterialTheme.typography.bodyMedium,
                        color = JarvisPalette.Platinum
                    )
                }
            }
        }
    }

    editingItem?.let { item ->
        AlertDialog(
            onDismissRequest = { editingItem = null },
            title = { Text("Edit memory") },
            text = {
                OutlinedTextField(
                    value = editText,
                    onValueChange = { editText = it },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        val cat = runCatching { MemoryCategory.valueOf(item.category) }
                            .getOrDefault(MemoryCategory.PERSONAL)
                        val result = onUpdateMemory(item.id, cat, editText)
                        feedback = when (result) {
                            is MemoryWriteResult.Saved -> "Memory updated."
                            is MemoryWriteResult.Rejected -> result.reason
                        }
                        editingItem = null
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingItem = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun PhoneActionsScreen(
    executor: AndroidActionExecutor,
    onRequestPermission: (String) -> Unit,
    onCreateTask: (String) -> Unit
) {
    var phoneInput by remember { mutableStateOf("") }
    var messageInput by remember { mutableStateOf("") }
    var appOrUrlInput by remember { mutableStateOf("") }
    var torchOn by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var pendingConfirm by remember { mutableStateOf<Triple<String, Map<String, String>, String>?>(null) }

    fun invoke(actionId: String, params: Map<String, String>, confirmed: Boolean = false) {
        when (val result = executor.execute(actionId, params, confirmed, onCreateTask)) {
            is ActionResult.Executed -> statusMessage = result.detail
            is ActionResult.ConfirmationRequired -> {
                pendingConfirm = Triple(actionId, params, result.prompt)
            }
            is ActionResult.Denied -> {
                statusMessage = result.reason
                if (actionId == "device.flashlight") {
                    onRequestPermission(Manifest.permission.CAMERA)
                }
            }
            is ActionResult.InvalidArguments -> {
                statusMessage = "Please fill in: ${result.missing.joinToString()}"
            }
            is ActionResult.Failed -> statusMessage = result.error
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Phone Actions", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Uses real Android intents and permission checks. Calls, SMS, and WhatsApp always ask before opening.",
                style = MaterialTheme.typography.bodySmall,
                color = JarvisPalette.SlateMuted
            )
            if (statusMessage != null) {
                Text(
                    text = statusMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = JarvisPalette.Sapphire,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }

        item {
            JarvisCard {
                Text("Call / SMS / WhatsApp", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = phoneInput,
                    onValueChange = { phoneInput = it },
                    label = { Text("Phone number (with country code for WhatsApp)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = messageInput,
                    onValueChange = { messageInput = it },
                    label = { Text("Draft message") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { invoke("phone.dial", mapOf("phoneNumber" to phoneInput)) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Dialer") }
                    Button(
                        onClick = {
                            invoke("message.draft_sms", mapOf("recipient" to phoneInput, "body" to messageInput))
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("SMS") }
                    Button(
                        onClick = {
                            invoke("whatsapp.chat", mapOf("phoneNumber" to phoneInput, "body" to messageInput))
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("WhatsApp") }
                }
            }
        }

        item {
            JarvisCard {
                Text("Open App or Website", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = appOrUrlInput,
                    onValueChange = { appOrUrlInput = it },
                    label = { Text("App name (e.g., Chrome) or HTTPS URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { invoke("app.open", mapOf("packageName" to appOrUrlInput)) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Open App") }
                    OutlinedButton(
                        onClick = { invoke("browser.open", mapOf("url" to appOrUrlInput)) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Open URL") }
                }
            }
        }

        item {
            JarvisCard {
                Text("Device Utilities", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            val next = !torchOn
                            val res = executor.execute("device.flashlight", mapOf("enabled" to next.toString()), true)
                            if (res is ActionResult.Executed) {
                                torchOn = next
                                statusMessage = res.detail
                            } else if (res is ActionResult.Denied) {
                                statusMessage = res.reason
                                onRequestPermission(Manifest.permission.CAMERA)
                            } else if (res is ActionResult.Failed) {
                                statusMessage = res.error
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text(if (torchOn) "Flashlight OFF" else "Flashlight ON") }
                    OutlinedButton(
                        onClick = { invoke("device.info", emptyMap()) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Device Info") }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { invoke("settings.open", mapOf("section" to "wifi")) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Wi-Fi Settings") }
                    OutlinedButton(
                        onClick = { invoke("settings.open", mapOf("section" to "app")) },
                        modifier = Modifier.weight(1f)
                    ) { Text("App Settings") }
                }
            }
        }
    }

    pendingConfirm?.let { (actionId, params, prompt) ->
        AlertDialog(
            onDismissRequest = { pendingConfirm = null },
            title = { Text("Confirm action") },
            text = { Text(prompt) },
            confirmButton = {
                TextButton(onClick = {
                    pendingConfirm = null
                    invoke(actionId, params, confirmed = true)
                }) { Text("Continue") }
            },
            dismissButton = {
                TextButton(onClick = { pendingConfirm = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun NotificationsScreen(
    context: Context,
    executor: AndroidActionExecutor,
    vault: CredentialVault,
    logs: List<NotificationLogEntity>,
    permissionTick: Int,
    onClearLogs: () -> Unit
) {
    val accessGranted = remember(permissionTick) {
        JarvisNotificationListenerService.isAccessGranted(context)
    }
    var captureEnabled by remember {
        mutableStateOf(vault.getBoolean(CredentialVault.KEY_NOTIFICATION_CAPTURE, false))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(18.dp)
    ) {
        Text("Notifications", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Explicit opt-in only. Captured notifications stay locally in Room and auto-expire after 7 days.",
            style = MaterialTheme.typography.bodySmall,
            color = JarvisPalette.SlateMuted,
            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
        )

        JarvisCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (accessGranted) "Notification Access: Granted" else "Notification Access: Off",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        "Android requires your manual approval in system settings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = JarvisPalette.SlateMuted
                    )
                }
                OutlinedButton(onClick = {
                    executor.execute("settings.open", mapOf("section" to "notifications"), true)
                }) {
                    Text("Settings")
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Log permitted notifications locally", style = MaterialTheme.typography.bodyMedium)
                Switch(
                    checked = captureEnabled,
                    onCheckedChange = { enabled ->
                        captureEnabled = enabled
                        vault.saveBoolean(CredentialVault.KEY_NOTIFICATION_CAPTURE, enabled)
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Recent captured (${logs.size})", style = MaterialTheme.typography.titleMedium)
            if (logs.isNotEmpty()) {
                TextButton(onClick = onClearLogs) { Text("Clear all") }
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(logs, key = { it.id }) { log ->
                JarvisCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(log.appLabel, style = MaterialTheme.typography.labelMedium, color = JarvisPalette.Sapphire)
                        Text(formatTime(log.postedAt), style = MaterialTheme.typography.bodySmall, color = JarvisPalette.SlateMuted)
                    }
                    if (log.title.isNotBlank()) {
                        Text(log.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 4.dp))
                    }
                    if (log.text.isNotBlank()) {
                        Text(log.text, style = MaterialTheme.typography.bodySmall, color = JarvisPalette.SlateMuted)
                    }
                }
            }
        }
    }
}

@Composable
fun TasksRemindersScreen(
    tasks: List<TaskEntity>,
    onAddTask: (title: String, notes: String, delayMinutes: Long?) -> Unit,
    onToggleComplete: (String, Boolean) -> Unit,
    onDeleteTask: (String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var selectedDelay by remember { mutableStateOf<Long?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(18.dp)
    ) {
        Text("Tasks & Reminders", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Saved in Room SQLite and scheduled locally via WorkManager.",
            style = MaterialTheme.typography.bodySmall,
            color = JarvisPalette.SlateMuted,
            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
        )

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Task or reminder title") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("Notes (optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(null to "No alert", 15L to "15m", 60L to "1h", 1440L to "1d").forEach { (mins, label) ->
                FilterChip(
                    selected = selectedDelay == mins,
                    onClick = { selectedDelay = mins },
                    label = { Text(label) }
                )
            }
        }
        Button(
            onClick = {
                if (title.isNotBlank()) {
                    onAddTask(title.trim(), notes.trim(), selectedDelay)
                    title = ""
                    notes = ""
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
        ) {
            Text("Add Task / Reminder")
        }

        Spacer(modifier = Modifier.height(14.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(tasks, key = { it.id }) { task ->
                JarvisCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = task.completed,
                            onCheckedChange = { onToggleComplete(task.id, it) }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (task.completed) JarvisPalette.SlateMuted else JarvisPalette.Platinum
                            )
                            if (task.notes.isNotBlank()) {
                                Text(task.notes, style = MaterialTheme.typography.bodySmall, color = JarvisPalette.SlateMuted)
                            }
                            if (task.dueAt != null) {
                                Text(
                                    "Reminder: ${formatTime(task.dueAt)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = JarvisPalette.Sapphire
                                )
                            }
                        }
                        IconButton(onClick = { onDeleteTask(task.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete task", tint = JarvisPalette.Rose)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OpportunitiesScreen(
    executor: AndroidActionExecutor,
    opportunities: List<OpportunityEntity>,
    onAddOpportunity: (title: String, category: String, org: String, published: String, deadline: String, url: String) -> Unit,
    onDeleteOpportunity: (String) -> Unit
) {
    var showAdd by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var org by remember { mutableStateOf("") }
    var published by remember { mutableStateOf("") }
    var deadline by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Opportunities & Alerts", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Official public portals only. JARVIS never fabricates exam notices or deadlines.",
                        style = MaterialTheme.typography.bodySmall,
                        color = JarvisPalette.SlateMuted
                    )
                }
                OutlinedButton(onClick = { showAdd = true }) { Text("Track") }
            }
        }

        if (opportunities.isNotEmpty()) {
            item {
                Text("Your tracked notices", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 6.dp))
            }
            items(opportunities, key = { it.id }) { op ->
                JarvisCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(op.category, style = MaterialTheme.typography.labelMedium, color = JarvisPalette.Sapphire)
                            Text(op.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${op.organization} · Published: ${op.publishedDate.ifBlank { "—" }} · Deadline: ${op.deadlineDate.ifBlank { "—" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = JarvisPalette.SlateMuted
                            )
                        }
                        IconButton(onClick = { onDeleteOpportunity(op.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete notice", tint = JarvisPalette.Rose)
                        }
                    }
                    if (op.sourceUrl.isNotBlank()) {
                        TextButton(onClick = { executor.execute("browser.open", mapOf("url" to op.sourceUrl), true) }) {
                            Text("Open official source")
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        item {
            Text("Verified official portals", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 6.dp))
        }
        items(OfficialOpportunityPortals.portals, key = { it.url }) { portal ->
            JarvisCard(
                modifier = Modifier.clickable {
                    executor.execute("browser.open", mapOf("url" to portal.url), true)
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(portal.category, style = MaterialTheme.typography.labelMedium, color = JarvisPalette.Sapphire)
                        Text(portal.title, style = MaterialTheme.typography.titleMedium)
                        Text(portal.summary, style = MaterialTheme.typography.bodySmall, color = JarvisPalette.SlateMuted)
                    }
                    Icon(Icons.Rounded.OpenInNew, contentDescription = "Open portal", tint = JarvisPalette.Sapphire)
                }
            }
        }
    }

    if (showAdd) {
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Track real notice") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") })
                    OutlinedTextField(value = org, onValueChange = { org = it }, label = { Text("Organization") })
                    OutlinedTextField(value = published, onValueChange = { published = it }, label = { Text("Published date") })
                    OutlinedTextField(value = deadline, onValueChange = { deadline = it }, label = { Text("Application deadline") })
                    OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("Official HTTPS URL") })
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (title.isNotBlank()) {
                        onAddOpportunity(title.trim(), "Tracked Notice", org.trim(), published.trim(), deadline.trim(), url.trim())
                        title = ""
                        org = ""
                        published = ""
                        deadline = ""
                        url = ""
                        showAdd = false
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAdd = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun AiSettingsScreen(
    context: Context,
    vault: CredentialVault,
    executor: AndroidActionExecutor,
    versionName: String,
    githubRepo: String,
    wakeWordRunning: Boolean,
    onLanguageChanged: (String) -> Unit,
    onRequestMicPermission: () -> Unit,
    onConfigUpdated: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var apiKeyInput by remember { mutableStateOf(vault.getApiKey("gemini").orEmpty()) }
    var showKey by remember { mutableStateOf(false) }
    var model by remember {
        mutableStateOf(
            com.jarvis.personalassistant.core.ai.GeminiPayloadCodec.sanitizeModelName(
                vault.getSetting(CredentialVault.KEY_GEMINI_MODEL, CredentialVault.DEFAULT_GEMINI_MODEL)
            )
        )
    }
    var languageTag by remember {
        mutableStateOf(vault.getSetting(CredentialVault.KEY_LANGUAGE_TAG, CredentialVault.DEFAULT_LANGUAGE_TAG))
    }
    var wakePhrase by remember {
        mutableStateOf(vault.getSetting(CredentialVault.KEY_WAKE_PHRASE, CredentialVault.DEFAULT_WAKE_PHRASE))
    }
    var feedback by remember { mutableStateOf<String?>(null) }
    var checkingUpdate by remember { mutableStateOf(false) }
    var updateStatus by remember { mutableStateOf<UpdateCheckResult?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("AI Settings", style = MaterialTheme.typography.headlineSmall)
            Text(
                "API keys are encrypted in Android Keystore and never included in backups or logs.",
                style = MaterialTheme.typography.bodySmall,
                color = JarvisPalette.SlateMuted
            )
        }

        item {
            JarvisCard {
                Text("Gemini API Connection", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = apiKeyInput,
                    onValueChange = { apiKeyInput = it },
                    label = { Text("Personal Gemini API key") },
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(onClick = { showKey = !showKey }) {
                        Text(if (showKey) "Hide key" else "Show key")
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    TextButton(onClick = {
                        vault.deleteApiKey("gemini")
                        apiKeyInput = ""
                        onConfigUpdated()
                        feedback = "API key deleted. Offline mode active."
                    }) { Text("Remove", color = JarvisPalette.Rose) }
                    Button(onClick = {
                        if (apiKeyInput.isBlank()) {
                            feedback = "Enter a valid Gemini API key first."
                        } else {
                            vault.saveApiKey("gemini", apiKeyInput)
                            onConfigUpdated()
                            feedback = "Gemini key saved securely in Keystore."
                        }
                    }) { Text("Save") }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text("Model", style = MaterialTheme.typography.labelMedium, color = JarvisPalette.SlateMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("gemini-3.5-flash-lite", "gemini-2.5-pro").forEach { candidate ->
                        FilterChip(
                            selected = model == candidate,
                            onClick = {
                                model = candidate
                                vault.saveSetting(CredentialVault.KEY_GEMINI_MODEL, candidate)
                                onConfigUpdated()
                            },
                            label = { Text(candidate) }
                        )
                    }
                }
                if (feedback != null) {
                    Text(feedback.orEmpty(), style = MaterialTheme.typography.bodySmall, color = JarvisPalette.Sapphire)
                }
            }
        }

        item {
            JarvisCard {
                Text("Voice Language", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                SupportedLanguage.entries.forEach { lang ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                languageTag = lang.localeTag
                                vault.saveSetting(CredentialVault.KEY_LANGUAGE_TAG, lang.localeTag)
                                onLanguageChanged(lang.localeTag)
                            }
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(lang.displayLabel, style = MaterialTheme.typography.bodyMedium)
                        if (languageTag == lang.localeTag) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = JarvisPalette.Sapphire)
                        }
                    }
                }
            }
        }

        item {
            JarvisCard {
                Text("Wake Word & Foreground Service", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Continuous offline hotword detection requires a bundled wake-word model (e.g., openWakeWord). " +
                        "Starting this service displays an ongoing microphone notification per Android 14+ rules and never simulates hidden listening.",
                    style = MaterialTheme.typography.bodySmall,
                    color = JarvisPalette.SlateMuted,
                    modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
                )
                OutlinedTextField(
                    value = wakePhrase,
                    onValueChange = {
                        wakePhrase = it
                        vault.saveSetting(CredentialVault.KEY_WAKE_PHRASE, it)
                    },
                    label = { Text("Preferred wake phrase") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        if (wakeWordRunning) {
                            WakeWordForegroundService.stop(context)
                        } else {
                            val hasMic = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (!hasMic) {
                                onRequestMicPermission()
                            } else {
                                WakeWordForegroundService.start(context, wakePhrase)
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (wakeWordRunning) JarvisPalette.Rose else JarvisPalette.Cobalt
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (wakeWordRunning) "Stop Foreground Service" else "Start Foreground Service")
                }
            }
        }

        item {
            JarvisCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("App Updates", style = MaterialTheme.typography.titleMedium)
                    OutlinedButton(
                        enabled = !checkingUpdate,
                        onClick = {
                            scope.launch {
                                checkingUpdate = true
                                updateStatus = GitHubReleaseChecker.check(githubRepo, versionName)
                                checkingUpdate = false
                            }
                        }
                    ) {
                        if (checkingUpdate) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Check")
                    }
                }
                when (val status = updateStatus) {
                    is UpdateCheckResult.UpdateAvailable -> {
                        Text(
                            "New signed release ${status.tag} is available.",
                            style = MaterialTheme.typography.bodySmall,
                            color = JarvisPalette.Emerald,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                        TextButton(onClick = {
                            executor.execute("browser.open", mapOf("url" to status.apkUrl), true)
                        }) { Text("Download APK in browser") }
                    }
                    is UpdateCheckResult.UpToDate -> Text(
                        "You are running the latest published version (v${status.currentVersion}).",
                        style = MaterialTheme.typography.bodySmall,
                        color = JarvisPalette.SlateMuted,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                    UpdateCheckResult.NoStableReleaseYet -> Text(
                        "No signed stable release is published on $githubRepo yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = JarvisPalette.SlateMuted,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                    is UpdateCheckResult.Error -> Text(
                        status.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = JarvisPalette.Rose,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                    null -> Text(
                        "Checks $githubRepo/releases for verified signed updates.",
                        style = MaterialTheme.typography.bodySmall,
                        color = JarvisPalette.SlateMuted,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun PrivacyPermissionsScreen(
    context: Context,
    permissionTick: Int,
    onRequestPermission: (String) -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onWipeAllData: () -> Unit
) {
    var confirmWipe by remember { mutableStateOf(false) }

    val items = remember(permissionTick) {
        buildList {
            add(Triple("Microphone", Manifest.permission.RECORD_AUDIO, "Required for speech recognition and voice mode."))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Triple("Notifications", Manifest.permission.POST_NOTIFICATIONS, "Required to display scheduled reminder alerts."))
            }
            add(Triple("Camera (Torch)", Manifest.permission.CAMERA, "Required only if you toggle the flashlight action."))
        }
    }
    val listenerGranted = remember(permissionTick) {
        JarvisNotificationListenerService.isAccessGranted(context)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Privacy & Permissions", style = MaterialTheme.typography.headlineSmall)
            Text(
                "All memories, tasks, and conversations remain on this phone. Cloud AI calls occur only when you add your own Gemini key.",
                style = MaterialTheme.typography.bodySmall,
                color = JarvisPalette.SlateMuted
            )
        }
        items(items) { (label, permission, rationale) ->
            val granted = ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
            JarvisCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(label, style = MaterialTheme.typography.titleMedium)
                        Text(rationale, style = MaterialTheme.typography.bodySmall, color = JarvisPalette.SlateMuted)
                    }
                    if (granted) {
                        Text("Granted", style = MaterialTheme.typography.labelMedium, color = JarvisPalette.Emerald)
                    } else {
                        OutlinedButton(onClick = { onRequestPermission(permission) }) { Text("Grant") }
                    }
                }
            }
        }
        item {
            JarvisCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Notification Listener", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Optional system permission for reading permitted notifications.",
                            style = MaterialTheme.typography.bodySmall,
                            color = JarvisPalette.SlateMuted
                        )
                    }
                    if (listenerGranted) {
                        Text("Granted", style = MaterialTheme.typography.labelMedium, color = JarvisPalette.Emerald)
                    } else {
                        OutlinedButton(onClick = onOpenNotificationSettings) { Text("Open") }
                    }
                }
            }
        }
        item {
            OutlinedButton(
                onClick = { confirmWipe = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Wipe all local JARVIS data", color = JarvisPalette.Rose)
            }
        }
    }

    if (confirmWipe) {
        AlertDialog(
            onDismissRequest = { confirmWipe = false },
            title = { Text("Wipe all local data?") },
            text = { Text("Deletes all memories, conversations, tasks, logs, tracked notices, and your stored Gemini API key.") },
            confirmButton = {
                TextButton(onClick = {
                    onWipeAllData()
                    confirmWipe = false
                }) { Text("Wipe everything", color = JarvisPalette.Rose) }
            },
            dismissButton = {
                TextButton(onClick = { confirmWipe = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun AboutScreen(
    versionName: String,
    applicationId: String,
    githubRepo: String,
    executor: AndroidActionExecutor
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("About JARVIS", style = MaterialTheme.typography.headlineSmall)
        JarvisCard {
            AboutRow("Version", "v$versionName")
            HorizontalDivider(color = JarvisPalette.Hairline)
            AboutRow("Application ID", applicationId)
            HorizontalDivider(color = JarvisPalette.Hairline)
            AboutRow("Min Android", "Android 8.0 (API 26)")
            HorizontalDivider(color = JarvisPalette.Hairline)
            AboutRow("Repository", githubRepo)
            HorizontalDivider(color = JarvisPalette.Hairline)
            AboutRow("Backup policy", "Disabled (allowBackup=false)")
            HorizontalDivider(color = JarvisPalette.Hairline)
            AboutRow("Cost model", "Free local core + your Gemini free-tier quota")
        }
        Text(
            "Note: Cloud AI calls depend on your own Gemini API key and Google's free-tier quota limits. " +
                "JARVIS never promises unlimited free AI calls or hidden background listening.",
            style = MaterialTheme.typography.bodySmall,
            color = JarvisPalette.SlateMuted
        )
        OutlinedButton(
            onClick = { executor.execute("browser.open", mapOf("url" to "https://github.com/$githubRepo/releases"), true) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("View GitHub Releases")
        }
    }
}

@Composable
private fun AboutRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = JarvisPalette.SlateMuted)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = JarvisPalette.Platinum, fontWeight = FontWeight.Medium)
    }
}
