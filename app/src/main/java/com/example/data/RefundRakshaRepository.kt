package com.example.data

import android.content.Context
import android.net.Uri
import com.example.R
import com.example.core.security.InputSanitizer
import com.example.core.security.OperationType
import com.example.core.security.SecurityRateLimiter
import com.example.core.security.handleFirestoreError
import com.example.domain.model.AuditAction
import com.example.domain.model.CaseEvent
import com.example.domain.model.CaseIssueType
import com.example.domain.model.CaseReminder
import com.example.domain.model.CaseStatus
import com.example.domain.model.ComplaintDocument
import com.example.domain.model.ComplaintPdfExporter
import com.example.domain.model.DesiredResolution
import com.example.domain.model.EvidenceFile
import com.example.domain.model.OfficialGrievanceDirectory
import com.example.domain.model.PaymentMethod
import com.example.domain.model.RefundCase
import com.example.domain.model.ReminderStatus
import com.example.domain.model.SecurityAuditLog
import com.example.domain.model.SupportCategory
import com.example.domain.model.SupportMessage
import com.example.domain.model.TimelineEventType
import com.example.domain.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

data class CaseInput(
    val platformName: String,
    val sellerName: String?,
    val productName: String,
    val orderReference: String?,
    val amountInputRupees: String,
    val issueType: CaseIssueType,
    val description: String,
    val complaintReference: String?,
    val purchaseDate: String?,
    val complaintDate: String?,
    val expectedRefundDate: String?,
    val complainantName: String? = null,
    val complainantContact: String? = null,
    val complainantCityState: String? = null,
    val paymentMethod: PaymentMethod? = null,
    val transactionReference: String? = null,
    val targetGrievanceRoute: String? = null,
    val desiredResolution: DesiredResolution? = null
)

class RefundRakshaRepository(
    private val db: FirebaseFirestore,
    private val vaultStorage: PrivateVaultStorage,
    private val appContext: Context,
    private val auth: FirebaseAuth = Firebase.auth,
    private val rateLimiter: SecurityRateLimiter = SecurityRateLimiter()
) {
    // CRITICAL: Always initialize Firestore with R.string.firestore_database_id (never parameterless getInstance)
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        vaultStorage = PrivateVaultStorage(context.applicationContext),
        appContext = context.applicationContext
    )

    private fun requireUserId(expectedUid: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before accessing your records.")
        require(uid.isNotBlank()) { "Authenticated user ID is blank." }
        if (expectedUid != null) {
            check(uid == expectedUid) { "Active account changed; cross-account operation blocked." }
        }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)
    private fun casesCol(uid: String) = userDoc(uid).collection("cases")
    private fun eventsCol(uid: String, caseId: String) = casesCol(uid).document(caseId).collection("events")
    private fun evidenceCol(uid: String, caseId: String) = casesCol(uid).document(caseId).collection("evidence")
    private fun remindersCol(uid: String) = userDoc(uid).collection("reminders")
    private fun documentsCol(uid: String) = userDoc(uid).collection("documents")
    private fun auditLogsCol(uid: String) = userDoc(uid).collection("auditLogs")
    private fun supportMessagesCol(uid: String) = userDoc(uid).collection("supportMessages")

    // --- Real-time Observers ---

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snap ->
                    if (snap.exists()) snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    else null
                }
                .catch { error -> logFlowErrorAndRethrow(error, OperationType.GET, path, uid) }
        )
    }

    fun observeCases(userId: String): Flow<List<RefundCase>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/cases"
        emitAll(
            casesCol(uid).snapshots()
                .map { snap ->
                    snap.toObjects(RefundCase::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> logFlowErrorAndRethrow(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeCaseEvents(userId: String, caseId: String): Flow<List<CaseEvent>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/cases/$caseId/events"
        emitAll(
            eventsCol(uid, caseId).snapshots()
                .map { snap ->
                    snap.toObjects(CaseEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<CaseEvent> { it.eventDate }
                                .thenByDescending { it.createdAt?.seconds ?: 0L }
                        )
                }
                .catch { error -> logFlowErrorAndRethrow(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeCaseEvidence(userId: String, caseId: String): Flow<List<EvidenceFile>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/cases/$caseId/evidence"
        emitAll(
            evidenceCol(uid, caseId).snapshots()
                .map { snap ->
                    snap.toObjects(EvidenceFile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> logFlowErrorAndRethrow(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeReminders(userId: String): Flow<List<CaseReminder>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/reminders"
        emitAll(
            remindersCol(uid).snapshots()
                .map { snap ->
                    snap.toObjects(CaseReminder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.dueDateIso }
                }
                .catch { error -> logFlowErrorAndRethrow(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeDocuments(userId: String): Flow<List<ComplaintDocument>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/documents"
        emitAll(
            documentsCol(uid).snapshots()
                .map { snap ->
                    snap.toObjects(ComplaintDocument::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error -> logFlowErrorAndRethrow(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeAuditLogs(userId: String): Flow<List<SecurityAuditLog>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/auditLogs"
        emitAll(
            auditLogsCol(uid).snapshots()
                .map { snap ->
                    snap.toObjects(SecurityAuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                        .take(25)
                }
                .catch { error -> logFlowErrorAndRethrow(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeSupportMessages(userId: String): Flow<List<SupportMessage>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/supportMessages"
        emitAll(
            supportMessagesCol(uid).snapshots()
                .map { snap ->
                    snap.toObjects(SupportMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error -> logFlowErrorAndRethrow(error, OperationType.LIST, path, uid) }
        )
    }

    suspend fun sendSupportMessage(
        userId: String,
        category: SupportCategory,
        userText: String,
        guidedReply: String
    ): Result<Unit> {
        var path = "users/$userId/supportMessages"
        return try {
            val uid = requireUserId(userId)
            check(rateLimiter.checkAndRecord("support_chat_$uid", maxRequests = 12, windowMs = 60_000L)) {
                "Please wait a few seconds before sending another support message."
            }
            val safeMsg = InputSanitizer.sanitizeMultiLine(userText, 1000)
            require(safeMsg.isNotBlank()) { "Please enter your support question." }
            val safeReply = InputSanitizer.sanitizeMultiLine(guidedReply, 1000)
                .ifBlank { "Your support inquiry has been logged safely under your account." }

            val userMsgRef = supportMessagesCol(uid).document()
            path = userMsgRef.path
            userMsgRef.set(
                mapOf(
                    "userId" to uid,
                    "senderRole" to "user",
                    "category" to category.key,
                    "message" to safeMsg,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val replyRef = supportMessagesCol(uid).document()
            path = replyRef.path
            replyRef.set(
                mapOf(
                    "userId" to uid,
                    "senderRole" to "support_guide",
                    "category" to category.key,
                    "message" to safeReply,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Profile Operations ---

    suspend fun ensureUserProfile(userId: String, defaultDisplayName: String): Result<Unit> {
        var path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val ref = userDoc(uid)
            path = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) {
                val safeName = InputSanitizer.sanitizeSingleLine(
                    defaultDisplayName.ifBlank { "RefundRaksha User" },
                    80
                ).ifBlank { "RefundRaksha User" }
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "preferredLanguage" to "en",
                    "privacyConsentAccepted" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfilePreferences(
        userId: String,
        displayName: String,
        languageCode: String
    ): Result<Unit> {
        var path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val safeName = InputSanitizer.sanitizeSingleLine(displayName, 80)
            require(safeName.isNotBlank()) { "Display name cannot be empty." }
            require(languageCode in setOf("en", "hi", "gu")) { "Unsupported language." }
            val ref = userDoc(uid)
            path = ref.path
            ref.update(
                mapOf(
                    "displayName" to safeName,
                    "preferredLanguage" to languageCode,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Case CRUD Operations ---

    suspend fun createCase(userId: String, input: CaseInput): Result<String> {
        var path = "users/$userId/cases"
        return try {
            val uid = requireUserId(userId)
            check(rateLimiter.checkAndRecord("create_case_$uid", maxRequests = 10, windowMs = 60_000L)) {
                "Too many cases created in a short time. Please wait a moment."
            }
            val validated = validateCaseInput(input).getOrElse { return Result.failure(it) }
            val docRef = casesCol(uid).document()
            path = docRef.path

            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "orderReference" to validated.orderReference,
                "platformName" to validated.platformName,
                "sellerName" to validated.sellerName,
                "productName" to validated.productName,
                "orderAmountPaise" to validated.orderAmountPaise,
                "currency" to "INR",
                "issueType" to validated.issueType.key,
                "description" to validated.description,
                "complaintReference" to validated.complaintReference,
                "purchaseDate" to validated.purchaseDate,
                "complaintDate" to validated.complaintDate,
                "expectedRefundDate" to validated.expectedRefundDate,
                "complainantName" to validated.complainantName,
                "complainantContact" to validated.complainantContact,
                "complainantCityState" to validated.complainantCityState,
                "paymentMethod" to validated.paymentMethod?.key,
                "transactionReference" to validated.transactionReference,
                "targetGrievanceRoute" to validated.targetGrievanceRoute,
                "desiredResolution" to validated.desiredResolution?.key,
                "status" to CaseStatus.DRAFT.key,
                "archived" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()

            // Initial append-only timeline entry
            addCaseEventInternal(
                uid = uid,
                caseId = docRef.id,
                eventType = TimelineEventType.ISSUE_REPORTED,
                title = "Case created for ${validated.productName}",
                description = "Recorded on ${validated.platformName} (${validated.issueType.label}) • Route: ${OfficialGrievanceDirectory.labelForRouteId(validated.targetGrievanceRoute)}.",
                eventDate = validated.complaintDate ?: InputSanitizer.todayIsoDate(),
                dateSource = "system_recorded"
            )
            recordAuditLog(uid, AuditAction.CASE_CREATED, docRef.id)
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCaseDetails(userId: String, caseId: String, input: CaseInput): Result<Unit> {
        var path = "users/$userId/cases/$caseId"
        return try {
            val uid = requireUserId(userId)
            require(InputSanitizer.isValidFirestoreId(caseId)) { "Invalid case ID." }
            val validated = validateCaseInput(input).getOrElse { return Result.failure(it) }
            val docRef = casesCol(uid).document(caseId)
            path = docRef.path

            val updates = mapOf<String, Any?>(
                "orderReference" to validated.orderReference,
                "platformName" to validated.platformName,
                "sellerName" to validated.sellerName,
                "productName" to validated.productName,
                "orderAmountPaise" to validated.orderAmountPaise,
                "issueType" to validated.issueType.key,
                "description" to validated.description,
                "complaintReference" to validated.complaintReference,
                "purchaseDate" to validated.purchaseDate,
                "complaintDate" to validated.complaintDate,
                "expectedRefundDate" to validated.expectedRefundDate,
                "complainantName" to validated.complainantName,
                "complainantContact" to validated.complainantContact,
                "complainantCityState" to validated.complainantCityState,
                "paymentMethod" to validated.paymentMethod?.key,
                "transactionReference" to validated.transactionReference,
                "targetGrievanceRoute" to validated.targetGrievanceRoute,
                "desiredResolution" to validated.desiredResolution?.key,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCaseStatus(
        userId: String,
        caseId: String,
        newStatus: CaseStatus,
        resolvedAmountRupees: String? = null
    ): Result<Unit> {
        var path = "users/$userId/cases/$caseId"
        return try {
            val uid = requireUserId(userId)
            require(InputSanitizer.isValidFirestoreId(caseId)) { "Invalid case ID." }
            val resolvedPaise: Long? = if (!resolvedAmountRupees.isNullOrBlank()) {
                InputSanitizer.parseRupeesToPaise(resolvedAmountRupees)
                    .getOrElse { return Result.failure(it) }
            } else null

            val docRef = casesCol(uid).document(caseId)
            path = docRef.path
            val updates = mutableMapOf<String, Any>(
                "status" to newStatus.key,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (resolvedPaise != null) {
                updates["resolvedAmountPaise"] = resolvedPaise
            }
            docRef.update(updates).await()

            addCaseEventInternal(
                uid = uid,
                caseId = caseId,
                eventType = if (newStatus == CaseStatus.RESOLVED) TimelineEventType.REFUND_RECEIVED else TimelineEventType.STATUS_CHANGE,
                title = "Status updated to ${newStatus.label}",
                description = resolvedPaise?.let { "Recorded resolved amount: ₹${it / 100}.${(it % 100).toString().padStart(2, '0')}" },
                eventDate = InputSanitizer.todayIsoDate(),
                dateSource = "system_recorded"
            )
            if (newStatus == CaseStatus.CLOSED) {
                recordAuditLog(uid, AuditAction.CASE_CLOSED, caseId)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleArchiveCase(userId: String, caseId: String, archived: Boolean): Result<Unit> {
        var path = "users/$userId/cases/$caseId"
        return try {
            val uid = requireUserId(userId)
            require(InputSanitizer.isValidFirestoreId(caseId)) { "Invalid case ID." }
            val docRef = casesCol(uid).document(caseId)
            path = docRef.path
            docRef.update(
                mapOf("archived" to archived, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCaseWithSubresources(userId: String, caseId: String): Result<Unit> {
        var path = "users/$userId/cases/$caseId"
        return try {
            val uid = requireUserId(userId)
            require(InputSanitizer.isValidFirestoreId(caseId)) { "Invalid case ID." }

            // Delete subcollections (events, evidence) and linked reminders & documents first
            val evDocs = eventsCol(uid, caseId).get().await()
            for (d in evDocs.documents) d.reference.delete().await()

            val fileDocs = evidenceCol(uid, caseId).get().await()
            for (d in fileDocs.documents) d.reference.delete().await()

            val linkedReminders = remindersCol(uid).whereEqualTo("caseId", caseId).get().await()
            for (d in linkedReminders.documents) d.reference.delete().await()

            val linkedDocs = documentsCol(uid).whereEqualTo("caseId", caseId).get().await()
            for (d in linkedDocs.documents) d.reference.delete().await()

            casesCol(uid).document(caseId).delete().await()
            vaultStorage.deleteCaseVault(uid, caseId)
            recordAuditLog(uid, AuditAction.CASE_DELETED, caseId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Append-only Timeline Events ---

    suspend fun addTimelineEvent(
        userId: String,
        caseId: String,
        eventType: TimelineEventType,
        title: String,
        description: String?,
        eventDate: String
    ): Result<Unit> {
        var path = "users/$userId/cases/$caseId/events"
        return try {
            val uid = requireUserId(userId)
            require(InputSanitizer.isValidFirestoreId(caseId)) { "Invalid case ID." }
            check(rateLimiter.checkAndRecord("add_event_$uid", maxRequests = 20, windowMs = 60_000L)) {
                "Rate limit reached. Please wait a few seconds before adding more events."
            }
            val safeTitle = InputSanitizer.sanitizeSingleLine(title, 120)
            require(safeTitle.isNotBlank()) { "Event title is required." }
            val safeDesc = InputSanitizer.sanitizeOptionalSingleLine(description, 1000)
            require(InputSanitizer.isValidIsoDate(eventDate.trim())) { "Event date must use YYYY-MM-DD format." }

            addCaseEventInternal(
                uid = uid,
                caseId = caseId,
                eventType = eventType,
                title = safeTitle,
                description = safeDesc,
                eventDate = eventDate.trim(),
                dateSource = "user_entered"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private suspend fun addCaseEventInternal(
        uid: String,
        caseId: String,
        eventType: TimelineEventType,
        title: String,
        description: String?,
        eventDate: String,
        dateSource: String
    ) {
        val ref = eventsCol(uid, caseId).document()
        val payload = mapOf<String, Any?>(
            "userId" to uid,
            "caseId" to caseId,
            "eventType" to eventType.key,
            "title" to title.take(120),
            "description" to description?.take(1000),
            "eventDate" to eventDate,
            "dateSource" to dateSource,
            "createdAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }
        ref.set(payload).await()
    }

    // --- Private Evidence Vault Operations ---

    suspend fun attachEvidenceFile(userId: String, caseId: String, sourceUri: Uri): Result<EvidenceFile> {
        var path = "users/$userId/cases/$caseId/evidence"
        var storedPathToRollback: String? = null
        return try {
            val uid = requireUserId(userId)
            require(InputSanitizer.isValidFirestoreId(caseId)) { "Invalid case ID." }
            check(rateLimiter.checkAndRecord("upload_ev_$uid", maxRequests = 12, windowMs = 60_000L)) {
                "Upload rate limit reached. Please wait a moment."
            }

            val stored = vaultStorage.ingestFromContentUri(uid, caseId, sourceUri)
                .getOrElse { return Result.failure(it) }
            storedPathToRollback = stored.storagePath

            val docRef = evidenceCol(uid, caseId).document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "caseId" to caseId,
                "storagePath" to stored.storagePath,
                "originalFilename" to stored.originalFilename,
                "detectedMimeType" to stored.detectedMimeType,
                "fileSizeBytes" to stored.fileSizeBytes,
                "sha256Checksum" to stored.sha256Checksum,
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()

            addCaseEventInternal(
                uid = uid,
                caseId = caseId,
                eventType = TimelineEventType.EVIDENCE_ADDED,
                title = "Evidence verified: ${stored.originalFilename}",
                description = "SHA-256: ${stored.sha256Checksum.take(16)}...",
                eventDate = InputSanitizer.todayIsoDate(),
                dateSource = "system_recorded"
            )
            recordAuditLog(uid, AuditAction.EVIDENCE_ADDED, docRef.id)

            Result.success(
                EvidenceFile(
                    id = docRef.id,
                    userId = uid,
                    caseId = caseId,
                    storagePath = stored.storagePath,
                    originalFilename = stored.originalFilename,
                    detectedMimeType = stored.detectedMimeType,
                    fileSizeBytes = stored.fileSizeBytes,
                    sha256Checksum = stored.sha256Checksum
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Rollback local file so failed Firestore writes never leave inconsistent vault files
            storedPathToRollback?.let { vaultStorage.deleteSingleFile(userId, it) }
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteEvidenceFile(userId: String, evidence: EvidenceFile): Result<Unit> {
        var path = "users/$userId/cases/${evidence.caseId}/evidence/${evidence.id}"
        return try {
            val uid = requireUserId(userId)
            require(InputSanitizer.isValidFirestoreId(evidence.caseId)) { "Invalid case ID." }
            require(InputSanitizer.isValidFirestoreId(evidence.id)) { "Invalid evidence ID." }
            evidenceCol(uid, evidence.caseId).document(evidence.id).delete().await()
            vaultStorage.deleteSingleFile(uid, evidence.storagePath)
            recordAuditLog(uid, AuditAction.EVIDENCE_DELETED, evidence.id)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun getAuthorizedEvidencePreviewUri(userId: String, storagePath: String): Result<Uri> {
        val uid = requireUserId(userId)
        return vaultStorage.createAuthorizedPreviewUri(uid, storagePath)
    }

    // --- Follow-Up Reminders ---

    suspend fun createReminder(
        userId: String,
        caseId: String,
        caseTitle: String,
        dueDateIso: String,
        message: String
    ): Result<Unit> {
        var path = "users/$userId/reminders"
        return try {
            val uid = requireUserId(userId)
            require(InputSanitizer.isValidFirestoreId(caseId)) { "Select a valid case." }
            require(InputSanitizer.isValidIsoDate(dueDateIso.trim())) { "Due date must be YYYY-MM-DD." }
            val safeTitle = InputSanitizer.sanitizeSingleLine(caseTitle, 140)
            val safeMessage = InputSanitizer.sanitizeSingleLine(message, 240)
            require(safeTitle.isNotBlank() && safeMessage.isNotBlank()) { "Reminder message is required." }

            val docRef = remindersCol(uid).document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "caseId" to caseId,
                    "caseTitle" to safeTitle,
                    "dueDateIso" to dueDateIso.trim(),
                    "message" to safeMessage,
                    "status" to ReminderStatus.PENDING.key,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateReminderStatus(
        userId: String,
        reminderId: String,
        newStatus: ReminderStatus
    ): Result<Unit> {
        var path = "users/$userId/reminders/$reminderId"
        return try {
            val uid = requireUserId(userId)
            require(InputSanitizer.isValidFirestoreId(reminderId)) { "Invalid reminder ID." }
            remindersCol(uid).document(reminderId).update(
                mapOf(
                    "status" to newStatus.key,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteReminder(userId: String, reminderId: String): Result<Unit> {
        var path = "users/$userId/reminders/$reminderId"
        return try {
            val uid = requireUserId(userId)
            require(InputSanitizer.isValidFirestoreId(reminderId)) { "Invalid reminder ID." }
            remindersCol(uid).document(reminderId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Complaint Drafts & PDF Export ---

    suspend fun saveComplaintDraftAndExportPdf(
        userId: String,
        caseId: String,
        existingDocId: String?,
        draftTitle: String,
        draftBody: String,
        templateVersion: String
    ): Result<Uri> {
        var path = "users/$userId/documents"
        return try {
            val uid = requireUserId(userId)
            require(InputSanitizer.isValidFirestoreId(caseId)) { "Invalid case ID." }
            check(rateLimiter.checkAndRecord("pdf_export_$uid", maxRequests = 10, windowMs = 60_000L)) {
                "Please wait a few seconds before generating another PDF."
            }
            val safeTitle = InputSanitizer.sanitizeSingleLine(draftTitle, 140)
            val safeBody = InputSanitizer.sanitizeMultiLine(draftBody, 8000)
            require(safeTitle.isNotBlank() && safeBody.isNotBlank()) {
                "Complaint draft title and body cannot be empty."
            }

            val exported = ComplaintPdfExporter.exportDraftToPdf(
                context = appContext,
                userId = uid,
                caseId = caseId,
                draftTitle = safeTitle,
                draftBody = safeBody,
                templateVersion = templateVersion
            ).getOrElse { return Result.failure(it) }

            val docRef = if (!existingDocId.isNullOrBlank() && InputSanitizer.isValidFirestoreId(existingDocId)) {
                documentsCol(uid).document(existingDocId)
            } else {
                documentsCol(uid).document()
            }
            path = docRef.path

            if (!existingDocId.isNullOrBlank()) {
                docRef.update(
                    mapOf(
                        "draftTitle" to safeTitle,
                        "draftBody" to safeBody,
                        "localPdfPath" to exported.relativePath,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "caseId" to caseId,
                        "templateVersion" to templateVersion.take(24),
                        "draftTitle" to safeTitle,
                        "draftBody" to safeBody,
                        "localPdfPath" to exported.relativePath,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            recordAuditLog(uid, AuditAction.PDF_GENERATED, docRef.id)
            Result.success(exported.contentUri)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Privacy Rights: Data Portability Export & Full Account Erasure ---

    suspend fun exportAllUserDataJson(userId: String): Result<Uri> {
        var path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val root = JSONObject().apply {
                put("product", "RefundRaksha")
                put("exportedAtUtc", InputSanitizer.currentUtcTimestampLabel())
                put("userId", uid)
            }
            val profileSnap = userDoc(uid).get().await()
            root.put("profile", JSONObject(profileSnap.data ?: emptyMap<String, Any>()))

            val casesArr = JSONArray()
            val caseSnaps = casesCol(uid).get().await()
            for (c in caseSnaps.documents) {
                val cJson = JSONObject(c.data ?: emptyMap<String, Any>()).apply { put("id", c.id) }
                val evArr = JSONArray()
                eventsCol(uid, c.id).get().await().documents.forEach { ev ->
                    evArr.put(JSONObject(ev.data ?: emptyMap<String, Any>()).apply { put("id", ev.id) })
                }
                val fileArr = JSONArray()
                evidenceCol(uid, c.id).get().await().documents.forEach { f ->
                    fileArr.put(JSONObject(f.data ?: emptyMap<String, Any>()).apply { put("id", f.id) })
                }
                cJson.put("events", evArr)
                cJson.put("evidenceMetadata", fileArr)
                casesArr.put(cJson)
            }
            root.put("cases", casesArr)

            val remArr = JSONArray()
            remindersCol(uid).get().await().documents.forEach { r ->
                remArr.put(JSONObject(r.data ?: emptyMap<String, Any>()).apply { put("id", r.id) })
            }
            root.put("reminders", remArr)

            val docArr = JSONArray()
            documentsCol(uid).get().await().documents.forEach { d ->
                docArr.put(JSONObject(d.data ?: emptyMap<String, Any>()).apply { put("id", d.id) })
            }
            root.put("complaintDrafts", docArr)

            val supportArr = JSONArray()
            supportMessagesCol(uid).get().await().documents.forEach { m ->
                supportArr.put(JSONObject(m.data ?: emptyMap<String, Any>()).apply { put("id", m.id) })
            }
            root.put("supportMessages", supportArr)

            recordAuditLog(uid, AuditAction.DATA_EXPORTED, uid)
            vaultStorage.writeJsonDataExport(uid, root.toString(2))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    /**
     * Full end-to-end erasure of user-owned Firestore documents, subcollections, and local private vault files.
     */
    suspend fun eraseAllUserData(userId: String): Result<Unit> {
        var path = "users/$userId"
        return try {
            val uid = requireUserId(userId)

            val caseSnaps = casesCol(uid).get().await()
            for (c in caseSnaps.documents) {
                eventsCol(uid, c.id).get().await().documents.forEach { it.reference.delete().await() }
                evidenceCol(uid, c.id).get().await().documents.forEach { it.reference.delete().await() }
                c.reference.delete().await()
            }
            remindersCol(uid).get().await().documents.forEach { it.reference.delete().await() }
            documentsCol(uid).get().await().documents.forEach { it.reference.delete().await() }
            auditLogsCol(uid).get().await().documents.forEach { it.reference.delete().await() }
            supportMessagesCol(uid).get().await().documents.forEach { it.reference.delete().await() }
            userDoc(uid).delete().await()

            vaultStorage.wipeAllUserFiles(uid)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private suspend fun recordAuditLog(uid: String, action: AuditAction, resourceId: String) {
        try {
            val docRef = auditLogsCol(uid).document()
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "action" to action.key,
                    "resourceId" to resourceId.take(128),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
            // Non-blocking redacted audit logging
        }
    }

    private data class ValidatedCaseInput(
        val platformName: String,
        val sellerName: String?,
        val productName: String,
        val orderReference: String?,
        val orderAmountPaise: Long,
        val issueType: CaseIssueType,
        val description: String,
        val complaintReference: String?,
        val purchaseDate: String?,
        val complaintDate: String?,
        val expectedRefundDate: String?,
        val complainantName: String?,
        val complainantContact: String?,
        val complainantCityState: String?,
        val paymentMethod: PaymentMethod?,
        val transactionReference: String?,
        val targetGrievanceRoute: String?,
        val desiredResolution: DesiredResolution?
    )

    private val allowedRoutes = setOf(
        "seller_support", "nch", "edaakhil", "rbi_cms", "npci_upi",
        "cybercrime", "pgportal", "irdai", "sebi_scores", "airsewa", "railmadad"
    )

    private fun validateCaseInput(input: CaseInput): Result<ValidatedCaseInput> {
        val platform = InputSanitizer.sanitizeSingleLine(input.platformName, 80)
        if (platform.isBlank()) return Result.failure(IllegalArgumentException("Platform or marketplace name is required."))
        val product = InputSanitizer.sanitizeSingleLine(input.productName, 120)
        if (product.isBlank()) return Result.failure(IllegalArgumentException("Product or service name is required."))
        val desc = InputSanitizer.sanitizeMultiLine(input.description, 2000)
        if (desc.isBlank()) return Result.failure(IllegalArgumentException("Factual issue description is required."))

        val amountPaise = InputSanitizer.parseRupeesToPaise(input.amountInputRupees)
            .getOrElse { return Result.failure(it) }
        val pDate = InputSanitizer.sanitizeOptionalIsoDate(input.purchaseDate)
            .getOrElse { return Result.failure(IllegalArgumentException("Purchase date: ${it.message}")) }
        val cDate = InputSanitizer.sanitizeOptionalIsoDate(input.complaintDate)
            .getOrElse { return Result.failure(IllegalArgumentException("Complaint date: ${it.message}")) }
        val eDate = InputSanitizer.sanitizeOptionalIsoDate(input.expectedRefundDate)
            .getOrElse { return Result.failure(IllegalArgumentException("Expected refund date: ${it.message}")) }

        InputSanitizer.validateDateOrder(pDate, cDate)?.let {
            return Result.failure(IllegalArgumentException(it))
        }

        val safeRoute = input.targetGrievanceRoute?.trim()?.takeIf { it in allowedRoutes }

        return Result.success(
            ValidatedCaseInput(
                platformName = platform,
                sellerName = InputSanitizer.sanitizeOptionalSingleLine(input.sellerName, 100),
                productName = product,
                orderReference = InputSanitizer.sanitizeOptionalSingleLine(input.orderReference, 80),
                orderAmountPaise = amountPaise,
                issueType = input.issueType,
                description = desc,
                complaintReference = InputSanitizer.sanitizeOptionalSingleLine(input.complaintReference, 100),
                purchaseDate = pDate,
                complaintDate = cDate,
                expectedRefundDate = eDate,
                complainantName = InputSanitizer.sanitizeOptionalSingleLine(input.complainantName, 80),
                complainantContact = InputSanitizer.sanitizeOptionalSingleLine(input.complainantContact, 100),
                complainantCityState = InputSanitizer.sanitizeOptionalSingleLine(input.complainantCityState, 80),
                paymentMethod = input.paymentMethod,
                transactionReference = InputSanitizer.sanitizeOptionalSingleLine(input.transactionReference, 80),
                targetGrievanceRoute = safeRoute,
                desiredResolution = input.desiredResolution
            )
        )
    }

    private fun logFlowErrorAndRethrow(
        error: Throwable,
        operationType: OperationType,
        path: String,
        uid: String
    ): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }
}
