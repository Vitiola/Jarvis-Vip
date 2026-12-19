package com.jarvis.personalassistant

import android.app.Application
import com.jarvis.personalassistant.core.ai.OfflineRuleProvider
import com.jarvis.personalassistant.core.automation.ActionRegistry
import com.jarvis.personalassistant.core.automation.DefaultActions
import com.jarvis.personalassistant.core.database.JarvisDatabase
import com.jarvis.personalassistant.core.memory.MemoryEngine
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
    lateinit var offlineProvider: OfflineRuleProvider
        private set

    override fun onCreate() {
        super.onCreate()
        database = JarvisDatabase.build(this)
        vault = CredentialVault(this)
        memoryEngine = MemoryEngine(database.memoryDao())
        actionRegistry = ActionRegistry().also { DefaultActions.registerAll(it) }
        offlineProvider = OfflineRuleProvider()
    }
}
