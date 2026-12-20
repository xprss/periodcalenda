package io.github.xprss.periodcalenda.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import io.github.xprss.periodcalenda.R
import io.github.xprss.periodcalenda.core.CycleCalculator
import io.github.xprss.periodcalenda.core.PeriodLog
import io.github.xprss.periodcalenda.data.AppState
import io.github.xprss.periodcalenda.data.PeriodRepository
import io.github.xprss.periodcalenda.receiver.ActionReceiver
import io.github.xprss.periodcalenda.ui.AppLocale
import io.github.xprss.periodcalenda.ui.Format
import io.github.xprss.periodcalenda.ui.MainActivity
import java.time.LocalDate
import java.time.ZoneId

object WidgetUpdater {

    fun updateAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context) ?: return
        val ids = manager.getAppWidgetIds(ComponentName(context, PeriodWidgetProvider::class.java))
        if (ids.isNotEmpty()) {
            manager.updateAppWidget(ids, buildViews(context, PeriodRepository.get(context).current, LocalDate.now()))
        }
        scheduleMidnightRefresh(context, enabled = ids.isNotEmpty())
    }

    fun buildViews(context: Context, state: AppState, today: LocalDate): RemoteViews {
        val res = AppLocale.wrap(context, state.language).resources
        val status = CycleCalculator.status(state.periods, state.settings, today)
        val action = PeriodLog.primaryAction(state.periods, today)
        return RemoteViews(context.packageName, R.layout.widget_period).apply {
            setTextViewText(R.id.widget_status, Format.widgetStatus(res, status))
            setTextViewText(R.id.widget_detail, Format.widgetDetail(res, status))
            setTextViewText(R.id.widget_button, Format.actionLabel(res, action))
            setOnClickPendingIntent(
                R.id.widget_button,
                ActionReceiver.pendingIntent(context, ActionReceiver.ACTION_TOGGLE),
            )
            setOnClickPendingIntent(R.id.widget_root, openApp(context))
        }
    }

    private fun openApp(context: Context): PendingIntent = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    /** "In 5 days" must become "In 4 days" after midnight: refresh when the device next wakes up after it. */
    private fun scheduleMidnightRefresh(context: Context, enabled: Boolean) {
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = ActionReceiver.pendingIntent(context, ActionReceiver.ACTION_REFRESH)
        if (!enabled) {
            alarms.cancel(intent)
            return
        }
        val nextMidnight = LocalDate.now().plusDays(1).atTime(0, 1).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        alarms.set(AlarmManager.RTC, nextMidnight, intent)
    }
}
