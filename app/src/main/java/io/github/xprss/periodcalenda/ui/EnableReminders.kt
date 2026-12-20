package io.github.xprss.periodcalenda.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import io.github.xprss.periodcalenda.data.PeriodRepository

/** Returns a function that turns reminders on, asking for the notification permission when needed. */
@Composable
fun rememberEnableReminders(repo: PeriodRepository, onDenied: () -> Unit): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            repo.update { it.copy(remindersEnabled = true, reminderCardDismissed = true) }
        } else {
            onDenied()
        }
    }
    return {
        val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            repo.update { it.copy(remindersEnabled = true, reminderCardDismissed = true) }
        }
    }
}
