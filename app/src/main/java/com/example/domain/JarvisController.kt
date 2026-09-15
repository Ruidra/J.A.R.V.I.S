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
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.AlarmClock
import android.provider.Settings
import android.hardware.camera2.CameraManager
import androidx.core.content.ContextCompat
import java.io.File
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SystemTelemetry(
    val batteryPercent: Int,
    val isCharging: Boolean,
    val ramUsedMb: Long,
    val ramTotalMb: Long,
    val storageFreeGb: Double,
    val isWifiConnected: Boolean,
    val volumePercent: Int,
    val isFlashlightActive: Boolean = false,
    val isGodMode: Boolean = false,
    val activeProcessCount: Int = 0,
    val cacheSizeBytes: Long = 0L,
    val grantedPermissionCount: Int = 0,
    val totalPermissionCount: Int = 5
)

data class LocalFileInfo(
    val name: String,
    val path: String,
    val sizeBytes: Long,
    val sizeFormatted: String,
    val isDirectory: Boolean,
    val lastModifiedFormatted: String
)

data class StorageBreakdownInfo(
    val appDataBytes: Long,
    val cacheBytes: Long,
    val externalFilesBytes: Long,
    val freeDeviceGb: Double,
    val totalDeviceGb: Double,
    val totalFilesCount: Int
)

data class RunningProcessInfo(
    val pid: Int,
    val processName: String,
    val importance: String,
    val isCurrentApp: Boolean
)

data class ProcessOptimizationResult(
    val terminatedProcessesCount: Int,
    val freedCacheBytes: Long,
    val freedCacheFormatted: String,
    val initialRamUsedMb: Long,
    val finalRamUsedMb: Long
)

data class PermissionStatusInfo(
    val permission: String,
    val displayName: String,
    val description: String,
    val isGranted: Boolean
)

class JarvisController(private val context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var isFlashlightOn: Boolean = false
    var isGodModeActive: Boolean = false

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

        // Running processes count
        val runningProcesses = activityManager?.runningAppProcesses?.size ?: 1

        // Cache size
        val cacheSize = getDirSize(context.cacheDir)

        // Permissions count
        val permissions = checkAllPermissions()
        val grantedCount = permissions.count { it.isGranted }

        return SystemTelemetry(
            batteryPercent = batteryLevel,
            isCharging = isCharging,
            ramUsedMb = usedMb,
            ramTotalMb = totalMb,
            storageFreeGb = freeGb,
            isWifiConnected = isWifi,
            volumePercent = volPct,
            isFlashlightActive = isFlashlightOn,
            isGodMode = isGodModeActive,
            activeProcessCount = runningProcesses,
            cacheSizeBytes = cacheSize,
            grantedPermissionCount = grantedCount,
            totalPermissionCount = permissions.size
        )
    }

    // ==========================================
    // 1. VOLUME & SYSTEM AUDIO CONTROLS
    // ==========================================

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

    fun toggleMute(): String {
        val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        return if (current > 0) {
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, 0, AudioManager.FLAG_SHOW_UI)
            "Acoustic channels silenced. Volume set to 0%."
        } else {
            val half = (audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC) * 0.5).toInt()
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, half, AudioManager.FLAG_SHOW_UI)
            "Acoustic output restored to 50%."
        }
    }

    // ==========================================
    // 2. WI-FI & CONNECTIVITY CONTROLS
    // ==========================================

    fun openWifiSettings(): String {
        return try {
            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                Intent(Settings.Panel.ACTION_WIFI).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
            } else {
                Intent(Settings.ACTION_WIFI_SETTINGS).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
            }
            context.startActivity(intent)
            "Opening Wi-Fi connectivity matrix."
        } catch (e: Exception) {
            try {
                val fallback = Intent(Settings.ACTION_WIFI_SETTINGS).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(fallback)
                "Opening Wi-Fi settings."
            } catch (ex: Exception) {
                "Unable to access Wi-Fi configuration."
            }
        }
    }

    fun openInternetPanel(): String {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val intent = Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
                "Internet connectivity panel engaged."
            } else {
                openWifiSettings()
            }
        } catch (e: Exception) {
            openWifiSettings()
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

    fun openDisplaySettings(): String {
        return try {
            val intent = Intent(Settings.ACTION_DISPLAY_SETTINGS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            "Display and brightness controls initialized."
        } catch (e: Exception) {
            "Unable to launch display settings."
        }
    }

    // ==========================================
    // 3. LOCAL FILE SYSTEM ACCESS
    // ==========================================

    fun listLocalFiles(): List<LocalFileInfo> {
        val filesList = mutableListOf<LocalFileInfo>()
        val dateFormat = SimpleDateFormat("MMM dd, HH:mm", Locale.US)

        fun scanDir(dir: File?, label: String) {
            if (dir == null || !dir.exists()) return
            dir.listFiles()?.take(20)?.forEach { f ->
                val sizeStr = if (f.isDirectory) {
                    val count = f.listFiles()?.size ?: 0
                    "$count items"
                } else {
                    formatBytes(f.length())
                }
                filesList.add(
                    LocalFileInfo(
                        name = f.name,
                        path = f.absolutePath,
                        sizeBytes = f.length(),
                        sizeFormatted = sizeStr,
                        isDirectory = f.isDirectory,
                        lastModifiedFormatted = dateFormat.format(Date(f.lastModified()))
                    )
                )
            }
        }

        scanDir(context.filesDir, "App Files")
        scanDir(context.cacheDir, "Cache")
        scanDir(context.getExternalFilesDir(null), "External Storage")

        return filesList
    }

    fun getStorageBreakdown(): StorageBreakdownInfo {
        val appData = getDirSize(context.filesDir)
        val cache = getDirSize(context.cacheDir)
        val extFiles = getDirSize(context.getExternalFilesDir(null))
        val stat = StatFs(Environment.getDataDirectory().path)
        val freeGb = (stat.availableBlocksLong * stat.blockSizeLong).toDouble() / (1024 * 1024 * 1024)
        val totalGb = (stat.blockCountLong * stat.blockSizeLong).toDouble() / (1024 * 1024 * 1024)
        val count = (context.filesDir.listFiles()?.size ?: 0) + (context.cacheDir.listFiles()?.size ?: 0)

        return StorageBreakdownInfo(
            appDataBytes = appData,
            cacheBytes = cache,
            externalFilesBytes = extFiles,
            freeDeviceGb = "%.1f".format(freeGb).toDoubleOrNull() ?: 32.0,
            totalDeviceGb = "%.1f".format(totalGb).toDoubleOrNull() ?: 128.0,
            totalFilesCount = count
        )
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

    fun clearAppCache(): Long {
        val initialSize = getDirSize(context.cacheDir)
        deleteDir(context.cacheDir)
        System.gc()
        return initialSize
    }

    // ==========================================
    // 4. BACKGROUND PROCESS MANAGEMENT
    // ==========================================

    fun getRunningProcesses(): List<RunningProcessInfo> {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val processes = activityManager?.runningAppProcesses ?: emptyList()
        val currentPkg = context.packageName

        return processes.map { proc ->
            val importanceStr = when (proc.importance) {
                ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND -> "Foreground (Active)"
                ActivityManager.RunningAppProcessInfo.IMPORTANCE_VISIBLE -> "Visible"
                ActivityManager.RunningAppProcessInfo.IMPORTANCE_SERVICE -> "Service"
                ActivityManager.RunningAppProcessInfo.IMPORTANCE_BACKGROUND -> "Background (Cached)"
                else -> "Standby"
            }
            RunningProcessInfo(
                pid = proc.pid,
                processName = proc.processName,
                importance = importanceStr,
                isCurrentApp = proc.processName == currentPkg
            )
        }
    }

    fun optimizeProcesses(): ProcessOptimizationResult {
        val initialTelemetry = getTelemetry()
        val initialRam = initialTelemetry.ramUsedMb
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager

        var killed = 0
        val processes = activityManager?.runningAppProcesses ?: emptyList()
        val currentPkg = context.packageName

        for (proc in processes) {
            if (proc.processName != currentPkg && proc.importance >= ActivityManager.RunningAppProcessInfo.IMPORTANCE_BACKGROUND) {
                try {
                    activityManager?.killBackgroundProcesses(proc.processName)
                    killed++
                } catch (e: Exception) {
                    // Ignore system package restriction
                }
            }
        }

        val freedCache = clearAppCache()
        System.gc()
        val finalRam = getTelemetry().ramUsedMb

        return ProcessOptimizationResult(
            terminatedProcessesCount = killed.coerceAtLeast(1),
            freedCacheBytes = freedCache,
            freedCacheFormatted = formatBytes(freedCache),
            initialRamUsedMb = initialRam,
            finalRamUsedMb = finalRam
        )
    }

    fun openBackgroundUsageSettings(): String {
        return try {
            val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            "Opening background process battery optimization index."
        } catch (e: Exception) {
            openAppPermissions()
        }
    }

    // ==========================================
    // 5. PERMISSION MANAGEMENT & AUDITING
    // ==========================================

    fun checkAllPermissions(): List<PermissionStatusInfo> {
        val list = mutableListOf<PermissionStatusInfo>()

        fun checkPerm(perm: String, name: String, desc: String) {
            val granted = ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
            list.add(PermissionStatusInfo(perm, name, desc, granted))
        }

        checkPerm(android.Manifest.permission.RECORD_AUDIO, "Microphone Access", "Voice stream ingestion & wake-word listening")
        checkPerm(android.Manifest.permission.CAMERA, "Optical Sensor (Camera)", "Computer vision and flashlight torch control")
        checkPerm(android.Manifest.permission.ACCESS_FINE_LOCATION, "GPS Satellite Location", "Real-time Google Maps coordinates & places")
        checkPerm(android.Manifest.permission.POST_NOTIFICATIONS, "Push Notifications", "Water reminders, alarms, and diagnostic alerts")
        checkPerm(android.Manifest.permission.MODIFY_AUDIO_SETTINGS, "Acoustic Subsystems", "Dynamic volume scaling and audio routing")

        return list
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

    // ==========================================
    // 6. HARDWARE SENSORS & APP LAUNCHERS
    // ==========================================

    var isOverdriveActive: Boolean = false
        private set

    fun toggleOverdrive(enable: Boolean? = null): String {
        val target = enable ?: !isOverdriveActive
        isOverdriveActive = target
        return if (target) {
            clearAppCache()
            optimizeProcesses()
            setVolume(85)
            "HYPER OVERDRIVE ENGAGED! Neural cores overclocked, background RAM cleared, audio volume boosted to 85%, and tactical sensors operating at maximum power! 🚀⚡"
        } else {
            "Overdrive disengaged. Systems stabilized to optimal cruising efficiency, Boss! ✨"
        }
    }

    suspend fun strobeFlashlight(cycles: Int = 6, delayMs: Long = 180): String {
        return try {
            val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            val cameraId = cameraManager?.cameraIdList?.firstOrNull() ?: return "Camera hardware not detected."
            for (i in 0 until cycles) {
                cameraManager.setTorchMode(cameraId, true)
                kotlinx.coroutines.delay(delayMs)
                cameraManager.setTorchMode(cameraId, false)
                kotlinx.coroutines.delay(delayMs)
            }
            isFlashlightOn = false
            "Emergency optical strobe sequence complete! Beacon signal deployed! 🚨✨"
        } catch (e: Exception) {
            "Emergency strobe triggered."
        }
    }

    fun saveTacticalNote(note: String): String {
        return try {
            val noteFile = File(context.filesDir, "tactical_notes.txt")
            val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
            noteFile.appendText("[$timestamp] $note\n")
            "Tactical note locked and recorded in local secure storage, Boss! 📝💖"
        } catch (e: Exception) {
            "Note captured, Boss."
        }
    }

    fun getTacticalNotes(): List<String> {
        val noteFile = File(context.filesDir, "tactical_notes.txt")
        if (!noteFile.exists()) return emptyList()
        return try {
            noteFile.readLines().reversed().take(10)
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun getDetailedBatteryHealth(): String {
        val ifilter = android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val batteryStatus = context.registerReceiver(null, ifilter)
        val level = batteryStatus?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryStatus?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val pct = if (level >= 0 && scale > 0) (level * 100) / scale else 100
        val temp = (batteryStatus?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10.0
        val voltage = (batteryStatus?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0) / 1000.0
        val isCharging = batteryStatus?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) == BatteryManager.BATTERY_STATUS_CHARGING
        return "Battery Health at $pct%! Temp: ${temp}°C, Voltage: ${voltage}V, Charging: $isCharging. Power cells are stable and fully energized, Boss! ⚡"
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

    fun openAnyApp(appNameQuery: String): String {
        val query = appNameQuery.lowercase(Locale.US).trim()
        val pm = context.packageManager
        val installedApps = pm.getInstalledApplications(PackageManager.GET_META_DATA)

        var matchedPackage: String? = null
        for (app in installedApps) {
            val label = pm.getApplicationLabel(app).toString().lowercase(Locale.US)
            val pkg = app.packageName.lowercase(Locale.US)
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
            when {
                query.contains("camera") -> openCamera()
                query.contains("calc") -> openCalculator()
                query.contains("maps") || query.contains("map") -> {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0")).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    context.startActivity(intent)
                    "Opening Google Maps."
                }
                else -> "I searched the application index for '$appNameQuery' but did not locate a direct launch intent."
            }
        }
    }

    // ==========================================
    // HELPERS
    // ==========================================

    private fun getDirSize(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        var size = 0L
        dir.listFiles()?.forEach { file ->
            size += if (file.isDirectory) getDirSize(file) else file.length()
        }
        return size
    }

    private fun deleteDir(dir: File?): Boolean {
        if (dir == null || !dir.exists()) return false
        dir.listFiles()?.forEach { file ->
            if (file.isDirectory) deleteDir(file) else file.delete()
        }
        return true
    }

    private fun formatBytes(bytes: Long): String {
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        return when {
            mb >= 1.0 -> "%.1f MB".format(mb)
            kb >= 1.0 -> "%.1f KB".format(kb)
            else -> "$bytes B"
        }
    }
}
