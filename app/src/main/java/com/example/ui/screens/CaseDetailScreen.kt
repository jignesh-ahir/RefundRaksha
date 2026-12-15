package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.security.CurrencyFormatter
import com.example.core.security.EvidenceFileValidator
import com.example.core.security.InputSanitizer
import com.example.domain.model.CaseEvent
import com.example.domain.model.CaseStatus
import com.example.domain.model.ComplaintDocument
import com.example.domain.model.ComplaintDraftGenerator
import com.example.domain.model.EvidenceFile
import com.example.domain.model.OfficialGrievanceDirectory
import com.example.domain.model.RefundCase
import com.example.domain.model.TimelineEventType
import com.example.domain.model.UiState
import com.example.ui.components.CaseStatusBadge
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ErrorStateBanner
import com.example.ui.theme.Amber100
import com.example.ui.theme.Amber700
import com.example.ui.theme.Emerald100
import com.example.ui.theme.Emerald700
import com.example.ui.theme.JetBrainsMonoFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CaseDetailScreen(
    refundCase: RefundCase,
    consumerName: String,
    eventsState: UiState<List<CaseEvent>>,
    evidenceState: UiState<List<EvidenceFile>>,
    existingDocument: ComplaintDocument?,
    isBusy: Boolean,
    onBack: () -> Unit,
    onEditCase: () -> Unit,
    onUpdateStatus: (CaseStatus, String?) -> Unit,
    onToggleArchive: (Boolean) -> Unit,
    onDeleteCase: () -> Unit,
    onAddTimelineEvent: (TimelineEventType, String, String?, String, () -> Unit) -> Unit,
    onAttachEvidenceUri: (Uri) -> Unit,
    onOpenEvidence: (EvidenceFile) -> Unit,
    onDeleteEvidence: (EvidenceFile) -> Unit,
    onQuickAddReminder: (String, String, () -> Unit) -> Unit,
    onExportDraftPdf: (String?, String, String, String) -> Unit,
    onCopiedMessage: () -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showDeleteCaseDialog by remember { mutableStateOf(false) }
    var pendingCloseStatus by remember { mutableStateOf<CaseStatus?>(null) }
    var showAddEventDialog by remember { mutableStateOf(false) }
    var showAddReminderDialog by remember { mutableStateOf(false) }
    var evidencePendingDelete by remember { mutableStateOf<EvidenceFile?>(null) }

    val events = (eventsState as? UiState.Success)?.data ?: emptyList()
    val evidenceList = (evidenceState as? UiState.Success)?.data ?: emptyList()

    // Zero-permission Android Storage Access Framework document picker (strictly PDF/JPEG/PNG/WebP)
    val evidencePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onAttachEvidenceUri(uri)
        }
    }

    val tabs = listOf(
        "Overview",
        "Timeline (${events.size})",
        "Vault (${evidenceList.size})",
        "Draft & PDF"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = refundCase.productName,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1
                        )
                        Text(
                            text = refundCase.platformName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to cases")
                    }
                },
                actions = {
                    if (!refundCase.isLockedClosed) {
                        IconButton(onClick = onEditCase, modifier = Modifier.testTag("detail_edit_button")) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit case details")
                        }
                    }
                    IconButton(
                        onClick = { showAddReminderDialog = true },
                        modifier = Modifier.testTag("detail_reminder_button")
                    ) {
                        Icon(Icons.Filled.Schedule, contentDescription = "Schedule follow-up reminder")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                edgePadding = 12.dp,
                containerColor = MaterialTheme.colorScheme.background
            ) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(label) },
                        modifier = Modifier.testTag("detail_tab_$idx")
                    )
                }
            }

            when (selectedTab) {
                0 -> CaseOverviewTab(
                    refundCase = refundCase,
                    isBusy = isBusy,
                    onSelectStatus = { target ->
                        if (target.isTerminal || target == CaseStatus.RESOLVED) {
                            pendingCloseStatus = target
                        } else {
                            onUpdateStatus(target, null)
                        }
                    },
                    onToggleArchive = { onToggleArchive(!refundCase.archived) },
                    onDeleteClick = { showDeleteCaseDialog = true },
                    onScheduleReminder = { showAddReminderDialog = true }
                )

                1 -> CaseTimelineTab(
                    eventsState = eventsState,
                    onAddEventClick = { showAddEventDialog = true }
                )

                2 -> CaseVaultTab(
                    evidenceState = evidenceState,
                    isBusy = isBusy,
                    onPickFile = {
                        evidencePicker.launch(
                            arrayOf("application/pdf", "image/jpeg", "image/png", "image/webp")
                        )
                    },
                    onOpenEvidence = onOpenEvidence,
                    onDeleteEvidenceClick = { evidencePendingDelete = it }
                )

                3 -> ComplaintDraftTab(
                    refundCase = refundCase,
                    events = events,
                    evidence = evidenceList,
                    consumerName = consumerName,
                    existingDocument = existingDocument,
                    isBusy = isBusy,
                    onExportPdf = onExportDraftPdf,
                    onCopiedMessage = onCopiedMessage
                )
            }
        }
    }

    // Confirm Case Delete Dialog
    if (showDeleteCaseDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteCaseDialog = false },
            title = { Text("Delete Refund Case?") },
            text = {
                Text("This permanently deletes this case, its timeline, linked reminders, and private evidence files from this device and your account.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteCaseDialog = false
                        onDeleteCase()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete Permanently") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteCaseDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Confirm Resolved / Terminal Close Dialog
    pendingCloseStatus?.let { targetStatus ->
        var resolvedAmountInput by remember {
            mutableStateOf(
                CurrencyFormatter.formatPaiseAsEditableRupees(
                    refundCase.resolvedAmountPaise ?: refundCase.orderAmountPaise
                )
            )
        }
        AlertDialog(
            onDismissRequest = { pendingCloseStatus = null },
            title = {
                Text(if (targetStatus.isTerminal) "Close & Lock Case?" else "Record Resolution Outcome")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        if (targetStatus.isTerminal) {
                            "Closing a case permanently locks it against edits to preserve audit integrity. You can still view it, export PDFs, or delete it."
                        } else {
                            "Record the final refund amount received (in INR) for your personal ledger."
                        }
                    )
                    OutlinedTextField(
                        value = resolvedAmountInput,
                        onValueChange = { resolvedAmountInput = it.take(15) },
                        label = { Text("Resolved Refund Amount (₹)") },
                        prefix = { Text("₹ ") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val status = targetStatus
                        val amt = resolvedAmountInput.ifBlank { null }
                        pendingCloseStatus = null
                        onUpdateStatus(status, amt)
                    }
                ) { Text(if (targetStatus.isTerminal) "Close & Lock" else "Save Outcome") }
            },
            dismissButton = {
                TextButton(onClick = { pendingCloseStatus = null }) { Text("Cancel") }
            }
        )
    }

    // Confirm Evidence Delete Dialog
    evidencePendingDelete?.let { ev ->
        AlertDialog(
            onDismissRequest = { evidencePendingDelete = null },
            title = { Text("Remove Evidence File?") },
            text = { Text("Delete '${ev.originalFilename}' from your private evidence vault and case record?") },
            confirmButton = {
                Button(
                    onClick = {
                        val target = ev
                        evidencePendingDelete = null
                        onDeleteEvidence(target)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete File") }
            },
            dismissButton = {
                TextButton(onClick = { evidencePendingDelete = null }) { Text("Cancel") }
            }
        )
    }

    // Add Append-Only Timeline Event Dialog
    if (showAddEventDialog) {
        AddTimelineEventDialog(
            isBusy = isBusy,
            onDismiss = { showAddEventDialog = false },
            onSubmit = { type, title, desc, date ->
                onAddTimelineEvent(type, title, desc, date) {
                    showAddEventDialog = false
                }
            }
        )
    }

    // Quick Add Follow-Up Reminder Dialog
    if (showAddReminderDialog) {
        QuickReminderDialog(
            caseTitle = "${refundCase.platformName} - ${refundCase.productName}",
            isBusy = isBusy,
            onDismiss = { showAddReminderDialog = false },
            onSubmit = { dueDate, message ->
                onQuickAddReminder(dueDate, message) {
                    showAddReminderDialog = false
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CaseOverviewTab(
    refundCase: RefundCase,
    isBusy: Boolean,
    onSelectStatus: (CaseStatus) -> Unit,
    onToggleArchive: () -> Unit,
    onDeleteClick: () -> Unit,
    onScheduleReminder: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Amount & Status Summary Card
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "ORDER AMOUNT",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = CurrencyFormatter.formatInr(refundCase.orderAmountPaise),
                            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    CaseStatusBadge(status = refundCase.parsedStatus)
                }

                if (refundCase.resolvedAmountPaise != null) {
                    Surface(
                        color = Emerald100,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Recorded Resolution Amount: ${CurrencyFormatter.formatInr(refundCase.resolvedAmountPaise)}",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                            color = Emerald700,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                HorizontalDivider()

                DetailMetaRow("Target Route", OfficialGrievanceDirectory.labelForRouteId(refundCase.targetGrievanceRoute))
                DetailMetaRow("Issue Category", refundCase.parsedIssueType.label)
                if (refundCase.parsedDesiredResolution != null) {
                    DetailMetaRow("Desired Relief", refundCase.parsedDesiredResolution!!.label)
                }
                if (!refundCase.complainantName.isNullOrBlank()) {
                    DetailMetaRow("Complainant", refundCase.complainantName)
                }
                if (!refundCase.complainantContact.isNullOrBlank()) {
                    DetailMetaRow("Contact", refundCase.complainantContact)
                }
                if (!refundCase.complainantCityState.isNullOrBlank()) {
                    DetailMetaRow("City / State", refundCase.complainantCityState)
                }
                if (refundCase.parsedPaymentMethod != null) {
                    DetailMetaRow("Payment Method", refundCase.parsedPaymentMethod!!.label)
                }
                if (!refundCase.transactionReference.isNullOrBlank()) {
                    DetailMetaRow("UTR / Payment ID", refundCase.transactionReference)
                }
                DetailMetaRow("Order Reference", refundCase.orderReference ?: "Not provided")
                DetailMetaRow("Support Ticket Ref", refundCase.complaintReference ?: "Not provided")
                DetailMetaRow("Seller", refundCase.sellerName ?: "Not provided")
                DetailMetaRow("Purchase Date", refundCase.purchaseDate ?: "Not provided")
                DetailMetaRow("Complaint Date", refundCase.complaintDate ?: "Not provided")
                DetailMetaRow("Expected Refund Date", refundCase.expectedRefundDate ?: "Not provided")
            }
        }

        // Factual Description Card
        Card(
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Factual Description",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = refundCase.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // User-Controlled Case Status Section
        Card(
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Case Status (User-Controlled)",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (refundCase.isLockedClosed) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "This case is closed and locked against edits.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Text(
                        text = "Update status only when you verify progress yourself.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        CaseStatus.entries.forEach { st ->
                            FilterChip(
                                selected = refundCase.parsedStatus == st,
                                enabled = !isBusy && refundCase.parsedStatus != st,
                                onClick = { onSelectStatus(st) },
                                label = { Text(st.label) }
                            )
                        }
                    }
                }
            }
        }

        // Case Management Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onScheduleReminder,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add Reminder", maxLines = 1)
            }
            if (!refundCase.isLockedClosed) {
                OutlinedButton(
                    onClick = onToggleArchive,
                    enabled = !isBusy,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        if (refundCase.archived) Icons.Filled.Unarchive else Icons.Filled.Archive,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (refundCase.archived) "Unarchive" else "Archive", maxLines = 1)
                }
            }
        }

        TextButton(
            onClick = onDeleteClick,
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .testTag("detail_delete_case_button")
        ) {
            Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Delete Case & Evidence")
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun DetailMetaRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun CaseTimelineTab(
    eventsState: UiState<List<CaseEvent>>,
    onAddEventClick: () -> Unit
) {
    val events = (eventsState as? UiState.Success)?.data ?: emptyList()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Append-Only Timeline", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Historical entries are preserved. Log corrections as new events.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = onAddEventClick,
                    modifier = Modifier.testTag("timeline_add_event_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Log Event")
                }
            }
        }

        if (eventsState is UiState.Error) {
            item { ErrorStateBanner(message = eventsState.message) }
        }
        if (eventsState is UiState.Loading) {
            item { Box(Modifier.fillMaxWidth().padding(24.dp), Alignment.Center) { CircularProgressIndicator() } }
        } else if (events.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Filled.Timeline,
                    title = "No timeline entries yet",
                    description = "Record every email, chat ticket, pickup confirmation, or promised refund date."
                )
            }
        } else {
            items(events, key = { it.id }) { ev ->
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = ev.parsedEventType.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "${ev.eventDate} • ${if (ev.dateSource == "system_recorded") "System" else "User"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = ev.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (!ev.description.isNullOrBlank()) {
                            Text(
                                text = ev.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CaseVaultTab(
    evidenceState: UiState<List<EvidenceFile>>,
    isBusy: Boolean,
    onPickFile: () -> Unit,
    onOpenEvidence: (EvidenceFile) -> Unit,
    onDeleteEvidenceClick: (EvidenceFile) -> Unit
) {
    val files = (evidenceState as? UiState.Success)?.data ?: emptyList()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Verified, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Private Verified Evidence Vault", style = MaterialTheme.typography.titleSmall)
                    }
                    Text(
                        text = "Allowed: PDF, JPEG, PNG, WebP (max 5 MB). Every file is checked by magic bytes, SHA-256 checksummed, and isolated privately — never exposed via public URLs.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onPickFile,
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("vault_upload_button")
                    ) {
                        Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Attach Invoice or Screenshot")
                    }
                }
            }
        }

        if (evidenceState is UiState.Error) {
            item { ErrorStateBanner(message = evidenceState.message) }
        }
        if (evidenceState is UiState.Loading) {
            item { Box(Modifier.fillMaxWidth().padding(24.dp), Alignment.Center) { CircularProgressIndicator() } }
        } else if (files.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Filled.Lock,
                    title = "No evidence attached yet",
                    description = "Attach order invoices, damaged-item photos, return pickup slips, or support chat screenshots."
                )
            }
        } else {
            items(files, key = { it.id }) { file ->
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = file.originalFilename,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${file.detectedMimeType}  •  ${EvidenceFileValidator.formatFileSize(file.fileSizeBytes)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row {
                                IconButton(onClick = { onOpenEvidence(file) }) {
                                    Icon(Icons.Filled.Visibility, contentDescription = "Open evidence file")
                                }
                                IconButton(onClick = { onDeleteEvidenceClick(file) }) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "Delete evidence file",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                        Text(
                            text = "SHA-256: ${file.sha256Checksum.take(24)}...",
                            style = MaterialTheme.typography.labelSmall,
                            color = Emerald700
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ComplaintDraftTab(
    refundCase: RefundCase,
    events: List<CaseEvent>,
    evidence: List<EvidenceFile>,
    consumerName: String,
    existingDocument: ComplaintDocument?,
    isBusy: Boolean,
    onExportPdf: (String?, String, String, String) -> Unit,
    onCopiedMessage: () -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
    val initialGenerated = remember(refundCase, events, evidence, consumerName) {
        ComplaintDraftGenerator.generate(refundCase, events, evidence, consumerName)
    }

    var draftTitle by rememberSaveable(refundCase.id) {
        mutableStateOf(existingDocument?.draftTitle ?: initialGenerated.title)
    }
    var draftBody by rememberSaveable(refundCase.id) {
        mutableStateOf(existingDocument?.draftBody ?: initialGenerated.body)
    }

    LaunchedEffect(existingDocument?.id) {
        if (existingDocument != null && draftBody.isBlank()) {
            draftTitle = existingDocument.draftTitle
            draftBody = existingDocument.draftBody
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (initialGenerated.missingFields.isNotEmpty()) {
            Surface(
                color = Amber100,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "Missing optional details labeled in draft:",
                        style = MaterialTheme.typography.labelLarge,
                        color = Amber700
                    )
                    Text(
                        text = initialGenerated.missingFields.joinToString(", "),
                        style = MaterialTheme.typography.bodySmall,
                        color = Amber700
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Factual Draft (v1.0)", style = MaterialTheme.typography.titleMedium)
            TextButton(
                onClick = {
                    val fresh = ComplaintDraftGenerator.generate(refundCase, events, evidence, consumerName)
                    draftTitle = fresh.title
                    draftBody = fresh.body
                }
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Refresh from Case")
            }
        }

        OutlinedTextField(
            value = draftTitle,
            onValueChange = { draftTitle = it.take(140) },
            label = { Text("Draft Subject Line") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = draftBody,
            onValueChange = { draftBody = it.take(8000) },
            label = { Text("Editable Factual Complaint Body") },
            minLines = 12,
            maxLines = 22,
            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("complaint_draft_body_input")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = {
                    clipboardManager.setText(AnnotatedString("$draftTitle\n\n$draftBody"))
                    onCopiedMessage()
                },
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
            ) {
                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Copy Draft", maxLines = 1)
            }

            Button(
                onClick = {
                    onExportPdf(
                        existingDocument?.id,
                        draftTitle,
                        draftBody,
                        ComplaintDraftGenerator.TEMPLATE_VERSION
                    )
                },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .weight(1.25f)
                    .height(50.dp)
                    .testTag("export_pdf_button")
            ) {
                Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Export A4 PDF", maxLines = 1)
            }
        }

        Text(
            text = "Review every date and figure carefully. Submit independently through the seller's grievance email or official consumer portal.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddTimelineEventDialog(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (TimelineEventType, String, String?, String) -> Unit
) {
    var selectedType by remember { mutableStateOf(TimelineEventType.SELLER_CONTACTED) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var eventDate by remember { mutableStateOf(InputSanitizer.todayIsoDate()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Timeline Entry") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        TimelineEventType.SELLER_CONTACTED,
                        TimelineEventType.TICKET_LOGGED,
                        TimelineEventType.ESCALATION,
                        TimelineEventType.CORRECTION,
                        TimelineEventType.NOTE
                    ).forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = { selectedType = type },
                            label = { Text(type.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(120) },
                    label = { Text("Headline *") },
                    placeholder = { Text("e.g., Spoke with support — Ticket #4410") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = eventDate,
                    onValueChange = { eventDate = it.take(10) },
                    label = { Text("Event Date (YYYY-MM-DD) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(1000) },
                    label = { Text("Details (Optional)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy,
                onClick = {
                    val safeTitle = InputSanitizer.sanitizeSingleLine(title, 120)
                    when {
                        safeTitle.isBlank() -> error = "Headline is required."
                        !InputSanitizer.isValidIsoDate(eventDate.trim()) -> error = "Use YYYY-MM-DD date format."
                        else -> {
                            error = null
                            onSubmit(selectedType, safeTitle, description.ifBlank { null }, eventDate.trim())
                        }
                    }
                }
            ) { Text("Record Entry") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun QuickReminderDialog(
    caseTitle: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (String, String) -> Unit
) {
    var dueDate by remember { mutableStateOf(InputSanitizer.todayIsoDate()) }
    var message by remember { mutableStateOf("Follow up on refund status & escalate if unpaid") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Schedule Follow-Up Reminder") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(caseTitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                OutlinedTextField(
                    value = dueDate,
                    onValueChange = { dueDate = it.take(10) },
                    label = { Text("Due Date (YYYY-MM-DD) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it.take(240) },
                    label = { Text("Reminder Note *") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy,
                onClick = {
                    val safeMsg = InputSanitizer.sanitizeSingleLine(message, 240)
                    when {
                        !InputSanitizer.isValidIsoDate(dueDate.trim()) -> error = "Use YYYY-MM-DD date format."
                        safeMsg.isBlank() -> error = "Enter a reminder note."
                        else -> onSubmit(dueDate.trim(), safeMsg)
                    }
                }
            ) { Text("Save Reminder") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
