package com.indidevs.virtumic.troubleshooting

import android.content.Context
import com.msabhi.logsense.LogSense
import com.msabhi.logsense.LogSenseConfig

/**
 * Launcher for LogSense troubleshooting integration.
 */
object TroubleshootingLauncher {
    fun init(context: Context) {
        LogSense.init(
            context,
            LogSenseConfig(
                showNotification = false
            )
        )
    }

    fun launch(context: Context) {
        init(context)
        context.startActivity(LogSense.getLaunchIntent(context))
    }
}
