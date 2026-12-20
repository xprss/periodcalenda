package io.github.xprss.periodcalenda.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PeriodLogTest {

    private val settings = CycleSettings(cycleLength = 28, periodLength = 5)
    private fun d(day: Int, month: Int = 12) = LocalDate.of(2026, month, day)

    @Test
    fun `toggle starts then ends a period`() {
        val started = PeriodLog.toggle(emptyList(), d(1), settings)
        assertEquals(listOf(Period(d(1), null)), started)
        assertEquals(PrimaryAction.END, PeriodLog.primaryAction(started, d(3)))

        val ended = PeriodLog.toggle(started, d(4), settings)
        assertEquals(listOf(Period(d(1), d(4))), ended)
    }

    @Test
    fun `toggle on the day the period ended reopens it`() {
        val ended = listOf(Period(d(1), d(4)))
        assertEquals(PrimaryAction.REOPEN, PeriodLog.primaryAction(ended, d(4)))
        assertEquals(listOf(Period(d(1), null)), PeriodLog.toggle(ended, d(4), settings))
    }

    @Test
    fun `next day after the end a new toggle starts a new period`() {
        val ended = listOf(Period(d(1, 11), d(5, 11)))
        assertEquals(PrimaryAction.START, PeriodLog.primaryAction(ended, d(1)))
        val result = PeriodLog.toggle(ended, d(1), settings)
        assertEquals(listOf(Period(d(1, 11), d(5, 11)), Period(d(1), null)), result)
    }

    @Test
    fun `start inside an existing period changes nothing`() {
        val periods = listOf(Period(d(1), d(5)))
        assertEquals(periods, PeriodLog.start(periods, d(3), d(10), settings))
    }

    @Test
    fun `start in the future changes nothing`() {
        assertEquals(emptyList<Period>(), PeriodLog.start(emptyList(), d(21), d(20), settings))
    }

    @Test
    fun `retroactive start a few days ago stays ongoing`() {
        val result = PeriodLog.start(emptyList(), d(17), d(20), settings)
        assertEquals(listOf(Period(d(17), null)), result)
    }

    @Test
    fun `retroactive start long ago gets the default length`() {
        val result = PeriodLog.start(emptyList(), d(1, 11), d(20), settings)
        assertEquals(listOf(Period(d(1, 11), d(5, 11))), result)
    }

    @Test
    fun `retroactive start before an existing period is clamped`() {
        val periods = listOf(Period(d(3), null))
        val result = PeriodLog.start(periods, d(1), d(5), settings)
        assertEquals(listOf(Period(d(1), d(2)), Period(d(3), null)), result)
    }

    @Test
    fun `forgotten ongoing period is closed automatically`() {
        val periods = listOf(Period(d(1, 11), null))
        val normalized = PeriodLog.normalize(periods, d(20), settings)
        assertEquals(listOf(Period(d(1, 11), d(5, 11))), normalized)
        assertNull(PeriodLog.ongoing(normalized, d(20)))
        assertEquals(PrimaryAction.START, PeriodLog.primaryAction(normalized, d(20)))
    }

    @Test
    fun `ongoing period that is not the last one gets closed`() {
        val periods = listOf(Period(d(1, 11), null), Period(d(1), null))
        val normalized = PeriodLog.normalize(periods, d(2), settings)
        assertEquals(listOf(Period(d(1, 11), d(5, 11)), Period(d(1), null)), normalized)
    }

    @Test
    fun `end can shorten or extend a recent period`() {
        val periods = listOf(Period(d(1), d(5)))
        assertEquals(listOf(Period(d(1), d(3))), PeriodLog.end(periods, d(3), d(20), settings))
        assertEquals(listOf(Period(d(1), d(7))), PeriodLog.end(periods, d(7), d(20), settings))
        assertTrue(PeriodLog.canEnd(periods, d(7), d(20), settings))
    }

    @Test
    fun `end far from the last start changes nothing`() {
        val periods = listOf(Period(d(1, 11), d(5, 11)))
        assertEquals(periods, PeriodLog.end(periods, d(20), d(20), settings))
        assertFalse(PeriodLog.canEnd(periods, d(20), d(20), settings))
    }

    @Test
    fun `end with nothing logged changes nothing`() {
        assertEquals(emptyList<Period>(), PeriodLog.end(emptyList(), d(20), d(20), settings))
    }

    @Test
    fun `auto end closes the period after the set length`() {
        val auto = settings.copy(autoEnd = true)
        val periods = listOf(Period(d(1), null))
        assertEquals(periods, PeriodLog.normalize(periods, d(5), auto))
        assertEquals(listOf(Period(d(1), d(5))), PeriodLog.normalize(periods, d(6), auto))
        assertEquals(PrimaryAction.START, PeriodLog.primaryAction(PeriodLog.normalize(periods, d(6), auto), d(6)))
        assertEquals(periods, PeriodLog.normalize(periods, d(6), settings))
    }

    @Test
    fun `auto end follows the custom period length`() {
        val auto = CycleSettings(periodLength = 3, autoEnd = true)
        assertEquals(listOf(Period(d(1), d(3))), PeriodLog.normalize(listOf(Period(d(1))), d(4), auto))
    }

    @Test
    fun `notes are set, trimmed and kept by other operations`() {
        val periods = PeriodLog.setNote(listOf(Period(d(1), null)), d(1), "  crampi  ")
        assertEquals("crampi", periods.single().note)
        val ended = PeriodLog.toggle(periods, d(4), settings)
        assertEquals(Period(d(1), d(4), "crampi"), ended.single())
        assertEquals("", PeriodLog.setNote(ended, d(1), "   ").single().note)
        assertEquals(PeriodLog.MAX_NOTE_LENGTH, PeriodLog.setNote(ended, d(1), "x".repeat(900)).single().note.length)
    }

    @Test
    fun `delete removes the period`() {
        val periods = listOf(Period(d(1, 11), d(5, 11)), Period(d(1), d(4)))
        assertEquals(listOf(Period(d(1), d(4))), PeriodLog.delete(periods, d(1, 11)))
    }
}
