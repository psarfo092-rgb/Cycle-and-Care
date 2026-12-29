package com.example.core

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.example.data.db.AdminSettingEntity
import com.example.data.db.AppDatabase
import com.example.data.db.DailyCheckInEntity
import com.example.data.db.EmergencyContactEntity
import com.example.data.db.HealthArticleEntity
import com.example.data.db.HealthDocumentEntity
import com.example.data.db.PeriodRecordEntity
import com.example.data.db.ReminderConfigEntity
import com.example.data.db.UserSettingEntity
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class BackupSummaryInfo(
    val schemaVersion: Int,
    val createdAt: Long,
    val periodCount: Int,
    val checkInCount: Int,
    val articleCount: Int,
    val documentCount: Int,
    val emergencyContactCount: Int
)

/**
 * Full offline ZIP backup & restore engine with:
 * - Structured JSON payload + SHA-256 integrity checksum
 * - Bundled educational documents under documents/
 * - Strict Zip Slip path-traversal protection and maximum extraction limits
 * - Atomic Room transaction replacement only AFTER validation succeeds
 */
class BackupService(
    private val context: Context,
    private val database: AppDatabase,
    private val documentService: DocumentService
) {

    suspend fun exportBackupToUri(destinationUri: Uri): Result<BackupSummaryInfo> = runCatching {
        val periods = database.periodDao().getAll()
        val checkIns = database.dailyCheckInDao().getAllWithSymptoms()
        val articles = database.healthArticleDao().getAll()
        val documents = database.healthDocumentDao().getAll()
        val contacts = database.emergencyContactDao().getAll()
        val userSettings = database.settingsDao().getAllUserSettings()
        val adminSettings = database.settingsDao().getAllAdminSettings()
        val reminders = database.settingsDao().getAllReminders()

        val createdAt = System.currentTimeMillis()
        val payload = JSONObject().apply {
            put("app", "cycle_and_care")
            put("schemaVersion", SCHEMA_VERSION)
            put("createdAt", createdAt)
            put("periods", JSONArray().apply {
                periods.forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id)
                        put("startDate", p.startDate)
                        put("endDate", p.endDate ?: JSONObject.NULL)
                        put("flowIntensity", p.flowIntensity)
                        put("notes", p.notes)
                        put("createdAt", p.createdAt)
                        put("updatedAt", p.updatedAt)
                    })
                }
            })
            put("checkIns", JSONArray().apply {
                checkIns.forEach { item ->
                    val c = item.checkIn
                    put(JSONObject().apply {
                        put("id", c.id)
                        put("entryDate", c.entryDate)
                        put("mood", c.mood)
                        put("energyLevel", c.energyLevel)
                        put("wellbeing", c.wellbeing)
                        put("discomfortLevel", c.discomfortLevel)
                        put("sleepQuality", c.sleepQuality)
                        put("observations", c.observations)
                        put("notes", c.notes)
                        put("createdAt", c.createdAt)
                        put("updatedAt", c.updatedAt)
                        put("symptoms", JSONArray(item.symptomNames))
                    })
                }
            })
            put("articles", JSONArray().apply {
                articles.forEach { a ->
                    put(JSONObject().apply {
                        put("id", a.id)
                        put("section", a.section)
                        put("category", a.category)
                        put("title", a.title)
                        put("summary", a.summary)
                        put("body", a.body)
                        put("reviewStatus", a.reviewStatus)
                        put("reviewedBy", a.reviewedBy)
                        put("reviewedAt", a.reviewedAt ?: JSONObject.NULL)
                        put("sortOrder", a.sortOrder)
                        put("updatedAt", a.updatedAt)
                    })
                }
            })
            put("documents", JSONArray().apply {
                documents.forEach { d ->
                    val safeZipName = "${d.id}_${DocumentService.sanitizeFileName(d.fileName)}"
                    put(JSONObject().apply {
                        put("id", d.id)
                        put("title", d.title)
                        put("category", d.category)
                        put("description", d.description)
                        put("fileName", d.fileName)
                        put("zipEntry", "documents/$safeZipName")
                        put("mimeType", d.mimeType)
                        put("sizeBytes", d.sizeBytes)
                        put("importedAt", d.importedAt)
                    })
                }
            })
            put("emergencyContacts", JSONArray().apply {
                contacts.forEach { ec ->
                    put(JSONObject().apply {
                        put("id", ec.id)
                        put("name", ec.name)
                        put("relationship", ec.relationship)
                        put("phoneNumber", ec.phoneNumber)
                        put("isPrimary", ec.isPrimary)
                        put("createdAt", ec.createdAt)
                    })
                }
            })
            put("userSettings", JSONArray().apply {
                userSettings.forEach { s ->
                    put(JSONObject().apply {
                        put("key", s.key)
                        put("value", s.value)
                        put("updatedAt", s.updatedAt)
                    })
                }
            })
            put("adminSettings", JSONArray().apply {
                adminSettings.forEach { s ->
                    put(JSONObject().apply {
                        put("key", s.key)
                        put("value", s.value)
                        put("updatedAt", s.updatedAt)
                    })
                }
            })
            put("reminders", JSONArray().apply {
                reminders.forEach { r ->
                    put(JSONObject().apply {
                        put("id", r.id)
                        put("title", r.title)
                        put("enabled", r.enabled)
                        put("hour", r.hour)
                        put("minute", r.minute)
                        put("discreteMessage", r.discreteMessage)
                        put("updatedAt", r.updatedAt)
                    })
                }
            })
        }

        val jsonBytes = payload.toString(2).toByteArray(Charsets.UTF_8)
        val checksum = sha256Hex(jsonBytes)

        context.contentResolver.openOutputStream(destinationUri)?.use { os ->
            ZipOutputStream(os).use { zip ->
                // Write data JSON
                zip.putNextEntry(ZipEntry(DATA_ENTRY_NAME))
                zip.write(jsonBytes)
                zip.closeEntry()

                // Write checksum
                zip.putNextEntry(ZipEntry(CHECKSUM_ENTRY_NAME))
                zip.write(checksum.toByteArray(Charsets.UTF_8))
                zip.closeEntry()

                // Write embedded educational document binaries
                documents.forEach { d ->
                    val file = File(d.storedPath)
                    if (DocumentService.isWithinDir(file, documentService.documentsDir) && file.exists()) {
                        val safeZipName = "${d.id}_${DocumentService.sanitizeFileName(d.fileName)}"
                        zip.putNextEntry(ZipEntry("documents/$safeZipName"))
                        FileInputStream(file).use { fis -> fis.copyTo(zip) }
                        zip.closeEntry()
                    }
                }
            }
        } ?: throw IllegalStateException("Could not open backup destination.")

        BackupSummaryInfo(
            schemaVersion = SCHEMA_VERSION,
            createdAt = createdAt,
            periodCount = periods.size,
            checkInCount = checkIns.size,
            articleCount = articles.size,
            documentCount = documents.size,
            emergencyContactCount = contacts.size
        )
    }

    fun inspectBackupUri(sourceUri: Uri): Result<BackupSummaryInfo> = runCatching {
        val (jsonBytes, checksumInZip) = readJsonAndChecksum(sourceUri)
        validatePayloadChecksumAndHeader(jsonBytes, checksumInZip)
        val json = JSONObject(String(jsonBytes, Charsets.UTF_8))
        BackupSummaryInfo(
            schemaVersion = json.optInt("schemaVersion", 0),
            createdAt = json.optLong("createdAt", 0L),
            periodCount = json.optJSONArray("periods")?.length() ?: 0,
            checkInCount = json.optJSONArray("checkIns")?.length() ?: 0,
            articleCount = json.optJSONArray("articles")?.length() ?: 0,
            documentCount = json.optJSONArray("documents")?.length() ?: 0,
            emergencyContactCount = json.optJSONArray("emergencyContacts")?.length() ?: 0
        )
    }

    suspend fun restoreBackupFromUri(sourceUri: Uri): Result<BackupSummaryInfo> = runCatching {
        val stagingDir = File(context.cacheDir, "restore_staging_${System.currentTimeMillis()}").apply { mkdirs() }
        try {
            var jsonBytes: ByteArray? = null
            var checksumText: String? = null
            var totalExtractedBytes = 0L

            context.contentResolver.openInputStream(sourceUri)?.use { raw ->
                ZipInputStream(BufferedInputStream(raw)).use { zip ->
                    var entry: ZipEntry?
                    while (zip.nextEntry.also { entry = it } != null) {
                        val current = entry ?: continue
                        if (current.isDirectory) continue
                        val name = current.name
                        if (name.contains("..") || name.startsWith("/") || name.contains("\\")) {
                            throw SecurityException("Backup contains an unsafe path entry.")
                        }

                        when {
                            name == DATA_ENTRY_NAME -> {
                                jsonBytes = readEntryLimited(zip, MAX_JSON_BYTES)
                                totalExtractedBytes += jsonBytes!!.size
                            }
                            name == CHECKSUM_ENTRY_NAME -> {
                                checksumText = String(readEntryLimited(zip, 256), Charsets.UTF_8).trim()
                            }
                            name.startsWith("documents/") -> {
                                val leaf = DocumentService.sanitizeFileName(name.removePrefix("documents/"))
                                val outFile = File(stagingDir, leaf)
                                DocumentService.ensureWithinDir(outFile, stagingDir)
                                FileOutputStream(outFile).use { fos ->
                                    val buffer = ByteArray(8192)
                                    var read: Int
                                    while (zip.read(buffer).also { read = it } != -1) {
                                        totalExtractedBytes += read
                                        if (totalExtractedBytes > MAX_TOTAL_RESTORE_BYTES) {
                                            throw IllegalArgumentException("Backup archive exceeds safe size limit.")
                                        }
                                        fos.write(buffer, 0, read)
                                    }
                                }
                            }
                        }
                        zip.closeEntry()
                    }
                }
            } ?: throw IllegalStateException("Could not read backup file.")

            val data = jsonBytes ?: throw IllegalArgumentException("Invalid backup: missing $DATA_ENTRY_NAME.")
            validatePayloadChecksumAndHeader(data, checksumText)

            val json = JSONObject(String(data, Charsets.UTF_8))

            val periods = parsePeriods(json.optJSONArray("periods"))
            val checkInsWithSyms = parseCheckIns(json.optJSONArray("checkIns"))
            val articles = parseArticles(json.optJSONArray("articles"))
            val contacts = parseContacts(json.optJSONArray("emergencyContacts"))
            val userSettings = parseUserSettings(json.optJSONArray("userSettings"))
            val adminSettings = parseAdminSettings(json.optJSONArray("adminSettings"))
            val reminders = parseReminders(json.optJSONArray("reminders"))
            val docEntries = parseDocuments(json.optJSONArray("documents"), stagingDir)

            // Replace database contents atomically only after ALL parsing & validation succeed
            database.withTransaction {
                database.periodDao().deleteAll()
                database.dailyCheckInDao().deleteAll()
                database.healthArticleDao().deleteAll()
                database.healthDocumentDao().deleteAll()
                database.emergencyContactDao().deleteAll()
                database.settingsDao().deleteAllUserSettings()
                database.settingsDao().deleteAllAdminSettings()

                if (periods.isNotEmpty()) database.periodDao().insertAllReplace(periods)
                checkInsWithSyms.forEach { (entity, syms) ->
                    database.dailyCheckInDao().saveWithSymptoms(entity, syms)
                }
                if (articles.isNotEmpty()) database.healthArticleDao().insertAll(articles)
                if (contacts.isNotEmpty()) database.emergencyContactDao().insertAll(contacts)
                if (userSettings.isNotEmpty()) database.settingsDao().putUserSettings(userSettings)
                if (adminSettings.isNotEmpty()) database.settingsDao().putAdminSettings(adminSettings)
                if (reminders.isNotEmpty()) database.settingsDao().insertReminders(reminders)

                // Copy staged documents into private documentsDir
                val finalDocs = mutableListOf<HealthDocumentEntity>()
                docEntries.forEach { (entity, stagedFile) ->
                    if (stagedFile != null && stagedFile.exists()) {
                        val dest = File(
                            documentService.documentsDir,
                            "${entity.id}_${DocumentService.sanitizeFileName(entity.fileName)}"
                        )
                        DocumentService.ensureWithinDir(dest, documentService.documentsDir)
                        stagedFile.copyTo(dest, overwrite = true)
                        finalDocs.add(entity.copy(storedPath = dest.absolutePath, sizeBytes = dest.length()))
                    }
                }
                if (finalDocs.isNotEmpty()) {
                    database.healthDocumentDao().insertAll(finalDocs)
                }
            }

            BackupSummaryInfo(
                schemaVersion = json.optInt("schemaVersion", SCHEMA_VERSION),
                createdAt = json.optLong("createdAt", System.currentTimeMillis()),
                periodCount = periods.size,
                checkInCount = checkInsWithSyms.size,
                articleCount = articles.size,
                documentCount = docEntries.count { it.second != null },
                emergencyContactCount = contacts.size
            )
        } finally {
            stagingDir.deleteRecursively()
        }
    }

    private fun readJsonAndChecksum(uri: Uri): Pair<ByteArray, String?> {
        var jsonBytes: ByteArray? = null
        var checksum: String? = null
        context.contentResolver.openInputStream(uri)?.use { raw ->
            ZipInputStream(BufferedInputStream(raw)).use { zip ->
                var entry: ZipEntry?
                while (zip.nextEntry.also { entry = it } != null) {
                    val name = entry?.name ?: continue
                    if (name == DATA_ENTRY_NAME) {
                        jsonBytes = readEntryLimited(zip, MAX_JSON_BYTES)
                    } else if (name == CHECKSUM_ENTRY_NAME) {
                        checksum = String(readEntryLimited(zip, 256), Charsets.UTF_8).trim()
                    }
                    zip.closeEntry()
                }
            }
        } ?: throw IllegalStateException("Could not open backup archive.")
        val data = jsonBytes ?: throw IllegalArgumentException("This file is not a valid Cycle & Care backup archive.")
        return data to checksum
    }

    private fun validatePayloadChecksumAndHeader(jsonBytes: ByteArray, expectedChecksum: String?) {
        if (!expectedChecksum.isNullOrBlank()) {
            val actual = sha256Hex(jsonBytes)
            if (!actual.equals(expectedChecksum, ignoreCase = true)) {
                throw IllegalArgumentException("Backup integrity check failed. The file may be corrupted or modified.")
            }
        }
        val json = JSONObject(String(jsonBytes, Charsets.UTF_8))
        if (json.optString("app") != "cycle_and_care") {
            throw IllegalArgumentException("Unrecognised backup source. Expected a Cycle & Care backup.")
        }
        val version = json.optInt("schemaVersion", 0)
        if (version <= 0 || version > SCHEMA_VERSION) {
            throw IllegalArgumentException("Unsupported backup version ($version).")
        }
    }

    private fun readEntryLimited(zip: ZipInputStream, maxBytes: Long): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(4096)
        var total = 0L
        var read: Int
        while (zip.read(buf).also { read = it } != -1) {
            total += read
            if (total > maxBytes) throw IllegalArgumentException("Backup entry exceeds allowed size.")
            out.write(buf, 0, read)
        }
        return out.toByteArray()
    }

    private fun parsePeriods(arr: JSONArray?): List<PeriodRecordEntity> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val start = o.optString("startDate")
            if (IsoDate.parse(start) == null) return@mapNotNull null
            val endRaw = if (o.isNull("endDate")) null else o.optString("endDate").ifBlank { null }
            val validEnd = endRaw?.takeIf { e ->
                val ed = IsoDate.parse(e)
                val sd = IsoDate.parse(start)
                ed != null && sd != null && ed >= sd
            }
            PeriodRecordEntity(
                id = o.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                startDate = start,
                endDate = validEnd,
                flowIntensity = o.optString("flowIntensity"),
                notes = o.optString("notes"),
                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
            )
        }
    }

    private fun parseCheckIns(arr: JSONArray?): List<Pair<DailyCheckInEntity, List<String>>> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val date = o.optString("entryDate")
            if (IsoDate.parse(date) == null) return@mapNotNull null
            val symsArr = o.optJSONArray("symptoms")
            val syms = if (symsArr != null) {
                (0 until symsArr.length()).mapNotNull { symsArr.optString(it).takeIf { s -> s.isNotBlank() } }
            } else emptyList()
            DailyCheckInEntity(
                id = o.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                entryDate = date,
                mood = o.optString("mood"),
                energyLevel = o.optInt("energyLevel", 3).coerceIn(1, 5),
                wellbeing = o.optString("wellbeing"),
                discomfortLevel = o.optInt("discomfortLevel", 0).coerceIn(0, 5),
                sleepQuality = o.optString("sleepQuality"),
                observations = o.optString("observations"),
                notes = o.optString("notes"),
                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
            ) to syms
        }
    }

    private fun parseArticles(arr: JSONArray?): List<HealthArticleEntity> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            HealthArticleEntity(
                id = o.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                section = o.optString("section"),
                category = o.optString("category"),
                title = o.optString("title"),
                summary = o.optString("summary"),
                body = o.optString("body"),
                reviewStatus = o.optString("reviewStatus"),
                reviewedBy = o.optString("reviewedBy"),
                reviewedAt = if (o.isNull("reviewedAt")) null else o.optLong("reviewedAt"),
                sortOrder = o.optInt("sortOrder", 0),
                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
            )
        }
    }

    private fun parseContacts(arr: JSONArray?): List<EmergencyContactEntity> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            EmergencyContactEntity(
                id = o.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                name = o.optString("name"),
                relationship = o.optString("relationship"),
                phoneNumber = o.optString("phoneNumber"),
                isPrimary = o.optBoolean("isPrimary", false),
                createdAt = o.optLong("createdAt", System.currentTimeMillis())
            )
        }
    }

    private fun parseUserSettings(arr: JSONArray?): List<UserSettingEntity> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            UserSettingEntity(o.optString("key"), o.optString("value"), o.optLong("updatedAt", System.currentTimeMillis()))
        }
    }

    private fun parseAdminSettings(arr: JSONArray?): List<AdminSettingEntity> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            AdminSettingEntity(o.optString("key"), o.optString("value"), o.optLong("updatedAt", System.currentTimeMillis()))
        }
    }

    private fun parseReminders(arr: JSONArray?): List<ReminderConfigEntity> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            ReminderConfigEntity(
                id = o.optString("id"),
                title = o.optString("title"),
                enabled = o.optBoolean("enabled", false),
                hour = o.optInt("hour", 9).coerceIn(0, 23),
                minute = o.optInt("minute", 0).coerceIn(0, 59),
                discreteMessage = o.optString("discreteMessage"),
                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
            )
        }
    }

    private fun parseDocuments(
        arr: JSONArray?,
        stagingDir: File
    ): List<Pair<HealthDocumentEntity, File?>> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val id = o.optString("id").ifBlank { java.util.UUID.randomUUID().toString() }
            val fileName = DocumentService.sanitizeFileName(o.optString("fileName", "document.pdf"))
            val zipEntry = o.optString("zipEntry")
            val leaf = DocumentService.sanitizeFileName(zipEntry.removePrefix("documents/"))
            val staged = File(stagingDir, leaf).takeIf { DocumentService.isWithinDir(it, stagingDir) && it.exists() }
            HealthDocumentEntity(
                id = id,
                title = o.optString("title", fileName),
                category = o.optString("category", "General Health"),
                description = o.optString("description"),
                fileName = fileName,
                storedPath = "",
                mimeType = o.optString("mimeType", "application/octet-stream"),
                sizeBytes = o.optLong("sizeBytes", 0L),
                importedAt = o.optLong("importedAt", System.currentTimeMillis())
            ) to staged
        }
    }

    private fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    companion object {
        const val SCHEMA_VERSION = 1
        private const val DATA_ENTRY_NAME = "cycle_care_backup.json"
        private const val CHECKSUM_ENTRY_NAME = "cycle_care_backup.sha256"
        private const val MAX_JSON_BYTES = 20L * 1024L * 1024L
        private const val MAX_TOTAL_RESTORE_BYTES = 120L * 1024L * 1024L
    }
}
