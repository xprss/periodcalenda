package io.github.xprss.periodcalenda.receiver

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.app.NotificationManagerCompat
import io.github.xprss.periodcalenda.core.PeriodLog
import io.github.xprss.periodcalenda.core.PrimaryAction
import io.github.xprss.periodcalenda.data.PeriodRepository
import io.github.xprss.periodcalenda.reminder.Notifications
import io.github.xprss.periodcalenda.ui.AppLocale
import io.github.xprss.periodcalenda.ui.Format
import java.time.LocalDate

/** Handles the widget button, the notification action and the midnight refresh. */
class ActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val repo = PeriodRepository.get(context)
        when (intent.action) {
            ACTION_TOGGLE -> {
                val done = repo.toggleToday()
                Toast.makeText(context, Format.actionDone(AppLocale.localized(context).resources, done), Toast.LENGTH_SHORT).show()
            }

            ACTION_START -> {
                NotificationManagerCompat.from(context).cancel(Notifications.REMINDER_ID)
                if (PeriodLog.primaryAction(repo.current.periods, LocalDate.now()) != PrimaryAction.END) {
                    val done = repo.toggleToday()
                    Toast.makeText(context, Format.actionDone(AppLocale.localized(context).resources, done), Toast.LENGTH_SHORT).show()
                }
            }

            ACTION_REFRESH -> repo.refresh()
        }
    }

    companion object {
        const val ACTION_TOGGLE = "io.github.xprss.periodcalenda.action.TOGGLE"
        const val ACTION_START = "io.github.xprss.periodcalenda.action.START"
        const val ACTION_REFRESH = "io.github.xprss.periodcalenda.action.REFRESH"

        fun pendingIntent(context: Context, action: String): PendingIntent = PendingIntent.getBroadcast(
            context,
            action.hashCode(),
            Intent(context, ActionReceiver::class.java).setAction(action),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
