package com.example.data.db

import com.example.data.security.CryptoHelper
import kotlinx.coroutines.flow.Flow
import java.util.Calendar

class JarvisRepository(private val dao: JarvisDao) {

    val bossProfile: Flow<BossProfileEntity?> = dao.getBossProfile()
    val habits: Flow<List<HabitEntity>> = dao.getAllHabits()
    val recentLogs: Flow<List<CommandLogEntity>> = dao.getRecentCommandLogs()
    val researchDossiers: Flow<List<ResearchDossierEntity>> = dao.getAllResearchDossiers()

    suspend fun getBossProfileDirect(): BossProfileEntity? = dao.getBossProfileDirect()

    suspend fun saveBossProfile(
        name: String,
        title: String,
        passcode: String,
        apiKey: String,
        details: String
    ) {
        val encryptedKey = CryptoHelper.encrypt(apiKey)
        val hashedPasscode = CryptoHelper.hashPasscode(passcode)
        val encryptedDetails = CryptoHelper.encrypt(details)

        val profile = BossProfileEntity(
            id = 1,
            bossName = name.trim(),
            bossTitle = if (title.isBlank()) "Sir" else title.trim(),
            passcodeHash = hashedPasscode,
            encryptedApiKey = encryptedKey,
            bossDetails = encryptedDetails,
            isConfigured = true
        )
        dao.upsertBossProfile(profile)
    }

    suspend fun recordHabitAction(key: String, description: String) {
        val calendar = Calendar.getInstance()
        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        val day = calendar.get(Calendar.DAY_OF_WEEK)

        val existing = dao.getHabit(key, hour)
        if (existing != null) {
            dao.updateHabit(
                existing.copy(
                    executionCount = existing.executionCount + 1,
                    lastExecutedAt = System.currentTimeMillis()
                )
            )
        } else {
            dao.insertHabit(
                HabitEntity(
                    habitKey = key,
                    description = description,
                    hourOfDay = hour,
                    dayOfWeek = day,
                    executionCount = 1,
                    lastExecutedAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun getTopHabitsForCurrentHour(): List<HabitEntity> {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return dao.getTopHabitsForHour(hour)
    }

    fun getTodayWaterLogs(): Flow<List<WaterIntakeEntity>> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return dao.getWaterLogsSince(cal.timeInMillis)
    }

    suspend fun logWaterIntake(amountMl: Int) {
        dao.insertWaterIntake(WaterIntakeEntity(amountMl = amountMl))
        recordHabitAction("ACTION_WATER", "Hydration target ($amountMl ml)")
    }

    suspend fun logCommand(command: String, response: String, action: String?, isVoice: Boolean) {
        dao.insertCommandLog(
            CommandLogEntity(
                command = command,
                response = response,
                actionExecuted = action,
                isVoice = isVoice
            )
        )
    }

    suspend fun clearLogs() {
        dao.clearCommandLogs()
    }

    fun observeAllDossiers(): Flow<List<ResearchDossierEntity>> {
        return dao.getAllResearchDossiers()
    }

    suspend fun saveResearchDossier(
        topic: String,
        executiveSummary: String,
        fullDossierMarkdown: String,
        keyFindings: String,
        sources: String
    ) {
        dao.insertResearchDossier(
            ResearchDossierEntity(
                topic = topic,
                executiveSummary = executiveSummary,
                fullDossierMarkdown = fullDossierMarkdown,
                keyFindings = keyFindings,
                sources = sources
            )
        )
    }

    suspend fun deleteDossier(id: Long) {
        dao.deleteResearchDossier(id)
    }

    suspend fun deleteResearchDossier(id: Long) {
        dao.deleteResearchDossier(id)
    }
}

