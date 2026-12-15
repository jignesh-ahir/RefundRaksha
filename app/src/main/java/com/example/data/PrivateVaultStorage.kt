package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.example.core.security.EvidenceFileValidator
import com.example.core.security.InputSanitizer
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Manages strictly private, app-scoped internal storage for consumer evidence files.
 * - Never requests broad storage permissions (uses zero-permission SAF Uri).
 * - Enforces magic-bytes MIME validation and 5 MB hard cap BEFORE writing to disk.
 * - Enforces canonical path confinement against directory traversal.
 * - Excludes files from MediaStore and public URLs.
 */
class PrivateVaultStorage(private val appContext: Context) {

    data class StoredEvidence(
        val storagePath: String,
        val originalFilename: String,
        val detectedMimeType: String,
        val fileSizeBytes: Long,
        val sha256Checksum: String
    )

    private fun vaultRoot(): File = File(appContext.filesDir, "private_vault").apply { mkdirs() }
    private fun previewRoot(): File = File(appContext.filesDir, "vault_preview").apply { mkdirs() }
    private fun exportsRoot(): File = File(appContext.filesDir, "exports").apply { mkdirs() }

    fun ingestFromContentUri(
        userId: String,
        caseId: String,
        sourceUri: Uri
    ): Result<StoredEvidence> {
        return try {
            require(InputSanitizer.isValidFirestoreId(userId)) { "Invalid user identifier." }
            require(InputSanitizer.isValidFirestoreId(caseId)) { "Invalid case identifier." }

            val rawName = queryDisplayName(sourceUri)
            val safeDisplayName = InputSanitizer.sanitizeFilename(rawName)

            val bytes = readBoundedBytes(sourceUri, EvidenceFileValidator.MAX_FILE_SIZE_BYTES)
                .getOrElse { return Result.failure(it) }

            val verified = EvidenceFileValidator.verifyBytes(bytes)
                .getOrElse { return Result.failure(it) }

            val caseDir = File(File(vaultRoot(), userId), caseId).apply { mkdirs() }
            val generatedName = "ev_${UUID.randomUUID().toString().replace("-", "")}.${verified.extension}"
            val targetFile = File(caseDir, generatedName)

            val rootCanonical = vaultRoot().canonicalPath + File.separator
            check(targetFile.canonicalPath.startsWith(rootCanonical)) {
                "Blocked path traversal attempt in private vault."
            }

            FileOutputStream(targetFile).use { it.write(bytes) }

            val relativePath = "private_vault/$userId/$caseId/$generatedName"
            Result.success(
                StoredEvidence(
                    storagePath = relativePath,
                    originalFilename = safeDisplayName,
                    detectedMimeType = verified.detectedMimeType,
                    fileSizeBytes = verified.sizeBytes,
                    sha256Checksum = verified.sha256Hex
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun resolvePrivateFile(userId: String, storagePath: String): File? {
        if (!InputSanitizer.isValidFirestoreId(userId)) return null
        val expectedPrefix = "private_vault/$userId/"
        if (!storagePath.startsWith(expectedPrefix)) return null

        val candidate = File(appContext.filesDir, storagePath)
        val userDir = File(vaultRoot(), userId)
        val userCanonical = userDir.canonicalPath + File.separator
        if (!candidate.canonicalPath.startsWith(userCanonical)) return null
        return candidate.takeIf { it.exists() && it.isFile }
    }

    /**
     * Copies a verified owner file into the short-lived preview directory and returns a scoped
     * FileProvider URI for safe viewing in an external PDF/image viewer with FLAG_GRANT_READ_URI_PERMISSION.
     */
    fun createAuthorizedPreviewUri(userId: String, storagePath: String): Result<Uri> {
        return try {
            val source = resolvePrivateFile(userId, storagePath)
                ?: return Result.failure(IllegalStateException("Private evidence file is stored on the original upload device."))
            // Clean stale preview files first
            previewRoot().listFiles()?.forEach { it.delete() }
            val previewCopy = File(previewRoot(), "preview_${source.name}")
            val previewCanonical = previewRoot().canonicalPath + File.separator
            check(previewCopy.canonicalPath.startsWith(previewCanonical)) { "Invalid preview path." }
            source.copyTo(previewCopy, overwrite = true)
            val uri = FileProvider.getUriForFile(
                appContext,
                "${appContext.packageName}.fileprovider",
                previewCopy
            )
            Result.success(uri)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun deleteSingleFile(userId: String, storagePath: String) {
        resolvePrivateFile(userId, storagePath)?.delete()
    }

    fun deleteCaseVault(userId: String, caseId: String) {
        if (!InputSanitizer.isValidFirestoreId(userId) || !InputSanitizer.isValidFirestoreId(caseId)) return
        val dir = File(File(vaultRoot(), userId), caseId)
        if (dir.canonicalPath.startsWith(vaultRoot().canonicalPath + File.separator)) {
            dir.deleteRecursively()
        }
    }

    fun wipeAllUserFiles(userId: String) {
        if (!InputSanitizer.isValidFirestoreId(userId)) return
        val userVault = File(vaultRoot(), userId)
        if (userVault.canonicalPath.startsWith(vaultRoot().canonicalPath + File.separator)) {
            userVault.deleteRecursively()
        }
        val userExports = File(exportsRoot(), userId)
        if (userExports.canonicalPath.startsWith(exportsRoot().canonicalPath + File.separator)) {
            userExports.deleteRecursively()
        }
        previewRoot().listFiles()?.forEach { it.delete() }
    }

    fun writeJsonDataExport(userId: String, jsonPayload: String): Result<Uri> {
        return try {
            require(InputSanitizer.isValidFirestoreId(userId)) { "Invalid user identifier." }
            val userExportDir = File(exportsRoot(), userId).apply { mkdirs() }
            val file = File(userExportDir, "refundraksha_export_${System.currentTimeMillis()}.json")
            check(file.canonicalPath.startsWith(exportsRoot().canonicalPath + File.separator)) {
                "Blocked invalid export path."
            }
            file.writeText(jsonPayload, Charsets.UTF_8)
            val uri = FileProvider.getUriForFile(
                appContext,
                "${appContext.packageName}.fileprovider",
                file
            )
            Result.success(uri)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun readBoundedBytes(uri: Uri, maxBytes: Int): Result<ByteArray> {
        return try {
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                val out = ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read == -1) break
                    total += read
                    if (total > maxBytes) {
                        return Result.failure(
                            IllegalArgumentException("File exceeds the 5 MB security limit.")
                        )
                    }
                    out.write(buffer, 0, read)
                }
                Result.success(out.toByteArray())
            } ?: Result.failure(IllegalArgumentException("Could not open the selected file."))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return try {
            appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        } catch (_: Exception) {
            null
        }
    }
}
