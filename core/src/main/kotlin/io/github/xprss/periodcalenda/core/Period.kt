package io.github.xprss.periodcalenda.core

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * A logged period. [end] is inclusive; `null` means the period is still going on.
 * [note] is the person's own free text description (symptoms, mood, flow…).
 */
data class Period(val start: LocalDate, val end: LocalDate? = null, val note: String = "") {

    val isOngoing: Boolean get() = end == null

    /** Last day covered by this period: an ongoing period covers up to [today]. */
    fun coveredUntil(today: LocalDate): LocalDate = end ?: maxOf(start, today)

    fun covers(date: LocalDate, today: LocalDate): Boolean =
        !date.isBefore(start) && !date.isAfter(coveredUntil(today))

    /** Length in days (inclusive). An ongoing period is counted up to [today]. */
    fun length(today: LocalDate): Int = daysBetween(start, coveredUntil(today)) + 1
}

/** Number of days from [from] to [to] (negative if [to] is before [from]). */
fun daysBetween(from: LocalDate, to: LocalDate): Int = ChronoUnit.DAYS.between(from, to).toInt()
