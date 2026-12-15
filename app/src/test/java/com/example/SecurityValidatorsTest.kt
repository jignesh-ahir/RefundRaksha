package com.example

import com.example.core.security.CurrencyFormatter
import com.example.core.security.EvidenceFileValidator
import com.example.core.security.InputSanitizer
import com.example.core.security.SecurityRateLimiter
import com.example.core.security.UrlSafetyGuard
import com.example.domain.model.ComplaintDraftGenerator
import com.example.domain.model.RefundCase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SecurityValidatorsTest {

    @Test
    fun inputSanitizer_stripsHtmlAndControlChars() {
        val dirty = "  <script>alert(1)</script>Order\u0000 Delayed\r\n  by Seller  "
        val clean = InputSanitizer.sanitizeSingleLine(dirty, 80)
        assertEquals("alert(1)Order Delayed by Seller", clean)
        assertFalse(clean.contains("<script>"))
        assertFalse(clean.contains("\u0000"))
    }

    @Test
    fun inputSanitizer_preventsFilenameTraversal() {
        val safe = InputSanitizer.sanitizeFilename("../../etc/passwd?bad=1.pdf")
        assertFalse(safe.contains(".."))
        assertFalse(safe.contains("/"))
        assertEquals("passwd_bad_1.pdf", safe)
    }

    @Test
    fun parseRupeesToPaise_usesExactIntegerArithmetic() {
        assertEquals(499950L, InputSanitizer.parseRupeesToPaise("4,999.50").getOrThrow())
        assertEquals(10000L, InputSanitizer.parseRupeesToPaise("₹100").getOrThrow())
        assertTrue(InputSanitizer.parseRupeesToPaise("-50").isFailure)
        assertTrue(InputSanitizer.parseRupeesToPaise("abc").isFailure)
        assertEquals("₹1,24,999.50", CurrencyFormatter.formatInr(12499950L))
    }

    @Test
    fun dateOrderValidation_rejectsComplaintBeforePurchase() {
        assertNotNull(InputSanitizer.validateDateOrder("2026-12-10", "2026-12-05"))
        assertNull(InputSanitizer.validateDateOrder("2026-12-05", "2026-12-10"))
    }

    @Test
    fun evidenceValidator_acceptsValidMagicBytesAndRejectsDisguisedHtmlOrOversized() {
        val pdfBytes = "%PDF-1.7\n1 0 obj\n".toByteArray()
        val pdfRes = EvidenceFileValidator.verifyBytes(pdfBytes)
        assertTrue(pdfRes.isSuccess)
        assertEquals("application/pdf", pdfRes.getOrThrow().detectedMimeType)
        assertEquals(64, pdfRes.getOrThrow().sha256Hex.length)

        val pngHeader = byteArrayOf(
            0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00, 0x00, 0x0D
        )
        assertEquals("image/png", EvidenceFileValidator.verifyBytes(pngHeader).getOrThrow().detectedMimeType)

        val htmlDisguisedAsPdf = "<html><script>evil()</script></html>".toByteArray()
        assertTrue(EvidenceFileValidator.verifyBytes(htmlDisguisedAsPdf).isFailure)

        val oversized = ByteArray(EvidenceFileValidator.MAX_FILE_SIZE_BYTES + 1)
        oversized[0] = 0x25; oversized[1] = 0x50; oversized[2] = 0x44; oversized[3] = 0x46; oversized[4] = 0x2D
        assertTrue(EvidenceFileValidator.verifyBytes(oversized).isFailure)
    }

    @Test
    fun rateLimiter_blocksBurstBeyondThreshold() {
        var fakeTime = 1_000L
        val limiter = SecurityRateLimiter(clock = { fakeTime })
        assertTrue(limiter.checkAndRecord("create", maxRequests = 2, windowMs = 10_000L))
        assertTrue(limiter.checkAndRecord("create", maxRequests = 2, windowMs = 10_000L))
        assertFalse(limiter.checkAndRecord("create", maxRequests = 2, windowMs = 10_000L))
        fakeTime += 11_000L
        assertTrue(limiter.checkAndRecord("create", maxRequests = 2, windowMs = 10_000L))
    }

    @Test
    fun urlSafetyGuard_allowsOnlyOfficialHttpsPortals() {
        assertTrue(UrlSafetyGuard.isSafeOfficialHttpsUrl("https://consumerhelpline.gov.in/"))
        assertTrue(UrlSafetyGuard.isSafeOfficialHttpsUrl("https://edaakhil.nic.in/"))
        assertFalse(UrlSafetyGuard.isSafeOfficialHttpsUrl("http://consumerhelpline.gov.in/"))
        assertFalse(UrlSafetyGuard.isSafeOfficialHttpsUrl("javascript:alert(1)"))
        assertFalse(UrlSafetyGuard.isSafeOfficialHttpsUrl("https://evil.example.com/phish"))
    }

    @Test
    fun complaintDraftGenerator_labelsMissingFieldsAndNeverFabricates() {
        val sampleCase = RefundCase(
            id = "case_1",
            userId = "u1",
            platformName = "ShopBharat",
            productName = "Bluetooth Speaker",
            orderAmountPaise = 299900L,
            issueType = "refund_pending",
            description = "Returned item picked up; refund pending."
        )
        val draft = ComplaintDraftGenerator.generate(sampleCase, emptyList(), emptyList(), "Priya Patel")
        assertTrue(draft.body.contains("FACTUAL CONSUMER COMPLAINT DRAFT"))
        assertTrue(draft.body.contains("₹2,999"))
        assertTrue(draft.missingFields.contains("Order Reference Number"))
        assertTrue(draft.body.contains("[Not provided"))
    }
}
