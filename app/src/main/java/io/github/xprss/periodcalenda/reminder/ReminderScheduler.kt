package io.github.xprss.periodcalenda.reminder

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import io.github.xprss.periodcalenda.core.CycleCalculator
import io.github.xprss.periodcalenda.core.ReminderCandidate
import io.github.xprss.periodcalenda.data.AppState
import io.github.xprss.periodcalenda.data.PeriodRepository
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/** Keeps exactly one pending reminder: the next one, at 9:00 on its day. */
object ReminderScheduler {

    const val WORK_NAME = "cycle_reminder"
    const val KEY_DATE = "date"
    const val KEY_DAYS_BEFORE = "days_before"
    private const val REMINDER_HOUR = 9

    /**
     * Replaces the pending reminder with the next one. From the running worker itself ([fromWorker]),
     * the next reminder is chained after it instead, so the running work is never cancelled.
     */
    fun reschedule(context: Context, fromWorker: Boolean = false) {
        val repo = PeriodRepository.get(context)
        val now = LocalDateTime.now()
        val next = nextReminder(repo.current, now, repo::wasNotified)
        runCatching {
            val workManager = WorkManager.getInstance(context)
            if (next == null) {
                if (!fromWorker) workManager.cancelUniqueWork(WORK_NAME)
                return
            }
            val (candidate, at) = next
            val delay = Duration.between(now, at).toMillis().coerceAtLeast(0)
            val request = OneTimeWorkRequestBuilder<ReminderWorker>()
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .setInputData(workDataOf(KEY_DATE to candidate.date.toString(), KEY_DAYS_BEFORE to candidate.daysBefore))
                .build()
            val policy = if (fromWorker) ExistingWorkPolicy.APPEND_OR_REPLACE else ExistingWorkPolicy.REPLACE
            workManager.enqueueUniqueWork(WORK_NAME, policy, request)
        }
    }

    /** The next reminder to show and when; `null` if reminders are off or nothing is due. */
    fun nextReminder(
        state: AppState,
        now: LocalDateTime,
        wasNotified: (String) -> Boolean,
    ): Pair<ReminderCandidate, LocalDateTime>? {
        if (!state.remindersEnabled) return null
        val today = now.toLocalDate()
        return CycleCalculator.reminderCandidates(state.periods, state.settings, today)
            .filterNot { wasNotified(it.key) }
            .firstNotNullOfOrNull { candidate ->
                val at = candidate.date.atTime(REMINDER_HOUR, 0)
                when {
                    at.isAfter(now) -> candidate to at
                    candidate.date == today -> candidate to now
                    else -> null
                }
            }
    }
}
