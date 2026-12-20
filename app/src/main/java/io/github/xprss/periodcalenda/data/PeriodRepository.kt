package io.github.xprss.periodcalenda.data

import android.content.Context
import io.github.xprss.periodcalenda.core.CycleSettings
import io.github.xprss.periodcalenda.core.Period
import io.github.xprss.periodcalenda.core.PeriodCodec
import io.github.xprss.periodcalenda.core.PeriodLog
import io.github.xprss.periodcalenda.core.PrimaryAction
import io.github.xprss.periodcalenda.reminder.ReminderScheduler
import io.github.xprss.periodcalenda.widget.WidgetUpdater
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate

data class AppState(
    val periods: List<Period> = emptyList(),
    val settings: CycleSettings = CycleSettings(),
    val remindersEnabled: Boolean = false,
    val reminderCardDismissed: Boolean = false,
    /** "" follows the phone language, otherwise a language tag such as "it" or "en". */
    val language: String = "",
)

/**
 * Single source of truth, shared by the app, the widget, the receivers and the reminder worker.
 * Data lives only in this app's private SharedPreferences.
 */
class PeriodRepository private constructor(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val mutableState = MutableStateFlow(load())

    val state: StateFlow<AppState> = mutableState.asStateFlow()
    val current: AppState get() = mutableState.value

    /** Applies [transform], saves the result and refreshes the widget and the reminders. */
    @Synchronized
    fun update(transform: (AppState) -> AppState): AppState {
        val old = mutableState.value
        val changed = transform(old)
        val settings = changed.settings.coerced()
        val new = changed.copy(
            settings = settings,
            periods = PeriodLog.normalize(changed.periods, LocalDate.now(), settings),
        )
        if (new != old) {
            save(new)
            mutableState.value = new
        }
        refreshSideEffects()
        return new
    }

    fun setPeriods(periods: List<Period>) {
        update { it.copy(periods = periods) }
    }

    fun setNote(start: LocalDate, note: String) {
        update { it.copy(periods = PeriodLog.setNote(it.periods, start, note)) }
    }

    /** The one-tap action used by the big button and the widget. Returns what was done. */
    @Synchronized
    fun toggleToday(): PrimaryAction {
        val today = LocalDate.now()
        val action = PeriodLog.primaryAction(current.periods, today)
        update { it.copy(periods = PeriodLog.toggle(it.periods, today, it.settings)) }
        return action
    }

    /** Re-applies today's rules (for example closing a forgotten period) and refreshes everything. */
    fun refresh() {
        update { it }
    }

    @Synchronized
    fun clearAll() {
        val language = current.language
        prefs.edit().clear().putString(KEY_LANGUAGE, language).apply()
        mutableState.value = AppState(language = language)
        refreshSideEffects()
    }

    fun wasNotified(key: String): Boolean = prefs.getStringSet(KEY_NOTIFIED, emptySet()).orEmpty().contains(key)

    @Synchronized
    fun markNotified(key: String) {
        // Keep only the most recent keys: they are ISO dates, so they sort chronologically.
        val keys = (prefs.getStringSet(KEY_NOTIFIED, emptySet()).orEmpty() + key).sorted().takeLast(6).toSet()
        prefs.edit().putStringSet(KEY_NOTIFIED, keys).apply()
    }

    private fun refreshSideEffects() {
        WidgetUpdater.updateAll(context)
        ReminderScheduler.reschedule(context)
    }

    private fun load(): AppState {
        val settings = CycleSettings(
            cycleLength = prefs.getInt(KEY_CYCLE_LENGTH, CycleSettings.DEFAULT_CYCLE_LENGTH),
            periodLength = prefs.getInt(KEY_PERIOD_LENGTH, CycleSettings.DEFAULT_PERIOD_LENGTH),
            autoEnd = prefs.getBoolean(KEY_AUTO_END, false),
        ).coerced()
        return AppState(
            periods = PeriodLog.normalize(PeriodCodec.decode(prefs.getString(KEY_PERIODS, null)), LocalDate.now(), settings),
            settings = settings,
            remindersEnabled = prefs.getBoolean(KEY_REMINDERS, false),
            reminderCardDismissed = prefs.getBoolean(KEY_REMINDER_CARD_DISMISSED, false),
            language = prefs.getString(KEY_LANGUAGE, null).orEmpty(),
        )
    }

    private fun save(state: AppState) {
        prefs.edit()
            .putString(KEY_PERIODS, PeriodCodec.encode(state.periods))
            .putInt(KEY_CYCLE_LENGTH, state.settings.cycleLength)
            .putInt(KEY_PERIOD_LENGTH, state.settings.periodLength)
            .putBoolean(KEY_REMINDERS, state.remindersEnabled)
            .putBoolean(KEY_REMINDER_CARD_DISMISSED, state.reminderCardDismissed)
            .putBoolean(KEY_AUTO_END, state.settings.autoEnd)
            .putString(KEY_LANGUAGE, state.language)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "cycle"
        private const val KEY_PERIODS = "periods"
        private const val KEY_CYCLE_LENGTH = "cycle_length"
        private const val KEY_PERIOD_LENGTH = "period_length"
        private const val KEY_REMINDERS = "reminders_enabled"
        private const val KEY_REMINDER_CARD_DISMISSED = "reminder_card_dismissed"
        private const val KEY_NOTIFIED = "notified_keys"
        private const val KEY_AUTO_END = "auto_end"
        private const val KEY_LANGUAGE = "language"

        @Volatile
        private var instance: PeriodRepository? = null

        fun get(context: Context): PeriodRepository =
            instance ?: synchronized(this) {
                instance ?: PeriodRepository(context.applicationContext).also { instance = it }
            }

        /** Tests only: forget the singleton so the next [get] reads storage again. */
        internal fun resetForTests() {
            instance = null
        }
    }
}
