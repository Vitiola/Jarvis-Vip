package com.jarvis.personalassistant

import com.jarvis.personalassistant.core.ai.AiMessage
import com.jarvis.personalassistant.core.ai.AiRequest
import com.jarvis.personalassistant.core.ai.GeminiPayloadCodec
import com.jarvis.personalassistant.core.automation.ActionRegistry
import com.jarvis.personalassistant.core.automation.ActionResult
import com.jarvis.personalassistant.core.automation.DefaultActions
import com.jarvis.personalassistant.core.automation.UrlSafety
import com.jarvis.personalassistant.core.memory.MemoryValidator
import com.jarvis.personalassistant.core.notifications.NotificationPrivacyFilter
import com.jarvis.personalassistant.core.opportunities.OfficialOpportunityPortals
import com.jarvis.personalassistant.core.update.GitHubReleaseChecker
import com.jarvis.personalassistant.core.update.SemverComparator
import com.jarvis.personalassistant.core.update.UpdateCheckResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JarvisCoreTest {
    @Test
    fun rejectsSecretsInOrdinaryMemory() {
        assertTrue(MemoryValidator.containsSensitiveSecret("api_key=sk-test-123456"))
        assertTrue(MemoryValidator.containsSensitiveSecret("My password: mySecretValue"))
        assertTrue(MemoryValidator.containsSensitiveSecret("OTP=482910"))
        assertFalse(MemoryValidator.containsSensitiveSecret("Exam is next Thursday at 10 AM"))
    }

    @Test
    fun sanitizesFtsQueriesSafely() {
        assertEquals("exam* thursday*", MemoryValidator.sanitizeFtsQuery("exam, thursday!"))
        assertEquals("", MemoryValidator.sanitizeFtsQuery("a !"))
    }

    @Test
    fun enforcesActionConfirmationAndPermissions() {
        val registry = ActionRegistry().also { DefaultActions.registerAll(it) }
        assertTrue(registry.list().size >= 10)

        val dialConfirm = registry.validateInvocation(
            actionId = "phone.dial",
            params = mapOf("phoneNumber" to "9876543210"),
            grantedPermissions = emptySet(),
            userConfirmed = false
        )
        assertTrue(dialConfirm is ActionResult.ConfirmationRequired)

        val whatsappConfirm = registry.validateInvocation(
            actionId = "whatsapp.chat",
            params = mapOf("phoneNumber" to "919876543210", "body" to "Hello"),
            grantedPermissions = emptySet(),
            userConfirmed = false
        )
        assertTrue(whatsappConfirm is ActionResult.ConfirmationRequired)

        val missingPerm = registry.validateInvocation(
            actionId = "device.flashlight",
            params = mapOf("enabled" to "true"),
            grantedPermissions = emptySet(),
            userConfirmed = true
        )
        assertTrue(missingPerm is ActionResult.Denied)

        val missingParam = registry.validateInvocation(
            actionId = "browser.open",
            params = emptyMap(),
            grantedPermissions = emptySet(),
            userConfirmed = true
        )
        assertTrue(missingParam is ActionResult.InvalidArguments)
    }

    @Test
    fun geminiCodecBuildsRequestAndParsesResponses() {
        val req = AiRequest(
            messages = listOf(
                AiMessage("user", "Namaste"),
                AiMessage("assistant", "Namaste! Kaise madad karoon?"),
                AiMessage("user", "Kal exam hai")
            ),
            relevantMemories = listOf("Studying agriculture"),
            systemPrompt = "You are JARVIS.",
            languageTag = "hi-IN"
        )
        val payload = GeminiPayloadCodec.buildRequestJson(req)
        assertTrue(payload.contains("Studying agriculture"))
        assertTrue(payload.contains("Hindi"))
        assertTrue(payload.contains("\"role\":\"model\""))

        val sampleOk = """
            {"candidates":[{"content":{"parts":[{"text":"All the best for your exam!"}]}}]}
        """.trimIndent()
        assertEquals("All the best for your exam!", GeminiPayloadCodec.parseResponseText(sampleOk))

        val sampleErr = """{"error":{"message":"API key not valid."}}"""
        assertEquals("API key not valid.", GeminiPayloadCodec.parseErrorMessage(sampleErr))
        assertNull(GeminiPayloadCodec.parseResponseText("{}"))
        assertEquals("gemini-3.5-flash-lite", GeminiPayloadCodec.sanitizeModelName("bad model!"))
        assertEquals("gemini-3.5-flash-lite", GeminiPayloadCodec.sanitizeModelName("gemini-2.5-flash"))
        assertEquals("gemini-3.5-flash-lite", GeminiPayloadCodec.sanitizeModelName("models/gemini-3.5-flash-lite"))
        assertEquals("gemini-2.5-pro", GeminiPayloadCodec.sanitizeModelName("models/gemini-2.5-pro"))
    }

    @Test
    fun comparesSemanticVersionsCorrectly() {
        assertTrue(SemverComparator.isNewer("0.1.0", "v0.2.0"))
        assertFalse(SemverComparator.isNewer("1.0.0", "1.0.0"))
        assertFalse(SemverComparator.isNewer("1.2.0", "1.1.9"))
    }

    @Test
    fun releaseCheckerRejectsDraftPrereleaseAndUnsignedApks() {
        val unsignedOnly = """
            [{"tag_name":"v1.0.0","draft":false,"prerelease":false,"published_at":"2026-01-01T00:00:00Z",
              "assets":[{"name":"JARVIS-unsigned.apk","size":1024,"browser_download_url":"https://github.com/Vitiola/Jarvis-Vip/releases/download/v1.0.0/JARVIS-unsigned.apk"}]}]
        """.trimIndent()
        assertEquals(
            UpdateCheckResult.NoStableReleaseYet,
            GitHubReleaseChecker.parseLatestStable("0.1.0", unsignedOnly)
        )

        val valid = """
            [{"tag_name":"v1.2.0","draft":false,"prerelease":false,"published_at":"2026-05-01T00:00:00Z",
              "assets":[{"name":"JARVIS-v1.2.0.apk","size":12345678,"browser_download_url":"https://github.com/Vitiola/Jarvis-Vip/releases/download/v1.2.0/JARVIS-v1.2.0.apk"}]}]
        """.trimIndent()
        val parsed = GitHubReleaseChecker.parseLatestStable("0.1.0", valid)
        assertTrue(parsed is UpdateCheckResult.UpdateAvailable)
        assertEquals("v1.2.0", (parsed as UpdateCheckResult.UpdateAvailable).tag)

        assertEquals(
            UpdateCheckResult.UpToDate("1.2.0"),
            GitHubReleaseChecker.parseLatestStable("1.2.0", valid)
        )
    }

    @Test
    fun officialOpportunityPortalsUseHttps() {
        assertTrue(OfficialOpportunityPortals.portals.size >= 8)
        OfficialOpportunityPortals.portals.forEach { portal ->
            assertTrue(portal.url.startsWith("https://"))
            assertNotNull(portal.organization)
            assertTrue(portal.title.isNotBlank())
        }
        assertTrue(OfficialOpportunityPortals.portals.any { it.url.contains("hau.ac.in") })
        assertTrue(OfficialOpportunityPortals.portals.any { it.url.contains("icar.org.in") })
        assertTrue(OfficialOpportunityPortals.portals.any { it.url.contains("asrb.org.in") })
    }

    @Test
    fun filtersSensitiveNotificationsAndAuthenticatorApps() {
        assertTrue(
            NotificationPrivacyFilter.shouldIgnore(
                "com.google.android.apps.messaging",
                "Bank Alert",
                "Your OTP is 482910. Do not share with anyone."
            )
        )
        assertTrue(
            NotificationPrivacyFilter.shouldIgnore(
                "com.google.android.apps.authenticator2",
                "Account",
                "123 456"
            )
        )
        assertFalse(
            NotificationPrivacyFilter.shouldIgnore(
                "com.google.android.gm",
                "CCSHAU Notice",
                "Mid-term schedule uploaded on portal."
            )
        )
    }

    @Test
    fun enforcesHttpsOnlyExternalUrls() {
        assertEquals("https://hau.ac.in", UrlSafety.validateHttpsUrl("hau.ac.in"))
        assertEquals("https://icar.org.in/news", UrlSafety.validateHttpsUrl("https://icar.org.in/news"))
        assertNull(UrlSafety.validateHttpsUrl("http://insecure.example.com"))
        assertNull(UrlSafety.validateHttpsUrl("file:///etc/passwd"))
        assertNull(UrlSafety.validateHttpsUrl("javascript:alert(1)"))
        assertNull(UrlSafety.validateHttpsUrl("content://com.android.contacts/contacts"))
        assertNull(UrlSafety.validateHttpsUrl("not a url"))
    }
}
