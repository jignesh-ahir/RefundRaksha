package com.example.ui

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.security.toSafeUserErrorMessage
import com.example.data.CaseInput
import com.example.data.RefundRakshaRepository
import com.example.domain.model.CaseEvent
import com.example.domain.model.CaseReminder
import com.example.domain.model.CaseStatus
import com.example.domain.model.ComplaintDocument
import com.example.domain.model.EvidenceFile
import com.example.domain.model.RefundCase
import com.example.domain.model.ReminderStatus
import com.example.domain.model.SecurityAuditLog
import com.example.domain.model.SupportCategory
import com.example.domain.model.SupportMessage
import com.example.domain.model.TimelineEventType
import com.example.domain.model.UiState
import com.example.domain.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiOneShotEvent {
    data class Snackbar(val message: String, val isError: Boolean = false) : UiOneShotEvent
    data class OpenPdfUri(val uri: Uri, val title: String) : UiOneShotEvent
    data class OpenEvidenceUri(val uri: Uri, val mimeType: String) : UiOneShotEvent
    data class ShareJsonExportUri(val uri: Uri) : UiOneShotEvent
    data object AccountErasedSignOut : UiOneShotEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class RefundRakshaViewModel(
    private val repository: RefundRakshaRepository,
    val currentUserId: String,
    initialDisplayName: String
) : ViewModel() {

    private val _selectedCaseId = MutableStateFlow<String?>(null)
    val selectedCaseId: StateFlow<String?> = _selectedCaseId.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _events = MutableSharedFlow<UiOneShotEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UiOneShotEvent> = _events.asSharedFlow()

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeProfile(currentUserId)
            .toUiStateFlow("Failed to load profile preferences.")

    val casesState: StateFlow<UiState<List<RefundCase>>> =
        repository.observeCases(currentUserId)
            .toUiStateFlow("Failed to load your refund cases.")

    val remindersState: StateFlow<UiState<List<CaseReminder>>> =
        repository.observeReminders(currentUserId)
            .toUiStateFlow("Failed to load your follow-up reminders.")

    val documentsState: StateFlow<UiState<List<ComplaintDocument>>> =
        repository.observeDocuments(currentUserId)
            .toUiStateFlow("Failed to load complaint drafts.")

    val auditLogsState: StateFlow<UiState<List<SecurityAuditLog>>> =
        repository.observeAuditLogs(currentUserId)
            .toUiStateFlow("Failed to load activity audit log.")

    val supportMessagesState: StateFlow<UiState<List<SupportMessage>>> =
        repository.observeSupportMessages(currentUserId)
            .toUiStateFlow("Failed to load support chat history.")

    val selectedCaseEventsState: StateFlow<UiState<List<CaseEvent>>> =
        _selectedCaseId.flatMapLatest { caseId ->
            if (caseId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeCaseEvents(currentUserId, caseId)
        }.toUiStateFlow("Failed to load case timeline.")

    val selectedCaseEvidenceState: StateFlow<UiState<List<EvidenceFile>>> =
        _selectedCaseId.flatMapLatest { caseId ->
            if (caseId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeCaseEvidence(currentUserId, caseId)
        }.toUiStateFlow("Failed to load private evidence list.")

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUserId, initialDisplayName)
        }
    }

    fun selectCase(caseId: String?) {
        _selectedCaseId.value = caseId
    }

    fun createCase(input: CaseInput, onSuccess: (String) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createCase(currentUserId, input)
            _isBusy.value = false
            result.onSuccess { newId ->
                _events.tryEmit(UiOneShotEvent.Snackbar("Refund case saved securely."))
                onSuccess(newId)
            }.onFailure { err ->
                _events.tryEmit(
                    UiOneShotEvent.Snackbar(
                        toSafeUserErrorMessage(err, "Could not create case."),
                        isError = true
                    )
                )
            }
        }
    }

    fun updateCaseDetails(caseId: String, input: CaseInput, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateCaseDetails(currentUserId, caseId, input)
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit(UiOneShotEvent.Snackbar("Case details updated."))
                onSuccess()
            }.onFailure { err ->
                _events.tryEmit(
                    UiOneShotEvent.Snackbar(
                        toSafeUserErrorMessage(err, "Could not update case details."),
                        isError = true
                    )
                )
            }
        }
    }

    fun updateCaseStatus(caseId: String, newStatus: CaseStatus, resolvedAmountRupees: String? = null) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateCaseStatus(currentUserId, caseId, newStatus, resolvedAmountRupees)
            _isBusy.value = false
            result.onSuccess {
                val msg = if (newStatus.isTerminal) {
                    "Case closed and locked against further edits."
                } else {
                    "Status updated to ${newStatus.label}."
                }
                _events.tryEmit(UiOneShotEvent.Snackbar(msg))
            }.onFailure { err ->
                _events.tryEmit(
                    UiOneShotEvent.Snackbar(
                        toSafeUserErrorMessage(err, "Could not update case status."),
                        isError = true
                    )
                )
            }
        }
    }

    fun toggleArchiveCase(caseId: String, archived: Boolean) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.toggleArchiveCase(currentUserId, caseId, archived)
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit(
                    UiOneShotEvent.Snackbar(if (archived) "Case archived." else "Case restored from archive.")
                )
            }.onFailure { err ->
                _events.tryEmit(
                    UiOneShotEvent.Snackbar(
                        toSafeUserErrorMessage(err, "Could not update archive status."),
                        isError = true
                    )
                )
            }
        }
    }

    fun deleteCase(caseId: String, onDeleted: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteCaseWithSubresources(currentUserId, caseId)
            _isBusy.value = false
            result.onSuccess {
                _selectedCaseId.value = null
                _events.tryEmit(UiOneShotEvent.Snackbar("Case, timeline, and private evidence deleted."))
                onDeleted()
            }.onFailure { err ->
                _events.tryEmit(
                    UiOneShotEvent.Snackbar(
                        toSafeUserErrorMessage(err, "Could not delete case."),
                        isError = true
                    )
                )
            }
        }
    }

    fun addTimelineEvent(
        caseId: String,
        eventType: TimelineEventType,
        title: String,
        description: String?,
        eventDate: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.addTimelineEvent(
                userId = currentUserId,
                caseId = caseId,
                eventType = eventType,
                title = title,
                description = description,
                eventDate = eventDate
            )
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit(UiOneShotEvent.Snackbar("Timeline entry added."))
                onSuccess()
            }.onFailure { err ->
                _events.tryEmit(
                    UiOneShotEvent.Snackbar(
                        toSafeUserErrorMessage(err, "Could not add timeline entry."),
                        isError = true
                    )
                )
            }
        }
    }

    fun attachEvidenceFile(caseId: String, uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.attachEvidenceFile(currentUserId, caseId, uri)
            _isBusy.value = false
            result.onSuccess { file ->
                _events.tryEmit(
                    UiOneShotEvent.Snackbar("Verified & saved privately: ${file.originalFilename}")
                )
            }.onFailure { err ->
                _events.tryEmit(
                    UiOneShotEvent.Snackbar(
                        toSafeUserErrorMessage(err, "Evidence upload failed."),
                        isError = true
                    )
                )
            }
        }
    }

    fun openEvidencePreview(evidence: EvidenceFile) {
        val result = repository.getAuthorizedEvidencePreviewUri(currentUserId, evidence.storagePath)
        result.onSuccess { uri ->
            _events.tryEmit(UiOneShotEvent.OpenEvidenceUri(uri, evidence.detectedMimeType))
        }.onFailure { err ->
            _events.tryEmit(
                UiOneShotEvent.Snackbar(
                    toSafeUserErrorMessage(err, "Evidence file is unavailable on this device."),
                    isError = true
                )
            )
        }
    }

    fun deleteEvidence(evidence: EvidenceFile) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteEvidenceFile(currentUserId, evidence)
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit(UiOneShotEvent.Snackbar("Evidence removed from private vault."))
            }.onFailure { err ->
                _events.tryEmit(
                    UiOneShotEvent.Snackbar(
                        toSafeUserErrorMessage(err, "Could not delete evidence."),
                        isError = true
                    )
                )
            }
        }
    }

    fun createReminder(
        caseId: String,
        caseTitle: String,
        dueDateIso: String,
        message: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createReminder(currentUserId, caseId, caseTitle, dueDateIso, message)
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit(UiOneShotEvent.Snackbar("Follow-up reminder scheduled."))
                onSuccess()
            }.onFailure { err ->
                _events.tryEmit(
                    UiOneShotEvent.Snackbar(
                        toSafeUserErrorMessage(err, "Could not create reminder."),
                        isError = true
                    )
                )
            }
        }
    }

    fun updateReminderStatus(reminderId: String, status: ReminderStatus) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateReminderStatus(currentUserId, reminderId, status)
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit(UiOneShotEvent.Snackbar("Reminder marked ${status.label.lowercase()}."))
            }.onFailure { err ->
                _events.tryEmit(
                    UiOneShotEvent.Snackbar(
                        toSafeUserErrorMessage(err, "Could not update reminder."),
                        isError = true
                    )
                )
            }
        }
    }

    fun deleteReminder(reminderId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteReminder(currentUserId, reminderId)
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit(UiOneShotEvent.Snackbar("Reminder deleted."))
            }.onFailure { err ->
                _events.tryEmit(
                    UiOneShotEvent.Snackbar(
                        toSafeUserErrorMessage(err, "Could not delete reminder."),
                        isError = true
                    )
                )
            }
        }
    }

    fun saveAndExportComplaintPdf(
        caseId: String,
        existingDocId: String?,
        draftTitle: String,
        draftBody: String,
        templateVersion: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveComplaintDraftAndExportPdf(
                userId = currentUserId,
                caseId = caseId,
                existingDocId = existingDocId,
                draftTitle = draftTitle,
                draftBody = draftBody,
                templateVersion = templateVersion
            )
            _isBusy.value = false
            result.onSuccess { pdfUri ->
                _events.tryEmit(UiOneShotEvent.Snackbar("Factual complaint PDF exported privately."))
                _events.tryEmit(UiOneShotEvent.OpenPdfUri(pdfUri, draftTitle))
            }.onFailure { err ->
                _events.tryEmit(
                    UiOneShotEvent.Snackbar(
                        toSafeUserErrorMessage(err, "Could not export PDF."),
                        isError = true
                    )
                )
            }
        }
    }

    fun updateProfilePreferences(displayName: String, languageCode: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateProfilePreferences(currentUserId, displayName, languageCode)
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit(UiOneShotEvent.Snackbar("Profile preferences saved."))
            }.onFailure { err ->
                _events.tryEmit(
                    UiOneShotEvent.Snackbar(
                        toSafeUserErrorMessage(err, "Could not update profile."),
                        isError = true
                    )
                )
            }
        }
    }

    fun exportAllUserData() {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.exportAllUserDataJson(currentUserId)
            _isBusy.value = false
            result.onSuccess { uri ->
                _events.tryEmit(UiOneShotEvent.Snackbar("JSON data export ready to share."))
                _events.tryEmit(UiOneShotEvent.ShareJsonExportUri(uri))
            }.onFailure { err ->
                _events.tryEmit(
                    UiOneShotEvent.Snackbar(
                        toSafeUserErrorMessage(err, "Could not export your data."),
                        isError = true
                    )
                )
            }
        }
    }

    fun deleteAccountAndAllData() {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.eraseAllUserData(currentUserId)
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit(UiOneShotEvent.AccountErasedSignOut)
            }.onFailure { err ->
                _events.tryEmit(
                    UiOneShotEvent.Snackbar(
                        toSafeUserErrorMessage(err, "Data erasure could not be completed."),
                        isError = true
                    )
                )
            }
        }
    }

    fun sendSupportMessage(
        category: SupportCategory,
        userText: String,
        guidedReply: String,
        onSent: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.sendSupportMessage(currentUserId, category, userText, guidedReply)
            _isBusy.value = false
            result.onSuccess {
                onSent()
            }.onFailure { err ->
                _events.tryEmit(
                    UiOneShotEvent.Snackbar(
                        toSafeUserErrorMessage(err, "Could not send support message."),
                        isError = true
                    )
                )
            }
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(fallbackMessage: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Stream error: $fallbackMessage", rootError)
                emit(UiState.Error(toSafeUserErrorMessage(rootError, fallbackMessage)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    private companion object {
        const val TAG = "RefundRakshaVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
