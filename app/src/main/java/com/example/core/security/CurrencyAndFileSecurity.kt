package com.example.core.security

import java.security.MessageDigest
import java.util.Locale
import kotlin.math.abs

object CurrencyFormatter {
    /**
     * Formats exact integer paise into Indian Rupee format (e.g., 12499950 -> "₹1,24,999.50").
     */
    fun formatInr(paise: Long): String {
        val sign = if (paise < 0) "-" else ""
        val absPaise = abs(paise)
        val rupees = absPaise / 100
        val remPaise = absPaise % 100
        val groupedRupees = formatIndianGrouping(rupees)
        return if (remPaise == 0L) {
            "${sign}₹$groupedRupees"
        } else {
            "${sign}₹$groupedRupees.${remPaise.toString().padStart(2, '0')}"
        }
    }

    fun formatPaiseAsEditableRupees(paise: Long): String {
        val absPaise = abs(paise)
        val rupees = absPaise / 100
        val remPaise = absPaise % 100
        return if (remPaise == 0L) rupees.toString() else "$rupees.${remPaise.toString().padStart(2, '0')}"
    }

    private fun formatIndianGrouping(value: Long): String {
        val s = value.toString()
        if (s.length <= 3) return s
        val lastThree = s.takeLast(3)
        val leading = s.dropLast(3)
        val sb = StringBuilder()
        var count = 0
        for (i in leading.length - 1 downTo 0) {
            sb.append(leading[i])
            count++
            if (count == 2 && i != 0) {
                sb.append(',')
                count = 0
            }
        }
        return sb.reverse().append(',').append(lastThree).toString()
    }
}

object EvidenceFileValidator {
    const val MAX_FILE_SIZE_BYTES = 5 * 1024 * 1024 // Strict 5 MB limit matching firestore.rules

    data class VerifiedFile(
        val detectedMimeType: String,
        val extension: String,
        val sizeBytes: Long,
        val sha256Hex: String
    )

    /**
     * Verifies file type strictly via magic-byte signatures, ignoring untrusted extensions or browser MIME headers.
     * Supports only PDF, JPEG, PNG, and WebP per RefundRaksha Spec §7.3.
     */
    fun verifyBytes(bytes: ByteArray): Result<VerifiedFile> {
        if (bytes.isEmpty()) {
            return Result.failure(IllegalArgumentException("Selected file is empty."))
        }
        if (bytes.size > MAX_FILE_SIZE_BYTES) {
            return Result.failure(IllegalArgumentException("File exceeds the 5 MB security limit."))
        }
        val detected = detectMimeFromMagicBytes(bytes)
            ?: return Result.failure(
                IllegalArgumentException("Unsupported or disguised file format. Allowed: PDF, JPEG, PNG, or WebP.")
            )
        val hash = sha256Hex(bytes)
        return Result.success(
            VerifiedFile(
                detectedMimeType = detected.first,
                extension = detected.second,
                sizeBytes = bytes.size.toLong(),
                sha256Hex = hash
            )
        )
    }

    fun detectMimeFromMagicBytes(bytes: ByteArray): Pair<String, String>? {
        if (bytes.size < 12) return null

        // PDF: %PDF- (25 50 44 46 2D)
        if (bytes[0] == 0x25.toByte() &&
            bytes[1] == 0x50.toByte() &&
            bytes[2] == 0x44.toByte() &&
            bytes[3] == 0x46.toByte() &&
            bytes[4] == 0x2D.toByte()
        ) {
            return "application/pdf" to "pdf"
        }

        // JPEG: FF D8 FF
        if (bytes[0] == 0xFF.toByte() &&
            bytes[1] == 0xD8.toByte() &&
            bytes[2] == 0xFF.toByte()
        ) {
            return "image/jpeg" to "jpg"
        }

        // PNG: 89 50 4E 47 0D 0A 1A 0A
        if (bytes[0] == 0x89.toByte() &&
            bytes[1] == 0x50.toByte() &&
            bytes[2] == 0x4E.toByte() &&
            bytes[3] == 0x47.toByte() &&
            bytes[4] == 0x0D.toByte() &&
            bytes[5] == 0x0A.toByte() &&
            bytes[6] == 0x1A.toByte() &&
            bytes[7] == 0x0A.toByte()
        ) {
            return "image/png" to "png"
        }

        // WebP: RIFF....WEBP
        if (bytes[0] == 0x52.toByte() &&
            bytes[1] == 0x49.toByte() &&
            bytes[2] == 0x46.toByte() &&
            bytes[3] == 0x46.toByte() &&
            bytes[8] == 0x57.toByte() &&
            bytes[9] == 0x45.toByte() &&
            bytes[10] == 0x42.toByte() &&
            bytes[11] == 0x50.toByte()
        ) {
            return "image/webp" to "webp"
        }

        return null
    }

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun formatFileSize(bytes: Long): String = when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
        else -> String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
    }
}
