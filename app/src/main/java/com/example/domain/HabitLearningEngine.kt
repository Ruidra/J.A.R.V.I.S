package com.example.domain

import com.example.data.db.HabitEntity
import java.util.Calendar

data class HabitSuggestion(
    val title: String,
    val description: String,
    val commandToExecute: String,
    val iconType: String // "YOUTUBE", "WATER", "VOLUME", "APP", "WIFI"
)

object HabitLearningEngine {

    fun generateContextualSuggestions(
        habits: List<HabitEntity>,
        telemetry: SystemTelemetry,
        waterTotalTodayMl: Int,
        bossTitle: String
    ): List<HabitSuggestion> {
        val suggestions = mutableListOf<HabitSuggestion>()
        val calendar = Calendar.getInstance()
        val currentHour = calendar.get(Calendar.HOUR_OF_DAY)

        // 1. Water suggestion
        if (waterTotalTodayMl < 2000) {
            val needed = 2500 - waterTotalTodayMl
            suggestions.add(
                HabitSuggestion(
                    title = "Hydration Protocol",
                    description = "$waterTotalTodayMl / 2500 ml logged today. Drink 250ml now.",
                    commandToExecute = "drink water",
                    iconType = "WATER"
                )
            )
        }

        // 2. Habits matching current hour or adjacent hours
        val hourlyHabits = habits.filter { Math.abs(it.hourOfDay - currentHour) <= 1 }
            .sortedByDescending { it.executionCount }

        for (habit in hourlyHabits.take(2)) {
            when {
                habit.habitKey.contains("YOUTUBE") -> {
                    suggestions.add(
                        HabitSuggestion(
                            title = "Routine: Media Stream",
                            description = "Frequent at this hour (${habit.executionCount}x): ${habit.description}",
                            commandToExecute = "open youtube",
                            iconType = "YOUTUBE"
                        )
                    )
                }
                habit.habitKey.contains("VOLUME") -> {
                    if (telemetry.volumePercent < 40) {
                        suggestions.add(
                            HabitSuggestion(
                                title = "Audio Calibration",
                                description = "You typically prefer higher volume at this hour.",
                                commandToExecute = "set volume to 75%",
                                iconType = "VOLUME"
                            )
                        )
                    }
                }
                habit.habitKey.contains("APP") -> {
                    suggestions.add(
                        HabitSuggestion(
                            title = "Habitual Workflow",
                            description = "Frequently accessed at this hour: ${habit.description}",
                            commandToExecute = "open ${habit.description}",
                            iconType = "APP"
                        )
                    )
                }
            }
        }

        // 3. Fallbacks if list is sparse
        if (suggestions.size < 3) {
            suggestions.add(
                HabitSuggestion(
                    title = "Daily Diagnostics",
                    description = "Inspect battery, RAM (${telemetry.ramUsedMb}MB), and connectivity.",
                    commandToExecute = "system diagnostics",
                    iconType = "WIFI"
                )
            )
        }

        if (suggestions.size < 3) {
            suggestions.add(
                HabitSuggestion(
                    title = "Quick Entertainment",
                    description = "Launch media streams on YouTube or Instagram.",
                    commandToExecute = "open youtube",
                    iconType = "YOUTUBE"
                )
            )
        }

        return suggestions.distinctBy { it.title }.take(3)
    }
}
