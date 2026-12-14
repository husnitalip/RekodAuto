package com.husnitalip.rekodauto.domain

import com.husnitalip.rekodauto.data.db.Reminder
import java.time.LocalDate

enum class DueState { OVERDUE, DUE_SOON, UPCOMING, DONE }

data class ReminderStatus(
    val reminder: Reminder,
    val state: DueState,
    val daysLeft: Long?,
    val kmLeft: Int?,
    /** 0f..1f — how much of the interval has been used. */
    val progress: Float,
) {
    companion object {
        const val SOON_DAYS = 14
        const val SOON_KM = 1_000

        fun of(r: Reminder, currentOdometer: Int, today: LocalDate = LocalDate.now()): ReminderStatus {
            val todayDay = today.toEpochDay()
            val daysLeft = r.dueDate?.let { it - todayDay }
            val kmLeft = r.dueOdometer?.let { it - currentOdometer }
            val state = when {
                r.isDone -> DueState.DONE
                (daysLeft != null && daysLeft < 0) || (kmLeft != null && kmLeft <= 0) -> DueState.OVERDUE
                (daysLeft != null && daysLeft <= SOON_DAYS) || (kmLeft != null && kmLeft <= SOON_KM) -> DueState.DUE_SOON
                else -> DueState.UPCOMING
            }
            val dateProgress = if (r.dueDate != null && r.baseDate != null && r.dueDate > r.baseDate)
                (todayDay - r.baseDate).toFloat() / (r.dueDate - r.baseDate) else null
            val kmProgress = if (r.dueOdometer != null && r.baseOdometer != null && r.dueOdometer > r.baseOdometer)
                (currentOdometer - r.baseOdometer).toFloat() / (r.dueOdometer - r.baseOdometer) else null
            val progress = listOfNotNull(dateProgress, kmProgress).maxOrNull()
                ?: if (state == DueState.OVERDUE) 1f else 0f
            return ReminderStatus(r, state, daysLeft, kmLeft, progress.coerceIn(0f, 1f))
        }
    }
}
