package com.example.core.security

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object InputSanitizer {
    private val CONTROL_CHARS = Regex("[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001F\\u007F]")
    private val HTML_TAG_PATTERN = Regex("<[^>]*>")
    private val ISO_DATE_PATTERN = Regex("^\\d{4}-\\d{2}-\\d{2}$")
    private val SAFE_ID_PATTERN = Regex("^[a-zA-Z0-9_\\-]{1,128}$")
    private val FILENAME_UNSAFE = Regex("[^a-zA-Z0-9._\\- ]")

    const val MAX_AMOUNT_PAISE = 1_000_000_000L // ₹1,00,00,000.00 ceiling matching firestore.rules

    fun sanitizeSingleLine(raw: String, maxLength: Int): String {
        val cleaned = raw
            .replace(CONTROL_CHARS, "")
            .replace(HTML_TAG_PATTERN, "")
            .replace("\r", " ")
            .replace("\n", " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        return cleaned.take(maxLength)
    }

    fun sanitizeMultiLine(raw: String, maxLength: Int): String {
        val cleaned = raw
            .replace(CONTROL_CHARS, "")
            .replace(HTML_TAG_PATTERN, "")
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            .trim()
        return cleaned.take(maxLength)
    }

    fun sanitizeOptionalSingleLine(raw: String?, maxLength: Int): String? {
        if (raw.isNullOrBlank()) return null
        val sanitized = sanitizeSingleLine(raw, maxLength)
        return sanitized.ifBlank { null }
    }

    fun sanitizeFilename(raw: String?): String {
        val base = (raw ?: "evidence")
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .replace("..", "")
            .replace(CONTROL_CHARS, "")
            .replace(FILENAME_UNSAFE, "_")
            .trim()
            .take(120)
        return base.ifBlank { "evidence_file" }
    }

    fun isValidFirestoreId(id: String): Boolean = SAFE_ID_PATTERN.matches(id)

    fun isValidIsoDate(dateStr: String): Boolean {
        if (!ISO_DATE_PATTERN.matches(dateStr)) return false
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                isLenient = false
                timeZone = TimeZone.getTimeZone("UTC")
            }
            sdf.parse(dateStr) != null
        } catch (_: Exception) {
            false
        }
    }

    fun sanitizeOptionalIsoDate(raw: String?): Result<String?> {
        if (raw.isNullOrBlank()) return Result.success(null)
        val trimmed = raw.trim()
        return if (isValidIsoDate(trimmed)) {
            Result.success(trimmed)
        } else {
            Result.failure(IllegalArgumentException("Use YYYY-MM-DD format (e.g., 2026-12-15)."))
        }
    }

    fun validateDateOrder(purchaseDate: String?, complaintDate: String?): String? {
        if (purchaseDate != null && complaintDate != null && complaintDate < purchaseDate) {
            return "Complaint date cannot be earlier than the purchase date."
        }
        return null
    }

    /**
     * Converts a decimal Rupee string (e.g. "4999.50") into exact non-negative integer paise.
     * Avoids floating-point rounding drift completely by using BigDecimal.
     */
    fun parseRupeesToPaise(input: String): Result<Long> {
        val cleaned = input.trim().replace(",", "").replace("₹", "").trim()
        if (cleaned.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter a valid order amount in INR."))
        }
        return try {
            val bd = BigDecimal(cleaned)
            if (bd < BigDecimal.ZERO) {
                return Result.failure(IllegalArgumentException("Amount cannot be negative."))
            }
            val paise = bd.multiply(BigDecimal(100))
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact()
            if (paise > MAX_AMOUNT_PAISE) {
                return Result.failure(IllegalArgumentException("Amount exceeds maximum supported limit (₹1,00,00,000)."))
            }
            Result.success(paise)
        } catch (_: Exception) {
            Result.failure(IllegalArgumentException("Enter a valid numeric amount (e.g., 1499 or 1499.50)."))
        }
    }

    fun todayIsoDate(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getDefault()
        }
        return sdf.format(Date())
    }

    fun currentUtcTimestampLabel(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm 'UTC'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return sdf.format(Date())
    }
}
