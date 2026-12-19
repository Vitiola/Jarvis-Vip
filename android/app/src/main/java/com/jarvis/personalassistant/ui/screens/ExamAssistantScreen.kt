package com.jarvis.personalassistant.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jarvis.personalassistant.core.automation.AndroidActionExecutor
import com.jarvis.personalassistant.core.database.StudyItemEntity
import com.jarvis.personalassistant.core.opportunities.OfficialOpportunityPortals
import com.jarvis.personalassistant.core.scheduler.ReminderScheduler
import com.jarvis.personalassistant.core.security.CredentialVault
import com.jarvis.personalassistant.ui.theme.JarvisPalette

private const val KEY_DAILY_REVISION = "daily_revision_enabled"

private val STUDY_KINDS = listOf(
    "ALL" to "All",
    "EXAM" to "Exams",
    "SYLLABUS" to "Syllabus",
    "PYQ" to "PYQs",
    "STUDY_PLAN" to "Plan",
    "NOTE" to "Notes",
    "DOCUMENT" to "PDFs"
)

@Composable
fun ExamAssistantScreen(
    context: Context,
    vault: CredentialVault,
    executor: AndroidActionExecutor,
    items: List<StudyItemEntity>,
    onAddStudyItem: (kind: String, title: String, subject: String, dueDate: String, uri: String?, notes: String) -> Unit,
    onToggleComplete: (String, Boolean) -> Unit,
    onDeleteItem: (String) -> Unit
) {
    var selectedFilter by remember { mutableStateOf("ALL") }
    var showAddDialog by remember { mutableStateOf(false) }
    var dailyRevisionEnabled by remember { mutableStateOf(vault.getBoolean(KEY_DAILY_REVISION, false)) }
    var statusFeedback by remember { mutableStateOf<String?>(null) }

    var newKind by remember { mutableStateOf("EXAM") }
    var newTitle by remember { mutableStateOf("") }
    var newSubject by remember { mutableStateOf("") }
    var newDueDate by remember { mutableStateOf("") }
    var newNotes by remember { mutableStateOf("") }

    val documentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
                // Provider may not support persistable URI grants; still keep record for current session.
            }
            val displayName = resolveDocumentName(context, uri)
            onAddStudyItem(
                "DOCUMENT",
                displayName,
                "Study PDF / Document",
                "",
                uri.toString(),
                "Saved locally via Android document picker."
            )
            statusFeedback = "Attached: $displayName"
        }
    }

    val filtered = remember(items, selectedFilter) {
        if (selectedFilter == "ALL") items
        else items.filter { it.kind == selectedFilter }
    }

    fun openDocument(uriString: String) {
        val parsed = Uri.parse(uriString)
        if (!parsed.scheme.equals("content", ignoreCase = true)) {
            statusFeedback = "Blocked unsupported document URI. Please re-attach via Android picker."
            return
        }
        try {
            val mimeType = context.contentResolver.getType(parsed) ?: "application/pdf"
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(parsed, mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            statusFeedback = "No PDF or document viewer app found on this phone."
        } catch (_: SecurityException) {
            statusFeedback = "Document permission expired. Re-attach the file."
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("Exams & Study Assistant", style = MaterialTheme.typography.headlineSmall)
            Text(
                "CCSHAU, agriculture exams, syllabus, PYQs, PDFs & study plans stored locally on your phone.",
                style = MaterialTheme.typography.bodySmall,
                color = JarvisPalette.SlateMuted
            )
        }

        item {
            JarvisCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Daily revision reminder", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Schedules a repeating 24-hour WorkManager study notification.",
                            style = MaterialTheme.typography.bodySmall,
                            color = JarvisPalette.SlateMuted
                        )
                    }
                    Switch(
                        checked = dailyRevisionEnabled,
                        onCheckedChange = { enabled ->
                            dailyRevisionEnabled = enabled
                            vault.saveBoolean(KEY_DAILY_REVISION, enabled)
                            if (enabled) {
                                ReminderScheduler.scheduleDailyRevision(context)
                                statusFeedback = "Daily revision reminder enabled."
                            } else {
                                ReminderScheduler.cancelDailyRevision(context)
                                statusFeedback = "Daily revision reminder turned off."
                            }
                        }
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { showAddDialog = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Item")
                    }
                    OutlinedButton(
                        onClick = {
                            documentPicker.launch(arrayOf("application/pdf", "image/*", "text/plain"))
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add PDF")
                    }
                }
                if (statusFeedback != null) {
                    Text(
                        text = statusFeedback.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = JarvisPalette.Sapphire,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                STUDY_KINDS.forEach { (kind, label) ->
                    FilterChip(
                        selected = selectedFilter == kind,
                        onClick = { selectedFilter = kind },
                        label = { Text(label) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                JarvisCard {
                    Text("No study items yet", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Add your CCSHAU exam dates, syllabus topics, PYQs, study notes, or attach PDFs above.",
                        style = MaterialTheme.typography.bodySmall,
                        color = JarvisPalette.SlateMuted
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { item ->
                JarvisCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = item.completed,
                            onCheckedChange = { onToggleComplete(item.id, it) }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.kind.replace("_", " "),
                                style = MaterialTheme.typography.labelMedium,
                                color = JarvisPalette.Sapphire
                            )
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (item.completed) JarvisPalette.SlateMuted else JarvisPalette.Platinum
                            )
                            if (item.subject.isNotBlank() || item.dueDate.isNotBlank()) {
                                Text(
                                    text = listOfNotNull(
                                        item.subject.takeIf { it.isNotBlank() },
                                        item.dueDate.takeIf { it.isNotBlank() }?.let { "Date: $it" }
                                    ).joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = JarvisPalette.SlateMuted
                                )
                            }
                            if (item.notes.isNotBlank()) {
                                Text(item.notes, style = MaterialTheme.typography.bodySmall, color = JarvisPalette.SlateMuted)
                            }
                        }
                        if (!item.uri.isNullOrBlank()) {
                            IconButton(onClick = { openDocument(item.uri) }) {
                                Icon(Icons.Rounded.OpenInNew, contentDescription = "Open document", tint = JarvisPalette.Sapphire)
                            }
                        }
                        IconButton(onClick = { onDeleteItem(item.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete study item", tint = JarvisPalette.Rose)
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            Text("CCSHAU & Agriculture Portals (Verified Official Links)", style = MaterialTheme.typography.titleMedium)
            Text(
                "Tap to check real live notices. JARVIS never invents exam dates or recruitment announcements.",
                style = MaterialTheme.typography.bodySmall,
                color = JarvisPalette.SlateMuted
            )
        }

        items(OfficialOpportunityPortals.portals.take(5), key = { it.url }) { portal ->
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
                    Icon(Icons.Rounded.OpenInNew, contentDescription = "Open official site", tint = JarvisPalette.Sapphire)
                }
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add Exam / Study Item") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        STUDY_KINDS.filter { it.first != "ALL" && it.first != "DOCUMENT" }.forEach { (kind, label) ->
                            FilterChip(
                                selected = newKind == kind,
                                onClick = { newKind = kind },
                                label = { Text(label) }
                            )
                        }
                    }
                    OutlinedTextField(value = newTitle, onValueChange = { newTitle = it }, label = { Text("Title (e.g., Soil Science Midterm)") })
                    OutlinedTextField(value = newSubject, onValueChange = { newSubject = it }, label = { Text("Subject / Exam body (e.g., CCSHAU)") })
                    OutlinedTextField(value = newDueDate, onValueChange = { newDueDate = it }, label = { Text("Date / Deadline (optional)") })
                    OutlinedTextField(value = newNotes, onValueChange = { newNotes = it }, label = { Text("Syllabus / Revision notes") })
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newTitle.isNotBlank()) {
                        onAddStudyItem(
                            newKind,
                            newTitle.trim(),
                            newSubject.trim(),
                            newDueDate.trim(),
                            null,
                            newNotes.trim()
                        )
                        newTitle = ""
                        newSubject = ""
                        newDueDate = ""
                        newNotes = ""
                        showAddDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            }
        )
    }
}

private fun resolveDocumentName(context: Context, uri: Uri): String {
    return try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            } ?: "Study_Document.pdf"
    } catch (_: Exception) {
        "Study_Document.pdf"
    }
}
