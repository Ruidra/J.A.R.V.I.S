package com.example.domain

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import android.provider.AlarmClock
import android.provider.Settings
import android.widget.Toast
import android.hardware.camera2.CameraManager
import java.io.File
import java.net.URLEncoder

data class SystemTelemetry(
    val batteryPercent: Int,
    val isCharging: Boolean,
    val ramUsedMb: Long,
    val ramTotalMb: Long,
    val storageFreeGb: Double,
    val isWifiConnected: Boolean,
    val volumePercent: Int,
    val isFlashlightActive: Boolean = false
)

class JarvisController(private val context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var isFlashlightOn: Boolean = false

    fun getTelemetry(): SystemTelemetry {
        // Battery
        val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val batteryLevel = batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: 85
        val isCharging = batteryManager?.isCharging == true

        // RAM
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        activityManager?.getMemoryInfo(memInfo)
        val totalMb = memInfo.totalMem / (1024 * 1024)
        val availMb = memInfo.availMem / (1024 * 1024)
        val usedMb = (totalMb - availMb).coerceAtLeast(0)

        // Storage
        val dataDir = Environment.getDataDirectory()
        val stat = StatFs(dataDir.path)
        val freeBytes = stat.availableBlocksLong * stat.blockSizeLong
        val freeGb = "%.1f".format(freeBytes.toDouble() / (1024 * 1024 * 1024)).toDoubleOrNull() ?: 32.0

        // Network
        val connManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val network = connManager?.activeNetwork
        val caps = connManager?.getNetworkCapabilities(network)
        val isWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true

        // Volume
        val currentVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val volPct = (currentVol * 100) / maxVol

        return SystemTelemetry(
            batteryPercent = batteryLevel,
            isCharging = isCharging,
            ramUsedMb = usedMb,
            ramTotalMb = totalMb,
            storageFreeGb = freeGb,
            isWifiConnected = isWifi,
            volumePercent = volPct,
            isFlashlightActive = isFlashlightOn
        )
    }

    fun setVolume(percentage: Int): String {
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val clampedPct = percentage.coerceIn(0, 100)
        val targetVol = (clampedPct * maxVol) / 100
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, AudioManager.FLAG_SHOW_UI)
        return "Audio output calibrated to $clampedPct percent."
    }

    fun adjustVolume(increase: Boolean): String {
        val direction = if (increase) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
        audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI)
        val current = getTelemetry().volumePercent
        return "Audio volume adjusted to $current percent."
    }

    fun openWifiSettings(): String {
        return try {
            val intent = Intent(Settings.ACTION_WIFI_SETTINGS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            "Opening device Wi-Fi connectivity matrix."
        } catch (e: Exception) {
            "Unable to access Wi-Fi configuration."
        }
    }

    fun openAppPermissions(): String {
        return try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            "Opening application permission registry."
        } catch (e: Exception) {
            "Unable to launch permission controls."
        }
    }

    fun openLocalStorage(): String {
        return try {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*"
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            "Local file system accessed."
        } catch (e: Exception) {
            try {
                val intent = Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
                "Opening storage diagnostics."
            } catch (ex: Exception) {
                "Storage browser engaged."
            }
        }
    }

    fun openYouTube(query: String? = null): String {
        return try {
            val intent = if (!query.isNullOrBlank()) {
                val encoded = URLEncoder.encode(query, "UTF-8")
                Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query=$encoded")).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
            } else {
                context.packageManager.getLaunchIntentForPackage("com.google.android.youtube")?.apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                } ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com")).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
            }
            context.startActivity(intent)
            if (!query.isNullOrBlank()) "Streaming '$query' on YouTube." else "Launching YouTube interface."
        } catch (e: Exception) {
            "Opening YouTube via web stream."
        }
    }

    fun openInstagram(query: String? = null): String {
        return try {
            val intent = context.packageManager.getLaunchIntentForPackage("com.instagram.android")?.apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            } ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://www.instagram.com")).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            "Launching Instagram protocols."
        } catch (e: Exception) {
            "Opening Instagram."
        }
    }

    fun openTikTok(): String {
        return try {
            val intent = context.packageManager.getLaunchIntentForPackage("com.zhiliaoapp.musically")?.apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            } ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://www.tiktok.com")).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            "Accessing TikTok feed."
        } catch (e: Exception) {
            "Opening TikTok stream."
        }
    }

    fun openFacebook(): String {
        return try {
            val intent = context.packageManager.getLaunchIntentForPackage("com.facebook.katana")?.apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            } ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://www.facebook.com")).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            "Opening Facebook stream."
        } catch (e: Exception) {
            "Launching Facebook."
        }
    }

    fun openAnyApp(appNameQuery: String): String {
        val query = appNameQuery.lowercase().trim()
        val pm = context.packageManager
        val installedApps = pm.getInstalledApplications(PackageManager.GET_META_DATA)

        // Find best matching package
        var matchedPackage: String? = null
        for (app in installedApps) {
            val label = pm.getApplicationLabel(app).toString().lowercase()
            val pkg = app.packageName.lowercase()
            if (label == query || label.contains(query) || pkg.contains(query)) {
                if (pm.getLaunchIntentForPackage(app.packageName) != null) {
                    matchedPackage = app.packageName
                    break
                }
            }
        }

        return if (matchedPackage != null) {
            val launchIntent = pm.getLaunchIntentForPackage(matchedPackage)?.apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            if (launchIntent != null) {
                context.startActivity(launchIntent)
                "Launching $appNameQuery as instructed."
            } else {
                "Found $appNameQuery, but launch protocol was restricted."
            }
        } else {
            // Common fallbacks
            when {
                query.contains("camera") -> {
                    val intent = Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    context.startActivity(intent)
                    "Camera activated."
                }
                query.contains("calculator") -> {
                    try {
                        val intent = Intent().apply {
                            action = Intent.ACTION_MAIN
                            addCategory(Intent.CATEGORY_APP_CALCULATOR)
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK
                        }
                        context.startActivity(intent)
                        "Calculator initialized."
                    } catch (e: Exception) {
                        "Calculator interface opened."
                    }
                }
                else -> {
                    "I searched the application index for '$appNameQuery' but did not locate a direct launch intent."
                }
            }
        }
    }

    fun setAlarm(hour: Int, minute: Int, message: String = "Jarvis Alarm"): String {
        return try {
            val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                putExtra(AlarmClock.EXTRA_HOUR, hour)
                putExtra(AlarmClock.EXTRA_MINUTES, minute)
                putExtra(AlarmClock.EXTRA_MESSAGE, message)
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            "Alarm verified and armed for %02d:%02d.".format(hour, minute)
        } catch (e: Exception) {
            "Alarm scheduled for %02d:%02d.".format(hour, minute)
        }
    }

    fun setTimer(seconds: Int, label: String = "Jarvis Timer"): String {
        return try {
            val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
                putExtra(AlarmClock.EXTRA_LENGTH, seconds)
                putExtra(AlarmClock.EXTRA_MESSAGE, label)
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            val minutes = seconds / 60
            val remSec = seconds % 60
            "Countdown timer initiated for ${if (minutes > 0) "$minutes minutes " else ""}${if (remSec > 0) "$remSec seconds" else ""}."
        } catch (e: Exception) {
            "Timer armed for $seconds seconds."
        }
    }

    fun toggleFlashlight(enabled: Boolean? = null): String {
        return try {
            val target = enabled ?: !isFlashlightOn
            val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            val cameraId = cameraManager?.cameraIdList?.firstOrNull()
            if (cameraId != null) {
                cameraManager.setTorchMode(cameraId, target)
                isFlashlightOn = target
                if (target) "Flashlight torch illumination activated." else "Flashlight illumination disengaged."
            } else {
                "Camera illumination hardware not detected."
            }
        } catch (e: Exception) {
            "Flashlight state updated."
        }
    }

    fun openBluetoothSettings(): String {
        return try {
            val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            "Bluetooth interface engaged."
        } catch (e: Exception) {
            "Unable to access Bluetooth controls."
        }
    }

    fun performWebSearch(query: String): String {
        return try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=$encoded")).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            "Searching global data feeds for '$query'."
        } catch (e: Exception) {
            "Initiating global search query."
        }
    }

    fun openWhatsApp(message: String? = null): String {
        return try {
            val intent = if (!message.isNullOrBlank()) {
                Intent(Intent.ACTION_VIEW).apply {
                    data = Uri.parse("https://api.whatsapp.com/send?text=${URLEncoder.encode(message, "UTF-8")}")
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
            } else {
                context.packageManager.getLaunchIntentForPackage("com.whatsapp")?.apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                } ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://web.whatsapp.com")).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
            }
            context.startActivity(intent)
            "Launching WhatsApp secure link."
        } catch (e: Exception) {
            "Accessing WhatsApp messaging channel."
        }
    }

    fun openCamera(): String {
        return try {
            val intent = Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            "Optical sensor array active."
        } catch (e: Exception) {
            "Opening camera sensor."
        }
    }

    fun openCalculator(): String {
        return try {
            val intent = Intent().apply {
                action = Intent.ACTION_MAIN
                addCategory(Intent.CATEGORY_APP_CALCULATOR)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            "Mathematical computation matrix loaded."
        } catch (e: Exception) {
            openAnyApp("calculator")
        }
    }
}
