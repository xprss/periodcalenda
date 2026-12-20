package io.github.xprss.periodcalenda.core

import java.time.LocalDate

/** What the single big button (app and widget) does today. */
enum class PrimaryAction {
    /** No period today: mark it as started. */
    START,

    /** A period is going on: mark it as finished today. */
    END,

    /** The period was marked as finished today: it is not over yet, reopen it. */
    REOPEN,
}

/**
 * Pure operations on the list of logged periods. Every function returns a new list that is
 * sorted by start date, has no overlaps and at most one ongoing period (the last one).
 */
object PeriodLog {

    /**
     * Days after which a period that was never marked as finished is considered forgotten
     * and gets closed automatically with the default length.
     */
    const val STALE_AFTER_DAYS = CycleSettings.MAX_PERIOD_LENGTH

    /** Extra days, beyond the expected length, before asking "did you forget to mark the end?". */
    const val OVERDUE_GRACE_DAYS = 3

    /** Longest description kept for a period. */
    const val MAX_NOTE_LENGTH = 500

    fun normalize(periods: List<Period>, today: LocalDate, settings: CycleSettings): List<Period> {
        val s = settings.coerced()
        val len = s.periodLength.toLong()
        val sorted = periods.distinctBy { it.start }.sortedBy { it.start }
        return sorted.mapIndexed { index, period ->
            val next = sorted.getOrNull(index + 1)
            var end = period.end
            if (end == null) {
                val elapsed = daysBetween(period.start, today)
                val stale = elapsed >= STALE_AFTER_DAYS
                val autoEnded = s.autoEnd && elapsed >= len
                if (next != null || stale || autoEnded) end = period.start.plusDays(len - 1)
            }
            if (end != null && next != null && !end.isBefore(next.start)) end = next.start.minusDays(1)
            if (end != null && end.isBefore(period.start)) end = period.start
            if (end == period.end) period else period.copy(end = end)
        }
    }

    /** The period covering [date], if any. */
    fun periodAt(periods: List<Period>, date: LocalDate, today: LocalDate): Period? =
        periods.lastOrNull { it.covers(date, today) }

    /** The period still going on today, if any. */
    fun ongoing(periods: List<Period>, today: LocalDate): Period? =
        periods.lastOrNull()?.takeIf { it.isOngoing && !it.start.isAfter(today) }

    fun primaryAction(periods: List<Period>, today: LocalDate): PrimaryAction = when {
        ongoing(periods, today) != null -> PrimaryAction.END
        periods.any { it.end == today } -> PrimaryAction.REOPEN
        else -> PrimaryAction.START
    }

    /** The one-tap action: start, end or reopen today, whatever makes sense. */
    fun toggle(periods: List<Period>, today: LocalDate, settings: CycleSettings): List<Period> =
        when (primaryAction(periods, today)) {
            PrimaryAction.START -> start(periods, today, today, settings)
            PrimaryAction.END -> end(periods, today, today, settings)
            PrimaryAction.REOPEN -> normalize(
                periods.map { if (it.end == today) it.copy(end = null) else it },
                today,
                settings,
            )
        }

    /**
     * Marks a period as started on [date] (today or in the past).
     * Nothing changes if [date] is already inside a logged period or in the future.
     */
    fun start(
        periods: List<Period>,
        date: LocalDate,
        today: LocalDate,
        settings: CycleSettings,
    ): List<Period> {
        val sorted = normalize(periods, today, settings)
        if (date.isAfter(today) || periodAt(sorted, date, today) != null) return sorted
        val len = settings.coerced().periodLength.toLong()
        val next = sorted.firstOrNull { it.start.isAfter(date) }
        val end: LocalDate? = when {
            next != null -> minOf(date.plusDays(len - 1), next.start.minusDays(1))
            daysBetween(date, today) < len + OVERDUE_GRACE_DAYS -> null
            else -> date.plusDays(len - 1)
        }
        return normalize(sorted + Period(date, end), today, settings)
    }

    /**
     * Marks the most recent period that started on or before [date] as finished on [date].
     * Nothing changes if there is no such period within [STALE_AFTER_DAYS] days.
     */
    fun end(
        periods: List<Period>,
        date: LocalDate,
        today: LocalDate,
        settings: CycleSettings,
    ): List<Period> {
        val sorted = normalize(periods, today, settings)
        if (date.isAfter(today)) return sorted
        val target = sorted.lastOrNull { !it.start.isAfter(date) } ?: return sorted
        if (daysBetween(target.start, date) >= STALE_AFTER_DAYS) return sorted
        return normalize(sorted.map { if (it == target) it.copy(end = date) else it }, today, settings)
    }

    /** Whether [end] would change something for [date]. */
    fun canEnd(periods: List<Period>, date: LocalDate, today: LocalDate, settings: CycleSettings): Boolean =
        end(periods, date, today, settings) != normalize(periods, today, settings)

    fun delete(periods: List<Period>, start: LocalDate): List<Period> = periods.filterNot { it.start == start }

    /** Sets the description of the period that started on [start]; blank text removes it. */
    fun setNote(periods: List<Period>, start: LocalDate, note: String): List<Period> =
        periods.map { if (it.start == start) it.copy(note = note.trim().take(MAX_NOTE_LENGTH)) else it }
}
