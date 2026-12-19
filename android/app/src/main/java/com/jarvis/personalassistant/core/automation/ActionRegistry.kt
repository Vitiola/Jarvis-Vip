package com.jarvis.personalassistant.core.automation

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import androidx.core.content.ContextCompat
import java.net.URI

enum class ConfirmationPolicy { NONE, ALWAYS_ASK }

/**
 * Pure URL validator ensuring external browser intents only accept HTTPS links
 * and explicitly reject non-HTTPS schemes such as http, file, javascript, or intent.
 */
object UrlSafety {
    private val explicitSchemePattern = Regex("^[A-Za-z][A-Za-z0-9+.-]*:")

    fun validateHttpsUrl(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty() || trimmed.any { it.isWhitespace() || it.code < 0x20 }) return null
        val candidate = if (explicitSchemePattern.containsMatchIn(trimmed)) trimmed else "https://$trimmed"
        return try {
            val uri = URI(candidate)
            if (!uri.scheme.equals("https", ignoreCase = true)) return null
            val host = uri.host ?: return null
            if (host.isBlank() || !host.contains(".")) return null
            uri.toString()
        } catch (_: Exception) {
            null
        }
    }
}

data class ActionDefinition(
    val id: String,
    val title: String,
    val description: String,
    val requiredPermissions: List<String>,
    val confirmationPolicy: ConfirmationPolicy,
    val requiredParams: List<String>
)

sealed interface ActionResult {
    data class Executed(val detail: String) : ActionResult
    data class ConfirmationRequired(val actionId: String, val prompt: String) : ActionResult
    data class Denied(val reason: String) : ActionResult
    data class InvalidArguments(val missing: List<String>) : ActionResult
    data class Failed(val error: String) : ActionResult
}

/**
 * Central Android Action Registry. Rejects missing permissions, enforces
 * explicit user confirmation on sensitive intents, and never reports a
 * simulated response as a completed device action.
 */
class ActionRegistry {
    private val actions = linkedMapOf<String, ActionDefinition>()

    fun register(definition: ActionDefinition) {
        actions[definition.id] = definition
    }

    fun list(): List<ActionDefinition> = actions.values.toList()

    fun get(actionId: String): ActionDefinition? = actions[actionId]

    fun validateInvocation(
        actionId: String,
        params: Map<String, String>,
        grantedPermissions: Set<String>,
        userConfirmed: Boolean
    ): ActionResult? {
        val def = actions[actionId] ?: return ActionResult.Failed("Unknown action: $actionId")
        val missingParams = def.requiredParams.filter { params[it].isNullOrBlank() }
        if (missingParams.isNotEmpty()) {
            return ActionResult.InvalidArguments(missingParams)
        }
        val missingPerms = def.requiredPermissions.filter { it !in grantedPermissions }
        if (missingPerms.isNotEmpty()) {
            return ActionResult.Denied("Missing Android permission(s): ${missingPerms.joinToString()}")
        }
        if (def.confirmationPolicy == ConfirmationPolicy.ALWAYS_ASK && !userConfirmed) {
            return ActionResult.ConfirmationRequired(
                actionId = def.id,
                prompt = "Confirm before executing: ${def.title}"
            )
        }
        return null
    }
}

object DefaultActions {
    fun registerAll(registry: ActionRegistry) {
        registry.register(
            ActionDefinition(
                id = "app.open",
                title = "Open App",
                description = "Launch an installed Android app by package name or app name",
                requiredPermissions = emptyList(),
                confirmationPolicy = ConfirmationPolicy.NONE,
                requiredParams = listOf("packageName")
            )
        )
        registry.register(
            ActionDefinition(
                id = "phone.dial",
                title = "Open Dialer",
                description = "Open the phone dialer with a prepared number (never calls silently)",
                requiredPermissions = emptyList(),
                confirmationPolicy = ConfirmationPolicy.ALWAYS_ASK,
                requiredParams = listOf("phoneNumber")
            )
        )
        registry.register(
            ActionDefinition(
                id = "message.draft_sms",
                title = "Draft SMS",
                description = "Open the SMS composer with a pre-filled message for your review",
                requiredPermissions = emptyList(),
                confirmationPolicy = ConfirmationPolicy.ALWAYS_ASK,
                requiredParams = listOf("recipient", "body")
            )
        )
        registry.register(
            ActionDefinition(
                id = "whatsapp.chat",
                title = "Open WhatsApp Chat",
                description = "Open a WhatsApp conversation with a prepared draft message",
                requiredPermissions = emptyList(),
                confirmationPolicy = ConfirmationPolicy.ALWAYS_ASK,
                requiredParams = listOf("phoneNumber", "body")
            )
        )
        registry.register(
            ActionDefinition(
                id = "device.flashlight",
                title = "Toggle Flashlight",
                description = "Switch the rear camera torch on or off using Android CameraManager",
                requiredPermissions = listOf("android.permission.CAMERA"),
                confirmationPolicy = ConfirmationPolicy.NONE,
                requiredParams = listOf("enabled")
            )
        )
        registry.register(
            ActionDefinition(
                id = "browser.open",
                title = "Open Website",
                description = "Open a validated HTTPS link in your Android browser",
                requiredPermissions = emptyList(),
                confirmationPolicy = ConfirmationPolicy.NONE,
                requiredParams = listOf("url")
            )
        )
        registry.register(
            ActionDefinition(
                id = "settings.open",
                title = "Open Settings",
                description = "Jump to Android system settings (general, wifi, notifications, app)",
                requiredPermissions = emptyList(),
                confirmationPolicy = ConfirmationPolicy.NONE,
                requiredParams = listOf("section")
            )
        )
        registry.register(
            ActionDefinition(
                id = "device.info",
                title = "Device Info",
                description = "Read public Android device model, OS version, battery, and storage",
                requiredPermissions = emptyList(),
                confirmationPolicy = ConfirmationPolicy.NONE,
                requiredParams = emptyList()
            )
        )
        registry.register(
            ActionDefinition(
                id = "share.text",
                title = "Share Text",
                description = "Open the Android share sheet with prepared text",
                requiredPermissions = emptyList(),
                confirmationPolicy = ConfirmationPolicy.NONE,
                requiredParams = listOf("text")
            )
        )
        registry.register(
            ActionDefinition(
                id = "org.create_task",
                title = "Create Task",
                description = "Save a local task or reminder in the Room database",
                requiredPermissions = emptyList(),
                confirmationPolicy = ConfirmationPolicy.NONE,
                requiredParams = listOf("title")
            )
        )
    }
}

data class InstalledAppSummary(val label: String, val packageName: String)

/**
 * Executes real Android intents and public platform APIs after ActionRegistry validation.
 */
class AndroidActionExecutor(
    private val context: Context,
    private val registry: ActionRegistry
) {
    fun listLaunchableApps(limit: Int = 60): List<InstalledAppSummary> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return try {
            val resolved = pm.queryIntentActivities(intent, 0)
            resolved
                .mapNotNull { info ->
                    val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                    val label = info.loadLabel(pm).toString().ifBlank { pkg }
                    InstalledAppSummary(label = label, packageName = pkg)
                }
                .distinctBy { it.packageName }
                .sortedBy { it.label.lowercase() }
                .take(limit)
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun execute(
        actionId: String,
        params: Map<String, String>,
        userConfirmed: Boolean,
        onCreateTask: ((String) -> Unit)? = null
    ): ActionResult {
        val grantedPermissions = grantedPermissionsFor(actionId)
        registry.validateInvocation(actionId, params, grantedPermissions, userConfirmed)?.let {
            return it
        }
        return try {
            when (actionId) {
                "app.open" -> openApp(params.getValue("packageName"))
                "phone.dial" -> openDialer(params.getValue("phoneNumber"))
                "message.draft_sms" -> draftSms(params.getValue("recipient"), params.getValue("body"))
                "whatsapp.chat" -> openWhatsApp(params.getValue("phoneNumber"), params.getValue("body"))
                "device.flashlight" -> toggleFlashlight(params.getValue("enabled").toBooleanStrictOrNull() == true)
                "browser.open" -> openBrowser(params.getValue("url"))
                "settings.open" -> openSettings(params.getValue("section"))
                "device.info" -> ActionResult.Executed(readDeviceInfo())
                "share.text" -> shareText(params.getValue("text"))
                "org.create_task" -> {
                    val title = params.getValue("title").trim()
                    if (onCreateTask == null) {
                        ActionResult.Failed("Task handler is not attached.")
                    } else {
                        onCreateTask(title)
                        ActionResult.Executed("Saved task: $title")
                    }
                }
                else -> ActionResult.Failed("Unsupported action: $actionId")
            }
        } catch (_: ActivityNotFoundException) {
            ActionResult.Failed("No compatible Android app is installed to handle this action.")
        } catch (e: SecurityException) {
            ActionResult.Denied(e.message ?: "Android denied permission for this action.")
        } catch (e: Exception) {
            ActionResult.Failed(e.message ?: "Android could not complete this action.")
        }
    }

    private fun grantedPermissionsFor(actionId: String): Set<String> {
        val def = registry.get(actionId) ?: return emptySet()
        return def.requiredPermissions.filter { perm ->
            ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
        }.toSet()
    }

    private fun openApp(packageOrName: String): ActionResult {
        val query = packageOrName.trim()
        val pm = context.packageManager
        val direct = pm.getLaunchIntentForPackage(query)
        val intent = direct ?: listLaunchableApps(200)
            .firstOrNull { it.label.contains(query, ignoreCase = true) || it.packageName.equals(query, ignoreCase = true) }
            ?.let { pm.getLaunchIntentForPackage(it.packageName) }
            ?: return ActionResult.Failed("App not found on this device: $query")
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return ActionResult.Executed("Launched $query")
    }

    private fun openDialer(phoneNumber: String): ActionResult {
        val clean = phoneNumber.replace(Regex("[^0-9+#*]"), "")
        if (clean.isBlank()) return ActionResult.InvalidArguments(listOf("phoneNumber"))
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return ActionResult.Executed("Opened dialer with $clean")
    }

    private fun draftSms(recipient: String, body: String): ActionResult {
        val cleanRecipient = recipient.replace(Regex("[^0-9+]"), "")
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$cleanRecipient"))
            .putExtra("sms_body", body)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return ActionResult.Executed("Opened SMS draft for $cleanRecipient")
    }

    private fun openWhatsApp(phoneNumber: String, body: String): ActionResult {
        val digits = phoneNumber.replace(Regex("[^0-9]"), "")
        if (digits.length < 8) {
            return ActionResult.Failed("Enter a valid phone number including country code (e.g., 919876543210).")
        }
        val encoded = Uri.encode(body)
        val uri = Uri.parse("https://api.whatsapp.com/send?phone=$digits&text=$encoded")
        val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return ActionResult.Executed("Opened WhatsApp chat for +$digits")
    }

    private fun toggleFlashlight(enabled: Boolean): ActionResult {
        val manager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            ?: return ActionResult.Failed("Camera service unavailable on this device.")
        val torchCameraId = manager.cameraIdList.firstOrNull { id ->
            val chars = manager.getCameraCharacteristics(id)
            chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
        } ?: manager.cameraIdList.firstOrNull { id ->
            manager.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: return ActionResult.Failed("No flashlight hardware detected on this device.")
        manager.setTorchMode(torchCameraId, enabled)
        return ActionResult.Executed(if (enabled) "Flashlight turned ON." else "Flashlight turned OFF.")
    }

    private fun openBrowser(rawUrl: String): ActionResult {
        val safeUrl = UrlSafety.validateHttpsUrl(rawUrl)
            ?: return ActionResult.Failed("Only valid HTTPS URLs are permitted.")
        val parsed = Uri.parse(safeUrl)
        val intent = Intent(Intent.ACTION_VIEW, parsed).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return ActionResult.Executed("Opened ${parsed.host}")
    }

    private fun openSettings(section: String): ActionResult {
        val intent = when (section.lowercase()) {
            "wifi" -> Intent(Settings.ACTION_WIFI_SETTINGS)
            "bluetooth" -> Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
            "notifications" -> Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
            "app" -> Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
            "sound" -> Intent(Settings.ACTION_SOUND_SETTINGS)
            else -> Intent(Settings.ACTION_SETTINGS)
        }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return ActionResult.Executed("Opened Android $section settings.")
    }

    private fun shareText(text: String): ActionResult {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(sendIntent, "Share via")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
        return ActionResult.Executed("Opened Android share sheet.")
    }

    fun readDeviceInfo(): String {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val batteryPct = if (level >= 0 && scale > 0) "${(level * 100) / scale}%" else "Unknown"

        val stat = StatFs(Environment.getDataDirectory().path)
        val availGb = stat.availableBytes / (1024.0 * 1024.0 * 1024.0)
        val totalGb = stat.totalBytes / (1024.0 * 1024.0 * 1024.0)

        return buildString {
            append("${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}")
            append(" · Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            append(" · Battery: $batteryPct")
            append(" · Storage: ${"%.1f".format(availGb)} GB free / ${"%.1f".format(totalGb)} GB")
        }
    }
}
