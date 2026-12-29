package com.example.ui.screens

import android.net.Uri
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import com.example.core.DocumentService
import com.example.core.SecurityManager
import com.example.data.db.AdminSettingKeys
import com.example.data.db.ArticleSections
import com.example.data.db.HealthArticleEntity
import com.example.data.db.HealthDocumentEntity
import com.example.data.db.ReviewStatus
import com.example.ui.MainUiState
import com.example.ui.components.DisclaimerBanner
import com.example.ui.components.PinEntryScreen
import com.example.ui.components.ReviewStatusBadge
import com.example.ui.components.SoftCard
import com.example.ui.components.SubScreenHeader

@Composable
fun AdminDashboardScreen(
    state: MainUiState,
    isAdminUnlocked: Boolean,
    onSetupAdminPin: (String) -> Result<Unit>,
    onVerifyAdminPin: (String) -> SecurityManager.PinVerifyResult,
    onLockAdmin: () -> Unit,
    onSaveArticle: (HealthArticleEntity) -> Unit,
    onUpdateReviewStatus: (String, String, String) -> Unit,
    onDeleteArticle: (String) -> Unit,
    onResetArticles: () -> Unit,
    onImportDocument: (Uri, String, String, String) -> Unit,
    onUpdateDocument: (HealthDocumentEntity, String, String, String) -> Unit,
    onDeleteDocument: (HealthDocumentEntity) -> Unit,
    onUpdateEmergency: (String, String, String) -> Unit,
    onSetAdminSetting: (String, String) -> Unit,
    onResetAllData: () -> Unit,
    onBack: () -> Unit
) {
    var pinError by remember { mutableStateOf<String?>(null) }

    if (!state.isAdminPinConfigured) {
        // First-run claim/setup flow — zero hardcoded backdoor PINs
        PinEntryScreen(
            title = "Set Up Admin PIN",
            subtitle = "No admin PIN exists yet on this device. Choose a 4 to 6 digit PIN to protect content and settings management.",
            errorMessage = pinError,
            primaryButtonLabel = "Create Admin PIN",
            showLogo = false,
            onCancel = onBack,
            onSubmitPin = { pin ->
                onSetupAdminPin(pin)
                    .onSuccess { pinError = null }
                    .onFailure { pinError = it.message }
            }
        )
        return
    }

    if (!isAdminUnlocked) {
        PinEntryScreen(
            title = "Admin Dashboard",
            subtitle = "Enter your administrator PIN to manage educational content, documents, and app settings.",
            errorMessage = pinError,
            primaryButtonLabel = "Enter Admin",
            showLogo = false,
            onCancel = onBack,
            onSubmitPin = { pin ->
                when (val r = onVerifyAdminPin(pin)) {
                    is SecurityManager.PinVerifyResult.Success -> pinError = null
                    is SecurityManager.PinVerifyResult.Invalid ->
                        pinError = "Incorrect PIN. ${r.remainingAttempts} attempt(s) left."
                    is SecurityManager.PinVerifyResult.LockedOut ->
                        pinError = "Too many attempts. Try again in ${r.secondsRemaining}s."
                    SecurityManager.PinVerifyResult.NotConfigured -> Unit
                }
            }
        )
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Content", "Documents", "Settings")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SubScreenHeader(
            title = "Admin Dashboard",
            subtitle = "Personal user health records are hidden here for privacy",
            onBack = {
                onLockAdmin()
                onBack()
            },
            trailingAction = {
                IconButton(onClick = { onLockAdmin() }) {
                    Icon(Icons.Filled.Lock, contentDescription = "Lock admin dashboard")
                }
            }
        )

        TabRow(selectedTabIndex = selectedTab) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = { Text(title) }
                )
            }
        }

        when (selectedTab) {
            0 -> AdminContentTab(
                articles = state.articles,
                onSaveArticle = onSaveArticle,
                onUpdateReviewStatus = onUpdateReviewStatus,
                onDeleteArticle = onDeleteArticle,
                onResetArticles = onResetArticles
            )
            1 -> AdminDocumentsTab(
                documents = state.documents,
                onImportDocument = onImportDocument,
                onUpdateDocument = onUpdateDocument,
                onDeleteDocument = onDeleteDocument
            )
            2 -> AdminSettingsTab(
                state = state,
                onUpdateEmergency = onUpdateEmergency,
                onSetAdminSetting = onSetAdminSetting,
                onChangeAdminPin = onSetupAdminPin,
                onResetAllData = onResetAllData
            )
        }
    }
}

@Composable
private fun AdminContentTab(
    articles: List<HealthArticleEntity>,
    onSaveArticle: (HealthArticleEntity) -> Unit,
    onUpdateReviewStatus: (String, String, String) -> Unit,
    onDeleteArticle: (String) -> Unit,
    onResetArticles: () -> Unit
) {
    var editingArticle by remember { mutableStateOf<HealthArticleEntity?>(null) }
    var showCreate by remember { mutableStateOf(false) }
    var statusDialogArticle by remember { mutableStateOf<HealthArticleEntity?>(null) }
    var deletingArticle by remember { mutableStateOf<HealthArticleEntity?>(null) }
    var confirmReset by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { showCreate = true },
                    modifier = Modifier.weight(1f).testTag("admin_add_article_btn"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Add Article")
                }
                OutlinedButton(
                    onClick = { confirmReset = true },
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.Restore, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Reset Defaults")
                }
            }
        }

        items(articles, key = { it.id }) { article ->
            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "${article.section.replace('_', ' ').uppercase()} • ${article.category}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(article.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    ReviewStatusBadge(status = article.reviewStatus)
                    if (article.reviewedBy.isNotBlank()) {
                        Text(
                            "Reviewer: ${article.reviewedBy}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { statusDialogArticle = article }) {
                            Text("Review Status")
                        }
                        TextButton(onClick = { editingArticle = article }) {
                            Text("Edit")
                        }
                        TextButton(onClick = { deletingArticle = article }) {
                            Text("Delete", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        ArticleEditorDialog(
            initial = null,
            onDismiss = { showCreate = false },
            onSave = {
                onSaveArticle(it)
                showCreate = false
            }
        )
    }

    editingArticle?.let { existing ->
        ArticleEditorDialog(
            initial = existing,
            onDismiss = { editingArticle = null },
            onSave = {
                onSaveArticle(it)
                editingArticle = null
            }
        )
    }

    statusDialogArticle?.let { article ->
        ReviewStatusDialog(
            article = article,
            onDismiss = { statusDialogArticle = null },
            onUpdate = { status, reviewer ->
                onUpdateReviewStatus(article.id, status, reviewer)
                statusDialogArticle = null
            }
        )
    }

    deletingArticle?.let { article ->
        AlertDialog(
            onDismissRequest = { deletingArticle = null },
            title = { Text("Delete article?") },
            text = { Text("Remove '${article.title}' from the app library?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteArticle(article.id)
                        deletingArticle = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deletingArticle = null }) { Text("Cancel") }
            }
        )
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Restore default educational content?") },
            text = { Text("This replaces all edited or added articles with the original educational guides (all marked PENDING CLINICIAN REVIEW).") },
            confirmButton = {
                Button(onClick = {
                    onResetArticles()
                    confirmReset = false
                }) { Text("Restore") }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AdminDocumentsTab(
    documents: List<HealthDocumentEntity>,
    onImportDocument: (Uri, String, String, String) -> Unit,
    onUpdateDocument: (HealthDocumentEntity, String, String, String) -> Unit,
    onDeleteDocument: (HealthDocumentEntity) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var pendingUri by remember { mutableStateOf<Uri?>(null) }
    var editingDoc by remember { mutableStateOf<HealthDocumentEntity?>(null) }
    var deletingDoc by remember { mutableStateOf<HealthDocumentEntity?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) pendingUri = uri
    }

    val filtered = remember(documents, search) {
        if (search.isBlank()) documents else documents.filter {
            it.title.contains(search, ignoreCase = true) ||
                it.category.contains(search, ignoreCase = true) ||
                it.fileName.contains(search, ignoreCase = true)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Button(
                onClick = {
                    picker.launch(
                        arrayOf(
                            "application/pdf",
                            "text/plain",
                            "image/png",
                            "image/jpeg",
                            "application/msword",
                            "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_import_doc_btn"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Filled.UploadFile, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Import Educational File Offline")
            }
        }
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                placeholder = { Text("Search imported files...") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }
        items(filtered, key = { it.id }) { doc ->
            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(doc.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${doc.category} • ${doc.fileName} (${DocumentService.formatBytes(doc.sizeBytes)})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (doc.description.isNotBlank()) {
                            Text(doc.description, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    IconButton(onClick = { editingDoc = doc }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit document")
                    }
                    IconButton(onClick = { deletingDoc = doc }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete document", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }

    pendingUri?.let { uri ->
        DocumentMetaDialog(
            dialogTitle = "Import Offline Document",
            initialTitle = "",
            initialCategory = "Menstrual Education",
            initialDescription = "",
            onDismiss = { pendingUri = null },
            onSave = { title, cat, desc ->
                onImportDocument(uri, title, cat, desc)
                pendingUri = null
            }
        )
    }

    editingDoc?.let { doc ->
        DocumentMetaDialog(
            dialogTitle = "Edit Document Details",
            initialTitle = doc.title,
            initialCategory = doc.category,
            initialDescription = doc.description,
            onDismiss = { editingDoc = null },
            onSave = { title, cat, desc ->
                onUpdateDocument(doc, title, cat, desc)
                editingDoc = null
            }
        )
    }

    deletingDoc?.let { doc ->
        AlertDialog(
            onDismissRequest = { deletingDoc = null },
            title = { Text("Remove document?") },
            text = { Text("Delete '${doc.title}' and its saved offline file?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteDocument(doc)
                        deletingDoc = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deletingDoc = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AdminSettingsTab(
    state: MainUiState,
    onUpdateEmergency: (String, String, String) -> Unit,
    onSetAdminSetting: (String, String) -> Unit,
    onChangeAdminPin: (String) -> Result<Unit>,
    onResetAllData: () -> Unit
) {
    var emNum by remember(state.emergencyNumber) { mutableStateOf(state.emergencyNumber) }
    var emCountry by remember(state.emergencyCountry) { mutableStateOf(state.emergencyCountry) }
    var emNote by remember(state.emergencyNote) { mutableStateOf(state.emergencyNote) }
    var disclaimer by remember(state.healthDisclaimer) { mutableStateOf(state.healthDisclaimer) }
    var newPin by remember { mutableStateOf("") }
    var pinFeedback by remember { mutableStateOf<String?>(null) }
    var confirmEraseAll by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Text("Default Emergency Settings", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = emCountry,
                    onValueChange = { emCountry = it },
                    label = { Text("Country / Region") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = emNum,
                    onValueChange = { emNum = it },
                    label = { Text("Emergency number (Ghana: 112)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = emNote,
                    onValueChange = { emNote = it },
                    label = { Text("Guidance note") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Button(onClick = { onUpdateEmergency(emNum, emCountry, emNote) }) {
                    Text("Save Emergency Settings")
                }
            }
        }

        item {
            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Text("Health Disclaimer Text", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = disclaimer,
                    onValueChange = { disclaimer = it },
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Button(onClick = { onSetAdminSetting(AdminSettingKeys.HEALTH_DISCLAIMER, disclaimer) }) {
                    Text("Update Disclaimer")
                }
            }
        }

        item {
            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Text("Change Admin PIN", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { newPin = it.filter { c -> c.isDigit() }.take(6) },
                    label = { Text("New 4–6 digit Admin PIN") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                pinFeedback?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                }
                Spacer(Modifier.height(8.dp))
                Button(onClick = {
                    onChangeAdminPin(newPin)
                        .onSuccess {
                            newPin = ""
                            pinFeedback = "Admin PIN updated."
                        }
                        .onFailure { pinFeedback = it.message }
                }) {
                    Text("Update Admin PIN")
                }
            }
        }

        item {
            DisclaimerBanner(
                text = "Danger Zone: Resetting all app data permanently deletes imported documents and all local records on this device.",
                tint = MaterialTheme.colorScheme.errorContainer,
                onTint = MaterialTheme.colorScheme.onErrorContainer
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { confirmEraseAll = true },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) {
                Text("Reset Entire Application Data")
            }
        }
    }

    if (confirmEraseAll) {
        AlertDialog(
            onDismissRequest = { confirmEraseAll = false },
            title = { Text("Reset all local data?") },
            text = { Text("This cannot be undone unless you have created an offline ZIP backup first.") },
            confirmButton = {
                Button(
                    onClick = {
                        onResetAllData()
                        confirmEraseAll = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Erase Everything") }
            },
            dismissButton = {
                TextButton(onClick = { confirmEraseAll = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ArticleEditorDialog(
    initial: HealthArticleEntity?,
    onDismiss: () -> Unit,
    onSave: (HealthArticleEntity) -> Unit
) {
    var section by remember { mutableStateOf(initial?.section ?: ArticleSections.HEALTH_CENTRE) }
    var category by remember { mutableStateOf(initial?.category.orEmpty()) }
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var summary by remember { mutableStateOf(initial?.summary.orEmpty()) }
    var body by remember { mutableStateOf(initial?.body.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Educational Article" else "Edit Article") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Section", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        ArticleSections.HEALTH_CENTRE to "Health",
                        ArticleSections.FIRST_PERIOD to "1st Period",
                        ArticleSections.WELLNESS to "Wellness"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = section == key,
                            onClick = { section = key },
                            label = { Text(label) }
                        )
                    }
                }
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = summary, onValueChange = { summary = it }, label = { Text("Short summary") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Article content *") }, minLines = 4, maxLines = 8, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val entity = (initial ?: HealthArticleEntity(
                        section = section,
                        category = category,
                        title = title,
                        summary = summary,
                        body = body,
                        reviewStatus = ReviewStatus.PENDING
                    )).copy(
                        section = section,
                        category = category.trim().ifEmpty { "General" },
                        title = title.trim(),
                        summary = summary.trim(),
                        body = body.trim()
                    )
                    onSave(entity)
                },
                enabled = title.isNotBlank() && body.isNotBlank()
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun ReviewStatusDialog(
    article: HealthArticleEntity,
    onDismiss: () -> Unit,
    onUpdate: (String, String) -> Unit
) {
    var status by remember { mutableStateOf(article.reviewStatus) }
    var reviewer by remember { mutableStateOf(article.reviewedBy) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Clinical Review Status") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(article.title, style = MaterialTheme.typography.titleSmall)
                listOf(
                    ReviewStatus.PENDING,
                    ReviewStatus.REVIEWED,
                    ReviewStatus.REVISION_NEEDED
                ).forEach { opt ->
                    FilterChip(
                        selected = status == opt,
                        onClick = { status = opt },
                        label = { Text(opt) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = reviewer,
                    onValueChange = { reviewer = it },
                    label = { Text("Clinician / Reviewer Name & Credentials") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onUpdate(status, reviewer) }) { Text("Update Status") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun DocumentMetaDialog(
    dialogTitle: String,
    initialTitle: String,
    initialCategory: String,
    initialDescription: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var title by remember { mutableStateOf(initialTitle) }
    var category by remember { mutableStateOf(initialCategory) }
    var description by remember { mutableStateOf(initialDescription) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(dialogTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Document title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = { onSave(title, category, description) }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
