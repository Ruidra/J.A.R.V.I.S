package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class JarvisBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            val prefs = context.getSharedPreferences("jarvis_background_prefs", Context.MODE_PRIVATE)
            val autoRunEnabled = prefs.getBoolean("auto_run_on_boot", true)
            if (autoRunEnabled) {
                try {
                    JarvisBackgroundService.start(context, showOrb = true)
                } catch (_: Exception) {
                }
            }
        }
    }
}
