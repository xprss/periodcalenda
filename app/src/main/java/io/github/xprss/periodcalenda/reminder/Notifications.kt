package io.github.xprss.periodcalenda.reminder

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import io.github.xprss.periodcalenda.R
import io.github.xprss.periodcalenda.receiver.ActionReceiver
import io.github.xprss.periodcalenda.ui.AppLocale
import io.github.xprss.periodcalenda.ui.MainActivity

object Notifications {

    const val CHANNEL_ID = "reminders"
    const val REMINDER_ID = 1

    fun canNotify(context: Context): Boolean {
        val permitted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        return permitted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    private fun ensureChannel(appContext: Context) {
        val context = AppLocale.localized(appContext)
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel),
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
    }

    @SuppressLint("MissingPermission")
    fun showReminder(appContext: Context, daysBefore: Int) {
        if (!canNotify(appContext)) return
        ensureChannel(appContext)
        val context = AppLocale.localized(appContext)
        val text = context.resources.getQuantityString(R.plurals.notification_text, daysBefore, daysBefore)
        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.notification_title))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .addAction(
                0,
                context.getString(R.string.notification_action_started),
                ActionReceiver.pendingIntent(context, ActionReceiver.ACTION_START),
            )
            .build()
        NotificationManagerCompat.from(context).notify(REMINDER_ID, notification)
    }
}
