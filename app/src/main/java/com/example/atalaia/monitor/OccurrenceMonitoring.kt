
package com.example.atalaia.monitor

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

object OccurrenceMonitoring {

    private const val SERVICE_PREFS = "atalaia_monitor_service"
    private const val KEY_ACTIVE = "monitoring_active"

    fun start(context: Context) {
        val intent = Intent(
            context,
            OccurrenceAlertService::class.java
        ).apply {
            action = ProximityConfig.ACTION_START
        }

        ContextCompat.startForegroundService(context, intent)
    }

    fun stop(context: Context) {
        val intent = Intent(
            context,
            OccurrenceAlertService::class.java
        )

        context.stopService(intent)
    }

    fun isActive(context: Context): Boolean {
        return context.getSharedPreferences(
            SERVICE_PREFS,
            Context.MODE_PRIVATE
        ).getBoolean(KEY_ACTIVE, false)
    }
}