package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "boss_profile")
data class BossProfileEntity(
    @PrimaryKey val id: Int = 1,
    val bossName: String,
    val bossTitle: String,
    val passcodeHash: String,
    val encryptedApiKey: String,
    val bossDetails: String,
    val createdAt: Long = System.currentTimeMillis(),
    val isConfigured: Boolean = false
)

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val habitKey: String,
    val description: String,
    val hourOfDay: Int,
    val dayOfWeek: Int,
    val executionCount: Int = 1,
    val lastExecutedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "water_logs")
data class WaterIntakeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amountMl: Int,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "command_logs")
data class CommandLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val command: String,
    val response: String,
    val actionExecuted: String? = null,
    val isVoice: Boolean = true,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "research_dossiers")
data class ResearchDossierEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val topic: String,
    val executiveSummary: String,
    val fullDossierMarkdown: String,
    val keyFindings: String,
    val sources: String,
    val timestamp: Long = System.currentTimeMillis()
)
