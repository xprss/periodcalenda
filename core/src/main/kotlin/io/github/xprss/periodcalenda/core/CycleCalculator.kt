package io.github.xprss.periodcalenda.core

import java.time.LocalDate
import kotlin.math.roundToInt

sealed interface CycleStatus {
    /** Nothing logged yet. */
    data object NoData : CycleStatus

    /** A period is going on: today is its [day]-th day. */
    data class InPeriod(val day: Int, val expectedEnd: LocalDate, val overdue: Boolean) : CycleStatus

    /** Next period expected in [daysUntil] days (0 = today). */
    data class Upcoming(val daysUntil: Int, val nextStart: LocalDate, val cycleDay: Int) : CycleStatus

    /** The expected period is [daysLate] days late. */
    data class Late(val daysLate: Int, val expectedStart: LocalDate, val cycleDay: Int) : CycleStatus
}

enum class DayKind { NONE, PERIOD, PREDICTED }

/** A past period with the length of the cycle it started (null for the last one). */
data class HistoryEntry(val period: Period, val periodLength: Int, val cycleLength: Int?)

/** A reminder to show on [date], [daysBefore] days before the expected start. */
data class ReminderCandidate(val date: LocalDate, val daysBefore: Int) {
    val key: String get() = "$date#$daysBefore"
}

object CycleCalculator {

    /** Days before the expected start on which a reminder is shown. */
    val REMINDER_DAYS_BEFORE = listOf(2, 1)

    fun nextStart(periods: List<Period>, settings: CycleSettings): LocalDate? =
        periods.maxOfOrNull { it.start }?.plusDays(settings.coerced().cycleLength.toLong())

    fun status(periods: List<Period>, settings: CycleSettings, today: LocalDate): CycleStatus {
        val s = settings.coerced()
        val past = periods.filter { !it.start.isAfter(today) }
        val last = past.maxByOrNull { it.start } ?: return CycleStatus.NoData
        val ongoing = PeriodLog.ongoing(past, today)
        if (ongoing != null) {
            val day = daysBetween(ongoing.start, today) + 1
            val expectedEnd = maxOf(ongoing.start.plusDays(s.periodLength - 1L), today)
            val overdue = day > s.periodLength + PeriodLog.OVERDUE_GRACE_DAYS
            return CycleStatus.InPeriod(day, expectedEnd, overdue)
        }
        val next = last.start.plusDays(s.cycleLength.toLong())
        val cycleDay = daysBetween(last.start, today) + 1
        return if (next.isBefore(today)) {
            CycleStatus.Late(daysBetween(next, today), next, cycleDay)
        } else {
            CycleStatus.Upcoming(daysBetween(today, next), next, cycleDay)
        }
    }

    /** How a calendar cell for [date] should look. */
    fun dayKind(date: LocalDate, periods: List<Period>, settings: CycleSettings, today: LocalDate): DayKind {
        if (!date.isAfter(today)) {
            return if (PeriodLog.periodAt(periods, date, today) != null) DayKind.PERIOD else DayKind.NONE
        }
        val s = settings.coerced()
        val last = periods.maxByOrNull { it.start } ?: return DayKind.NONE
        if (last.isOngoing && !date.isAfter(last.start.plusDays(s.periodLength - 1L))) return DayKind.PREDICTED
        val offset = daysBetween(last.start, date)
        val k = offset / s.cycleLength
        val dayInCycle = offset % s.cycleLength
        return if (k >= 1 && dayInCycle < s.periodLength) DayKind.PREDICTED else DayKind.NONE
    }

    /** Average distance between consecutive starts over the last six cycles, ignoring outliers. */
    fun averageCycleLength(periods: List<Period>): Int? {
        val starts = periods.map { it.start }.distinct().sorted()
        val lengths = starts.zipWithNext { a, b -> daysBetween(a, b) }
            .filter { it in CycleSettings.MIN_CYCLE_LENGTH..CycleSettings.MAX_CYCLE_LENGTH }
            .takeLast(6)
        return if (lengths.isEmpty()) null else lengths.average().roundToInt()
    }

    /** Logged periods, newest first. */
    fun history(periods: List<Period>, today: LocalDate): List<HistoryEntry> {
        val sorted = periods.sortedBy { it.start }
        return sorted.mapIndexed { i, p ->
            val next = sorted.getOrNull(i + 1)
            HistoryEntry(p, p.length(today), next?.let { daysBetween(p.start, it.start) })
        }.reversed()
    }

    /** Upcoming reminder days for the next expected period, in chronological order. */
    fun reminderCandidates(periods: List<Period>, settings: CycleSettings, today: LocalDate): List<ReminderCandidate> {
        if (PeriodLog.periodAt(periods, today, today) != null) return emptyList()
        val next = nextStart(periods, settings) ?: return emptyList()
        return REMINDER_DAYS_BEFORE
            .map { ReminderCandidate(next.minusDays(it.toLong()), it) }
            .filter { !it.date.isBefore(today) }
            .sortedBy { it.date }
    }
}
