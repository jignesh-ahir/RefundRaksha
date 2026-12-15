package com.example.domain.model

import com.example.core.security.CurrencyFormatter
import com.example.core.security.EvidenceFileValidator
import com.example.core.security.InputSanitizer

/**
 * Generates an editable, strictly factual complaint draft per RefundRaksha Spec §9.4.
 * Uses ONLY user-entered facts, labels missing fields explicitly, never fabricates promises
 * or legal sections, and includes an evidence integrity index and template version.
 */
object ComplaintDraftGenerator {
    const val TEMPLATE_VERSION = "v1.0"

    data class GeneratedDraft(
        val title: String,
        val body: String,
        val missingFields: List<String>,
        val templateVersion: String = TEMPLATE_VERSION
    )

    fun generate(
        refundCase: RefundCase,
        events: List<CaseEvent>,
        evidence: List<EvidenceFile>,
        consumerName: String
    ): GeneratedDraft {
        val missing = mutableListOf<String>()
        val safeConsumer = refundCase.complainantName?.takeIf { it.isNotBlank() }
            ?: consumerName.ifBlank {
                missing.add("Complainant Full Name")
                "[Not provided — add your full name before submission]"
            }
        val contact = refundCase.complainantContact?.takeIf { it.isNotBlank() } ?: run {
            missing.add("Complainant Email / Phone")
            "[Not provided — add contact email or phone before submission]"
        }
        val cityState = refundCase.complainantCityState?.takeIf { it.isNotBlank() } ?: "[Not provided]"
        val orderRef = refundCase.orderReference?.takeIf { it.isNotBlank() } ?: run {
            missing.add("Order Reference Number")
            "[Not provided — add order ID before submission]"
        }
        val txnRef = refundCase.transactionReference?.takeIf { it.isNotBlank() } ?: "[Not provided]"
        val paymentMode = refundCase.parsedPaymentMethod?.label ?: "[Not specified]"
        val seller = refundCase.sellerName?.takeIf { it.isNotBlank() } ?: run {
            missing.add("Seller Name")
            "[Not provided]"
        }
        val ticketRef = refundCase.complaintReference?.takeIf { it.isNotBlank() } ?: run {
            missing.add("Support / Ticket Reference")
            "[Not provided]"
        }
        val purchaseDate = refundCase.purchaseDate?.takeIf { it.isNotBlank() } ?: run {
            missing.add("Purchase Date")
            "[Not provided]"
        }
        val complaintDate = refundCase.complaintDate?.takeIf { it.isNotBlank() } ?: run {
            missing.add("Initial Complaint Date")
            "[Not provided]"
        }
        val expectedDate = refundCase.expectedRefundDate?.takeIf { it.isNotBlank() } ?: "[Not provided]"
        val targetRouteLabel = OfficialGrievanceDirectory.labelForRouteId(refundCase.targetGrievanceRoute)
        val targetPortalUrl = OfficialGrievanceDirectory.findById(refundCase.targetGrievanceRoute)?.httpsUrl
        val reliefLabel = refundCase.parsedDesiredResolution?.label ?: "Full Refund & Written Status Update"

        val amountFormatted = CurrencyFormatter.formatInr(refundCase.orderAmountPaise)
        val generatedAtUtc = InputSanitizer.currentUtcTimestampLabel()

        val title = InputSanitizer.sanitizeSingleLine(
            "DRAFT: ${refundCase.parsedIssueType.label} - ${refundCase.platformName} (${refundCase.productName})",
            140
        )

        val sb = StringBuilder()
        sb.appendLine("============================================================")
        sb.appendLine("FACTUAL CONSUMER COMPLAINT DRAFT — REVIEW BEFORE SUBMISSION")
        sb.appendLine("Template Version: $TEMPLATE_VERSION | Generated: $generatedAtUtc")
        sb.appendLine("============================================================")
        sb.appendLine()
        sb.appendLine("Target Grievance Route : $targetRouteLabel${targetPortalUrl?.let { " ($it)" } ?: ""}")
        sb.appendLine("To                     : Grievance / Customer Resolution Officer, ${refundCase.platformName}")
        sb.appendLine("Complainant            : $safeConsumer")
        sb.appendLine("Contact (Email/Phone)  : $contact")
        sb.appendLine("City / State           : $cityState")
        sb.appendLine("Subject                : Factual Record & $reliefLabel Request — ${refundCase.productName}")
        sb.appendLine()
        sb.appendLine("1. ORDER & TRANSACTION SUMMARY (USER-ENTERED)")
        sb.appendLine("- Platform / Marketplace : ${refundCase.platformName}")
        sb.appendLine("- Seller Name            : $seller")
        sb.appendLine("- Product / Service      : ${refundCase.productName}")
        sb.appendLine("- Order Reference        : $orderRef")
        sb.appendLine("- Payment Method         : $paymentMode")
        sb.appendLine("- Transaction / UTR Ref  : $txnRef")
        sb.appendLine("- Order Amount           : $amountFormatted (${refundCase.currency})")
        sb.appendLine("- Issue Category         : ${refundCase.parsedIssueType.label}")
        sb.appendLine("- Support Ticket Ref     : $ticketRef")
        sb.appendLine("- Purchase Date          : $purchaseDate")
        sb.appendLine("- First Complaint Date   : $complaintDate")
        sb.appendLine("- Expected Refund Date   : $expectedDate")
        sb.appendLine("- Current Case Status    : ${refundCase.parsedStatus.label} (User-recorded)")
        sb.appendLine()
        sb.appendLine("2. FACTUAL STATEMENT OF ISSUE")
        sb.appendLine(refundCase.description)
        sb.appendLine()
        sb.appendLine("3. CHRONOLOGICAL TIMELINE OF RECORDED EVENTS")
        if (events.isEmpty()) {
            sb.appendLine("- [No timeline entries recorded yet]")
        } else {
            events.sortedBy { it.eventDate }.forEachIndexed { idx, ev ->
                val srcLabel = if (ev.dateSource == "system_recorded") "System" else "User-entered"
                sb.appendLine("${idx + 1}. [${ev.eventDate} | $srcLabel] ${ev.parsedEventType.label}: ${ev.title}")
                if (!ev.description.isNullOrBlank()) {
                    sb.appendLine("   Details: ${ev.description}")
                }
            }
        }
        sb.appendLine()
        sb.appendLine("4. SUPPORTING EVIDENCE INDEX (PRIVATE VAULT)")
        if (evidence.isEmpty()) {
            sb.appendLine("- [No supporting files attached yet]")
        } else {
            evidence.forEachIndexed { idx, file ->
                val sizeStr = EvidenceFileValidator.formatFileSize(file.fileSizeBytes)
                sb.appendLine("${idx + 1}. ${file.originalFilename} (${file.detectedMimeType}, $sizeStr)")
                sb.appendLine("   SHA-256: ${file.sha256Checksum.take(16)}...${file.sha256Checksum.takeLast(8)}")
            }
        }
        sb.appendLine()
        sb.appendLine("5. REQUESTED RESOLUTION")
        sb.appendLine("Requested Relief: $reliefLabel ($amountFormatted).")
        sb.appendLine("Based on the factual records above, I request a clear written status update and resolution in accordance with applicable platform policies and consumer protection norms.")
        sb.appendLine()
        sb.appendLine("------------------------------------------------------------")
        sb.appendLine("NOTICE: Prepared by the consumer using RefundRaksha, an independent personal record-keeping tool. This document is a user-edited factual draft and not legal advice. Submit independently via the official seller or grievance portal.")

        return GeneratedDraft(
            title = title,
            body = sb.toString().take(8000),
            missingFields = missing,
            templateVersion = TEMPLATE_VERSION
        )
    }
}
