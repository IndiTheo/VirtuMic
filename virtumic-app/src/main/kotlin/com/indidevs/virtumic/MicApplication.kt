package com.indidevs.virtumic

import android.app.Application
import com.indidevs.android.privilegehub.PrivilegeHub
import com.indidevs.android.privilegehub.PrivilegeStatus
import com.indidevs.virtumic.core.VMicEngine
import com.indidevs.virtumic.data.repository.DefaultSettingsRepository
import com.indidevs.virtumic.dependencies.VMicAppContainer
import com.indidevs.virtumic.service.integration.VMicEngineProvider
import com.indidevs.virtumic.troubleshooting.TroubleshootingLauncher
import java.security.Security
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.bouncycastle.jce.provider.BouncyCastleProvider

class MicApplication : Application(), VMicEngineProvider {
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    val appContainer by lazy { VMicAppContainer(this, applicationScope) }

    @Volatile
    override var engine: VMicEngine? = null
        private set

    override fun onCreate() {
        // Initialize BouncyCastle for ADB TLS support
        Security.addProvider(BouncyCastleProvider())

        super.onCreate()

        // Register privilege providers
        PrivilegeHub.register(
            provider = appContainer.adbPrivilegeProvider,
            displayName = "Wireless ADB",
            priority = 50
        )
        PrivilegeHub.register(
            provider = appContainer.shizukuPrivilegeProvider,
            displayName = "Shizuku",
            priority = 75
        )
        PrivilegeHub.register(
            provider = appContainer.systemPrivilegeProvider,
            displayName = "System",
            priority = 100
        )

        // Sync initial privilege mode and trace collection from settings and detect system module
        applicationScope.launch(Dispatchers.IO) {
            val settings = DefaultSettingsRepository(this@MicApplication)
            PrivilegeHub.initialize(settings.getPrivilegeMode())
            if (settings.isTraceCollectionEnabled()) {
                TroubleshootingLauncher.init(this@MicApplication)
            }
        }

        // Manage engine lifecycle based on privilege status
        applicationScope.launch {
            PrivilegeHub.state.collect { state ->
                if (state.status == PrivilegeStatus.PROVIDED && state.isAlive) {
                    if (engine == null) {
                        engine = VMicEngine(this@MicApplication)
                    }
                } else {
                    engine = null
                }
            }
        }
    }
}
