package com.example.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "period_records",
    indices = [Index(value = ["start_date"], unique = true)]
)
data class PeriodRecordEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    @ColumnInfo(name = "start_date") val startDate: String,
    @ColumnInfo(name = "end_date") val endDate: String? = null,
    @ColumnInfo(name = "flow_intensity") val flowIntensity: String = "",
    @ColumnInfo(name = "notes") val notes: String = "",
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "daily_check_ins",
    indices = [Index(value = ["entry_date"], unique = true)]
)
data class DailyCheckInEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    @ColumnInfo(name = "entry_date") val entryDate: String,
    @ColumnInfo(name = "mood") val mood: String,
    @ColumnInfo(name = "energy_level") val energyLevel: Int,
    @ColumnInfo(name = "wellbeing") val wellbeing: String,
    @ColumnInfo(name = "discomfort_level") val discomfortLevel: Int,
    @ColumnInfo(name = "sleep_quality") val sleepQuality: String,
    @ColumnInfo(name = "observations") val observations: String = "",
    @ColumnInfo(name = "notes") val notes: String = "",
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "check_in_symptoms",
    foreignKeys = [
        ForeignKey(
            entity = DailyCheckInEntity::class,
            parentColumns = ["id"],
            childColumns = ["check_in_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["check_in_id"])]
)
data class CheckInSymptomEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    @ColumnInfo(name = "check_in_id") val checkInId: String,
    @ColumnInfo(name = "symptom_name") val symptomName: String
)

@Entity(tableName = "health_articles")
data class HealthArticleEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    @ColumnInfo(name = "section") val section: String, // health_centre | first_period | wellness
    @ColumnInfo(name = "category") val category: String,
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "summary") val summary: String,
    @ColumnInfo(name = "body") val body: String,
    @ColumnInfo(name = "review_status") val reviewStatus: String = ReviewStatus.PENDING,
    @ColumnInfo(name = "reviewed_by") val reviewedBy: String = "",
    @ColumnInfo(name = "reviewed_at") val reviewedAt: Long? = null,
    @ColumnInfo(name = "sort_order") val sortOrder: Int = 0,
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

object ReviewStatus {
    const val PENDING = "PENDING CLINICIAN REVIEW"
    const val REVIEWED = "CLINICIAN REVIEWED"
    const val REVISION_NEEDED = "REVISION REQUESTED"
}

@Entity(tableName = "health_documents")
data class HealthDocumentEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "category") val category: String,
    @ColumnInfo(name = "description") val description: String,
    @ColumnInfo(name = "file_name") val fileName: String,
    @ColumnInfo(name = "stored_path") val storedPath: String,
    @ColumnInfo(name = "mime_type") val mimeType: String,
    @ColumnInfo(name = "size_bytes") val sizeBytes: Long,
    @ColumnInfo(name = "imported_at") val importedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "emergency_contacts")
data class EmergencyContactEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "relationship") val relationship: String,
    @ColumnInfo(name = "phone_number") val phoneNumber: String,
    @ColumnInfo(name = "is_primary") val isPrimary: Boolean = false,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "user_settings")
data class UserSettingEntity(
    @PrimaryKey val key: String,
    val value: String,
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "admin_settings")
data class AdminSettingEntity(
    @PrimaryKey val key: String,
    val value: String,
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "reminder_configs")
data class ReminderConfigEntity(
    @PrimaryKey val id: String, // period_tracking | daily_check_in | wellness
    val title: String,
    val enabled: Boolean = false,
    val hour: Int = 9,
    val minute: Int = 0,
    @ColumnInfo(name = "discrete_message") val discreteMessage: String,
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)
