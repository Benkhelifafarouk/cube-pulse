package com.cubepulse.app.domain

enum class AppLanguage(val tag: String) {
    ENGLISH("en"),
    GERMAN("de"),
    ARABIC("ar");

    val isRtl: Boolean get() = this == ARABIC

    companion object {
        val supportedTags: List<String> = entries.map { it.tag }

        fun fromTag(tag: String?): AppLanguage {
            val normalized = tag?.trim()?.lowercase()?.substringBefore('-')?.substringBefore('_')
            return entries.firstOrNull { it.tag == normalized } ?: ENGLISH
        }

        /** Returns the matching supported language, or null when [tag] is not supported. */
        fun matchOrNull(tag: String?): AppLanguage? {
            val normalized = tag?.trim()?.lowercase()?.substringBefore('-')?.substringBefore('_')
            return entries.firstOrNull { it.tag == normalized }
        }
    }
}

data class AppSettings(
    val theme: VisualTheme = VisualTheme.SPECTRUM,
    val warmTintEnabled: Boolean = false,
    val dimLevel: Float = 0f,
    val gestureSettings: GestureSettings = GestureSettings(),
    val pocketModeEnabled: Boolean = false,
    val pocketAutoEnableOnStart: Boolean = false,
    val alertPreferences: AlertPreferences = AlertPreferences(),
    val checkInEnabled: Boolean = true,
    val completedSessions: Int = 0,
    val checkedOffSessions: Int = 0,
    val lastTaskTitle: String = ""
) {
    companion object {
        const val MAX_DIM_LEVEL: Float = 0.45f
    }
}
