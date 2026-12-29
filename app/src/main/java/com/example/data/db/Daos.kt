package com.example.data.db

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class CheckInWithSymptoms(
    @Embedded val checkIn: DailyCheckInEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "check_in_id"
    )
    val symptoms: List<CheckInSymptomEntity>
) {
    val symptomNames: List<String> get() = symptoms.map { it.symptomName }.sorted()
}

@Dao
interface PeriodDao {
    @Query("SELECT * FROM period_records ORDER BY start_date DESC")
    fun observeAll(): Flow<List<PeriodRecordEntity>>

    @Query("SELECT * FROM period_records ORDER BY start_date DESC")
    suspend fun getAll(): List<PeriodRecordEntity>

    @Query("SELECT * FROM period_records WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): PeriodRecordEntity?

    @Query("SELECT * FROM period_records WHERE start_date = :startDate LIMIT 1")
    suspend fun getByStartDate(startDate: String): PeriodRecordEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(record: PeriodRecordEntity)

    @Update
    suspend fun update(record: PeriodRecordEntity)

    @Query("DELETE FROM period_records WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM period_records")
    suspend fun deleteAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllReplace(records: List<PeriodRecordEntity>)
}

@Dao
interface DailyCheckInDao {
    @Transaction
    @Query("SELECT * FROM daily_check_ins ORDER BY entry_date DESC")
    fun observeAllWithSymptoms(): Flow<List<CheckInWithSymptoms>>

    @Transaction
    @Query("SELECT * FROM daily_check_ins ORDER BY entry_date DESC")
    suspend fun getAllWithSymptoms(): List<CheckInWithSymptoms>

    @Transaction
    @Query("SELECT * FROM daily_check_ins WHERE entry_date = :date LIMIT 1")
    suspend fun getByDateWithSymptoms(date: String): CheckInWithSymptoms?

    @Transaction
    @Query("SELECT * FROM daily_check_ins WHERE id = :id LIMIT 1")
    suspend fun getByIdWithSymptoms(id: String): CheckInWithSymptoms?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCheckIn(entity: DailyCheckInEntity)

    @Query("DELETE FROM check_in_symptoms WHERE check_in_id = :checkInId")
    suspend fun clearSymptomsFor(checkInId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSymptoms(symptoms: List<CheckInSymptomEntity>)

    @Transaction
    suspend fun saveWithSymptoms(entity: DailyCheckInEntity, symptoms: List<String>) {
        upsertCheckIn(entity)
        clearSymptomsFor(entity.id)
        val clean = symptoms.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (clean.isNotEmpty()) {
            insertSymptoms(clean.map { CheckInSymptomEntity(checkInId = entity.id, symptomName = it) })
        }
    }

    @Query("DELETE FROM daily_check_ins WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM daily_check_ins")
    suspend fun deleteAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllCheckIns(items: List<DailyCheckInEntity>)
}

@Dao
interface HealthArticleDao {
    @Query("SELECT * FROM health_articles ORDER BY section ASC, sort_order ASC, title ASC")
    fun observeAll(): Flow<List<HealthArticleEntity>>

    @Query("SELECT * FROM health_articles ORDER BY section ASC, sort_order ASC, title ASC")
    suspend fun getAll(): List<HealthArticleEntity>

    @Query("SELECT COUNT(*) FROM health_articles")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(article: HealthArticleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(articles: List<HealthArticleEntity>)

    @Query("DELETE FROM health_articles WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM health_articles")
    suspend fun deleteAll()

    @Query("UPDATE health_articles SET review_status = :status, reviewed_by = :reviewer, reviewed_at = :timestamp, updated_at = :timestamp WHERE id = :id")
    suspend fun updateReviewStatus(id: String, status: String, reviewer: String, timestamp: Long)
}

@Dao
interface HealthDocumentDao {
    @Query("SELECT * FROM health_documents ORDER BY imported_at DESC")
    fun observeAll(): Flow<List<HealthDocumentEntity>>

    @Query("SELECT * FROM health_documents ORDER BY imported_at DESC")
    suspend fun getAll(): List<HealthDocumentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(doc: HealthDocumentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(docs: List<HealthDocumentEntity>)

    @Query("DELETE FROM health_documents WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM health_documents")
    suspend fun deleteAll()
}

@Dao
interface EmergencyContactDao {
    @Query("SELECT * FROM emergency_contacts ORDER BY is_primary DESC, name ASC")
    fun observeAll(): Flow<List<EmergencyContactEntity>>

    @Query("SELECT * FROM emergency_contacts ORDER BY is_primary DESC, name ASC")
    suspend fun getAll(): List<EmergencyContactEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(contact: EmergencyContactEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(contacts: List<EmergencyContactEntity>)

    @Query("DELETE FROM emergency_contacts WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM emergency_contacts")
    suspend fun deleteAll()
}

@Dao
interface SettingsDao {
    @Query("SELECT * FROM user_settings")
    fun observeUserSettings(): Flow<List<UserSettingEntity>>

    @Query("SELECT * FROM user_settings")
    suspend fun getAllUserSettings(): List<UserSettingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putUserSetting(setting: UserSettingEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putUserSettings(settings: List<UserSettingEntity>)

    @Query("DELETE FROM user_settings")
    suspend fun deleteAllUserSettings()

    @Query("SELECT * FROM admin_settings")
    fun observeAdminSettings(): Flow<List<AdminSettingEntity>>

    @Query("SELECT * FROM admin_settings")
    suspend fun getAllAdminSettings(): List<AdminSettingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putAdminSetting(setting: AdminSettingEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putAdminSettings(settings: List<AdminSettingEntity>)

    @Query("DELETE FROM admin_settings")
    suspend fun deleteAllAdminSettings()

    @Query("SELECT * FROM reminder_configs ORDER BY id ASC")
    fun observeReminders(): Flow<List<ReminderConfigEntity>>

    @Query("SELECT * FROM reminder_configs ORDER BY id ASC")
    suspend fun getAllReminders(): List<ReminderConfigEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReminder(config: ReminderConfigEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminders(configs: List<ReminderConfigEntity>)
}
