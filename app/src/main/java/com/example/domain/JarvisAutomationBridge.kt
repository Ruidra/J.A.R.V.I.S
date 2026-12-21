package com.example.domain

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

interface HumanDeviceController {
    fun performGlobalHome(): Boolean
    fun performGlobalBack(): Boolean
    fun performGlobalRecents(): Boolean
    fun performGlobalNotifications(): Boolean
    fun performGlobalQuickSettings(): Boolean
    fun performGlobalScreenshot(): Boolean
    fun performGlobalLockScreen(): Boolean
    fun tapByText(targetText: String): Boolean
    fun typeText(text: String): Boolean
    fun scroll(direction: String): Boolean
    fun readScreenSummary(): String
}

object JarvisAutomationBridge {
    private val _isAccessibilityConnected = MutableStateFlow(false)
    val isAccessibilityConnected: StateFlow<Boolean> = _isAccessibilityConnected.asStateFlow()

    private val _isOverlayGranted = MutableStateFlow(false)
    val isOverlayGranted: StateFlow<Boolean> = _isOverlayGranted.asStateFlow()

    private val _isBackgroundServiceRunning = MutableStateFlow(false)
    val isBackgroundServiceRunning: StateFlow<Boolean> = _isBackgroundServiceRunning.asStateFlow()

    private val _isFloatingOrbVisible = MutableStateFlow(false)
    val isFloatingOrbVisible: StateFlow<Boolean> = _isFloatingOrbVisible.asStateFlow()

    @Volatile
    var humanController: HumanDeviceController? = null
        private set

    fun attachAccessibilityController(controller: HumanDeviceController?) {
        humanController = controller
        _isAccessibilityConnected.value = controller != null
    }

    fun setBackgroundServiceState(running: Boolean, floatingOrbVisible: Boolean) {
        _isBackgroundServiceRunning.value = running
        _isFloatingOrbVisible.value = floatingOrbVisible
    }

    fun refreshSystemCapabilities(context: Context) {
        _isOverlayGranted.value = Settings.canDrawOverlays(context)
        _isAccessibilityConnected.value = humanController != null || isAccessibilityServiceEnabledInSettings(context)
    }

    fun isAccessibilityServiceEnabledInSettings(context: Context): Boolean {
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        return enabledServices.contains(context.packageName, ignoreCase = true) &&
            enabledServices.contains("JarvisAccessibilityService", ignoreCase = true)
    }

    fun openAccessibilitySettings(context: Context) {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    }

    fun openOverlayPermissionSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        ).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    }
}
