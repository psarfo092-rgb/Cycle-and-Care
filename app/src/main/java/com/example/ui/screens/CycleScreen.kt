package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.IsoDate
import com.example.data.db.PeriodRecordEntity
import com.example.ui.MainUiState
import com.example.ui.components.DateSelectorField
import com.example.ui.components.DisclaimerBanner
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.PastOrTodayDatePickerDialog
import com.example.ui.components.SoftCard
import com.example.ui.theme.CycleColors

private val FLOW_OPTIONS = listOf("Light", "Medium", "Heavy", "Spotting")

@Composable
fun CycleCalendarScreen(
    state: MainUiState,
    openAddDialogInitially: Boolean = false,
    onConsumeInitialAdd: () -> Unit = {},
    onAddPeriod: (IsoDate, IsoDate?, String, String) -> Unit,
    onUpdatePeriod: (PeriodRecordEntity, IsoDate, IsoDate?, String, String) -> Unit,
    onDeletePeriod: (String) -> Unit,
    onOpenCheckInForDate: (IsoDate) -> Unit
) {
    val today = IsoDate.today()
    var displayedMonth by remember { mutableStateOf(today.firstOfMonth()) }
    var selectedDate by remember { mutableStateOf(today) }
    var showAddDialog by remember { mutableStateOf(openAddDialogInitially) }
    var editingRecord by remember { mutableStateOf<PeriodRecordEntity?>(null) }
    var deletingRecord by remember { mutableStateOf<PeriodRecordEntity?>(null) }

    if (openAddDialogInitially && showAddDialog) {
        onConsumeInitialAdd()
    }

    val summary = state.cycleSummary

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("fab_record_period")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Record period")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "Cycle & Calendar",
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Recorded dates stay clearly separated from estimates.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Interactive Calendar Card
            item {
                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    // Month header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { displayedMonth = displayedMonth.plusMonths(-1) },
                            modifier = Modifier.testTag("calendar_prev_month")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month")
                        }
                        Text(
                            text = displayedMonth.formatMonthYear(),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        IconButton(
                            onClick = { displayedMonth = displayedMonth.plusMonths(1) },
                            modifier = Modifier.testTag("calendar_next_month")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month")
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    // Weekday row
                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").forEach { d ->
                            Text(
                                text = d,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    // Month grid
                    val firstDay = displayedMonth.firstOfMonth()
                    val leadingBlanks = firstDay.dayOfWeekSundayZero()
                    val daysInMonth = IsoDate.daysInMonth(displayedMonth.year, displayedMonth.month)
                    val totalCells = ((leadingBlanks + daysInMonth + 6) / 7) * 7

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (rowIndex in 0 until totalCells / 7) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                for (col in 0 until 7) {
                                    val cellIndex = rowIndex * 7 + col
                                    val dayNum = cellIndex - leadingBlanks + 1
                                    if (dayNum in 1..daysInMonth) {
                                        val date = IsoDate(displayedMonth.year, displayedMonth.month, dayNum)
                                        val isRecorded = date in summary.recordedPeriodDates
                                        val isEstimated = !isRecorded && date in summary.estimatedPeriodDates
                                        val hasCheckIn = date in summary.checkInDates
                                        val isToday = date == today
                                        val isSelected = date == selectedDate
                                        val dashedStrokeColor = CycleColors.EstimatedPeriodBorder

                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(
                                                    when {
                                                        isRecorded -> CycleColors.RecordedPeriodFill
                                                        isEstimated -> CycleColors.EstimatedPeriodFill
                                                        isSelected -> MaterialTheme.colorScheme.secondaryContainer
                                                        else -> Color.Transparent
                                                    }
                                                )
                                                .drawBehind {
                                                    if (isEstimated) {
                                                        drawRoundRect(
                                                            color = dashedStrokeColor,
                                                            cornerRadius = CornerRadius(12.dp.toPx()),
                                                            style = Stroke(
                                                                width = 1.6.dp.toPx(),
                                                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                                                            )
                                                        )
                                                    }
                                                }
                                                .then(
                                                    if (isSelected && !isEstimated) {
                                                        Modifier.border(
                                                            2.dp,
                                                            CycleColors.TodayRing,
                                                            RoundedCornerShape(12.dp)
                                                        )
                                                    } else if (isToday && !isEstimated) {
                                                        Modifier.border(
                                                            1.4.dp,
                                                            MaterialTheme.colorScheme.secondary,
                                                            RoundedCornerShape(12.dp)
                                                        )
                                                    } else Modifier
                                                )
                                                .clickable { selectedDate = date },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(
                                                    text = dayNum.toString(),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = if (isToday || isRecorded) FontWeight.Bold else FontWeight.Medium,
                                                    color = when {
                                                        isRecorded -> Color.White
                                                        isEstimated -> MaterialTheme.colorScheme.onSecondaryContainer
                                                        else -> MaterialTheme.colorScheme.onSurface
                                                    }
                                                )
                                                if (hasCheckIn) {
                                                    Box(
                                                        modifier = Modifier
                                                            .padding(top = 2.dp)
                                                            .size(5.dp)
                                                            .clip(CircleShape)
                                                            .background(
                                                                if (isRecorded) Color.White
                                                                else CycleColors.CheckInDot
                                                            )
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Strictly Non-Orange Legend
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LegendItem(color = CycleColors.RecordedPeriodFill, label = "Recorded", dashed = false)
                        LegendItem(color = CycleColors.EstimatedPeriodFill, border = CycleColors.EstimatedPeriodBorder, label = "Estimated", dashed = true)
                        LegendItem(color = CycleColors.CheckInDot, label = "Check-In", dashed = false, isDot = true)
                    }
                }
            }

            // Selected Date Details
            item {
                val dateIso = selectedDate.toIsoString()
                val isRecorded = selectedDate in summary.recordedPeriodDates
                val isEstimated = !isRecorded && selectedDate in summary.estimatedPeriodDates
                val checkIn = state.checkIns.firstOrNull { it.checkIn.entryDate == dateIso }
                val matchingPeriod = state.periods.firstOrNull { p ->
                    val s = IsoDate.parse(p.startDate)
                    val e = p.endDate?.let { IsoDate.parse(it) }
                    s != null && (selectedDate == s || (e != null && selectedDate >= s && selectedDate <= e))
                }

                SoftCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Text(
                        text = selectedDate.formatFull(),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = when {
                            isRecorded -> "Confirmed recorded period day${matchingPeriod?.flowIntensity?.takeIf { it.isNotBlank() }?.let { " • Flow: $it" } ?: ""}."
                            isEstimated -> "Estimated upcoming period day (not a confirmed event)."
                            else -> "No period bleeding recorded on this date."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (checkIn != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Check-In: Mood ${checkIn.checkIn.mood}, Energy ${checkIn.checkIn.energyLevel}/5, Sleep ${checkIn.checkIn.sleepQuality}" +
                                if (checkIn.symptomNames.isNotEmpty()) "\nSymptoms: ${checkIn.symptomNames.joinToString()}" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (selectedDate <= today) {
                            OutlinedButton(
                                onClick = { onOpenCheckInForDate(selectedDate) },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(if (checkIn != null) "Edit Check-In" else "Add Check-In")
                            }
                        }
                        if (matchingPeriod != null) {
                            OutlinedButton(
                                onClick = { editingRecord = matchingPeriod },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Edit Period")
                            }
                        } else if (selectedDate <= today) {
                            OutlinedButton(
                                onClick = { showAddDialog = true },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Record Period")
                            }
                        }
                    }
                }
            }

            // Prediction Transparency Notice
            item {
                DisclaimerBanner(
                    text = summary.estimateExplanation +
                        "\n\nCycle estimates are never a reliable method of preventing pregnancy."
                )
            }

            // Period History Section
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recorded Period History",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    TextButton(onClick = { showAddDialog = true }) {
                        Text("+ Add Record")
                    }
                }
            }

            if (state.periods.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Filled.WaterDrop,
                        title = "No period records yet",
                        message = "Tap 'Record Period' and choose your actual starting date. You can also record recent past periods and add an end date later.",
                        actionLabel = "Record Period",
                        onAction = { showAddDialog = true }
                    )
                }
            } else {
                items(state.periods, key = { it.id }) { record ->
                    PeriodRecordCard(
                        record = record,
                        onEdit = { editingRecord = record },
                        onDelete = { deletingRecord = record }
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        PeriodRecordFormDialog(
            title = "Record Period",
            initialRecord = null,
            onDismiss = { showAddDialog = false },
            onSave = { start, end, flow, notes ->
                onAddPeriod(start, end, flow, notes)
                showAddDialog = false
            }
        )
    }

    editingRecord?.let { record ->
        PeriodRecordFormDialog(
            title = "Edit Period Record",
            initialRecord = record,
            onDismiss = { editingRecord = null },
            onSave = { start, end, flow, notes ->
                onUpdatePeriod(record, start, end, flow, notes)
                editingRecord = null
            }
        )
    }

    deletingRecord?.let { record ->
        AlertDialog(
            onDismissRequest = { deletingRecord = null },
            title = { Text("Delete period record?") },
            text = {
                Text("This permanently removes the record starting ${record.startDate} from this device.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeletePeriod(record.id)
                        deletingRecord = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingRecord = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun LegendItem(
    color: Color,
    label: String,
    dashed: Boolean,
    border: Color = color,
    isDot: Boolean = false
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        if (isDot) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(color)
                    .drawBehind {
                        if (dashed) {
                            drawRoundRect(
                                color = border,
                                cornerRadius = CornerRadius(4.dp.toPx()),
                                style = Stroke(
                                    width = 1.4.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 3f), 0f)
                                )
                            )
                        }
                    }
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun PeriodRecordCard(
    record: PeriodRecordEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val start = IsoDate.parse(record.startDate)
    val end = record.endDate?.let { IsoDate.parse(it) }
    val durationText = if (start != null && end != null && end >= start) {
        val days = start.daysUntil(end) + 1
        "$days ${if (days == 1) "day" else "days"}"
    } else {
        "End date not recorded yet"
    }

    SoftCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(CycleColors.RecordedPeriodSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.WaterDrop,
                    contentDescription = null,
                    tint = CycleColors.RecordedPeriodFill,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${start?.formatShort() ?: record.startDate}" +
                        (end?.let { " – ${it.formatShort()}" } ?: " (ongoing)"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = durationText + if (record.flowIntensity.isNotBlank()) " • ${record.flowIntensity}" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (record.notes.isNotBlank()) {
                    Text(
                        text = record.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.9f),
                        modifier = Modifier.padding(top = 3.dp)
                    )
                }
            }
            IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_period_${record.id}")) {
                Icon(Icons.Filled.Edit, contentDescription = "Edit period record")
            }
            IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_period_${record.id}")) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete period record", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

/**
 * Crucial date-requirement dialog:
 * - Never auto-selects today silently without letting user pick actual start date
 * - Blocks future dates
 * - Keeps end date separate and optional (never auto-assigned)
 * - Validates endDate >= startDate
 */
@Composable
fun PeriodRecordFormDialog(
    title: String,
    initialRecord: PeriodRecordEntity?,
    onDismiss: () -> Unit,
    onSave: (IsoDate, IsoDate?, String, String) -> Unit
) {
    var startDate by remember { mutableStateOf(initialRecord?.let { IsoDate.parse(it.startDate) }) }
    var endDate by remember { mutableStateOf(initialRecord?.endDate?.let { IsoDate.parse(it) }) }
    var flow by remember { mutableStateOf(initialRecord?.flowIntensity.orEmpty()) }
    var notes by remember { mutableStateOf(initialRecord?.notes.orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(title, style = MaterialTheme.typography.headlineMedium)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Select the actual starting date (past dates allowed, future dates blocked). Leave the end date blank until your period ends.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                DateSelectorField(
                    label = "Starting Date *",
                    selectedDate = startDate,
                    placeholder = "Tap to select actual start date",
                    onClick = { showStartPicker = true },
                    modifier = Modifier.testTag("period_start_date_field")
                )

                DateSelectorField(
                    label = "Ending Date (Optional)",
                    selectedDate = endDate,
                    placeholder = "Leave blank if ongoing",
                    onClick = {
                        if (startDate == null) {
                            errorMsg = "Please choose the starting date first."
                        } else {
                            showEndPicker = true
                        }
                    },
                    clearable = true,
                    onClear = { endDate = null },
                    modifier = Modifier.testTag("period_end_date_field")
                )

                Text("Flow (Optional)", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FLOW_OPTIONS.forEach { option ->
                        FilterChip(
                            selected = flow == option,
                            onClick = { flow = if (flow == option) "" else option },
                            label = { Text(option, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Personal notes (Optional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMsg != null) {
                    Text(
                        text = errorMsg.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val sd = startDate
                    val ed = endDate
                    val today = IsoDate.today()
                    when {
                        sd == null -> errorMsg = "Please select the actual starting date."
                        sd > today -> errorMsg = "Future dates are not permitted."
                        ed != null && ed > today -> errorMsg = "End date cannot be in the future."
                        ed != null && ed < sd -> errorMsg = "End date cannot be before the starting date."
                        else -> onSave(sd, ed, flow, notes)
                    }
                },
                modifier = Modifier.testTag("period_save_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )

    if (showStartPicker) {
        PastOrTodayDatePickerDialog(
            title = "Select actual starting date",
            initialDate = startDate ?: IsoDate.today(),
            onDismiss = { showStartPicker = false },
            onDateSelected = { picked ->
                startDate = picked
                if (endDate != null && endDate!! < picked) {
                    endDate = null
                }
                errorMsg = null
                showStartPicker = false
            }
        )
    }

    if (showEndPicker) {
        PastOrTodayDatePickerDialog(
            title = "Select ending date",
            initialDate = endDate ?: startDate ?: IsoDate.today(),
            minDate = startDate,
            onDismiss = { showEndPicker = false },
            onDateSelected = { picked ->
                endDate = picked
                errorMsg = null
                showEndPicker = false
            }
        )
    }
}
