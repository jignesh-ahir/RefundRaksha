package com.example.domain.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class AppLanguage(val code: String, val nativeLabel: String) {
    ENGLISH("en", "English"),
    HINDI("hi", "हिन्दी (Beta)"),
    GUJARATI("gu", "ગુજરાતી (Beta)");

    companion object {
        fun fromCode(raw: String?): AppLanguage =
            entries.firstOrNull { it.code == raw } ?: ENGLISH
    }
}

enum class CaseIssueType(val key: String, val label: String) {
    REFUND_PENDING("refund_pending", "Refund Pending"),
    DAMAGED_ITEM("damaged_item", "Damaged Item"),
    WRONG_ITEM("wrong_item", "Wrong Item"),
    MISSING_ITEM("missing_item", "Missing Item"),
    CANCELLATION("cancellation", "Cancellation Issue"),
    RETURN_ISSUE("return_issue", "Return Issue"),
    OTHER("other", "Other");

    companion object {
        fun fromKey(raw: String?): CaseIssueType =
            entries.firstOrNull { it.key == raw } ?: OTHER
    }
}

enum class CaseStatus(val key: String, val label: String, val isTerminal: Boolean = false) {
    DRAFT("draft", "Draft"),
    SUBMITTED("submitted", "Submitted"),
    AWAITING_RESPONSE("awaiting_response", "Awaiting Response"),
    FOLLOW_UP_DUE("follow_up_due", "Follow-Up Due"),
    ESCALATION_CONSIDERED("escalation_considered", "Escalation Considered"),
    RESOLVED("resolved", "Resolved"),
    CLOSED("closed", "Closed (Locked)", isTerminal = true);

    companion object {
        fun fromKey(raw: String?): CaseStatus =
            entries.firstOrNull { it.key == raw } ?: DRAFT
    }
}

enum class TimelineEventType(val key: String, val label: String) {
    ORDER_PLACED("order_placed", "Order Placed"),
    ISSUE_REPORTED("issue_reported", "Issue Reported"),
    SELLER_CONTACTED("seller_contacted", "Seller Contacted"),
    TICKET_LOGGED("ticket_logged", "Ticket Logged"),
    EVIDENCE_ADDED("evidence_added", "Evidence Added"),
    ESCALATION("escalation", "Escalation Step"),
    REFUND_RECEIVED("refund_received", "Refund Received"),
    STATUS_CHANGE("status_change", "Status Updated"),
    CORRECTION("correction", "Record Correction"),
    NOTE("note", "Case Note");

    companion object {
        fun fromKey(raw: String?): TimelineEventType =
            entries.firstOrNull { it.key == raw } ?: NOTE
    }
}

enum class ReminderStatus(val key: String, val label: String) {
    PENDING("pending", "Pending"),
    ACKNOWLEDGED("acknowledged", "Done"),
    CANCELLED("cancelled", "Cancelled");

    companion object {
        fun fromKey(raw: String?): ReminderStatus =
            entries.firstOrNull { it.key == raw } ?: PENDING
    }
}

enum class AuditAction(val key: String, val label: String) {
    CASE_CREATED("case_created", "Case Created"),
    CASE_CLOSED("case_closed", "Case Closed"),
    CASE_DELETED("case_deleted", "Case Deleted"),
    EVIDENCE_ADDED("evidence_added", "Evidence Preserved"),
    EVIDENCE_DELETED("evidence_deleted", "Evidence Deleted"),
    PDF_GENERATED("pdf_generated", "Complaint PDF Generated"),
    DATA_EXPORTED("data_exported", "Data Exported"),
    ACCOUNT_DELETION_REQUESTED("account_deletion_requested", "Account Deletion Requested");

    companion object {
        fun fromKey(raw: String?): AuditAction =
            entries.firstOrNull { it.key == raw } ?: CASE_CREATED
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val preferredLanguage: String = "en",
    val privacyConsentAccepted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class PaymentMethod(val key: String, val label: String) {
    UPI("upi", "UPI"),
    CREDIT_CARD("credit_card", "Credit Card"),
    DEBIT_CARD("debit_card", "Debit Card"),
    NET_BANKING("net_banking", "Net Banking"),
    WALLET("wallet", "Wallet"),
    COD("cod", "Cash on Delivery"),
    EMI("emi", "EMI / BNPL"),
    OTHER("other", "Other");

    companion object {
        fun fromKey(raw: String?): PaymentMethod =
            entries.firstOrNull { it.key == raw } ?: UPI
    }
}

enum class DesiredResolution(val key: String, val label: String) {
    FULL_REFUND("full_refund", "Full Refund"),
    PARTIAL_REFUND("partial_refund", "Partial Refund"),
    REPLACEMENT("replacement", "Replacement"),
    CANCELLATION_REFUND("cancellation_refund", "Cancel & Refund"),
    CHARGEBACK("chargeback", "Bank Chargeback"),
    WRITTEN_CLARIFICATION("written_clarification", "Written Status Update");

    companion object {
        fun fromKey(raw: String?): DesiredResolution =
            entries.firstOrNull { it.key == raw } ?: FULL_REFUND
    }
}

enum class PortalCategory(val label: String) {
    ALL("All Routes"),
    SHOPPING("Shopping & Consumer"),
    BANKING("Banking & UPI"),
    CYBER("Cyber Fraud"),
    TRAVEL("Travel & Transport"),
    FINANCE("Insurance & Finance"),
    PUBLIC("Public Services")
}

@Keep
@IgnoreExtraProperties
data class RefundCase(
    @DocumentId val id: String = "",
    val userId: String = "",
    val orderReference: String? = null,
    val platformName: String = "",
    val sellerName: String? = null,
    val productName: String = "",
    val orderAmountPaise: Long = 0L,
    val currency: String = "INR",
    val issueType: String = "refund_pending",
    val description: String = "",
    val complaintReference: String? = null,
    val purchaseDate: String? = null,
    val complaintDate: String? = null,
    val expectedRefundDate: String? = null,
    val complainantName: String? = null,
    val complainantContact: String? = null,
    val complainantCityState: String? = null,
    val paymentMethod: String? = null,
    val transactionReference: String? = null,
    val targetGrievanceRoute: String? = null,
    val desiredResolution: String? = null,
    val status: String = "draft",
    val resolvedAmountPaise: Long? = null,
    val archived: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedIssueType: CaseIssueType get() = CaseIssueType.fromKey(issueType)
    val parsedStatus: CaseStatus get() = CaseStatus.fromKey(status)
    val parsedPaymentMethod: PaymentMethod? get() = paymentMethod?.let { PaymentMethod.fromKey(it) }
    val parsedDesiredResolution: DesiredResolution? get() = desiredResolution?.let { DesiredResolution.fromKey(it) }
    val isLockedClosed: Boolean get() = parsedStatus.isTerminal
}

@Keep
@IgnoreExtraProperties
data class CaseEvent(
    @DocumentId val id: String = "",
    val userId: String = "",
    val caseId: String = "",
    val eventType: String = "note",
    val title: String = "",
    val description: String? = null,
    val eventDate: String = "",
    val dateSource: String = "user_entered",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val parsedEventType: TimelineEventType get() = TimelineEventType.fromKey(eventType)
}

@Keep
@IgnoreExtraProperties
data class EvidenceFile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val caseId: String = "",
    val storagePath: String = "",
    val originalFilename: String = "",
    val detectedMimeType: String = "",
    val fileSizeBytes: Long = 0L,
    val sha256Checksum: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CaseReminder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val caseId: String = "",
    val caseTitle: String = "",
    val dueDateIso: String = "",
    val message: String = "",
    val status: String = "pending",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: ReminderStatus get() = ReminderStatus.fromKey(status)
}

@Keep
@IgnoreExtraProperties
data class ComplaintDocument(
    @DocumentId val id: String = "",
    val userId: String = "",
    val caseId: String = "",
    val templateVersion: String = "v1.0",
    val draftTitle: String = "",
    val draftBody: String = "",
    val localPdfPath: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SecurityAuditLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val action: String = "",
    val resourceId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val parsedAction: AuditAction get() = AuditAction.fromKey(action)
}

enum class SupportCategory(val key: String, val label: String) {
    GENERAL_HELP("general_help", "General Help"),
    GRIEVANCE_GUIDANCE("grievance_guidance", "Raising a Grievance"),
    PRIVACY_DATA("privacy_data", "Privacy & Data"),
    TECHNICAL_ISSUE("technical_issue", "Technical Support"),
    ACCOUNT_HELP("account_help", "Account & Sign-In");

    companion object {
        fun fromKey(raw: String?): SupportCategory =
            entries.firstOrNull { it.key == raw } ?: GENERAL_HELP
    }
}

@Keep
@IgnoreExtraProperties
data class SupportMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val senderRole: String = "user",
    val category: String = "general_help",
    val message: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val parsedCategory: SupportCategory get() = SupportCategory.fromKey(category)
    val isFromUser: Boolean get() = senderRole == "user"
}

data class OfficialGrievanceChannel(
    val id: String,
    val shortName: String,
    val title: String,
    val subtitle: String,
    val category: PortalCategory,
    val helplineNumber: String? = null,
    val whenToUse: String,
    val httpsUrl: String
)

object OfficialGrievanceDirectory {
    val channels: List<OfficialGrievanceChannel> = listOf(
        OfficialGrievanceChannel(
            id = "nch",
            shortName = "NCH (1915)",
            title = "National Consumer Helpline (NCH)",
            subtitle = "Department of Consumer Affairs, Government of India",
            category = PortalCategory.SHOPPING,
            helplineNumber = "1915",
            whenToUse = "First formal consumer grievance step when an e-commerce platform or seller does not resolve a refund, return, or defective product dispute.",
            httpsUrl = "https://consumerhelpline.gov.in/"
        ),
        OfficialGrievanceChannel(
            id = "edaakhil",
            shortName = "e-Daakhil",
            title = "e-Daakhil Consumer Commission Portal",
            subtitle = "National / State / District Consumer Disputes Redressal Commission",
            category = PortalCategory.SHOPPING,
            whenToUse = "When seller support and NCH mediation fail and you choose to file a formal consumer commission complaint online.",
            httpsUrl = "https://edaakhil.nic.in/"
        ),
        OfficialGrievanceChannel(
            id = "rbi_cms",
            shortName = "RBI CMS",
            title = "RBI Complaint Management System (CMS)",
            subtitle = "Reserve Bank of India Integrated Ombudsman",
            category = PortalCategory.BANKING,
            helplineNumber = "14448",
            whenToUse = "For unresolved bank, credit/debit card chargeback, wallet, or payment gateway refund disputes 30 days after contacting your bank.",
            httpsUrl = "https://cms.rbi.org.in/"
        ),
        OfficialGrievanceChannel(
            id = "npci_upi",
            shortName = "NPCI UPI",
            title = "NPCI UPI Dispute Redressal",
            subtitle = "National Payments Corporation of India",
            category = PortalCategory.BANKING,
            whenToUse = "For failed UPI transactions where money was debited from your bank account but not credited or refunded to the merchant.",
            httpsUrl = "https://www.npci.org.in/what-we-do/upi/dispute-redressal-mechanism"
        ),
        OfficialGrievanceChannel(
            id = "cybercrime",
            shortName = "Cybercrime (1930)",
            title = "National Cyber Crime Reporting Portal",
            subtitle = "Ministry of Home Affairs, Government of India",
            category = PortalCategory.CYBER,
            helplineNumber = "1930",
            whenToUse = "Immediately report online payment scams, fake merchant websites, unauthorized transactions, or refund phishing fraud.",
            httpsUrl = "https://cybercrime.gov.in/"
        ),
        OfficialGrievanceChannel(
            id = "pgportal",
            shortName = "CPGRAMS",
            title = "CPGRAMS Public Grievance Portal",
            subtitle = "Centralized Public Grievance Redress & Monitoring System",
            category = PortalCategory.PUBLIC,
            whenToUse = "For grievances related to Central or State Government departments and public-sector undertakings.",
            httpsUrl = "https://pgportal.gov.in/"
        ),
        OfficialGrievanceChannel(
            id = "irdai",
            shortName = "IRDAI Bima Bharosa",
            title = "IRDAI Bima Bharosa Portal",
            subtitle = "Insurance Regulatory and Development Authority of India",
            category = PortalCategory.FINANCE,
            helplineNumber = "155255",
            whenToUse = "For unresolved health, motor, life, or travel insurance refund, cancellation, or claim settlement grievances.",
            httpsUrl = "https://bimabharosa.irdai.gov.in/"
        ),
        OfficialGrievanceChannel(
            id = "sebi_scores",
            shortName = "SEBI SCORES",
            title = "SEBI SCORES Investor Grievance Portal",
            subtitle = "Securities and Exchange Board of India",
            category = PortalCategory.FINANCE,
            helplineNumber = "1800-266-7575",
            whenToUse = "For broker, demat account, mutual fund, or securities-related refund and charge grievances.",
            httpsUrl = "https://scores.sebi.gov.in/"
        ),
        OfficialGrievanceChannel(
            id = "airsewa",
            shortName = "AirSewa",
            title = "AirSewa Aviation Grievance Portal",
            subtitle = "Ministry of Civil Aviation, Government of India",
            category = PortalCategory.TRAVEL,
            whenToUse = "For flight cancellation refunds, airline overcharging, baggage loss, or DGCA passenger-rights complaints.",
            httpsUrl = "https://airsewa.gov.in/"
        ),
        OfficialGrievanceChannel(
            id = "railmadad",
            shortName = "RailMadad (139)",
            title = "RailMadad Grievance Portal",
            subtitle = "Indian Railways / IRCTC",
            category = PortalCategory.TRAVEL,
            helplineNumber = "139",
            whenToUse = "For IRCTC ticket refund delays, TDR claim disputes, or railway service grievances.",
            httpsUrl = "https://railmadad.indianrailways.gov.in/"
        )
    )

    fun labelForRouteId(routeId: String?): String {
        if (routeId.isNullOrBlank() || routeId == "seller_support") return "Seller / Marketplace Grievance Officer"
        return channels.firstOrNull { it.id == routeId }?.title ?: "Seller / Marketplace Grievance Officer"
    }

    fun findById(routeId: String?): OfficialGrievanceChannel? =
        channels.firstOrNull { it.id == routeId }
}
