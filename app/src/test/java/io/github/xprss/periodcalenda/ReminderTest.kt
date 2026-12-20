package io.github.xprss.periodcalenda

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import io.github.xprss.periodcalenda.core.Period
import io.github.xprss.periodcalenda.core.ReminderCandidate
import io.github.xprss.periodcalenda.data.AppState
import io.github.xprss.periodcalenda.data.PeriodRepository
import io.github.xprss.periodcalenda.reminder.ReminderScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import java.time.LocalDate
import java.time.LocalDateTime

@RunWith(AndroidJUnit4::class)
class ReminderTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var repo: PeriodRepository

    @Before
    fun setUp() {
        repo = freshRepository()
    }

    @Test
    fun nextReminderIsTwoThenOneDayBeforeAtNine() {
        val state = AppState(
            periods = listOf(Period(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 5))),
            remindersEnabled = true,
        )
        val twoDays = ReminderCandidate(LocalDate.of(2026, 12, 27), 2)
        val oneDay = ReminderCandidate(LocalDate.of(2026, 12, 28), 1)

        val now = LocalDateTime.of(2026, 12, 20, 10, 0)
        assertEquals(twoDays to LocalDateTime.of(2026, 12, 27, 9, 0), ReminderScheduler.nextReminder(state, now) { false })

        val afterNine = LocalDateTime.of(2026, 12, 27, 15, 0)
        assertEquals(twoDays to afterNine, ReminderScheduler.nextReminder(state, afterNine) { false })
        assertEquals(
            oneDay to LocalDateTime.of(2026, 12, 28, 9, 0),
            ReminderScheduler.nextReminder(state, afterNine) { it == twoDays.key },
        )

        assertNull(ReminderScheduler.nextReminder(state.copy(remindersEnabled = false), now) { false })
    }

    @Test
    fun enablingRemindersSchedulesWork() {
        val today = LocalDate.now()
        repo.update {
            it.copy(periods = listOf(Period(today.minusDays(3), today.minusDays(1))), remindersEnabled = true)
        }
        val infos = WorkManager.getInstance(context).getWorkInfosForUniqueWork(ReminderScheduler.WORK_NAME).get()
        assertTrue(infos.any { it.state == WorkInfo.State.ENQUEUED })

        repo.update { it.copy(remindersEnabled = false) }
        val after = WorkManager.getInstance(context).getWorkInfosForUniqueWork(ReminderScheduler.WORK_NAME).get()
        assertTrue(after.none { it.state == WorkInfo.State.ENQUEUED })
    }

    @Test
    fun reminderNotificationIsPostedTwoDaysBefore() {
        shadowOf(context as Application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val start = LocalDate.now().minusDays(26) // next period expected in 2 days
        repo.update { it.copy(periods = listOf(Period(start, start.plusDays(4))), remindersEnabled = true) }

        val pending = WorkManager.getInstance(context)
            .getWorkInfosForUniqueWork(ReminderScheduler.WORK_NAME).get()
            .firstOrNull { it.state == WorkInfo.State.ENQUEUED }
        // Before 9:00 the reminder is still waiting for its time: let it run now.
        if (pending != null && !repo.wasNotified("${LocalDate.now()}#2")) {
            WorkManagerTestInitHelper.getTestDriver(context)!!.setInitialDelayMet(pending.id)
        }

        assertTrue(repo.wasNotified("${LocalDate.now()}#2"))
        val notifications = shadowOf(context.getSystemService(NotificationManager::class.java)).allNotifications
        assertEquals(1, notifications.size)
    }
}
