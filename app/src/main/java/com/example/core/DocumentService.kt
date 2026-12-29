package com.example.core

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.example.data.db.HealthDocumentEntity
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Manages offline educational documents stored privately inside app filesDir/documents/.
 * Uses Storage Access Framework URIs (zero broad storage permissions required).
 */
class DocumentService(private val context: Context) {

    val documentsDir: File
        get() = File(context.filesDir, "documents").apply { if (!exists()) mkdirs() }

    private val allowedExtensions = setOf("pdf", "txt", "md", "png", "jpg", "jpeg", "doc", "docx")
    private val maxFileSizeBytes = 25L * 1024L * 1024L // 25 MB safety limit

    fun importDocument(
        uri: Uri,
        title: String,
        category: String,
        description: String
    ): Result<HealthDocumentEntity> = runCatching {
        val resolver = context.contentResolver
        var originalName = "document.pdf"
        var declaredSize = -1L

        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) cursor.getString(nameIdx)?.let { originalName = it }
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) declaredSize = cursor.getLong(sizeIdx)
                }
            }

        val safeOriginalName = sanitizeFileName(originalName)
        val ext = safeOriginalName.substringAfterLast('.', "").lowercase()
        if (ext !in allowedExtensions) {
            throw IllegalArgumentException("Unsupported file type (.$ext). Allowed: PDF, TXT, MD, DOC, DOCX, PNG, JPG.")
        }
        if (declaredSize > maxFileSizeBytes) {
            throw IllegalArgumentException("File is too large. Maximum supported size is 25 MB.")
        }

        val id = UUID.randomUUID().toString()
        val targetFile = File(documentsDir, "${id}_$safeOriginalName")
        ensureWithinDir(targetFile, documentsDir)

        var totalCopied = 0L
        resolver.openInputStream(uri)?.use { input ->
            FileOutputStream(targetFile).use { output ->
                val buffer = ByteArray(8192)
                var read: Int
                while (input.read(buffer).also { read = it } != -1) {
                    totalCopied += read
                    if (totalCopied > maxFileSizeBytes) {
                        output.close()
                        targetFile.delete()
                        throw IllegalArgumentException("File exceeds 25 MB safety limit.")
                    }
                    output.write(buffer, 0, read)
                }
            }
        } ?: throw IllegalStateException("Could not open the selected file.")

        if (totalCopied <= 0L) {
            targetFile.delete()
            throw IllegalArgumentException("Selected file is empty.")
        }

        val mimeType = resolver.getType(uri) ?: guessMimeType(ext)
        HealthDocumentEntity(
            id = id,
            title = title.trim().ifEmpty { safeOriginalName.substringBeforeLast('.') },
            category = category.trim().ifEmpty { "General Health" },
            description = description.trim(),
            fileName = safeOriginalName,
            storedPath = targetFile.absolutePath,
            mimeType = mimeType,
            sizeBytes = totalCopied,
            importedAt = System.currentTimeMillis()
        )
    }

    fun deleteFileSafely(storedPath: String) {
        val file = File(storedPath)
        if (isWithinDir(file, documentsDir) && file.exists()) {
            file.delete()
        }
    }

    fun createOpenIntent(doc: HealthDocumentEntity): Result<Intent> = runCatching {
        val file = File(doc.storedPath)
        ensureWithinDir(file, documentsDir)
        if (!file.exists()) {
            throw IllegalStateException("The document file could not be found on this device.")
        }
        val contentUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(contentUri, doc.mimeType.ifBlank { "*/*" })
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun readTextPreviewIfSupported(doc: HealthDocumentEntity): String? {
        val ext = doc.fileName.substringAfterLast('.', "").lowercase()
        if (ext != "txt" && ext != "md") return null
        val file = File(doc.storedPath)
        if (!isWithinDir(file, documentsDir) || !file.exists()) return null
        return runCatching { file.readText().take(20_000) }.getOrNull()
    }

    companion object {
        fun sanitizeFileName(raw: String): String {
            val base = raw.substringAfterLast('/').substringAfterLast('\\')
            val cleaned = base.replace(Regex("[^A-Za-z0-9._-]"), "_").trim('_', '.')
            return cleaned.ifEmpty { "document.pdf" }.take(80)
        }

        fun isWithinDir(file: File, baseDir: File): Boolean {
            val canonicalBase = baseDir.canonicalPath + File.separator
            val canonicalFile = file.canonicalPath
            return canonicalFile.startsWith(canonicalBase)
        }

        fun ensureWithinDir(file: File, baseDir: File) {
            if (!isWithinDir(file, baseDir)) {
                throw SecurityException("Invalid document path outside app storage.")
            }
        }

        fun guessMimeType(ext: String): String = when (ext.lowercase()) {
            "pdf" -> "application/pdf"
            "txt" -> "text/plain"
            "md" -> "text/markdown"
            "png" -> "image/png"
            "jpg", "jpeg" -> "image/jpeg"
            "doc" -> "application/msword"
            "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            else -> "application/octet-stream"
        }

        fun formatBytes(bytes: Long): String = when {
            bytes < 1024 -> "$bytes B"
            bytes < 1024 * 1024 -> "${bytes / 1024} KB"
            else -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
        }
    }
}
