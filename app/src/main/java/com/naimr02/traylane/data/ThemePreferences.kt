package com.naimr02.traylane.data

import android.content.Context

enum class ThemeMode {
    AUTO,
    LIGHT,
    DARK,
}

enum class CardDensity {
    COZY,
    COMPACT,
}

enum class QuickCaptureTargetStage {
    CURRENT_STAGE,
    FIRST_STAGE,
}

class ThemePreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        "traylane_theme_prefs",
        Context.MODE_PRIVATE,
    )

    fun getThemeMode(): ThemeMode {
        val raw = prefs.getString(KEY_THEME_MODE, ThemeMode.AUTO.name)
        return ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.AUTO
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
    }

    fun isDynamicColorEnabled(): Boolean = prefs.getBoolean(KEY_DYNAMIC_COLOR, false)

    fun setDynamicColorEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DYNAMIC_COLOR, enabled).apply()
    }

    fun getCardDensity(): CardDensity {
        val raw = prefs.getString(KEY_CARD_DENSITY, CardDensity.COZY.name)
        return CardDensity.entries.firstOrNull { it.name == raw } ?: CardDensity.COZY
    }

    fun setCardDensity(density: CardDensity) {
        prefs.edit().putString(KEY_CARD_DENSITY, density.name).apply()
    }

    fun isHapticsEnabled(): Boolean = prefs.getBoolean(KEY_HAPTICS_ENABLED, true)

    fun setHapticsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HAPTICS_ENABLED, enabled).apply()
    }

    fun getDefaultPriority(): Priority {
        val raw = prefs.getString(KEY_DEFAULT_PRIORITY, Priority.MEDIUM.name)
        val parsed = Priority.entries.firstOrNull { it.name == raw } ?: Priority.MEDIUM
        return if (parsed in setOf(Priority.LOW, Priority.MEDIUM, Priority.HIGH)) {
            parsed
        } else {
            Priority.MEDIUM
        }
    }

    fun setDefaultPriority(priority: Priority) {
        val sanitized = if (priority in setOf(Priority.LOW, Priority.MEDIUM, Priority.HIGH)) {
            priority
        } else {
            Priority.MEDIUM
        }
        prefs.edit().putString(KEY_DEFAULT_PRIORITY, sanitized.name).apply()
    }

    fun getDefaultTargetStage(): QuickCaptureTargetStage {
        val raw = prefs.getString(KEY_DEFAULT_TARGET_STAGE, QuickCaptureTargetStage.CURRENT_STAGE.name)
        return QuickCaptureTargetStage.entries.firstOrNull { it.name == raw }
            ?: QuickCaptureTargetStage.CURRENT_STAGE
    }

    fun setDefaultTargetStage(targetStage: QuickCaptureTargetStage) {
        prefs.edit().putString(KEY_DEFAULT_TARGET_STAGE, targetStage.name).apply()
    }

    fun hasCompletedOnboarding(): Boolean = prefs.getBoolean(KEY_ONBOARDING_COMPLETED, false)

    fun setHasCompletedOnboarding(completed: Boolean) {
        prefs.edit().putBoolean(KEY_ONBOARDING_COMPLETED, completed).apply()
    }

    private companion object {
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_DYNAMIC_COLOR = "dynamic_color"
        const val KEY_CARD_DENSITY = "card_density"
        const val KEY_HAPTICS_ENABLED = "haptics_enabled"
        const val KEY_DEFAULT_PRIORITY = "default_task_priority"
        const val KEY_DEFAULT_TARGET_STAGE = "default_target_stage"
        const val KEY_ONBOARDING_COMPLETED = "has_completed_onboarding"
    }
}
