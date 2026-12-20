package io.github.xprss.periodcalenda.core

import java.time.LocalDate

/** Compact text format for storage: `2026-12-01/2026-12-05;2026-12-29/`. */
object PeriodCodec {

    fun encode(periods: List<Period>): String =
        periods.sortedBy { it.start }.joinToString(";") { "${it.start}/${it.end ?: ""}" }

    fun decode(text: String?): List<Period> =
        text.orEmpty()
            .split(';')
            .mapNotNull { token -> runCatching { parse(token) }.getOrNull() }
            .distinctBy { it.start }
            .sortedBy { it.start }

    private fun parse(token: String): Period? {
        val parts = token.trim().split('/')
        if (parts.size != 2) return null
        val start = LocalDate.parse(parts[0].trim())
        val end = parts[1].trim().takeIf { it.isNotEmpty() }?.let(LocalDate::parse)
        if (end != null && end.isBefore(start)) return null
        return Period(start, end)
    }
}
