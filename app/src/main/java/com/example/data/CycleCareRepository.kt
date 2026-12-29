package com.example.data

import androidx.room.withTransaction
import com.example.core.CycleAnalyticsEngine
import com.example.core.DocumentService
import com.example.core.IsoDate
import com.example.data.db.AdminSettingEntity
import com.example.data.db.AdminSettingKeys
import com.example.data.db.AppDatabase
import com.example.data.db.CheckInWithSymptoms
import com.example.data.db.DailyCheckInEntity
import com.example.data.db.EmergencyContactEntity
import com.example.data.db.HealthArticleEntity
import com.example.data.db.HealthDocumentEntity
import com.example.data.db.PeriodRecordEntity
import com.example.data.db.ReminderConfigEntity
import com.example.data.db.ReviewStatus
import com.example.data.db.SeedContent
import com.example.data.db.UserSettingEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class CycleCareRepository(
    private val db: AppDatabase,
    private val documentService: DocumentService
) {
    val periods: Flow<List<PeriodRecordEntity>> = db.periodDao().observeAll()
    val checkIns: Flow<List<CheckInWithSymptoms>> = db.dailyCheckInDao().observeAllWithSymptoms()
    val articles: Flow<List<HealthArticleEntity>> = db.healthArticleDao().observeAll()
    val documents: Flow<List<HealthDocumentEntity>> = db.healthDocumentDao().observeAll()
    val emergencyContacts: Flow<List<EmergencyContactEntity>> = db.emergencyContactDao().observeAll()
    val reminders: Flow<List<ReminderConfigEntity>> = db.settingsDao().observeReminders()

    val userSettings: Flow<Map<String, String>> = db.settingsDao().observeUserSettings()
        .map { list -> list.associate { it.key to it.value } }

    val adminSettings: Flow<Map<String, String>> = db.settingsDao().observeAdminSettings()
        .map { list -> list.associate { it.key to it.value } }

    suspend fun ensureSeeded() {
        db.withTransaction {
            if (db.healthArticleDao().count() == 0) {
                db.healthArticleDao().insertAll(SeedContent.defaultArticles)
            }
            val existingAdmin = db.settingsDao().getAllAdminSettings().map { it.key }.toSet()
            val missingAdmin = SeedContent.defaultAdminSettings.filter { it.key !in existingAdmin }
            if (missingAdmin.isNotEmpty()) {
                db.settingsDao().putAdminSettings(missingAdmin)
            }
            val existingUser = db.settingsDao().getAllUserSettings().map { it.key }.toSet()
            val missingUser = SeedContent.defaultUserSettings.filter { it.key !in existingUser }
            if (missingUser.isNotEmpty()) {
                db.settingsDao().putUserSettings(missingUser)
            }
            val existingReminders = db.settingsDao().getAllReminders().map { it.id }.toSet()
            val missingReminders = SeedContent.defaultReminders.filter { it.id !in existingReminders }
            if (missingReminders.isNotEmpty()) {
                db.settingsDao().insertReminders(missingReminders)
            }
        }
    }

    // --- Period Records ---
    suspend fun addPeriodRecord(
        startDate: IsoDate,
        endDate: IsoDate?,
        flowIntensity: String,
        notes: String
    ): Result<PeriodRecordEntity> = runCatching {
        CycleAnalyticsEngine.validatePeriodDates(startDate, endDate).getOrThrow()
        val existing = db.periodDao().getByStartDate(startDate.toIsoString())
        if (existing != null) {
            throw IllegalArgumentException("A period record already starts on ${startDate.formatShort()}. Edit that record instead.")
        }
        val entity = PeriodRecordEntity(
            startDate = startDate.toIsoString(),
            endDate = endDate?.toIsoString(),
            flowIntensity = flowIntensity.trim(),
            notes = notes.trim(),
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        db.periodDao().insert(entity)
        entity
    }

    suspend fun updatePeriodRecord(
        record: PeriodRecordEntity,
        startDate: IsoDate,
        endDate: IsoDate?,
        flowIntensity: String,
        notes: String
    ): Result<PeriodRecordEntity> = runCatching {
        CycleAnalyticsEngine.validatePeriodDates(startDate, endDate).getOrThrow()
        val conflict = db.periodDao().getByStartDate(startDate.toIsoString())
        if (conflict != null && conflict.id != record.id) {
            throw IllegalArgumentException("Another period record already starts on ${startDate.formatShort()}.")
        }
        val updated = record.copy(
            startDate = startDate.toIsoString(),
            endDate = endDate?.toIsoString(),
            flowIntensity = flowIntensity.trim(),
            notes = notes.trim(),
            updatedAt = System.currentTimeMillis()
        )
        db.periodDao().update(updated)
        updated
    }

    suspend fun deletePeriodRecord(id: String) = db.periodDao().deleteById(id)

    // --- Daily Check-Ins ---
    suspend fun getCheckInForDate(date: IsoDate): CheckInWithSymptoms? =
        db.dailyCheckInDao().getByDateWithSymptoms(date.toIsoString())

    suspend fun saveDailyCheckIn(
        existingId: String?,
        date: IsoDate,
        mood: String,
        energyLevel: Int,
        wellbeing: String,
        symptoms: List<String>,
        discomfortLevel: Int,
        sleepQuality: String,
        observations: String,
        notes: String,
        allowOverwriteSameDate: Boolean
    ): Result<DailyCheckInEntity> = runCatching {
        if (date > IsoDate.today()) {
            throw IllegalArgumentException("Daily check-ins cannot be recorded for future dates.")
        }
        val byDate = db.dailyCheckInDao().getByDateWithSymptoms(date.toIsoString())
        if (byDate != null && byDate.checkIn.id != existingId && !allowOverwriteSameDate) {
            throw DuplicateCheckInException(byDate)
        }
        val id = existingId ?: byDate?.checkIn?.id ?: java.util.UUID.randomUUID().toString()
        val createdAt = byDate?.checkIn?.createdAt ?: System.currentTimeMillis()
        val entity = DailyCheckInEntity(
            id = id,
            entryDate = date.toIsoString(),
            mood = mood.trim(),
            energyLevel = energyLevel.coerceIn(1, 5),
            wellbeing = wellbeing.trim(),
            discomfortLevel = discomfortLevel.coerceIn(0, 5),
            sleepQuality = sleepQuality.trim(),
            observations = observations.trim(),
            notes = notes.trim(),
            createdAt = createdAt,
            updatedAt = System.currentTimeMillis()
        )
        db.dailyCheckInDao().saveWithSymptoms(entity, symptoms)
        entity
    }

    suspend fun deleteDailyCheckIn(id: String) = db.dailyCheckInDao().deleteById(id)

    // --- Health Articles (Admin + User) ---
    suspend fun saveArticle(article: HealthArticleEntity) {
        db.healthArticleDao().upsert(article.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun updateArticleReviewStatus(id: String, status: String, reviewer: String) {
        val valid = status in setOf(ReviewStatus.PENDING, ReviewStatus.REVIEWED, ReviewStatus.REVISION_NEEDED)
        if (!valid) return
        db.healthArticleDao().updateReviewStatus(id, status, reviewer.trim(), System.currentTimeMillis())
    }

    suspend fun deleteArticle(id: String) = db.healthArticleDao().deleteById(id)

    suspend fun resetDefaultArticles() {
        db.withTransaction {
            db.healthArticleDao().deleteAll()
            db.healthArticleDao().insertAll(SeedContent.defaultArticles)
        }
    }

    // --- Documents ---
    suspend fun saveDocument(doc: HealthDocumentEntity) = db.healthDocumentDao().upsert(doc)

    suspend fun updateDocumentMetadata(doc: HealthDocumentEntity, title: String, category: String, description: String) {
        db.healthDocumentDao().upsert(
            doc.copy(
                title = title.trim().ifEmpty { doc.fileName },
                category = category.trim().ifEmpty { "General Health" },
                description = description.trim()
            )
        )
    }

    suspend fun deleteDocument(doc: HealthDocumentEntity) {
        db.healthDocumentDao().deleteById(doc.id)
        documentService.deleteFileSafely(doc.storedPath)
    }

    // --- Emergency Contacts ---
    suspend fun saveEmergencyContact(contact: EmergencyContactEntity) {
        db.emergencyContactDao().upsert(
            contact.copy(
                name = contact.name.trim(),
                relationship = contact.relationship.trim(),
                phoneNumber = contact.phoneNumber.trim()
            )
        )
    }

    suspend fun deleteEmergencyContact(id: String) = db.emergencyContactDao().deleteById(id)

    // --- Settings & Reminders ---
    suspend fun setUserSetting(key: String, value: String) {
        db.settingsDao().putUserSetting(UserSettingEntity(key, value))
    }

    suspend fun setAdminSetting(key: String, value: String) {
        db.settingsDao().putAdminSetting(AdminSettingEntity(key, value))
    }

    suspend fun updateDefaultEmergency(number: String, country: String, note: String) {
        db.settingsDao().putAdminSettings(
            listOf(
                AdminSettingEntity(AdminSettingKeys.EMERGENCY_NUMBER, number.trim().ifEmpty { "112" }),
                AdminSettingEntity(AdminSettingKeys.EMERGENCY_COUNTRY, country.trim().ifEmpty { "Ghana" }),
                AdminSettingEntity(AdminSettingKeys.EMERGENCY_NOTE, note.trim())
            )
        )
    }

    suspend fun saveReminder(config: ReminderConfigEntity) {
        db.settingsDao().upsertReminder(config.copy(updatedAt = System.currentTimeMillis()))
    }

    // --- Privacy Deletion Controls ---
    suspend fun eraseAllPersonalRecords() {
        db.withTransaction {
            db.periodDao().deleteAll()
            db.dailyCheckInDao().deleteAll()
            db.emergencyContactDao().deleteAll()
        }
    }

    suspend fun eraseAllAppDataIncludingDocuments() {
        val docs = db.healthDocumentDao().getAll()
        docs.forEach { documentService.deleteFileSafely(it.storedPath) }
        db.withTransaction {
            db.periodDao().deleteAll()
            db.dailyCheckInDao().deleteAll()
            db.healthDocumentDao().deleteAll()
            db.emergencyContactDao().deleteAll()
            db.healthArticleDao().deleteAll()
            db.healthArticleDao().insertAll(SeedContent.defaultArticles)
            db.settingsDao().putAdminSettings(SeedContent.defaultAdminSettings)
            db.settingsDao().putUserSettings(SeedContent.defaultUserSettings)
            db.settingsDao().insertReminders(SeedContent.defaultReminders)
        }
    }

    class DuplicateCheckInException(val existing: CheckInWithSymptoms) :
        IllegalStateException("A check-in already exists for ${existing.checkIn.entryDate}.")
}
