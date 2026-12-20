package io.github.xprss.periodcalenda.core

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class PeriodCodecTest {

    @Test
    fun `round trip`() {
        val periods = listOf(
            Period(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 5)),
            Period(LocalDate.of(2026, 12, 1), null),
        )
        val text = PeriodCodec.encode(periods)
        assertEquals("2026-11-01/2026-11-05;2026-12-01/", text)
        assertEquals(periods, PeriodCodec.decode(text))
    }

    @Test
    fun `notes survive with any character`() {
        val periods = listOf(
            Period(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 5), "Mal di testa; flusso 3/5 + crampi, perché sì 💧"),
            Period(LocalDate.of(2026, 12, 1), null, "riga 1\nriga 2"),
            Period(LocalDate.of(2026, 12, 20), null),
        )
        assertEquals(periods, PeriodCodec.decode(PeriodCodec.encode(periods)))
        assertEquals(listOf(Period(LocalDate.of(2026, 12, 1), null)), PeriodCodec.decode("2026-12-01/"))
    }

    @Test
    fun `broken input is skipped`() {
        val decoded = PeriodCodec.decode("garbage;2026-12-01/;2026-12-10/2026-12-01;;2026-13-01/")
        assertEquals(listOf(Period(LocalDate.of(2026, 12, 1), null)), decoded)
        assertEquals(emptyList<Period>(), PeriodCodec.decode(null))
        assertEquals(emptyList<Period>(), PeriodCodec.decode(""))
    }
}
