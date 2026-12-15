package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.security.InputSanitizer
import com.example.domain.model.AppLanguage
import com.example.domain.model.CaseReminder
import com.example.domain.model.OfficialGrievanceDirectory
import com.example.domain.model.PortalCategory
import com.example.domain.model.RefundCase
import com.example.domain.model.ReminderStatus
import com.example.domain.model.SecurityAuditLog
import com.example.domain.model.UiState
import com.example.domain.model.UserProfile
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ErrorStateBanner
import com.example.ui.components.IndependentToolNotice
import com.example.ui.components.SectionHeader
import com.example.ui.theme.Emerald100
import com.example.ui.theme.Emerald700
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.Terracotta100
import com.example.ui.theme.Terracotta600

@Composable
fun RemindersScreen(
    remindersState: UiState<List<CaseReminder>>,
    cases: List<RefundCase>,
    isBusy: Boolean,
    onCreateReminder: (String, String, String, String, () -> Unit) -> Unit,
    onUpdateReminderStatus: (String, ReminderStatus) -> Unit,
    onDeleteReminder: (String) -> Unit,
    onOpenCase: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    val allReminders = (remindersState as? UiState.Success)?.data ?: emptyList()
    val pending = allReminders.filter { it.parsedStatus == ReminderStatus.PENDING }
    val completed = allReminders.filter { it.parsedStatus != ReminderStatus.PENDING }
    val today = InputSanitizer.todayIsoDate()

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Follow-Up Reminders", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Track promised refund dates and escalation checkpoints",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (remindersState is UiState.Error) {
                item { ErrorStateBanner(message = remindersState.message) }
            }

            if (remindersState is UiState.Loading) {
                item { Box(Modifier.fillMaxWidth().padding(24.dp), Alignment.Center) { CircularProgressIndicator() } }
            } else if (allReminders.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Filled.NotificationsNone,
                        title = "No follow-up reminders yet",
                        description = if (cases.isEmpty()) {
                            "Create a refund case first, then schedule due dates to follow up with the seller."
                        } else {
                            "Set a reminder date so a promised refund window never slips by."
                        }
                    )
                }
            } else {
                if (pending.isNotEmpty()) {
                    item { SectionHeader(title = "Pending (${pending.size})") }
                    items(pending, key = { it.id }) { rem ->
                        val overdue = rem.dueDateIso <= today
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(
                                1.dp,
                                if (overdue) Terracotta600 else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenCase(rem.caseId) }
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = rem.caseTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        color = if (overdue) Terracotta100 else MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Text(
                                            text = if (overdue) "Due ${rem.dueDateIso}" else rem.dueDateIso,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (overdue) Terracotta600 else MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = rem.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { onUpdateReminderStatus(rem.id, ReminderStatus.ACKNOWLEDGED) },
                                        enabled = !isBusy
                                    ) {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Mark Done")
                                    }
                                    TextButton(
                                        onClick = { onUpdateReminderStatus(rem.id, ReminderStatus.CANCELLED) },
                                        enabled = !isBusy
                                    ) {
                                        Icon(Icons.Filled.Cancel, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Cancel")
                                    }
                                }
                            }
                        }
                    }
                }

                if (completed.isNotEmpty()) {
                    item { SectionHeader(title = "Completed & Cancelled (${completed.size})") }
                    items(completed, key = { it.id }) { rem ->
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rem.caseTitle, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${rem.dueDateIso} • ${rem.parsedStatus.label} — ${rem.message}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TextButton(onClick = { onDeleteReminder(rem.id) }, enabled = !isBusy) {
                                    Text("Remove")
                                }
                            }
                        }
                    }
                }
            }
        }

        if (cases.isNotEmpty()) {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(20.dp)
                    .testTag("reminders_fab_add")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add follow-up reminder")
            }
        }
    }

    if (showCreateDialog && cases.isNotEmpty()) {
        var selectedCase by remember { mutableStateOf(cases.first()) }
        var dueDate by remember { mutableStateOf(InputSanitizer.todayIsoDate()) }
        var message by remember { mutableStateOf("Check refund credit status & follow up") }
        var error by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("New Follow-Up Reminder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (error != null) {
                        Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                    Text("Select Case", style = MaterialTheme.typography.labelLarge)
                    cases.take(5).forEach { c ->
                        FilterChip(
                            selected = selectedCase.id == c.id,
                            onClick = { selectedCase = c },
                            label = { Text("${c.platformName}: ${c.productName}", maxLines = 1) }
                        )
                    }
                    OutlinedTextField(
                        value = dueDate,
                        onValueChange = { dueDate = it.take(10) },
                        label = { Text("Due Date (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it.take(240) },
                        label = { Text("Reminder Note") },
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
                            !InputSanitizer.isValidIsoDate(dueDate.trim()) -> error = "Use YYYY-MM-DD format."
                            safeMsg.isBlank() -> error = "Enter a reminder message."
                            else -> onCreateReminder(
                                selectedCase.id,
                                "${selectedCase.platformName} - ${selectedCase.productName}",
                                dueDate.trim(),
                                safeMsg
                            ) { showCreateDialog = false }
                        }
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResourcesAndSettingsScreen(
    isSignedIn: Boolean,
    userEmail: String,
    profile: UserProfile?,
    auditLogsState: UiState<List<SecurityAuditLog>>,
    isBusy: Boolean,
    onOpenOfficialUrl: (String) -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onSaveProfile: (String, String) -> Unit,
    onExportJsonData: () -> Unit,
    onSignInClick: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccountConfirmed: () -> Unit,
    onStartComplaintForPortal: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var displayNameInput by remember(profile?.displayName) {
        mutableStateOf(profile?.displayName ?: "")
    }
    var selectedLang by remember(profile?.preferredLanguage) {
        mutableStateOf(AppLanguage.fromCode(profile?.preferredLanguage))
    }
    var selectedPortalCategory by remember { mutableStateOf(PortalCategory.ALL) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var deleteConfirmText by remember { mutableStateOf("") }

    val auditLogs = (auditLogsState as? UiState.Success)?.data ?: emptyList()
    val filteredChannels = remember(selectedPortalCategory) {
        if (selectedPortalCategory == PortalCategory.ALL) {
            OfficialGrievanceDirectory.channels
        } else {
            OfficialGrievanceDirectory.channels.filter { it.category == selectedPortalCategory }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("Official Portals & Privacy", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Submit independently via verified HTTPS Indian grievance portals & control your data",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Official Grievance Channels
        item {
            SectionHeader(
                title = "All Official India Grievance Routes (${OfficialGrievanceDirectory.channels.size})",
                subtitle = "Verified HTTPS links — choose your sector to open or prepare a complaint form"
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(PortalCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedPortalCategory == cat,
                        onClick = { selectedPortalCategory = cat },
                        label = { Text(cat.label) },
                        modifier = Modifier.testTag("portal_filter_${cat.name.lowercase()}")
                    )
                }
            }
        }

        items(filteredChannels, key = { it.id }) { channel ->
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("official_portal_${channel.id}")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.Top) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AccountBalance,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier
                                    .padding(8.dp)
                                    .size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = channel.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.weight(1f)
                                )
                                if (channel.helplineNumber != null) {
                                    Surface(
                                        color = Emerald100,
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Text(
                                            text = "Helpline ${channel.helplineNumber}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Emerald700,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                channel.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                channel.whenToUse,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                channel.httpsUrl,
                                style = MaterialTheme.typography.labelSmall,
                                color = Emerald700
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onOpenOfficialUrl(channel.httpsUrl) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("open_portal_${channel.id}")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open Portal", maxLines = 1)
                        }
                        Button(
                            onClick = { onStartComplaintForPortal(channel.id) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("file_form_for_${channel.id}")
                        ) {
                            Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Complaint Form", maxLines = 1)
                        }
                    }
                }
            }
        }

        // Profile & Language Preferences (Authenticated) OR Guest Sign-In Card
        if (isSignedIn) {
            item {
                SectionHeader(title = "Profile & Preferences", subtitle = userEmail.ifBlank { "Verified Google Account" })
            }

            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = displayNameInput,
                            onValueChange = { displayNameInput = it.take(80) },
                            label = { Text("Display Name (Used on Complaint Drafts)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text("Preferred Language", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppLanguage.entries.forEach { lang ->
                                FilterChip(
                                    selected = selectedLang == lang,
                                    onClick = { selectedLang = lang },
                                    label = { Text(lang.nativeLabel) }
                                )
                            }
                        }
                        Button(
                            onClick = { onSaveProfile(displayNameInput, selectedLang.code) },
                            enabled = !isBusy && displayNameInput.isNotBlank(),
                            modifier = Modifier.testTag("save_profile_button")
                        ) {
                            Text("Save Preferences")
                        }
                    }
                }
            }
        } else {
            item {
                SectionHeader(
                    title = "Guest Account Status",
                    subtitle = "Sign in to raise grievances and save private records"
                )
            }
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "You are exploring RefundRaksha in Guest Mode. No personal data is stored until you sign in with Google.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onSignInClick,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("portals_guest_sign_in_button")
                        ) {
                            Text("Sign in with Google to Raise a Grievance")
                        }
                    }
                }
            }
        }

        // Privacy, Data Portability & Account Erasure (DPDP-aligned)
        item {
            SectionHeader(
                title = "Privacy, Safety & Your Rights",
                subtitle = "Zero-Harm Charter • Row-Level Security • Private Vault"
            )
        }

        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Security, contentDescription = null, tint = Emerald700, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Zero-Harm & Zero-Trust Protection",
                            style = MaterialTheme.typography.titleSmall,
                            color = Emerald700
                        )
                    }
                    Text(
                        "Only your authenticated Google UID can read or write your records. Evidence files remain privately inside app-scoped storage and are never uploaded to public buckets.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedButton(
                        onClick = onOpenPrivacyPolicy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_full_privacy_policy_button")
                    ) {
                        Icon(Icons.Filled.PrivacyTip, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Read Full Privacy Policy & Safety Charter")
                    }

                    if (isSignedIn) {
                        OutlinedButton(
                            onClick = onExportJsonData,
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("export_all_data_button")
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Export All My Data (JSON)")
                        }

                        HorizontalDivider()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onSignOut,
                                enabled = !isBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("sign_out_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Sign Out")
                            }
                            Button(
                                onClick = {
                                    deleteConfirmText = ""
                                    showDeleteAccountDialog = true
                                },
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("delete_account_button")
                            ) {
                                Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Delete Data")
                            }
                        }
                    }
                }
            }
        }

        // Redacted Operational Security Audit Log (Signed-In Only)
        if (isSignedIn && auditLogs.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Recent Security Activity",
                    subtitle = "Redacted operational log (contains zero PII or file contents)"
                )
            }
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        auditLogs.take(8).forEach { log ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Filled.History,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(log.parsedAction.label, style = MaterialTheme.typography.bodySmall)
                                }
                                Text(
                                    text = "#${log.resourceId.take(8)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            IndependentToolNotice()
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountDialog = false },
            title = { Text("Erase All Account Data?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "This permanently deletes all your refund cases, timelines, reminders, drafts, audit logs, and private evidence files on this device, then signs you out.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = deleteConfirmText,
                        onValueChange = { deleteConfirmText = it.take(10) },
                        label = { Text("Type DELETE to confirm") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = deleteConfirmText.trim() == "DELETE" && !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        showDeleteAccountDialog = false
                        onDeleteAccountConfirmed()
                    }
                ) { Text("Erase Everything") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccountDialog = false }) { Text("Cancel") }
            }
        )
    }
}
