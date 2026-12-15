package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.security.CurrencyFormatter
import com.example.core.security.InputSanitizer
import com.example.domain.model.CaseReminder
import com.example.domain.model.CaseStatus
import com.example.domain.model.RefundCase
import com.example.domain.model.ReminderStatus
import com.example.domain.model.UiState
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ErrorStateBanner
import com.example.ui.components.IndependentToolNotice
import com.example.ui.components.RefundCaseCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.Emerald100
import com.example.ui.theme.Emerald700
import com.example.ui.theme.IndigoSlate800
import com.example.ui.theme.IndigoSlate900
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.Terracotta500

@Composable
fun DashboardScreen(
    displayName: String,
    casesState: UiState<List<RefundCase>>,
    remindersState: UiState<List<CaseReminder>>,
    onCreateCaseClick: () -> Unit,
    onOpenCase: (String) -> Unit,
    onViewAllCases: () -> Unit,
    onViewReminders: () -> Unit,
    onOpenResources: () -> Unit,
    onOpenSupportChat: () -> Unit = {},
    onOpenPrivacyPolicy: () -> Unit = {},
    onOpenOfficialUrl: (String) -> Unit = {},
    isGuestMode: Boolean = false,
    onSignInClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val cases = (casesState as? UiState.Success)?.data ?: emptyList()
    val reminders = (remindersState as? UiState.Success)?.data ?: emptyList()

    val activeCases = cases.filter { !it.archived && it.parsedStatus != CaseStatus.RESOLVED && it.parsedStatus != CaseStatus.CLOSED }
    val resolvedCases = cases.filter { it.parsedStatus == CaseStatus.RESOLVED || it.parsedStatus == CaseStatus.CLOSED }
    val atStakePaise = activeCases.sumOf { it.orderAmountPaise }
    val recoveredPaise = resolvedCases.sumOf { it.resolvedAmountPaise ?: it.orderAmountPaise }
    val pendingReminders = reminders.filter { it.parsedStatus == ReminderStatus.PENDING }
    val today = InputSanitizer.todayIsoDate()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (isGuestMode) {
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    border = BorderStroke(1.dp, Terracotta500),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Guest Explore Mode",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = "Browse all tabs, support chat & official portals freely. Sign in to raise a grievance.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onSignInClick,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.testTag("guest_banner_sign_in_button")
                        ) {
                            Text("Sign In")
                        }
                    }
                }
            }
        }

        // Welcome Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Namaste, ${displayName.substringBefore(' ').ifBlank { "Consumer" }}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Your private refund protection ledger",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = "Protected workspace",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .padding(10.dp)
                            .size(22.dp)
                    )
                }
            }
        }

        // Financial Protection Hero Card
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(IndigoSlate900, IndigoSlate800)))
                        .padding(20.dp)
                ) {
                    Column {
                        Text(
                            text = "ACTIVE REFUNDS AT STAKE",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFB6CDE2)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = CurrencyFormatter.formatInr(atStakePaise),
                            style = MaterialTheme.typography.displaySmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = Color.White
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            MetricPill(
                                label = "Active Cases",
                                value = activeCases.size.toString(),
                                modifier = Modifier.weight(1f)
                            )
                            MetricPill(
                                label = "Pending Follow-Ups",
                                value = pendingReminders.size.toString(),
                                modifier = Modifier.weight(1f)
                            )
                            MetricPill(
                                label = "Resolved",
                                value = CurrencyFormatter.formatInr(recoveredPaise),
                                accentColor = Emerald100,
                                modifier = Modifier.weight(1.35f)
                            )
                        }
                    }
                }
            }
        }

        // Quick Actions Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onCreateCaseClick,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("dashboard_new_case_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("New Case", maxLines = 1)
                }

                OutlinedButton(
                    onClick = onOpenResources,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("dashboard_official_portals_button")
                ) {
                    Icon(Icons.Filled.AccountBalance, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Official Portals", maxLines = 1)
                }
            }
        }

        // All Query & Grievance Routes Directory Card
        item {
            SectionHeader(
                title = "Where to Raise Your Query & Complaint",
                subtitle = "Direct linked routes inside RefundRaksha & official Indian portals"
            )
        }
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    RouteLinkRow(
                        icon = Icons.Filled.Description,
                        title = "Formal Complaint Filing Form",
                        subtitle = "Enter complainant, order, payment & relief details to generate your PDF",
                        badge = "Form",
                        onClick = onCreateCaseClick,
                        testTag = "route_link_complaint_form"
                    )
                    RouteLinkRow(
                        icon = Icons.Filled.SupportAgent,
                        title = "Customer Support Chat",
                        subtitle = "Ask how to escalate, attach evidence, or track refund queries",
                        badge = "Chat",
                        onClick = onOpenSupportChat,
                        testTag = "route_link_support_chat"
                    )
                    RouteLinkRow(
                        icon = Icons.AutoMirrored.Filled.OpenInNew,
                        title = "National Consumer Helpline (NCH 1915)",
                        subtitle = "https://consumerhelpline.gov.in/ — Shopping & marketplace refunds",
                        badge = "HTTPS",
                        onClick = { onOpenOfficialUrl("https://consumerhelpline.gov.in/") },
                        testTag = "route_link_nch"
                    )
                    RouteLinkRow(
                        icon = Icons.AutoMirrored.Filled.OpenInNew,
                        title = "RBI Ombudsman (CMS) & NPCI UPI",
                        subtitle = "https://cms.rbi.org.in/ — Bank, card chargeback & UPI disputes",
                        badge = "HTTPS",
                        onClick = { onOpenOfficialUrl("https://cms.rbi.org.in/") },
                        testTag = "route_link_rbi"
                    )
                    RouteLinkRow(
                        icon = Icons.AutoMirrored.Filled.OpenInNew,
                        title = "National Cyber Crime Portal (1930)",
                        subtitle = "https://cybercrime.gov.in/ — Payment scams & fake sellers",
                        badge = "HTTPS",
                        onClick = { onOpenOfficialUrl("https://cybercrime.gov.in/") },
                        testTag = "route_link_cybercrime"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenResources,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("route_link_all_portals")
                        ) {
                            Text("All 10 Portals", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onOpenPrivacyPolicy,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("route_link_privacy_charter")
                        ) {
                            Icon(Icons.Filled.PrivacyTip, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Privacy Policy", maxLines = 1)
                        }
                    }
                }
            }
        }

        // Error States if any
        if (casesState is UiState.Error) {
            item { ErrorStateBanner(message = casesState.message) }
        }
        if (casesState is UiState.Loading) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
        }

        // Upcoming Follow-Up Reminders Strip
        if (pendingReminders.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Upcoming Follow-Ups",
                    subtitle = "Dates you chose to check back on",
                    action = {
                        TextButton(onClick = onViewReminders) {
                            Text("View All")
                        }
                    }
                )
            }
            items(pendingReminders.take(2), key = { it.id }) { rem ->
                val isOverdue = rem.dueDateIso <= today
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        1.dp,
                        if (isOverdue) Terracotta500 else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenCase(rem.caseId) }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = if (isOverdue) MaterialTheme.colorScheme.secondaryContainer else Emerald100,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsActive,
                                contentDescription = null,
                                tint = if (isOverdue) MaterialTheme.colorScheme.secondary else Emerald700,
                                modifier = Modifier
                                    .padding(8.dp)
                                    .size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = rem.caseTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = rem.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isOverdue) "Due ${rem.dueDateIso}" else rem.dueDateIso,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isOverdue) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Active Cases Section
        item {
            SectionHeader(
                title = "Recent Active Cases",
                subtitle = if (activeCases.isEmpty()) "Start organizing your first refund issue" else "${activeCases.size} open dispute(s)",
                action = if (cases.isNotEmpty()) {
                    { TextButton(onClick = onViewAllCases) { Text("All Cases") } }
                } else null
            )
        }

        if (casesState is UiState.Success && activeCases.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Filled.Shield,
                    title = "No active refund cases yet",
                    description = "Record an order issue, store invoices safely in your private vault, and generate factual complaint PDFs whenever you need them.",
                    action = {
                        Button(
                            onClick = onCreateCaseClick,
                            modifier = Modifier.testTag("empty_create_case_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Create Your First Case")
                        }
                    }
                )
            }
        } else {
            items(activeCases.take(4), key = { it.id }) { refundCase ->
                RefundCaseCard(
                    refundCase = refundCase,
                    onClick = { onOpenCase(refundCase.id) }
                )
            }
        }

        item {
            IndependentToolNotice()
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun RouteLinkRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    badge: String,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(modifier = Modifier.width(6.dp))
            Surface(
                color = Emerald100,
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = Emerald700,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
private fun MetricPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    accentColor: Color = Color.White
) {
    Surface(
        color = Color.White.copy(alpha = 0.11f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFC2D6E8),
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                color = accentColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}
