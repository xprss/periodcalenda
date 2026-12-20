package io.github.xprss.periodcalenda.core

import java.net.URLDecoder
import java.net.URLEncoder
import java.time.LocalDate

/**
 * Compact text format for storage: `2026-12-01/2026-12-05;2026-12-29/`.
 * A period with a description gets a third, URL-encoded part: `2026-12-01/2026-12-05/Mal%20di%20testa`.
 */
object PeriodCodec {

    fun encode(periods: List<Period>): String =
        periods.sortedBy { it.start }.joinToString(";") { period ->
            val base = "${period.start}/${period.end ?: ""}"
            if (period.note.isEmpty()) base else "$base/${URLEncoder.encode(period.note, "UTF-8")}"
        }

    fun decode(text: String?): List<Period> =
        text.orEmpty()
            .split(';')
            .mapNotNull { token -> runCatching { parse(token) }.getOrNull() }
            .distinctBy { it.start }
            .sortedBy { it.start }

    private fun parse(token: String): Period? {
        val parts = token.trim().split('/')
        if (parts.size !in 2..3) return null
        val start = LocalDate.parse(parts[0].trim())
        val end = parts[1].trim().takeIf { it.isNotEmpty() }?.let(LocalDate::parse)
        if (end != null && end.isBefore(start)) return null
        val note = parts.getOrNull(2)?.let { URLDecoder.decode(it, "UTF-8") }.orEmpty()
        return Period(start, end, note)
    }
}
