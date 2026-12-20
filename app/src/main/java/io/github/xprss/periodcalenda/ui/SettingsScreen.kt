package io.github.xprss.periodcalenda.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.xprss.periodcalenda.BuildConfig
import io.github.xprss.periodcalenda.R
import io.github.xprss.periodcalenda.core.CycleCalculator
import io.github.xprss.periodcalenda.core.CycleSettings
import io.github.xprss.periodcalenda.data.AppState
import io.github.xprss.periodcalenda.data.PeriodRepository
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(state: AppState, repo: PeriodRepository, onBack: () -> Unit) {
    val context = LocalContext.current
    val res = context.resources
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val deniedMessage = stringResource(R.string.settings_notifications_denied)
    val enableReminders = rememberEnableReminders(repo) {
        scope.launch { snackbar.showSnackbar(deniedMessage) }
    }
    var confirmDelete by remember { mutableStateOf(false) }
    val average = remember(state.periods) { CycleCalculator.averageCycleLength(state.periods) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SettingCard {
                Stepper(
                    title = stringResource(R.string.settings_cycle_length),
                    hint = stringResource(R.string.settings_cycle_length_hint),
                    value = state.settings.cycleLength,
                    range = CycleSettings.MIN_CYCLE_LENGTH..CycleSettings.MAX_CYCLE_LENGTH,
                    onChange = { value -> repo.update { it.copy(settings = it.settings.copy(cycleLength = value)) } },
                )
                if (average != null && average != state.settings.cycleLength) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = stringResource(R.string.settings_average, Format.days(res, average)),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = {
                            repo.update { it.copy(settings = it.settings.copy(cycleLength = average)) }
                        }) { Text(stringResource(R.string.settings_use)) }
                    }
                }
            }

            SettingCard {
                Stepper(
                    title = stringResource(R.string.settings_period_length),
                    hint = null,
                    value = state.settings.periodLength,
                    range = CycleSettings.MIN_PERIOD_LENGTH..CycleSettings.MAX_PERIOD_LENGTH,
                    onChange = { value -> repo.update { it.copy(settings = it.settings.copy(periodLength = value)) } },
                )
            }

            SettingCard {
                SwitchRow(
                    title = stringResource(R.string.settings_auto_end),
                    hint = stringResource(R.string.settings_auto_end_hint, Format.days(res, state.settings.periodLength)),
                    checked = state.settings.autoEnd,
                    onCheckedChange = { on -> repo.update { it.copy(settings = it.settings.copy(autoEnd = on)) } },
                )
            }

            SettingCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.settings_reminders), style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(R.string.settings_reminders_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = state.remindersEnabled,
                        onCheckedChange = { on ->
                            if (on) enableReminders() else repo.update { it.copy(remindersEnabled = false) }
                        },
                        modifier = Modifier.padding(start = 12.dp),
                    )
                }
            }

            SettingCard {
                Text(stringResource(R.string.settings_language), style = MaterialTheme.typography.titleMedium)
                AppLocale.CHOICES.forEach { language ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = state.language == language,
                                role = Role.RadioButton,
                                onClick = {
                                    if (state.language != language) {
                                        repo.update { it.copy(language = language) }
                                        AppLocale.findActivity(context)?.recreate()
                                    }
                                },
                            )
                            .padding(vertical = 4.dp),
                    ) {
                        RadioButton(selected = state.language == language, onClick = null)
                        Text(
                            text = when (language) {
                                "it" -> stringResource(R.string.language_it)
                                "en" -> stringResource(R.string.language_en)
                                else -> stringResource(R.string.language_system)
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(start = 12.dp),
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = { confirmDelete = true },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.settings_delete_all)) }

            Text(
                stringResource(R.string.settings_privacy),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.settings_delete_confirm_title)) },
            text = { Text(stringResource(R.string.settings_delete_confirm_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    repo.clearAll()
                }) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun SwitchRow(title: String, hint: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, modifier = Modifier.padding(start = 12.dp))
    }
}

@Composable
private fun SettingCard(content: @Composable ColumnScope.() -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), content = content)
    }
}

@Composable
private fun Stepper(
    title: String,
    hint: String?,
    value: Int,
    range: IntRange,
    onChange: (Int) -> Unit,
) {
    val res = LocalContext.current.resources
    Text(title, style = MaterialTheme.typography.titleMedium)
    if (hint != null) {
        Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
    ) {
        FilledTonalButton(onClick = { onChange((value - 1).coerceIn(range)) }, enabled = value > range.first) {
            Text("−", style = MaterialTheme.typography.titleLarge)
        }
        Text(
            text = Format.days(res, value),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .widthIn(min = 132.dp)
                .padding(horizontal = 12.dp),
        )
        FilledTonalButton(onClick = { onChange((value + 1).coerceIn(range)) }, enabled = value < range.last) {
            Text("+", style = MaterialTheme.typography.titleLarge)
        }
    }
}
