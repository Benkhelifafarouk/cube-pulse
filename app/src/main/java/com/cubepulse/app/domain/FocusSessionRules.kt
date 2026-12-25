package com.cubepulse.app.domain

enum class CheckInResult { DONE, NOT_YET }

/**
 * Small, pure rules for the optional Focus / Session layer.
 */
object FocusSessionRules {
    const val MAX_TASK_TITLE_LENGTH: Int = 80

    fun limitInput(input: String): String = input.take(MAX_TASK_TITLE_LENGTH)

    fun sanitizeTitle(input: String): String = input.trim().take(MAX_TASK_TITLE_LENGTH)

    fun displayTaskTitle(input: String): String? = input.trim().takeIf { it.isNotEmpty() }

    fun shouldAskCheckIn(checkInEnabled: Boolean, taskTitle: String): Boolean =
        checkInEnabled && taskTitle.isNotBlank()
}
