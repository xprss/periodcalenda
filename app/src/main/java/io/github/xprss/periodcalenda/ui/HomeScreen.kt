package io.github.xprss.periodcalenda.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.xprss.periodcalenda.R
import io.github.xprss.periodcalenda.core.CycleCalculator
import io.github.xprss.periodcalenda.core.CycleStatus
import io.github.xprss.periodcalenda.core.DayKind
import io.github.xprss.periodcalenda.core.Period
import io.github.xprss.periodcalenda.core.PeriodLog
import io.github.xprss.periodcalenda.core.PrimaryAction
import io.github.xprss.periodcalenda.data.AppState
import io.github.xprss.periodcalenda.data.PeriodRepository
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: AppState,
    today: LocalDate,
    repo: PeriodRepository,
    onOpenSettings: () -> Unit,
) {
    val res = LocalContext.current.resources
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val status = remember(state, today) { CycleCalculator.status(state.periods, state.settings, today) }
    val action = remember(state, today) { PeriodLog.primaryAction(state.periods, today) }
    var showPicker by remember { mutableStateOf(false) }
    var selectedDay by remember { mutableStateOf<LocalDate?>(null) }
    var editingNote by remember { mutableStateOf<Period?>(null) }
    val noteSaved = stringResource(R.string.done_note_saved)

    val undoLabel = stringResource(R.string.undo)
    val nothingChanged = stringResource(R.string.nothing_changed)
    val deniedMessage = stringResource(R.string.settings_notifications_denied)

    /** Saves [newPeriods] and offers to undo; tells the person when nothing would change. */
    fun commit(newPeriods: List<Period>, message: String) {
        val previous = state.periods
        val changed = newPeriods != PeriodLog.normalize(previous, today, state.settings)
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            if (!changed) {
                snackbar.showSnackbar(nothingChanged)
                return@launch
            }
            repo.setPeriods(newPeriods)
            val result = snackbar.showSnackbar(message, actionLabel = undoLabel, duration = SnackbarDuration.Short)
            if (result == SnackbarResult.ActionPerformed) repo.setPeriods(previous)
        }
    }

    val enableReminders = rememberEnableReminders(repo) {
        scope.launch { snackbar.showSnackbar(deniedMessage) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.settings_title))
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
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            StatusHeader(status)

            BigActionButton(action) {
                commit(PeriodLog.toggle(state.periods, today, state.settings), Format.actionDone(res, action))
            }

            TextButton(onClick = { showPicker = true }) {
                Text(stringResource(R.string.pick_other_day))
            }

            PeriodLog.ongoing(state.periods, today)?.let { ongoing ->
                NoteSummary(ongoing) { editingNote = ongoing }
            }

            if (status is CycleStatus.InPeriod && status.overdue) {
                val ongoing = PeriodLog.ongoing(state.periods, today)
                if (ongoing != null) {
                    val suggestedEnd = ongoing.start.plusDays(state.settings.periodLength - 1L)
                    InfoCard(
                        text = stringResource(R.string.overdue_card_text),
                        confirm = stringResource(R.string.overdue_card_action, Format.shortDate(suggestedEnd)),
                        onConfirm = {
                            commit(
                                PeriodLog.end(state.periods, suggestedEnd, today, state.settings),
                                res.getString(R.string.done_ended),
                            )
                        },
                    )
                }
            }

            if (!state.remindersEnabled && !state.reminderCardDismissed && state.periods.isNotEmpty()) {
                InfoCard(
                    text = stringResource(R.string.reminder_card_text),
                    confirm = stringResource(R.string.enable),
                    onConfirm = enableReminders,
                    dismiss = stringResource(R.string.no_thanks),
                    onDismiss = { repo.update { it.copy(reminderCardDismissed = true) } },
                )
            }

            CalendarCard(state, today) { day -> if (!day.isAfter(today)) selectedDay = day }

            HistoryCard(
                state = state,
                today = today,
                onEditNote = { editingNote = it },
                onDelete = { period ->
                    commit(PeriodLog.delete(state.periods, period.start), res.getString(R.string.done_deleted))
                },
            )

            Spacer(Modifier.size(8.dp))
        }
    }

    if (showPicker) {
        val todayMillis = today.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = todayMillis,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis <= todayMillis
                override fun isSelectableYear(year: Int): Boolean = year <= today.year
            },
        )
        val isEnd = action == PrimaryAction.END
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    showPicker = false
                    pickerState.selectedDateMillis?.let { millis ->
                        val day = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        if (isEnd) {
                            commit(PeriodLog.end(state.periods, day, today, state.settings), res.getString(R.string.done_ended))
                        } else {
                            commit(PeriodLog.start(state.periods, day, today, state.settings), res.getString(R.string.done_started))
                        }
                    }
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text(stringResource(R.string.cancel)) }
            },
        ) {
            DatePicker(
                state = pickerState,
                title = {
                    Text(
                        stringResource(if (isEnd) R.string.picker_title_end else R.string.picker_title_start),
                        modifier = Modifier.padding(start = 24.dp, end = 12.dp, top = 16.dp),
                    )
                },
            )
        }
    }

    selectedDay?.let { day ->
        DayActionsDialog(
            day = day,
            state = state,
            today = today,
            onDismiss = { selectedDay = null },
            onApply = { periods, message ->
                selectedDay = null
                commit(periods, message)
            },
            onEditNote = { period ->
                selectedDay = null
                editingNote = period
            },
        )
    }

    editingNote?.let { period ->
        NoteDialog(
            period = period,
            onDismiss = { editingNote = null },
            onSave = { text ->
                editingNote = null
                repo.setNote(period.start, text)
                scope.launch {
                    snackbar.currentSnackbarData?.dismiss()
                    snackbar.showSnackbar(noteSaved)
                }
            },
        )
    }
}

/** Under the big button while a period is going on: its description, or a way to add one. */
@Composable
private fun NoteSummary(period: Period, onEdit: () -> Unit) {
    if (period.note.isBlank()) {
        TextButton(onClick = onEdit) { Text(stringResource(R.string.note_add)) }
    } else {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onEdit),
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    stringResource(R.string.note_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(period.note, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@Composable
private fun NoteDialog(period: Period, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by rememberSaveable(period.start) { mutableStateOf(period.note) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (period.note.isBlank()) R.string.note_add else R.string.note_edit)) },
        text = {
            Column {
                Text(
                    Format.range(LocalContext.current.resources, period),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.take(PeriodLog.MAX_NOTE_LENGTH) },
                    placeholder = { Text(stringResource(R.string.note_hint)) },
                    minLines = 3,
                    maxLines = 8,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(text) }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
private fun StatusHeader(status: CycleStatus) {
    val res = LocalContext.current.resources
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = Format.statusTitle(res, status),
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
        )
        Text(
            text = Format.statusBody(res, status),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Format.cycleDay(res, status)?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun BigActionButton(action: PrimaryAction, onClick: () -> Unit) {
    val res = LocalContext.current.resources
    val colors = if (action == PrimaryAction.END) {
        ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    } else {
        ButtonDefaults.buttonColors()
    }
    Button(
        onClick = onClick,
        shape = CircleShape,
        colors = colors,
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp),
        modifier = Modifier.size(184.dp),
    ) {
        Text(
            text = Format.actionLabel(res, action),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun InfoCard(
    text: String,
    confirm: String,
    onConfirm: () -> Unit,
    dismiss: String? = null,
    onDismiss: () -> Unit = {},
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(start = 16.dp, end = 8.dp, top = 16.dp, bottom = 4.dp)) {
            Text(text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(end = 8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                if (dismiss != null) {
                    TextButton(onClick = onDismiss) { Text(dismiss) }
                }
                TextButton(onClick = onConfirm) { Text(confirm, fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@Composable
private fun CalendarCard(state: AppState, today: LocalDate, onDayClick: (LocalDate) -> Unit) {
    var month by remember { mutableStateOf(YearMonth.from(today)) }
    val locale = Locale.getDefault()
    val firstDayOfWeek = WeekFields.of(locale).firstDayOfWeek
    val first = month.atDay(1)
    val leading = (first.dayOfWeek.value - firstDayOfWeek.value + 7) % 7
    val daysInMonth = month.lengthOfMonth()
    val rows = (leading + daysInMonth + 6) / 7

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { month = month.minusMonths(1) }) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = stringResource(R.string.previous_month),
                    )
                }
                Text(
                    text = month.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale))
                        .replaceFirstChar { it.titlecase(locale) },
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { month = YearMonth.from(today) },
                )
                IconButton(onClick = { month = month.plusMonths(1) }) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.next_month),
                    )
                }
            }
            Row(Modifier.padding(vertical = 4.dp)) {
                for (i in 0 until 7) {
                    Text(
                        text = firstDayOfWeek.plus(i.toLong()).getDisplayName(TextStyle.NARROW, locale),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            for (row in 0 until rows) {
                Row {
                    for (column in 0 until 7) {
                        val dayOfMonth = row * 7 + column - leading + 1
                        if (dayOfMonth in 1..daysInMonth) {
                            val date = month.atDay(dayOfMonth)
                            DayCell(
                                date = date,
                                kind = CycleCalculator.dayKind(date, state.periods, state.settings, today),
                                isToday = date == today,
                                onClick = { onDayClick(date) },
                                modifier = Modifier.weight(1f),
                            )
                        } else {
                            Spacer(
                                Modifier
                                    .weight(1f)
                                    .aspectRatio(1f),
                            )
                        }
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LegendDot(filled = true)
                Text(
                    stringResource(R.string.legend_period),
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(start = 6.dp, end = 16.dp),
                )
                LegendDot(filled = false)
                Text(
                    stringResource(R.string.legend_predicted),
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(start = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun LegendDot(filled: Boolean) {
    val primary = MaterialTheme.colorScheme.primary
    Box(
        Modifier
            .size(12.dp)
            .clip(CircleShape)
            .then(
                if (filled) {
                    Modifier.background(primary)
                } else {
                    Modifier.border(2.dp, primary.copy(alpha = 0.7f), CircleShape)
                },
            ),
    )
}

@Composable
private fun DayCell(
    date: LocalDate,
    kind: DayKind,
    isToday: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val shape = Modifier
        .aspectRatio(1f)
        .padding(2.dp)
        .clip(CircleShape)
    val fill = when (kind) {
        DayKind.PERIOD -> Modifier.background(colors.primary)
        DayKind.PREDICTED -> Modifier
            .background(colors.primaryContainer.copy(alpha = 0.5f))
            .border(2.dp, colors.primary.copy(alpha = 0.7f), CircleShape)
        DayKind.NONE -> Modifier
    }
    val todayRing = if (isToday && kind != DayKind.PERIOD) Modifier.border(2.dp, colors.onSurface, CircleShape) else Modifier
    Box(
        modifier = modifier
            .then(shape)
            .then(fill)
            .then(todayRing)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = date.dayOfMonth.toString(),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.Normal,
            color = if (kind == DayKind.PERIOD) colors.onPrimary else colors.onSurface,
        )
    }
}

@Composable
private fun HistoryCard(
    state: AppState,
    today: LocalDate,
    onEditNote: (Period) -> Unit,
    onDelete: (Period) -> Unit,
) {
    val res = LocalContext.current.resources
    val entries = remember(state, today) { CycleCalculator.history(state.periods, today) }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(start = 16.dp, end = 4.dp, top = 16.dp, bottom = 8.dp)) {
            Text(stringResource(R.string.history_title), style = MaterialTheme.typography.titleMedium)
            if (entries.isEmpty()) {
                Text(
                    stringResource(R.string.history_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp, bottom = 8.dp),
                )
            }
            entries.forEach { entry ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        Modifier
                            .weight(1f)
                            .clickable { onEditNote(entry.period) }
                            .padding(vertical = 6.dp),
                    ) {
                        Text(Format.range(res, entry.period), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            Format.historyDetail(res, entry),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (entry.period.note.isNotBlank()) {
                            Text(
                                entry.period.note,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                    }
                    IconButton(onClick = { onDelete(entry.period) }) {
                        Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.delete))
                    }
                }
            }
        }
    }
}

@Composable
private fun DayActionsDialog(
    day: LocalDate,
    state: AppState,
    today: LocalDate,
    onDismiss: () -> Unit,
    onApply: (List<Period>, String) -> Unit,
    onEditNote: (Period) -> Unit,
) {
    val res = LocalContext.current.resources
    val covering = PeriodLog.periodAt(state.periods, day, today)
    val canStart = covering == null
    val canEnd = PeriodLog.canEnd(state.periods, day, today, state.settings)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(Format.longDate(day)) },
        text = {
            Column {
                if (canStart) {
                    TextButton(onClick = {
                        onApply(PeriodLog.start(state.periods, day, today, state.settings), res.getString(R.string.done_started))
                    }) { Text(stringResource(R.string.day_action_start)) }
                }
                if (canEnd) {
                    TextButton(onClick = {
                        onApply(PeriodLog.end(state.periods, day, today, state.settings), res.getString(R.string.done_ended))
                    }) { Text(stringResource(R.string.day_action_end)) }
                }
                if (covering != null) {
                    TextButton(onClick = { onEditNote(covering) }) {
                        Text(stringResource(R.string.day_action_note))
                    }
                    TextButton(onClick = {
                        onApply(PeriodLog.delete(state.periods, covering.start), res.getString(R.string.done_deleted))
                    }) { Text(stringResource(R.string.day_action_delete), color = MaterialTheme.colorScheme.error) }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}
