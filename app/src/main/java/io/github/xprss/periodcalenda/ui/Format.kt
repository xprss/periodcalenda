package io.github.xprss.periodcalenda.ui

import android.content.res.Resources
import io.github.xprss.periodcalenda.R
import io.github.xprss.periodcalenda.core.CycleStatus
import io.github.xprss.periodcalenda.core.HistoryEntry
import io.github.xprss.periodcalenda.core.Period
import io.github.xprss.periodcalenda.core.PrimaryAction
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Texts shared by the app screens, the widget and the notifications. */
object Format {

    private fun locale(): Locale = Locale.getDefault()

    fun shortDate(date: LocalDate): String = date.format(DateTimeFormatter.ofPattern("EEE d MMM", locale()))

    fun mediumDate(date: LocalDate): String = date.format(DateTimeFormatter.ofPattern("d MMM yyyy", locale()))

    fun longDate(date: LocalDate): String =
        date.format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", locale())).replaceFirstChar { it.titlecase(locale()) }

    fun days(res: Resources, count: Int): String = res.getQuantityString(R.plurals.days, count, count)

    fun statusTitle(res: Resources, status: CycleStatus): String = when (status) {
        CycleStatus.NoData -> res.getString(R.string.status_no_data_title)
        is CycleStatus.InPeriod -> res.getString(R.string.status_in_period_title, status.day)
        is CycleStatus.Upcoming -> when (status.daysUntil) {
            0 -> res.getString(R.string.status_today_title)
            1 -> res.getString(R.string.status_tomorrow_title)
            else -> res.getQuantityString(R.plurals.status_days_title, status.daysUntil, status.daysUntil)
        }
        is CycleStatus.Late -> res.getQuantityString(R.plurals.status_late_title, status.daysLate, status.daysLate)
    }

    fun statusBody(res: Resources, status: CycleStatus): String = when (status) {
        CycleStatus.NoData -> res.getString(R.string.status_no_data_body)
        is CycleStatus.InPeriod -> res.getString(R.string.status_in_period_body, shortDate(status.expectedEnd))
        is CycleStatus.Upcoming ->
            if (status.daysUntil <= 1) {
                res.getString(R.string.status_expected_body, shortDate(status.nextStart))
            } else {
                res.getString(R.string.status_upcoming_body, shortDate(status.nextStart))
            }
        is CycleStatus.Late -> res.getString(R.string.status_late_body, shortDate(status.expectedStart))
    }

    fun cycleDay(res: Resources, status: CycleStatus): String? = when (status) {
        is CycleStatus.Upcoming -> res.getString(R.string.cycle_day, status.cycleDay)
        is CycleStatus.Late -> res.getString(R.string.cycle_day, status.cycleDay)
        else -> null
    }

    fun widgetStatus(res: Resources, status: CycleStatus): String = when (status) {
        CycleStatus.NoData -> res.getString(R.string.widget_no_data)
        is CycleStatus.InPeriod -> res.getString(R.string.status_in_period_title, status.day)
        is CycleStatus.Upcoming -> when (status.daysUntil) {
            0 -> res.getString(R.string.status_today_title)
            1 -> res.getString(R.string.status_tomorrow_title)
            else -> res.getQuantityString(R.plurals.widget_in_days, status.daysUntil, status.daysUntil)
        }
        is CycleStatus.Late -> res.getQuantityString(R.plurals.status_late_title, status.daysLate, status.daysLate)
    }

    fun widgetDetail(res: Resources, status: CycleStatus): String = when (status) {
        CycleStatus.NoData -> res.getString(R.string.widget_no_data_detail)
        is CycleStatus.InPeriod -> res.getString(R.string.widget_in_period_detail)
        is CycleStatus.Upcoming -> shortDate(status.nextStart)
        is CycleStatus.Late -> res.getString(R.string.status_late_body, shortDate(status.expectedStart))
    }

    /** Only two labels, as on the widget: start or end. Reopening counts as starting again. */
    fun actionLabel(res: Resources, action: PrimaryAction): String =
        res.getString(if (action == PrimaryAction.END) R.string.action_end else R.string.action_start)

    fun actionDone(res: Resources, action: PrimaryAction): String = res.getString(
        when (action) {
            PrimaryAction.START -> R.string.done_started
            PrimaryAction.END -> R.string.done_ended
            PrimaryAction.REOPEN -> R.string.done_reopened
        },
    )

    fun range(res: Resources, period: Period): String =
        "${mediumDate(period.start)} – ${period.end?.let { mediumDate(it) } ?: res.getString(R.string.history_ongoing)}"

    fun historyDetail(res: Resources, entry: HistoryEntry): String = buildString {
        append(days(res, entry.periodLength))
        entry.cycleLength?.let {
            append(" · ")
            append(res.getString(R.string.history_cycle, days(res, it)))
        }
    }
}
