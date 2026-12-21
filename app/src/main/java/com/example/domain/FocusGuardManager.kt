package com.example.domain

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class FocusProfile(
    val id: String,
    val title: String,
    val titleBn: String,
    val defaultMinutes: Int,
    val description: String
) {
    DEEP_STUDY("DEEP_STUDY", "Deep Study", "মনোযোগী পড়াশোনা", 45, "Blocks social & video feeds for deep study"),
    WORK_SPRINT("WORK_SPRINT", "Focus Sprint", "কাজের ফোকাস", 25, "Pomodoro 25m high-output work block"),
    SOCIAL_DETOX("SOCIAL_DETOX", "Social Detox", "সোশ্যাল ডিটক্স", 60, "Locks Reels, TikTok, Shorts & Feeds"),
    SLEEP_SHIELD("SLEEP_SHIELD", "Sleep Shield", "ঘুমের সুরক্ষা", 90, "Quiet late-night distraction shield")
}

data class BlockableAppInfo(
    val packageName: String,
    val appName: String,
    val isBlocked: Boolean
)

data class FocusGuardState(
    val isActive: Boolean = false,
    val profile: FocusProfile = FocusProfile.WORK_SPRINT,
    val durationMinutes: Int = 25,
    val remainingSeconds: Long = 0L,
    val strictMode: Boolean = false,
    val blockedPackages: Set<String> = DEFAULT_BLOCKED_PACKAGES,
    val blockedAttemptsToday: Int = 0,
    val focusMinutesToday: Int = 0,
    val lastBlockedAppName: String? = null,
    val lastBlockedTimestamp: Long = 0L
) {
    companion object {
        val DEFAULT_BLOCKED_PACKAGES = setOf(
            "com.google.android.youtube",
            "com.instagram.android",
            "com.facebook.katana",
            "com.zhiliaoapp.musically",
            "com.ss.android.ugc.trill",
            "com.snapchat.android",
            "com.twitter.android",
            "com.reddit.frontpage"
        )
    }
}

class FocusGuardManager private constructor(private val context: Context) {

    private val prefs = context.getSharedPreferences("jarvis_focus_guard_prefs", Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var timerJob: Job? = null

    private val _state = MutableStateFlow(loadInitialState())
    val state: StateFlow<FocusGuardState> = _state.asStateFlow()

    var onFocusAlertCallback: ((String) -> Unit)? = null

    init {
        if (_state.value.isActive && _state.value.remainingSeconds > 0) {
            startCountdownLoop()
        }
    }

    private fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun loadInitialState(): FocusGuardState {
        val savedDate = prefs.getString("stats_date", "")
        val today = todayKey()
        val isSameDay = savedDate == today
        if (!isSameDay) {
            prefs.edit()
                .putString("stats_date", today)
                .putInt("blocked_today", 0)
                .putInt("minutes_today", 0)
                .apply()
        }

        val profileId = prefs.getString("profile_id", FocusProfile.WORK_SPRINT.id)
        val profile = FocusProfile.values().firstOrNull { it.id == profileId } ?: FocusProfile.WORK_SPRINT
        val durationMin = prefs.getInt("duration_min", profile.defaultMinutes)
        val endTimeMs = prefs.getLong("end_time_ms", 0L)
        val isActive = prefs.getBoolean("is_active", false) && endTimeMs > System.currentTimeMillis()
        val remainingSec = if (isActive) ((endTimeMs - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L) else 0L
        val blockedSet = prefs.getStringSet("blocked_pkgs", FocusGuardState.DEFAULT_BLOCKED_PACKAGES)
            ?: FocusGuardState.DEFAULT_BLOCKED_PACKAGES

        return FocusGuardState(
            isActive = isActive,
            profile = profile,
            durationMinutes = durationMin,
            remainingSeconds = remainingSec,
            strictMode = prefs.getBoolean("strict_mode", false),
            blockedPackages = blockedSet.toSet(),
            blockedAttemptsToday = if (isSameDay) prefs.getInt("blocked_today", 0) else 0,
            focusMinutesToday = if (isSameDay) prefs.getInt("minutes_today", 0) else 0
        )
    }

    fun selectProfile(profile: FocusProfile) {
        prefs.edit()
            .putString("profile_id", profile.id)
            .putInt("duration_min", profile.defaultMinutes)
            .apply()
        _state.value = _state.value.copy(
            profile = profile,
            durationMinutes = profile.defaultMinutes
        )
    }

    fun setDurationMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(1, 240)
        prefs.edit().putInt("duration_min", clamped).apply()
        _state.value = _state.value.copy(durationMinutes = clamped)
    }

    fun setStrictMode(enabled: Boolean) {
        prefs.edit().putBoolean("strict_mode", enabled).apply()
        _state.value = _state.value.copy(strictMode = enabled)
    }

    fun togglePackageBlocked(packageName: String) {
        if (packageName == context.packageName) return
        val current = _state.value.blockedPackages.toMutableSet()
        if (current.contains(packageName)) {
            current.remove(packageName)
        } else {
            current.add(packageName)
        }
        prefs.edit().putStringSet("blocked_pkgs", current).apply()
        _state.value = _state.value.copy(blockedPackages = current)
    }

    fun blockAppByName(appNameQuery: String): String? {
        val q = appNameQuery.trim().lowercase(Locale.US)
        val apps = getInstallableBlockApps()
        val match = apps.firstOrNull {
            it.appName.lowercase(Locale.US) == q || it.appName.lowercase(Locale.US).contains(q)
        }
        return if (match != null) {
            val current = _state.value.blockedPackages.toMutableSet()
            current.add(match.packageName)
            prefs.edit().putStringSet("blocked_pkgs", current).apply()
            _state.value = _state.value.copy(blockedPackages = current)
            match.appName
        } else null
    }

    fun startFocusSession(durationMinutes: Int = _state.value.durationMinutes, profile: FocusProfile = _state.value.profile) {
        val endTimeMs = System.currentTimeMillis() + durationMinutes * 60_000L
        prefs.edit()
            .putBoolean("is_active", true)
            .putLong("end_time_ms", endTimeMs)
            .putInt("duration_min", durationMinutes)
            .putString("profile_id", profile.id)
            .apply()

        _state.value = _state.value.copy(
            isActive = true,
            profile = profile,
            durationMinutes = durationMinutes,
            remainingSeconds = durationMinutes * 60L
        )
        startCountdownLoop()
    }

    fun scheduleFocusSession(targetHour: Int, targetMinute: Int, durationMinutes: Int, profile: FocusProfile): String {
        val calendar = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, targetHour)
            set(java.util.Calendar.MINUTE, targetMinute)
            set(java.util.Calendar.SECOND, 0)
        }
        if (calendar.timeInMillis <= System.currentTimeMillis()) {
            calendar.add(java.util.Calendar.DAY_OF_YEAR, 1)
        }
        val delayMs = calendar.timeInMillis - System.currentTimeMillis()
        scope.launch {
            kotlinx.coroutines.delay(delayMs)
            startFocusSession(durationMinutes, profile)
            onFocusAlertCallback?.invoke("Scheduled focus session started (${profile.title})! 🛡️✨")
        }
        val fmt = SimpleDateFormat("h:mm a", Locale.getDefault()).format(calendar.time)
        prefs.edit().putString("scheduled_focus_time", fmt).apply()
        return "Focus session scheduled for $fmt (${durationMinutes}m, ${profile.title}), Boss!"
    }

    fun stopFocusSession(forceOverride: Boolean = false): Boolean {
        if (_state.value.strictMode && !forceOverride && _state.value.remainingSeconds > 0) {
            return false
        }
        timerJob?.cancel()
        prefs.edit()
            .putBoolean("is_active", false)
            .putLong("end_time_ms", 0L)
            .apply()
        _state.value = _state.value.copy(
            isActive = false,
            remainingSeconds = 0L
        )
        return true
    }

    private fun startCountdownLoop() {
        timerJob?.cancel()
        timerJob = scope.launch {
            var tickSec = 0
            while (_state.value.isActive) {
                val endTimeMs = prefs.getLong("end_time_ms", 0L)
                val remSec = ((endTimeMs - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L)
                if (remSec <= 0L) {
                    stopFocusSession(forceOverride = true)
                    onFocusAlertCallback?.invoke("ফোকাস গার্ড সেশন সম্পন্ন হয়েছে, বস! দারুণ কাজ করেছো! 🎉✨")
                    break
                }
                _state.value = _state.value.copy(remainingSeconds = remSec)
                delay(1000L)
                tickSec++
                if (tickSec >= 60) {
                    tickSec = 0
                    val updatedMinutes = _state.value.focusMinutesToday + 1
                    prefs.edit()
                        .putString("stats_date", todayKey())
                        .putInt("minutes_today", updatedMinutes)
                        .apply()
                    _state.value = _state.value.copy(focusMinutesToday = updatedMinutes)
                }
            }
        }
    }

    fun isPackageBlockedNow(packageName: String): Boolean {
        if (!_state.value.isActive) return false
        if (packageName == context.packageName) return false
        return _state.value.blockedPackages.contains(packageName)
    }

    fun recordBlockedAttempt(packageName: String): String {
        val label = resolveAppLabel(packageName)
        val now = System.currentTimeMillis()
        val count = _state.value.blockedAttemptsToday + 1
        prefs.edit()
            .putString("stats_date", todayKey())
            .putInt("blocked_today", count)
            .apply()
        _state.value = _state.value.copy(
            blockedAttemptsToday = count,
            lastBlockedAppName = label,
            lastBlockedTimestamp = now
        )
        return label
    }

    fun resolveAppLabel(packageName: String): String {
        return try {
            val pm = context.packageManager
            val info = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(info).toString()
        } catch (_: Exception) {
            packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() }
        }
    }

    fun getInstallableBlockApps(): List<BlockableAppInfo> {
        val pm = context.packageManager
        val blocked = _state.value.blockedPackages
        val installed = try {
            pm.getInstalledApplications(PackageManager.GET_META_DATA)
        } catch (_: Exception) {
            emptyList()
        }
        return installed
            .filter { info ->
                info.packageName != context.packageName &&
                    pm.getLaunchIntentForPackage(info.packageName) != null &&
                    ((info.flags and ApplicationInfo.FLAG_SYSTEM) == 0 ||
                        FocusGuardState.DEFAULT_BLOCKED_PACKAGES.contains(info.packageName))
            }
            .map { info ->
                BlockableAppInfo(
                    packageName = info.packageName,
                    appName = pm.getApplicationLabel(info).toString(),
                    isBlocked = blocked.contains(info.packageName)
                )
            }
            .sortedWith(compareByDescending<BlockableAppInfo> { it.isBlocked }.thenBy { it.appName.lowercase(Locale.US) })
    }

    companion object {
        @Volatile
        private var INSTANCE: FocusGuardManager? = null

        fun getInstance(context: Context): FocusGuardManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: FocusGuardManager(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
