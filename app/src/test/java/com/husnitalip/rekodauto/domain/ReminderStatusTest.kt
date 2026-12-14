package com.husnitalip.rekodauto.domain

import com.husnitalip.rekodauto.data.db.Reminder
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class ReminderStatusTest {
    private val today = LocalDate.of(2026, 12, 14)
    private fun r(dueKm: Int? = null, baseKm: Int? = null, dueInDays: Long? = null, baseAgo: Long? = null) = Reminder(
        vehicleId = 1, title = "Service", category = "GENERAL",
        dueOdometer = dueKm, baseOdometer = baseKm,
        dueDate = dueInDays?.let { today.plusDays(it).toEpochDay() },
        baseDate = baseAgo?.let { today.minusDays(it).toEpochDay() },
    )

    @Test fun upcomingWhenFarAway() {
        val s = ReminderStatus.of(r(dueKm = 60_000, baseKm = 50_000, dueInDays = 120, baseAgo = 60), 52_000, today)
        assertEquals(DueState.UPCOMING, s.state)
        assertEquals(8_000, s.kmLeft)
        assertEquals(0.333f, s.progress, 0.01f) // date progress 60/180 beats km 2000/10000
    }

    @Test fun dueSoonByKm() {
        assertEquals(DueState.DUE_SOON, ReminderStatus.of(r(dueKm = 60_000, baseKm = 50_000), 59_200, today).state)
    }

    @Test fun dueSoonByDate() {
        assertEquals(DueState.DUE_SOON, ReminderStatus.of(r(dueInDays = 10, baseAgo = 170), 0, today).state)
    }

    @Test fun overdueByEitherLimit() {
        assertEquals(DueState.OVERDUE, ReminderStatus.of(r(dueKm = 60_000, dueInDays = 90), 60_100, today).state)
        assertEquals(DueState.OVERDUE, ReminderStatus.of(r(dueKm = 90_000, dueInDays = -1), 60_000, today).state)
    }

    @Test fun doneWins() {
        assertEquals(DueState.DONE, ReminderStatus.of(r(dueInDays = -30).copy(isDone = true), 0, today).state)
    }
}
