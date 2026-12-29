package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.IsoDate
import com.example.data.db.CheckInWithSymptoms
import com.example.ui.DuplicateCheckInPrompt
import com.example.ui.MainUiState
import com.example.ui.components.DateSelectorField
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.PastOrTodayDatePickerDialog
import com.example.ui.components.SoftCard
import com.example.ui.components.SubScreenHeader
import kotlin.math.roundToInt

private val MOOD_OPTIONS = listOf("Calm", "Happy", "Tired", "Sensitive", "Low", "Anxious", "Steady", "Irritable")
private val WELLBEING_OPTIONS = listOf("Great", "Good", "Okay", "Low", "Need rest")
private val SLEEP_OPTIONS = listOf("Restful", "Good", "Interrupted", "Poor", "Very tired")
private val SYMPTOM_OPTIONS = listOf(
    "Cramps", "Headache", "Bloating", "Backache", "Fatigue",
    "Breast tenderness", "Nausea", "Appetite change", "Acne", "Dizziness", "None"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DailyCheckInScreen(
    state: MainUiState,
    initialDate: IsoDate = IsoDate.today(),
    duplicatePrompt: DuplicateCheckInPrompt?,
    onBack: () -> Unit,
    onSave: (
        existingId: String?,
        date: IsoDate,
        mood: String,
        energy: Int,
        wellbeing: String,
        symptoms: List<String>,
        discomfort: Int,
        sleep: String,
        observations: String,
        notes: String
    ) -> Unit,
    onConfirmOverwrite: () -> Unit,
    onDismissOverwrite: () -> Unit,
    onDelete: (String) -> Unit
) {
    var selectedDate by remember { mutableStateOf(initialDate.coerceAtMost(IsoDate.today())) }
    var editingId by remember { mutableStateOf<String?>(null) }
    var mood by remember { mutableStateOf("Calm") }
    var energy by remember { mutableIntStateOf(3) }
    var wellbeing by remember { mutableStateOf("Good") }
    var selectedSymptoms by remember { mutableStateOf(setOf<String>()) }
    var discomfort by remember { mutableIntStateOf(0) }
    var sleep by remember { mutableStateOf("Good") }
    var observations by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    var deletingItem by remember { mutableStateOf<CheckInWithSymptoms?>(null) }

    fun loadForEdit(item: CheckInWithSymptoms) {
        editingId = item.checkIn.id
        selectedDate = IsoDate.parse(item.checkIn.entryDate) ?: IsoDate.today()
        mood = item.checkIn.mood.ifBlank { "Calm" }
        energy = item.checkIn.energyLevel
        wellbeing = item.checkIn.wellbeing.ifBlank { "Good" }
        selectedSymptoms = item.symptomNames.toSet()
        discomfort = item.checkIn.discomfortLevel
        sleep = item.checkIn.sleepQuality.ifBlank { "Good" }
        observations = item.checkIn.observations
        notes = item.checkIn.notes
    }

    fun resetForm() {
        editingId = null
        mood = "Calm"
        energy = 3
        wellbeing = "Good"
        selectedSymptoms = emptySet()
        discomfort = 0
        sleep = "Good"
        observations = ""
        notes = ""
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SubScreenHeader(
            title = "Daily Check-In",
            subtitle = "Track how your body and mind feel privately",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (editingId != null) "Editing Entry" else "New Check-In",
                            style = MaterialTheme.typography.titleLarge
                        )
                        if (editingId != null) {
                            TextButton(onClick = { resetForm() }) {
                                Text("New entry")
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    DateSelectorField(
                        label = "Entry Date",
                        selectedDate = selectedDate,
                        placeholder = "Select date",
                        onClick = { showDatePicker = true },
                        modifier = Modifier.testTag("checkin_date_field")
                    )

                    Spacer(Modifier.height(14.dp))
                    Text("Mood", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MOOD_OPTIONS.forEach { option ->
                            FilterChip(
                                selected = mood == option,
                                onClick = { mood = option },
                                label = { Text(option) }
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Energy Level", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "$energy / 5",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = energy.toFloat(),
                        onValueChange = { energy = it.roundToInt() },
                        valueRange = 1f..5f,
                        steps = 3
                    )

                    Spacer(Modifier.height(10.dp))
                    Text("General Wellbeing", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        WELLBEING_OPTIONS.forEach { option ->
                            FilterChip(
                                selected = wellbeing == option,
                                onClick = { wellbeing = option },
                                label = { Text(option) }
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Text("Symptoms", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        SYMPTOM_OPTIONS.forEach { option ->
                            val isSelected = option in selectedSymptoms
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedSymptoms = when {
                                        option == "None" -> if (isSelected) emptySet() else setOf("None")
                                        isSelected -> selectedSymptoms - option
                                        else -> (selectedSymptoms - "None") + option
                                    }
                                },
                                label = { Text(option) }
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Physical Discomfort", style = MaterialTheme.typography.titleSmall)
                        Text(
                            when (discomfort) {
                                0 -> "None (0/5)"
                                1, 2 -> "Mild ($discomfort/5)"
                                3 -> "Moderate (3/5)"
                                else -> "Strong ($discomfort/5)"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Slider(
                        value = discomfort.toFloat(),
                        onValueChange = { discomfort = it.roundToInt() },
                        valueRange = 0f..5f,
                        steps = 4
                    )

                    Spacer(Modifier.height(10.dp))
                    Text("Sleep Quality", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        SLEEP_OPTIONS.forEach { option ->
                            FilterChip(
                                selected = sleep == option,
                                onClick = { sleep = option },
                                label = { Text(option) }
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    OutlinedTextField(
                        value = observations,
                        onValueChange = { observations = it },
                        label = { Text("Personal observations (Optional)") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Additional notes (Optional)") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = {
                            onSave(
                                editingId,
                                selectedDate,
                                mood,
                                energy,
                                wellbeing,
                                selectedSymptoms.toList(),
                                discomfort,
                                sleep,
                                observations,
                                notes
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("save_checkin_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(if (editingId != null) "Update Check-In" else "Save Check-In")
                    }
                }
            }

            // History
            item {
                Text(
                    text = "Check-In History",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            if (state.checkIns.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Filled.Favorite,
                        title = "No check-ins yet",
                        message = "Log your mood, energy, sleep, and symptoms above. Checking in regularly helps uncover gentle personal patterns."
                    )
                }
            } else {
                items(state.checkIns, key = { it.checkIn.id }) { item ->
                    val c = item.checkIn
                    val dateLabel = IsoDate.parse(c.entryDate)?.formatShort() ?: c.entryDate
                    SoftCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = dateLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Mood: ${c.mood} • Wellbeing: ${c.wellbeing} • Energy: ${c.energyLevel}/5",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Sleep: ${c.sleepQuality} • Discomfort: ${c.discomfortLevel}/5",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (item.symptomNames.isNotEmpty()) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                                    ) {
                                        Text(
                                            text = item.symptomNames.joinToString(" • "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                if (c.observations.isNotBlank()) {
                                    Text(
                                        text = "Observations: ${c.observations}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (c.notes.isNotBlank()) {
                                    Text(
                                        text = c.notes,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(onClick = { loadForEdit(item) }) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit check-in")
                            }
                            IconButton(onClick = { deletingItem = item }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete check-in", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        PastOrTodayDatePickerDialog(
            title = "Select check-in date",
            initialDate = selectedDate,
            onDismiss = { showDatePicker = false },
            onDateSelected = {
                selectedDate = it
                showDatePicker = false
            }
        )
    }

    if (duplicatePrompt != null) {
        AlertDialog(
            onDismissRequest = onDismissOverwrite,
            title = { Text("Entry already exists") },
            text = {
                Text(
                    "You already saved a check-in for ${duplicatePrompt.pendingDate.formatShort()}. Would you like to update that existing entry instead of creating a duplicate?"
                )
            },
            confirmButton = {
                Button(onClick = onConfirmOverwrite) {
                    Text("Update Existing")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = onDismissOverwrite) {
                    Text("Cancel")
                }
            }
        )
    }

    deletingItem?.let { item ->
        AlertDialog(
            onDismissRequest = { deletingItem = null },
            title = { Text("Delete check-in?") },
            text = { Text("Remove the daily check-in from ${item.checkIn.entryDate}?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDelete(item.checkIn.id)
                        if (editingId == item.checkIn.id) resetForm()
                        deletingItem = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingItem = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}
