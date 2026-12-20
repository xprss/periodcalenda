package io.github.xprss.periodcalenda.reminder

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters
import io.github.xprss.periodcalenda.core.CycleCalculator
import io.github.xprss.periodcalenda.core.ReminderCandidate
import io.github.xprss.periodcalenda.data.PeriodRepository
import java.time.LocalDate

class ReminderWorker(context: Context, params: WorkerParameters) : Worker(context, params) {

    override fun doWork(): Result {
        val repo = PeriodRepository.get(applicationContext)
        val date = runCatching { LocalDate.parse(inputData.getString(ReminderScheduler.KEY_DATE)) }.getOrNull()
        val daysBefore = inputData.getInt(ReminderScheduler.KEY_DAYS_BEFORE, 0)
        val today = LocalDate.now()
        if (date != null && date == today) {
            val candidate = ReminderCandidate(date, daysBefore)
            val state = repo.current
            val stillDue = state.remindersEnabled &&
                !repo.wasNotified(candidate.key) &&
                candidate in CycleCalculator.reminderCandidates(state.periods, state.settings, today)
            if (stillDue) {
                Notifications.showReminder(applicationContext, daysBefore)
                repo.markNotified(candidate.key)
            }
        }
        ReminderScheduler.reschedule(applicationContext, fromWorker = true)
        return Result.success()
    }
}
