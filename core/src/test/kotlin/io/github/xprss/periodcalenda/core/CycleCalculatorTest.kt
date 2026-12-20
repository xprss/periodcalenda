package io.github.xprss.periodcalenda.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CycleCalculatorTest {

    private val settings = CycleSettings(cycleLength = 28, periodLength = 5)
    private fun d(day: Int, month: Int = 12) = LocalDate.of(2026, month, day)

    @Test
    fun `no data`() {
        assertEquals(CycleStatus.NoData, CycleCalculator.status(emptyList(), settings, d(20)))
    }

    @Test
    fun `in period`() {
        val status = CycleCalculator.status(listOf(Period(d(18))), settings, d(20))
        assertEquals(CycleStatus.InPeriod(day = 3, expectedEnd = d(22), overdue = false), status)
    }

    @Test
    fun `in period overdue`() {
        val status = CycleCalculator.status(listOf(Period(d(10))), settings, d(20))
        assertTrue(status is CycleStatus.InPeriod && status.overdue && status.day == 11)
    }

    @Test
    fun `upcoming uses the custom cycle length`() {
        val periods = listOf(Period(d(1), d(5)))
        assertEquals(
            CycleStatus.Upcoming(daysUntil = 9, nextStart = d(29), cycleDay = 20),
            CycleCalculator.status(periods, settings, d(20)),
        )
        assertEquals(
            CycleStatus.Upcoming(daysUntil = 13, nextStart = d(2, 1).plusYears(1), cycleDay = 20),
            CycleCalculator.status(periods, CycleSettings(cycleLength = 32), d(20)),
        )
    }

    @Test
    fun `expected today`() {
        val status = CycleCalculator.status(listOf(Period(d(1, 11), d(5, 11))), settings, d(29, 11))
        assertEquals(CycleStatus.Upcoming(0, d(29, 11), 29), status)
    }

    @Test
    fun `period ended today shows the countdown`() {
        val status = CycleCalculator.status(listOf(Period(d(16), d(20))), settings, d(20))
        assertEquals(CycleStatus.Upcoming(24, LocalDate.of(2027, 1, 13), 5), status)
    }

    @Test
    fun `late`() {
        val periods = listOf(Period(d(1, 11), d(5, 11)))
        assertEquals(
            CycleStatus.Late(daysLate = 2, expectedStart = d(29, 11), cycleDay = 31),
            CycleCalculator.status(periods, settings, d(1)),
        )
    }

    @Test
    fun `day kinds`() {
        val periods = listOf(Period(d(1), d(5)))
        val today = d(10)
        assertEquals(DayKind.PERIOD, CycleCalculator.dayKind(d(3), periods, settings, today))
        assertEquals(DayKind.NONE, CycleCalculator.dayKind(d(7), periods, settings, today))
        assertEquals(DayKind.NONE, CycleCalculator.dayKind(d(28), periods, settings, today))
        assertEquals(DayKind.PREDICTED, CycleCalculator.dayKind(d(29), periods, settings, today))
        assertEquals(DayKind.PREDICTED, CycleCalculator.dayKind(LocalDate.of(2027, 1, 2), periods, settings, today))
        assertEquals(DayKind.NONE, CycleCalculator.dayKind(LocalDate.of(2027, 1, 3), periods, settings, today))
        assertEquals(DayKind.PREDICTED, CycleCalculator.dayKind(LocalDate.of(2027, 1, 26), periods, settings, today))
    }

    @Test
    fun `ongoing period shows the remaining expected days`() {
        val periods = listOf(Period(d(18)))
        assertEquals(DayKind.PERIOD, CycleCalculator.dayKind(d(20), periods, settings, d(20)))
        assertEquals(DayKind.PREDICTED, CycleCalculator.dayKind(d(22), periods, settings, d(20)))
        assertEquals(DayKind.NONE, CycleCalculator.dayKind(d(23), periods, settings, d(20)))
    }

    @Test
    fun `average cycle length ignores outliers`() {
        val periods = listOf(
            Period(d(1, 8), d(5, 8)),
            Period(d(30, 8), d(3, 9)), // 29
            Period(d(29, 9), d(3, 10)), // 30
            Period(d(5, 10), d(6, 10)), // 6: outlier
            Period(d(5, 11), d(9, 11)), // 31
        )
        assertEquals(30, CycleCalculator.averageCycleLength(periods))
        assertNull(CycleCalculator.averageCycleLength(listOf(Period(d(1)))))
    }

    @Test
    fun `history is newest first with cycle lengths`() {
        val periods = listOf(Period(d(1, 11), d(5, 11)), Period(d(1), null))
        val history = CycleCalculator.history(periods, d(3))
        assertEquals(2, history.size)
        assertEquals(HistoryEntry(Period(d(1), null), 3, null), history[0])
        assertEquals(HistoryEntry(Period(d(1, 11), d(5, 11)), 5, 30), history[1])
    }

    @Test
    fun `reminders two and one day before`() {
        val periods = listOf(Period(d(1), d(5)))
        assertEquals(
            listOf(ReminderCandidate(d(27), 2), ReminderCandidate(d(28), 1)),
            CycleCalculator.reminderCandidates(periods, settings, d(20)),
        )
        assertEquals(
            listOf(ReminderCandidate(d(28), 1)),
            CycleCalculator.reminderCandidates(periods, settings, d(28)),
        )
        assertEquals(emptyList<ReminderCandidate>(), CycleCalculator.reminderCandidates(periods, settings, d(29)))
    }

    @Test
    fun `no reminders during a period or without data`() {
        assertEquals(emptyList<ReminderCandidate>(), CycleCalculator.reminderCandidates(listOf(Period(d(18))), settings, d(20)))
        assertEquals(emptyList<ReminderCandidate>(), CycleCalculator.reminderCandidates(emptyList(), settings, d(20)))
    }
}
