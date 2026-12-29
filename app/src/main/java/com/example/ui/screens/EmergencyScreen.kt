package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.db.EmergencyContactEntity
import com.example.ui.MainUiState
import com.example.ui.components.DisclaimerBanner
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.SoftCard
import com.example.ui.components.SubScreenHeader
import com.example.ui.theme.CycleColors

@Composable
fun EmergencyScreen(
    state: MainUiState,
    onSaveContact: (EmergencyContactEntity) -> Unit,
    onDeleteContact: (String) -> Unit,
    onEmitMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var showAddDialog by remember { mutableStateOf(false) }
    var editingContact by remember { mutableStateOf<EmergencyContactEntity?>(null) }
    var deletingContact by remember { mutableStateOf<EmergencyContactEntity?>(null) }

    fun openDialer(number: String) {
        val clean = number.filter { it.isDigit() || it == '+' }
        if (clean.isEmpty()) {
            onEmitMessage("Phone number is empty.")
            return
        }
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean"))
        runCatching {
            context.startActivity(intent)
            onEmitMessage("Opened phone dialler for $clean. Confirm on your phone to place the call.")
        }.onFailure {
            onEmitMessage("Could not open the phone dialler on this device.")
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SubScreenHeader(
            title = "Emergency Help",
            subtitle = "Quick access to ${state.emergencyCountry} services & trusted contacts",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Prominent National Emergency Card (Ghana 112)
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = CycleColors.EmergencyTint,
                    border = BorderStroke(1.5.dp, CycleColors.EmergencyCrimson.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(CycleColors.EmergencyCrimson),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Emergency,
                                contentDescription = "Emergency",
                                tint = Color.White,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                        Text(
                            text = "${state.emergencyCountry} Emergency: ${state.emergencyNumber}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = CycleColors.EmergencyCrimson
                        )
                        Text(
                            text = state.emergencyNote.ifBlank {
                                "Tap below to open your phone dialler with ${state.emergencyNumber} ready. No call is placed automatically."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = CycleColors.EmergencyCrimson.copy(alpha = 0.9f)
                        )
                        Button(
                            onClick = { openDialer(state.emergencyNumber) },
                            colors = ButtonDefaults.buttonColors(containerColor = CycleColors.EmergencyCrimson),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("emergency_dial_112_button")
                        ) {
                            Icon(Icons.Filled.Call, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Open Dialler for ${state.emergencyNumber}",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            }

            item {
                DisclaimerBanner(
                    text = "Important: Cycle & Care does not automatically place phone calls or notify emergency services. Tapping a number only opens your phone's dialler so you can review and start the call yourself."
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Personal Emergency Contacts",
                        style = MaterialTheme.typography.titleLarge
                    )
                    TextButton(
                        onClick = { showAddDialog = true },
                        modifier = Modifier.testTag("add_emergency_contact_btn")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add")
                    }
                }
            }

            if (state.emergencyContacts.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Filled.Person,
                        title = "No personal contacts saved",
                        message = "Add a trusted family member, guardian, friend, or clinic contact so their number is easy to reach offline.",
                        actionLabel = "Add Contact",
                        onAction = { showAddDialog = true }
                    )
                }
            } else {
                items(state.emergencyContacts, key = { it.id }) { contact ->
                    SoftCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        contact.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (contact.isPrimary) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                "Primary",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "${contact.relationship.ifBlank { "Trusted contact" }} • ${contact.phoneNumber}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { openDialer(contact.phoneNumber) }) {
                                Icon(Icons.Filled.Call, contentDescription = "Open dialler", tint = MaterialTheme.colorScheme.tertiary)
                            }
                            IconButton(onClick = { editingContact = contact }) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit contact")
                            }
                            IconButton(onClick = { deletingContact = contact }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete contact", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        EmergencyContactDialog(
            initial = null,
            onDismiss = { showAddDialog = false },
            onSave = {
                onSaveContact(it)
                showAddDialog = false
            }
        )
    }

    editingContact?.let { existing ->
        EmergencyContactDialog(
            initial = existing,
            onDismiss = { editingContact = null },
            onSave = {
                onSaveContact(it)
                editingContact = null
            }
        )
    }

    deletingContact?.let { contact ->
        AlertDialog(
            onDismissRequest = { deletingContact = null },
            title = { Text("Remove contact?") },
            text = { Text("Delete ${contact.name} from your emergency contacts?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteContact(contact.id)
                        deletingContact = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingContact = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun EmergencyContactDialog(
    initial: EmergencyContactEntity?,
    onDismiss: () -> Unit,
    onSave: (EmergencyContactEntity) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var relationship by remember { mutableStateOf(initial?.relationship.orEmpty()) }
    var phone by remember { mutableStateOf(initial?.phoneNumber.orEmpty()) }
    var isPrimary by remember { mutableStateOf(initial?.isPrimary ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Emergency Contact" else "Edit Contact") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = relationship,
                    onValueChange = { relationship = it },
                    label = { Text("Relationship (e.g., Mother, Clinic)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone number *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isPrimary, onCheckedChange = { isPrimary = it })
                    Text("Mark as primary contact", style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val entity = (initial ?: EmergencyContactEntity(
                        name = "",
                        relationship = "",
                        phoneNumber = ""
                    )).copy(
                        name = name.trim(),
                        relationship = relationship.trim(),
                        phoneNumber = phone.trim(),
                        isPrimary = isPrimary
                    )
                    onSave(entity)
                },
                enabled = name.isNotBlank() && phone.isNotBlank()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
