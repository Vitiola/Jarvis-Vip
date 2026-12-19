package com.jarvis.personalassistant.core.notifications

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.jarvis.personalassistant.JarvisApplication
import com.jarvis.personalassistant.core.database.NotificationLogEntity
import com.jarvis.personalassistant.core.memory.MemoryValidator
import com.jarvis.personalassistant.core.security.CredentialVault
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Pure privacy filter ensuring OTPs, passwords, 2FA prompts, and authenticator
 * alerts are never persisted inside the local Room notification history.
 */
object NotificationPrivacyFilter {
    private val blockedPackageKeywords = listOf(
        "authenticator",
        "bitwarden",
        "1password",
        "onepassword",
        "keepass",
        "lastpass",
        "dashlane",
        "authy",
        "proton.android.pass"
    )

    private val sensitiveContentPatterns = listOf(
        Regex("(?i)\\b(otp|one[-\\s]?time\\s+(password|passcode|code)|verification\\s+code|security\\s+code|2fa|two[-\\s]?factor|login\\s+code|passcode|cvv|pin\\s+is)\\b"),
        Regex("(?i)\\bdo\\s+not\\s+share\\b"),
        Regex("(?i)\\b(transaction|debited|credited)\\b.*\\b(rs\\.?|inr|\\$)\\b")
    )

    fun shouldIgnore(packageName: String, title: String, text: String): Boolean {
        val pkgLower = packageName.lowercase()
        if (blockedPackageKeywords.any { pkgLower.contains(it) }) return true
        val combined = "$title\n$text"
        if (MemoryValidator.containsSensitiveSecret(combined)) return true
        return sensitiveContentPatterns.any { it.containsMatchIn(combined) }
    }
}

/**
 * Opt-in NotificationListenerService. Reads notification summaries strictly when
 * the user grants Android Notification Access AND enables capture in JARVIS settings.
 */
class JarvisNotificationListenerService : NotificationListenerService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val statusNotification = sbn ?: return
        val pkg = statusNotification.packageName ?: return
        if (pkg == packageName) return

        val app = application as? JarvisApplication ?: return
        if (!app.vault.getBoolean(CredentialVault.KEY_NOTIFICATION_CAPTURE, false)) return

        val notification = statusNotification.notification ?: return
        if ((notification.flags and Notification.FLAG_ONGOING_EVENT) != 0) return
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return
        if (notification.visibility == Notification.VISIBILITY_SECRET) return

        val extras = notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        if (title.isBlank() && text.isBlank()) return
        if (NotificationPrivacyFilter.shouldIgnore(pkg, title, text)) return

        val appLabel = try {
            val info = packageManager.getApplicationInfo(pkg, 0)
            packageManager.getApplicationLabel(info).toString()
        } catch (_: Exception) {
            pkg
        }

        val entry = NotificationLogEntity(
            id = "${statusNotification.key}_${statusNotification.postTime}_${UUID.randomUUID().toString().take(6)}",
            packageName = pkg,
            appLabel = appLabel,
            title = title.take(120),
            text = text.take(400),
            postedAt = statusNotification.postTime
        )

        serviceScope.launch {
            app.database.notificationLogDao().upsert(entry)
            val weekAgo = System.currentTimeMillis() - (7L * 24 * 60 * 60 * 1000)
            app.database.notificationLogDao().deleteOlderThan(weekAgo)
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        fun isAccessGranted(context: Context): Boolean {
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ) ?: return false
            val component = ComponentName(context, JarvisNotificationListenerService::class.java)
            return enabled.split(":").any {
                ComponentName.unflattenFromString(it) == component
            }
        }
    }
}
