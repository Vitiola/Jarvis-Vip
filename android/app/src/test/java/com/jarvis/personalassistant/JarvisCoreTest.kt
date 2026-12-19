package com.jarvis.personalassistant

import com.jarvis.personalassistant.core.automation.ActionRegistry
import com.jarvis.personalassistant.core.automation.ActionResult
import com.jarvis.personalassistant.core.automation.DefaultActions
import com.jarvis.personalassistant.core.memory.MemoryValidator
import com.jarvis.personalassistant.core.update.SemverComparator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JarvisCoreTest {
    @Test
    fun rejectsSecretsInOrdinaryMemory() {
        assertTrue(MemoryValidator.containsSensitiveSecret("api_key=sk-test-123456"))
        assertTrue(MemoryValidator.containsSensitiveSecret("My password: mySecretValue"))
        assertFalse(MemoryValidator.containsSensitiveSecret("Exam is next Thursday at 10 AM"))
    }

    @Test
    fun sanitizesFtsQueriesSafely() {
        assertEquals("exam* thursday*", MemoryValidator.sanitizeFtsQuery("exam, thursday!"))
    }

    @Test
    fun enforcesActionConfirmationAndPermissions() {
        val registry = ActionRegistry().also { DefaultActions.registerAll(it) }
        val needsConfirm = registry.validateInvocation(
            actionId = "phone.dial",
            params = mapOf("phoneNumber" to "9876543210"),
            grantedPermissions = emptySet(),
            userConfirmed = false
        )
        assertTrue(needsConfirm is ActionResult.ConfirmationRequired)

        val missingPerm = registry.validateInvocation(
            actionId = "device.flashlight",
            params = mapOf("enabled" to "true"),
            grantedPermissions = emptySet(),
            userConfirmed = true
        )
        assertTrue(missingPerm is ActionResult.Denied)
    }

    @Test
    fun comparesSemanticVersionsCorrectly() {
        assertTrue(SemverComparator.isNewer("0.1.0", "v0.2.0"))
        assertFalse(SemverComparator.isNewer("1.0.0", "1.0.0"))
        assertFalse(SemverComparator.isNewer("1.2.0", "1.1.9"))
    }
}
