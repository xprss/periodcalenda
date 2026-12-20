package io.github.xprss.periodcalenda.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.xprss.periodcalenda.data.PeriodRepository

/** After a reboot, an update or a clock change: redraw the widget and reschedule the reminders. */
class SystemReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        PeriodRepository.get(context).refresh()
    }
}
