package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class UserSettings(
    val displayName: String = "Alex Rivera",
    val major: String = "Computer Science",
    val dailyGoalMinutes: Int = 120,
    val pomodoroMinutes: Int = 25,
    val breakMinutes: Int = 5,
    val strictModeDefault: Boolean = false,
    val darkModeOverride: Boolean? = null, // null = follow system
)

class StudyPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("studyflow_prefs", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<UserSettings> = _settings.asStateFlow()

    private fun load(): UserSettings {
        val darkPref = if (prefs.contains("dark_mode")) prefs.getBoolean("dark_mode", false) else null
        return UserSettings(
            displayName = prefs.getString("display_name", "Alex Rivera") ?: "Alex Rivera",
            major = prefs.getString("major", "Computer Science") ?: "Computer Science",
            dailyGoalMinutes = prefs.getInt("daily_goal_minutes", 120),
            pomodoroMinutes = prefs.getInt("pomodoro_minutes", 25),
            breakMinutes = prefs.getInt("break_minutes", 5),
            strictModeDefault = prefs.getBoolean("strict_mode_default", false),
            darkModeOverride = darkPref,
        )
    }

    fun update(transform: (UserSettings) -> UserSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        prefs.edit().apply {
            putString("display_name", next.displayName)
            putString("major", next.major)
            putInt("daily_goal_minutes", next.dailyGoalMinutes)
            putInt("pomodoro_minutes", next.pomodoroMinutes)
            putInt("break_minutes", next.breakMinutes)
            putBoolean("strict_mode_default", next.strictModeDefault)
            if (next.darkModeOverride == null) {
                remove("dark_mode")
            } else {
                putBoolean("dark_mode", next.darkModeOverride)
            }
            apply()
        }
    }
}
