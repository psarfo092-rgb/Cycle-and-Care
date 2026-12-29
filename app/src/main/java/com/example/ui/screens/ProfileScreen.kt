package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.BackupSummaryInfo
import com.example.core.IsoDate
import com.example.core.SecurityManager
import com.example.data.db.ReminderConfigEntity
import com.example.data.db.UserSettingKeys
import com.example.ui.MainUiState
import com.example.ui.components.DisclaimerBanner
import com.example.ui.components.SoftCard

@Composable
fun ProfileScreen(
    state: MainUiState,
    pendingRestore: Pair<Uri, BackupSummaryInfo>?,
    onSetDisplayName: (String) -> Unit,
    onSetDarkMode: (String) -> Unit,
    onSetAutoLockMinutes: (Int) -> Unit,
    onSetAppPin: (String) -> Result<Unit>,
    onDisableAppPin: (String) -> SecurityManager.PinVerifyResult,
    onLockNow: () -> Unit,
    onSaveReminder: (ReminderConfigEntity) -> Unit,
    onExportBackup: (Uri) -> Unit,
    onInspectRestore: (Uri) -> Unit,
    onConfirmRestore: () -> Unit,
    onCancelRestore: () -> Unit,
    onErasePersonalRecords: () -> Unit,
    onOpenEmergency: () -> Unit,
    onOpenAdmin: () -> Unit,
    onOpenReports: () -> Unit,
    onEmitMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var nameDraft by remember(state.displayName) { mutableStateOf(state.displayName) }
    var showSetPinDialog by remember { mutableStateOf(false) }
    var showDisablePinDialog by remember { mutableStateOf(false) }
    var confirmErasePersonal by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            onEmitMessage("Notification permission denied. Reminders won't appear until allowed in phone settings.")
        } else {
            onEmitMessage("Notification permission granted. You can now enable discrete reminders.")
        }
    }

    val backupExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) onExportBackup(uri)
    }

    val backupImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onInspectRestore(uri)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Profile & Privacy",
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Offline storage, PIN lock, backups, reminders, and administration.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Personal Name & Appearance
        item {
            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Text("Personal Preferences", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it },
                    label = { Text("Preferred greeting name (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Appearance", style = MaterialTheme.typography.labelLarge)
                    Button(onClick = {
                        onSetDisplayName(nameDraft.trim())
                        onEmitMessage("Greeting name saved locally.")
                    }) { Text("Save Name") }
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("system" to "System", "light" to "Light", "dark" to "Dark").forEach { (key, label) ->
                        FilterChip(
                            selected = state.darkModeSetting == key,
                            onClick = { onSetDarkMode(key) },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }

        // Privacy & PIN Security
        item {
            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Security, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Text("Privacy & App Lock", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "PINs are stored using salted cryptographic hashing (PBKDF2-HMAC-SHA256)—never as plain text. No personal data leaves your device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { showSetPinDialog = true },
                        modifier = Modifier.weight(1f).testTag("setup_app_pin_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(if (state.isUserPinEnabled) "Change PIN" else "Set App PIN")
                    }
                    if (state.isUserPinEnabled) {
                        OutlinedButton(
                            onClick = { showDisablePinDialog = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Remove PIN")
                        }
                    }
                }
                if (state.isUserPinEnabled) {
                    Spacer(Modifier.height(10.dp))
                    Text("Auto-lock after leaving app", style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0 to "Now", 1 to "1m", 2 to "2m", 5 to "5m", 15 to "15m").forEach { (mins, label) ->
                            FilterChip(
                                selected = state.autoLockMinutes == mins,
                                onClick = { onSetAutoLockMinutes(mins) },
                                label = { Text(label) }
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = onLockNow,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.Lock, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Lock App Now")
                    }
                }
            }
        }

        // Offline Local Reminders
        item {
            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Local Reminders (Offline)", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Notifications use discrete wording so private health details are not exposed on your lock screen.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                state.reminders.forEach { reminder ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(reminder.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(
                                text = "Scheduled at %02d:%02d daily".format(reminder.hour, reminder.minute),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = reminder.enabled,
                            onCheckedChange = { enable ->
                                if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (!granted) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                }
                                onSaveReminder(reminder.copy(enabled = enable))
                            }
                        )
                    }
                }
            }
        }

        // Local Backup & Restore (ZIP + SHA-256)
        item {
            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Backup, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                    Text("Offline Backup & Restore", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Backups save all periods, check-ins, settings, admin content, emergency contacts, and imported documents into a validated ZIP archive.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            backupExportLauncher.launch("cycle_and_care_backup_${IsoDate.today().toIsoString()}.zip")
                        },
                        modifier = Modifier.weight(1f).testTag("create_backup_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.Backup, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Create Backup")
                    }
                    OutlinedButton(
                        onClick = { backupImportLauncher.launch(arrayOf("application/zip", "application/octet-stream")) },
                        modifier = Modifier.weight(1f).testTag("restore_backup_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.Restore, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Restore")
                    }
                }
            }
        }

        // Shortcuts: Reports, Emergency, Admin
        item {
            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Text("More Sections", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onOpenReports,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Personal Insights & Reports")
                    }
                    OutlinedButton(
                        onClick = onOpenEmergency,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.Emergency, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Emergency Assistance (${state.emergencyNumber})")
                    }
                    Button(
                        onClick = onOpenAdmin,
                        modifier = Modifier.fillMaxWidth().testTag("open_admin_dashboard_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.AdminPanelSettings, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Admin Dashboard (PIN Protected)")
                    }
                }
            }
        }

        // Uninstall warning & Secure Deletion
        item {
            DisclaimerBanner(
                text = state.uninstallWarning.ifBlank {
                    "Uninstalling Cycle & Care may permanently remove all local data stored on this phone. Please create regular offline ZIP backups."
                }
            )
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = { confirmErasePersonal = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) {
                Icon(Icons.Filled.DeleteForever, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Erase Personal Health Records")
            }
        }
    }

    if (showSetPinDialog) {
        var newPin by remember { mutableStateOf("") }
        var confirmPin by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showSetPinDialog = false },
            title = { Text(if (state.isUserPinEnabled) "Change App PIN" else "Set App PIN") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newPin,
                        onValueChange = { newPin = it.filter { c -> c.isDigit() }.take(6) },
                        label = { Text("Enter 4–6 digit PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = confirmPin,
                        onValueChange = { confirmPin = it.filter { c -> c.isDigit() }.take(6) },
                        label = { Text("Confirm PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    err?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (newPin != confirmPin) {
                        err = "PIN entries do not match."
                    } else {
                        onSetAppPin(newPin)
                            .onSuccess { showSetPinDialog = false }
                            .onFailure { err = it.message }
                    }
                }) { Text("Save PIN") }
            },
            dismissButton = { TextButton(onClick = { showSetPinDialog = false }) { Text("Cancel") } }
        )
    }

    if (showDisablePinDialog) {
        var current by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showDisablePinDialog = false },
            title = { Text("Remove App PIN?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = current,
                        onValueChange = { current = it.filter { c -> c.isDigit() }.take(6) },
                        label = { Text("Enter current PIN to disable") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    err?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Button(onClick = {
                    when (val res = onDisableAppPin(current)) {
                        is SecurityManager.PinVerifyResult.Success -> showDisablePinDialog = false
                        is SecurityManager.PinVerifyResult.Invalid -> err = "Incorrect PIN (${res.remainingAttempts} left)."
                        is SecurityManager.PinVerifyResult.LockedOut -> err = "Locked out for ${res.secondsRemaining}s."
                        SecurityManager.PinVerifyResult.NotConfigured -> showDisablePinDialog = false
                    }
                }) { Text("Remove") }
            },
            dismissButton = { TextButton(onClick = { showDisablePinDialog = false }) { Text("Cancel") } }
        )
    }

    pendingRestore?.let { (_, info) ->
        AlertDialog(
            onDismissRequest = onCancelRestore,
            title = { Text("Confirm Backup Restore") },
            text = {
                Text(
                    "Backup validated successfully!\n\n" +
                        "• Periods: ${info.periodCount}\n" +
                        "• Daily check-ins: ${info.checkInCount}\n" +
                        "• Educational articles: ${info.articleCount}\n" +
                        "• Imported documents: ${info.documentCount}\n" +
                        "• Emergency contacts: ${info.emergencyContactCount}\n\n" +
                        "Restoring will replace existing data on this device."
                )
            },
            confirmButton = {
                Button(onClick = onConfirmRestore) { Text("Restore Backup") }
            },
            dismissButton = {
                TextButton(onClick = onCancelRestore) { Text("Cancel") }
            }
        )
    }

    if (confirmErasePersonal) {
        AlertDialog(
            onDismissRequest = { confirmErasePersonal = false },
            title = { Text("Erase personal records?") },
            text = { Text("This permanently deletes all period records, daily check-ins, and personal emergency contacts from this device. Health articles remain.") },
            confirmButton = {
                Button(
                    onClick = {
                        onErasePersonalRecords()
                        confirmErasePersonal = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Erase") }
            },
            dismissButton = { TextButton(onClick = { confirmErasePersonal = false }) { Text("Cancel") } }
        )
    }
}
