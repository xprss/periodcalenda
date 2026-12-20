package io.github.xprss.periodcalenda.core

/** The person's own cadence. */
data class CycleSettings(
    val cycleLength: Int = DEFAULT_CYCLE_LENGTH,
    val periodLength: Int = DEFAULT_PERIOD_LENGTH,
    /** Close an ongoing period by itself once it has lasted [periodLength] days. */
    val autoEnd: Boolean = false,
) {
    fun coerced(): CycleSettings = copy(
        cycleLength = cycleLength.coerceIn(MIN_CYCLE_LENGTH, MAX_CYCLE_LENGTH),
        periodLength = periodLength.coerceIn(MIN_PERIOD_LENGTH, MAX_PERIOD_LENGTH),
    )

    companion object {
        const val DEFAULT_CYCLE_LENGTH = 28
        const val DEFAULT_PERIOD_LENGTH = 5
        const val MIN_CYCLE_LENGTH = 18
        const val MAX_CYCLE_LENGTH = 60
        const val MIN_PERIOD_LENGTH = 1
        const val MAX_PERIOD_LENGTH = 14
    }
}
