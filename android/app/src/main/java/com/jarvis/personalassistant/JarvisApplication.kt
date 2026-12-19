package com.jarvis.personalassistant

import android.app.Application
import com.jarvis.personalassistant.core.ai.GeminiApiProvider
import com.jarvis.personalassistant.core.ai.OfflineRuleProvider
import com.jarvis.personalassistant.core.automation.ActionRegistry
import com.jarvis.personalassistant.core.automation.AndroidActionExecutor
import com.jarvis.personalassistant.core.automation.DefaultActions
import com.jarvis.personalassistant.core.database.JarvisDatabase
import com.jarvis.personalassistant.core.memory.MemoryEngine
import com.jarvis.personalassistant.core.scheduler.ReminderWorker
import com.jarvis.personalassistant.core.security.CredentialVault

class JarvisApplication : Application() {
    lateinit var database: JarvisDatabase
        private set
    lateinit var vault: CredentialVault
        private set
    lateinit var memoryEngine: MemoryEngine
        private set
    lateinit var actionRegistry: ActionRegistry
        private set
    lateinit var actionExecutor: AndroidActionExecutor
        private set
    lateinit var geminiProvider: GeminiApiProvider
        private set
    lateinit var offlineProvider: OfflineRuleProvider
        private set

    override fun onCreate() {
        super.onCreate()
        ReminderWorker.ensureChannel(this)
        database = JarvisDatabase.build(this)
        vault = CredentialVault(this)
        memoryEngine = MemoryEngine(database.memoryDao())
        actionRegistry = ActionRegistry().also { DefaultActions.registerAll(it) }
        actionExecutor = AndroidActionExecutor(this, actionRegistry)
        geminiProvider = GeminiApiProvider(
            apiKeyProvider = { vault.getApiKey("gemini") },
            modelProvider = {
                vault.getSetting(
                    CredentialVault.KEY_GEMINI_MODEL,
                    CredentialVault.DEFAULT_GEMINI_MODEL
                )
            }
        )
        offlineProvider = OfflineRuleProvider()
    }
}
