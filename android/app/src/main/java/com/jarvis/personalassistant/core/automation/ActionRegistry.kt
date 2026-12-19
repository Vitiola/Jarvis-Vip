package com.jarvis.personalassistant.core.automation

enum class ConfirmationPolicy { NONE, ALWAYS_ASK }

data class ActionDefinition(
    val id: String,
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
                prompt = "Confirm before executing: ${def.description}"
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
                description = "Launch an installed Android application",
                requiredPermissions = emptyList(),
                confirmationPolicy = ConfirmationPolicy.NONE,
                requiredParams = listOf("packageName")
            )
        )
        registry.register(
            ActionDefinition(
                id = "phone.dial",
                description = "Open the Android dialer with a prepared phone number",
                requiredPermissions = emptyList(),
                confirmationPolicy = ConfirmationPolicy.ALWAYS_ASK,
                requiredParams = listOf("phoneNumber")
            )
        )
        registry.register(
            ActionDefinition(
                id = "message.draft_sms",
                description = "Open SMS composer with a drafted message",
                requiredPermissions = emptyList(),
                confirmationPolicy = ConfirmationPolicy.ALWAYS_ASK,
                requiredParams = listOf("recipient", "body")
            )
        )
        registry.register(
            ActionDefinition(
                id = "device.flashlight",
                description = "Toggle device camera torch",
                requiredPermissions = listOf("android.permission.CAMERA"),
                confirmationPolicy = ConfirmationPolicy.NONE,
                requiredParams = listOf("enabled")
            )
        )
        registry.register(
            ActionDefinition(
                id = "org.create_task",
                description = "Save a local task in Room database",
                requiredPermissions = emptyList(),
                confirmationPolicy = ConfirmationPolicy.NONE,
                requiredParams = listOf("title")
            )
        )
    }
}
