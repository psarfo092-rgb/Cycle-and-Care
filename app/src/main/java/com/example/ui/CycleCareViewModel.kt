package com.example.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.AppContainer
import com.example.core.BackupSummaryInfo
import com.example.core.CycleAnalyticsEngine
import com.example.core.CycleSummary
import com.example.core.InsightsReport
import com.example.core.IsoDate
import com.example.core.SecurityManager
import com.example.data.CycleCareRepository
import com.example.data.db.AdminSettingKeys
import com.example.data.db.CheckInWithSymptoms
import com.example.data.db.EmergencyContactEntity
import com.example.data.db.HealthArticleEntity
import com.example.data.db.HealthDocumentEntity
import com.example.data.db.PeriodRecordEntity
import com.example.data.db.ReminderConfigEntity
import com.example.data.db.UserSettingKeys
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class MainUiState(
    val isReady: Boolean = false,
    val periods: List<PeriodRecordEntity> = emptyList(),
    val checkIns: List<CheckInWithSymptoms> = emptyList(),
    val articles: List<HealthArticleEntity> = emptyList(),
    val documents: List<HealthDocumentEntity> = emptyList(),
    val emergencyContacts: List<EmergencyContactEntity> = emptyList(),
    val reminders: List<ReminderConfigEntity> = emptyList(),
    val userSettings: Map<String, String> = emptyMap(),
    val adminSettings: Map<String, String> = emptyMap(),
    val cycleSummary: CycleSummary = CycleAnalyticsEngine.computeSummary(emptyList(), emptyList()),
    val insightsReport: InsightsReport = CycleAnalyticsEngine.computeInsights(emptyList(), emptyList()),
    val isUserPinEnabled: Boolean = false,
    val isAdminPinConfigured: Boolean = false
) {
    val displayName: String get() = userSettings[UserSettingKeys.DISPLAY_NAME].orEmpty()
    val autoLockMinutes: Int get() = userSettings[UserSettingKeys.AUTO_LOCK_MINUTES]?.toIntOrNull() ?: 2
    val darkModeSetting: String get() = userSettings[UserSettingKeys.DARK_MODE] ?: "system"
    val emergencyNumber: String get() = adminSettings[AdminSettingKeys.EMERGENCY_NUMBER] ?: "112"
    val emergencyCountry: String get() = adminSettings[AdminSettingKeys.EMERGENCY_COUNTRY] ?: "Ghana"
    val emergencyNote: String get() = adminSettings[AdminSettingKeys.EMERGENCY_NOTE].orEmpty()
    val healthDisclaimer: String get() = adminSettings[AdminSettingKeys.HEALTH_DISCLAIMER].orEmpty()
    val uninstallWarning: String get() = adminSettings[AdminSettingKeys.UNINSTALL_WARNING].orEmpty()
}

data class DuplicateCheckInPrompt(
    val existing: CheckInWithSymptoms,
    val pendingDate: IsoDate,
    val mood: String,
    val energy: Int,
    val wellbeing: String,
    val symptoms: List<String>,
    val discomfort: Int,
    val sleep: String,
    val observations: String,
    val notes: String
)

class CycleCareViewModel(private val container: AppContainer) : ViewModel() {

    private val repo = container.repository
    private val security = container.securityManager
    private val docs = container.documentService
    private val backups = container.backupService
    private val reports = container.reportExportService
    private val scheduler = container.reminderScheduler

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _isAppLocked = MutableStateFlow(security.isUserPinEnabled())
    val isAppLocked: StateFlow<Boolean> = _isAppLocked.asStateFlow()

    private val _isAdminUnlocked = MutableStateFlow(false)
    val isAdminUnlocked: StateFlow<Boolean> = _isAdminUnlocked.asStateFlow()

    private val _pinStateVersion = MutableStateFlow(0)
    private val _isSeeded = MutableStateFlow(false)

    private val _duplicatePrompt = MutableStateFlow<DuplicateCheckInPrompt?>(null)
    val duplicatePrompt: StateFlow<DuplicateCheckInPrompt?> = _duplicatePrompt.asStateFlow()

    private val _pendingRestorePreview = MutableStateFlow<Pair<Uri, BackupSummaryInfo>?>(null)
    val pendingRestorePreview: StateFlow<Pair<Uri, BackupSummaryInfo>?> = _pendingRestorePreview.asStateFlow()

    private val coreDataFlow = combine(
        repo.periods,
        repo.checkIns,
        repo.articles,
        repo.documents,
        repo.emergencyContacts
    ) { periods, checkIns, articles, documents, contacts ->
        CoreBundle(periods, checkIns, articles, documents, contacts)
    }

    private val metaDataFlow = combine(
        repo.reminders,
        repo.userSettings,
        repo.adminSettings,
        _isSeeded,
        _pinStateVersion
    ) { reminders, userSettings, adminSettings, seeded, _ ->
        MetaBundle(reminders, userSettings, adminSettings, seeded)
    }

    val uiState: StateFlow<MainUiState> = combine(coreDataFlow, metaDataFlow) { core, meta ->
        val today = IsoDate.today()
        val summary = CycleAnalyticsEngine.computeSummary(core.periods, core.checkIns, today)
        val insights = CycleAnalyticsEngine.computeInsights(core.periods, core.checkIns, today)
        MainUiState(
            isReady = meta.seeded,
            periods = core.periods,
            checkIns = core.checkIns,
            articles = core.articles,
            documents = core.documents,
            emergencyContacts = core.contacts,
            reminders = meta.reminders,
            userSettings = meta.userSettings,
            adminSettings = meta.adminSettings,
            cycleSummary = summary,
            insightsReport = insights,
            isUserPinEnabled = security.isUserPinEnabled(),
            isAdminPinConfigured = security.isAdminPinConfigured()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState(
            isUserPinEnabled = security.isUserPinEnabled(),
            isAdminPinConfigured = security.isAdminPinConfigured()
        )
    )

    init {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repo.ensureSeeded()
            }
            _isSeeded.value = true
        }
    }

    fun emitMessage(text: String) {
        _messages.tryEmit(text)
    }

    // --- App Lock & Security ---
    fun onAppBackgrounded() {
        if (security.isUserPinEnabled()) {
            security.recordBackgroundTimestamp()
        }
    }

    fun onAppResumed() {
        val minutes = uiState.value.autoLockMinutes
        if (security.shouldAutoLockOnResume(minutes)) {
            _isAppLocked.value = true
            _isAdminUnlocked.value = false
        }
        security.clearBackgroundTimestamp()
    }

    fun lockNow() {
        if (security.isUserPinEnabled()) {
            _isAppLocked.value = true
            _isAdminUnlocked.value = false
        }
    }

    fun verifyAppPin(pin: String): SecurityManager.PinVerifyResult {
        val result = security.verifyUserPin(pin)
        if (result is SecurityManager.PinVerifyResult.Success) {
            _isAppLocked.value = false
        }
        return result
    }

    fun setAppPin(pin: String): Result<Unit> {
        val res = security.setUserPin(pin)
        if (res.isSuccess) {
            _isAppLocked.value = false
            _pinStateVersion.value += 1
            emitMessage("App lock PIN saved securely on this device.")
        }
        return res
    }

    fun disableAppPin(currentPin: String): SecurityManager.PinVerifyResult {
        val result = security.verifyUserPin(currentPin)
        if (result is SecurityManager.PinVerifyResult.Success) {
            security.clearUserPin()
            _isAppLocked.value = false
            _pinStateVersion.value += 1
            emitMessage("App lock PIN removed.")
        }
        return result
    }

    fun verifyAdminPin(pin: String): SecurityManager.PinVerifyResult {
        val result = security.verifyAdminPin(pin)
        if (result is SecurityManager.PinVerifyResult.Success) {
            _isAdminUnlocked.value = true
        }
        return result
    }

    fun setupOrChangeAdminPin(pin: String): Result<Unit> {
        val res = security.setAdminPin(pin)
        if (res.isSuccess) {
            _isAdminUnlocked.value = true
            _pinStateVersion.value += 1
            emitMessage("Admin PIN saved securely.")
        }
        return res
    }

    fun lockAdmin() {
        _isAdminUnlocked.value = false
    }

    fun remainingUserLockoutSeconds(): Int = security.remainingUserLockoutSeconds()
    fun remainingAdminLockoutSeconds(): Int = security.remainingAdminLockoutSeconds()

    // --- Period Records ---
    fun addPeriod(startDate: IsoDate, endDate: IsoDate?, flow: String, notes: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                repo.addPeriodRecord(startDate, endDate, flow, notes)
            }
            result.onSuccess {
                emitMessage("Period record saved.")
                onSuccess()
            }.onFailure { err ->
                emitMessage(err.message ?: "Could not save period record.")
            }
        }
    }

    fun updatePeriod(
        record: PeriodRecordEntity,
        startDate: IsoDate,
        endDate: IsoDate?,
        flow: String,
        notes: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                repo.updatePeriodRecord(record, startDate, endDate, flow, notes)
            }
            result.onSuccess {
                emitMessage("Period record updated.")
                onSuccess()
            }.onFailure { err ->
                emitMessage(err.message ?: "Could not update period record.")
            }
        }
    }

    fun deletePeriod(id: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.deletePeriodRecord(id) }
            emitMessage("Period record deleted.")
        }
    }

    // --- Daily Check-Ins ---
    fun saveCheckIn(
        existingId: String?,
        date: IsoDate,
        mood: String,
        energy: Int,
        wellbeing: String,
        symptoms: List<String>,
        discomfort: Int,
        sleep: String,
        observations: String,
        notes: String,
        allowOverwriteSameDate: Boolean = false,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                repo.saveDailyCheckIn(
                    existingId = existingId,
                    date = date,
                    mood = mood,
                    energyLevel = energy,
                    wellbeing = wellbeing,
                    symptoms = symptoms,
                    discomfortLevel = discomfort,
                    sleepQuality = sleep,
                    observations = observations,
                    notes = notes,
                    allowOverwriteSameDate = allowOverwriteSameDate
                )
            }
            result.onSuccess {
                _duplicatePrompt.value = null
                emitMessage("Daily check-in saved.")
                onSuccess()
            }.onFailure { err ->
                if (err is CycleCareRepository.DuplicateCheckInException) {
                    _duplicatePrompt.value = DuplicateCheckInPrompt(
                        existing = err.existing,
                        pendingDate = date,
                        mood = mood,
                        energy = energy,
                        wellbeing = wellbeing,
                        symptoms = symptoms,
                        discomfort = discomfort,
                        sleep = sleep,
                        observations = observations,
                        notes = notes
                    )
                } else {
                    emitMessage(err.message ?: "Could not save check-in.")
                }
            }
        }
    }

    fun confirmOverwriteDuplicateCheckIn(onSuccess: () -> Unit = {}) {
        val prompt = _duplicatePrompt.value ?: return
        saveCheckIn(
            existingId = prompt.existing.checkIn.id,
            date = prompt.pendingDate,
            mood = prompt.mood,
            energy = prompt.energy,
            wellbeing = prompt.wellbeing,
            symptoms = prompt.symptoms,
            discomfort = prompt.discomfort,
            sleep = prompt.sleep,
            observations = prompt.observations,
            notes = prompt.notes,
            allowOverwriteSameDate = true,
            onSuccess = onSuccess
        )
    }

    fun dismissDuplicatePrompt() {
        _duplicatePrompt.value = null
    }

    fun deleteCheckIn(id: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.deleteDailyCheckIn(id) }
            emitMessage("Check-in deleted.")
        }
    }

    // --- Health Content & Admin ---
    fun saveArticle(article: HealthArticleEntity) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.saveArticle(article) }
            emitMessage("Content saved.")
        }
    }

    fun updateArticleStatus(id: String, status: String, reviewer: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.updateArticleReviewStatus(id, status, reviewer) }
            emitMessage("Review status updated.")
        }
    }

    fun deleteArticle(id: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.deleteArticle(id) }
            emitMessage("Article removed.")
        }
    }

    fun resetDefaultArticles() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.resetDefaultArticles() }
            emitMessage("Default educational content restored.")
        }
    }

    // --- Documents ---
    fun importDocument(uri: Uri, title: String, category: String, description: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                docs.importDocument(uri, title, category, description).also { r ->
                    r.getOrNull()?.let { repo.saveDocument(it) }
                }
            }
            result.onSuccess {
                emitMessage("Document imported offline.")
                onSuccess()
            }.onFailure { err ->
                emitMessage(err.message ?: "Failed to import document.")
            }
        }
    }

    fun updateDocument(doc: HealthDocumentEntity, title: String, category: String, description: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.updateDocumentMetadata(doc, title, category, description) }
            emitMessage("Document details updated.")
        }
    }

    fun deleteDocument(doc: HealthDocumentEntity) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.deleteDocument(doc) }
            emitMessage("Document removed.")
        }
    }

    fun openDocumentIntent(doc: HealthDocumentEntity) = docs.createOpenIntent(doc)
    fun readDocumentTextPreview(doc: HealthDocumentEntity): String? = docs.readTextPreviewIfSupported(doc)

    // --- Emergency Contacts ---
    fun saveEmergencyContact(contact: EmergencyContactEntity) {
        if (contact.name.isBlank() || contact.phoneNumber.isBlank()) {
            emitMessage("Please enter a name and phone number.")
            return
        }
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.saveEmergencyContact(contact) }
            emitMessage("Emergency contact saved.")
        }
    }

    fun deleteEmergencyContact(id: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.deleteEmergencyContact(id) }
            emitMessage("Emergency contact removed.")
        }
    }

    fun updateDefaultEmergency(number: String, country: String, note: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.updateDefaultEmergency(number, country, note) }
            emitMessage("Emergency settings updated.")
        }
    }

    // --- Settings & Reminders ---
    fun setUserSetting(key: String, value: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.setUserSetting(key, value) }
        }
    }

    fun setAdminSetting(key: String, value: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.setAdminSetting(key, value) }
            emitMessage("Setting updated.")
        }
    }

    fun saveReminder(config: ReminderConfigEntity) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.saveReminder(config) }
            scheduler.applyConfig(config)
            emitMessage(if (config.enabled) "Reminder scheduled locally." else "Reminder turned off.")
        }
    }

    // --- Backup, Restore & Export ---
    fun exportBackup(destinationUri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                backups.exportBackupToUri(destinationUri)
            }
            result.onSuccess { info ->
                emitMessage(
                    "Backup saved (${info.periodCount} periods, ${info.checkInCount} check-ins, ${info.documentCount} documents)."
                )
            }.onFailure { err ->
                emitMessage(err.message ?: "Backup export failed.")
            }
        }
    }

    fun inspectBackupForRestore(sourceUri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                backups.inspectBackupUri(sourceUri)
            }
            result.onSuccess { info ->
                _pendingRestorePreview.value = sourceUri to info
            }.onFailure { err ->
                emitMessage(err.message ?: "Backup file is invalid or corrupted.")
            }
        }
    }

    fun confirmRestoreBackup() {
        val (uri, _) = _pendingRestorePreview.value ?: return
        _pendingRestorePreview.value = null
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                backups.restoreBackupFromUri(uri)
            }
            result.onSuccess { info ->
                // Re-apply reminders after restore
                withContext(Dispatchers.IO) {
                    container.database.settingsDao().getAllReminders().forEach { scheduler.applyConfig(it) }
                }
                emitMessage("Backup restored (${info.periodCount} periods, ${info.checkInCount} check-ins).")
            }.onFailure { err ->
                emitMessage(err.message ?: "Restore failed. Existing records were not changed.")
            }
        }
    }

    fun cancelRestorePreview() {
        _pendingRestorePreview.value = null
    }

    fun exportReport(destinationUri: Uri) {
        val state = uiState.value
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                reports.exportReportToUri(destinationUri, state.insightsReport, state.periods, state.checkIns)
            }
            result.onSuccess {
                emitMessage("Personal report exported offline.")
            }.onFailure { err ->
                emitMessage(err.message ?: "Could not export report.")
            }
        }
    }

    // --- Privacy Deletions ---
    fun erasePersonalRecords() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.eraseAllPersonalRecords() }
            emitMessage("Personal health records erased from this device.")
        }
    }

    fun eraseAllAppData() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repo.eraseAllAppDataIncludingDocuments()
                container.database.settingsDao().getAllReminders().forEach { scheduler.cancel(it.id) }
            }
            security.clearUserPin()
            _isAppLocked.value = false
            _pinStateVersion.value += 1
            emitMessage("All local app data reset.")
        }
    }

    private data class CoreBundle(
        val periods: List<PeriodRecordEntity>,
        val checkIns: List<CheckInWithSymptoms>,
        val articles: List<HealthArticleEntity>,
        val documents: List<HealthDocumentEntity>,
        val contacts: List<EmergencyContactEntity>
    )

    private data class MetaBundle(
        val reminders: List<ReminderConfigEntity>,
        val userSettings: Map<String, String>,
        val adminSettings: Map<String, String>,
        val seeded: Boolean
    )

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CycleCareViewModel(container) as T
        }
    }
}
