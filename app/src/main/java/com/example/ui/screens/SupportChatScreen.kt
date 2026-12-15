package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.security.InputSanitizer
import com.example.domain.model.SupportCategory
import com.example.domain.model.SupportMessage
import com.example.domain.model.UiState
import com.example.ui.components.ErrorStateBanner
import com.example.ui.theme.Emerald100
import com.example.ui.theme.Emerald700

/**
 * Curated, transparent RefundRaksha Support Desk guide responder.
 * Provides accurate guidance on raising grievances, privacy protections, evidence vault rules,
 * PDF exports, and official Indian grievance portals without fabricating legal advice.
 */
object SupportKnowledgeResponder {
    data class QuickTopic(
        val label: String,
        val question: String,
        val category: SupportCategory
    )

    val quickTopics = listOf(
        QuickTopic(
            label = "How to raise a grievance?",
            question = "How do I raise a refund grievance?",
            category = SupportCategory.GRIEVANCE_GUIDANCE
        ),
        QuickTopic(
            label = "Is my evidence safe?",
            question = "How are my invoices and screenshots protected?",
            category = SupportCategory.PRIVACY_DATA
        ),
        QuickTopic(
            label = "Official India portals",
            question = "Where do I officially submit my complaint in India?",
            category = SupportCategory.GRIEVANCE_GUIDANCE
        ),
        QuickTopic(
            label = "Export PDF & Data",
            question = "How do I export a complaint PDF or backup my data?",
            category = SupportCategory.GENERAL_HELP
        ),
        QuickTopic(
            label = "Delete my account data",
            question = "How can I delete all my data permanently?",
            category = SupportCategory.PRIVACY_DATA
        )
    )

    fun buildGuidedReply(query: String, isSignedIn: Boolean): Pair<SupportCategory, String> {
        val q = query.lowercase()
        return when {
            q.contains("grievance") || q.contains("case") || q.contains("raise") || q.contains("complaint") ->
                SupportCategory.GRIEVANCE_GUIDANCE to buildString {
                    append("To raise a refund grievance in RefundRaksha:\n")
                    append("1. Sign in with Google (required so your records stay protected under Row-Level Security).\n")
                    append("2. Go to Cases → tap '+' to log the platform, product, exact INR amount, and order/ticket IDs.\n")
                    append("3. Attach your invoice or screenshots in the Private Vault tab (PDF/JPG/PNG/WebP, max 5 MB).\n")
                    append("4. Open the Draft & PDF tab to review your factual complaint draft and export an A4 PDF.\n")
                    append("5. Submit the PDF independently via the seller's grievance officer or National Consumer Helpline (consumerhelpline.gov.in).")
                    if (!isSignedIn) {
                        append("\n\nNote: You are currently in Guest Explore Mode. Sign in with Google whenever you're ready to save cases or raise a grievance.")
                    }
                }

            q.contains("evidence") || q.contains("safe") || q.contains("private") || q.contains("privacy") || q.contains("security") ->
                SupportCategory.PRIVACY_DATA to
                    "Your privacy is built-in by design:\n" +
                    "• Every cloud record is locked to your Google UID via Row-Level Security.\n" +
                    "• Evidence files are checked by actual file signature (magic bytes), SHA-256 checksummed, and stored strictly in app-private storage — never uploaded to public buckets.\n" +
                    "• We never ask for Aadhaar, PAN, bank passwords, OTPs, or CVV. You can inspect our full Zero-Harm Privacy Policy anytime."

            q.contains("portal") || q.contains("nch") || q.contains("rbi") || q.contains("daakhil") || q.contains("government") || q.contains("submit") || q.contains("route") || q.contains("where") ->
                SupportCategory.GRIEVANCE_GUIDANCE to
                    "All official routes to raise your query or complaint in India:\n" +
                    "• Shopping & Refunds: National Consumer Helpline (consumerhelpline.gov.in • 1915) & e-Daakhil (edaakhil.nic.in)\n" +
                    "• UPI, Cards & Banks: NPCI UPI Dispute (npci.org.in) & RBI Ombudsman CMS (cms.rbi.org.in • 14448)\n" +
                    "• Online Payment Fraud: National Cyber Crime Portal (cybercrime.gov.in • 1930)\n" +
                    "• Flights & Trains: AirSewa (airsewa.gov.in) & RailMadad (railmadad.indianrailways.gov.in • 139)\n" +
                    "• Insurance, Brokers & Govt: IRDAI Bima Bharosa, SEBI SCORES & CPGRAMS (pgportal.gov.in)\n\n" +
                    "Tap 'File Complaint Form' or 'Official Portals' above to jump directly to any route."

            q.contains("pdf") || q.contains("export") || q.contains("backup") ->
                SupportCategory.GENERAL_HELP to
                    "Generating PDFs and backups is 100% free:\n" +
                    "• Complaint A4 PDF: Open any saved case → Draft & PDF tab → review/edit your factual text → tap 'Export A4 PDF'.\n" +
                    "• Full Account JSON Backup: Open Portals & Privacy → tap 'Export All My Data (JSON)' to download and share your complete record."

            q.contains("delete") || q.contains("erase") || q.contains("remove") ->
                SupportCategory.PRIVACY_DATA to
                    "You have full control over erasure:\n" +
                    "• Single case: Open the case → Overview tab → tap 'Delete Case & Evidence'.\n" +
                    "• Entire account dataset: Open Portals & Privacy → tap 'Delete Data' and type DELETE to erase all Firestore records, support messages, and local vault files, then sign out."

            else ->
                SupportCategory.GENERAL_HELP to if (isSignedIn) {
                    "Thank you for reaching out to RefundRaksha Support. Your message has been saved securely under your account for follow-up.\n\n" +
                        "Helpful reminders: Never share passwords, OTPs, or card details in chat. For urgent disputes, you can export your factual complaint PDF and submit directly on consumerhelpline.gov.in."
                } else {
                    "Thanks for your question! In Guest Explore Mode you can browse all guides, official India grievance portals, and our Privacy Policy.\n\n" +
                        "To save a formal support ticket or raise a consumer refund grievance, please sign in with your Google account."
                }
        }
    }
}

private data class LocalGuestChatBubble(
    val id: String,
    val fromUser: Boolean,
    val text: String,
    val categoryLabel: String
)

@Composable
fun SupportChatScreen(
    isSignedIn: Boolean,
    messagesState: UiState<List<SupportMessage>>,
    isBusy: Boolean,
    onSendAuthenticatedMessage: (SupportCategory, String, String, () -> Unit) -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onRequireSignInForGrievance: () -> Unit,
    onOpenComplaintForm: () -> Unit = {},
    onOpenPortals: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var inputText by rememberSaveable { mutableStateOf("") }
    val guestBubbles = remember {
        mutableStateListOf(
            LocalGuestChatBubble(
                id = "welcome_guest",
                fromUser = false,
                text = "Welcome to RefundRaksha Customer Support! Tap any quick topic below or ask a question about raising a refund grievance, privacy protections, evidence vault security, or official Indian portals.\n\nYou can explore all features freely — sign in with Google when you're ready to raise a grievance or log a saved support ticket.",
                categoryLabel = "Support Desk Guide"
            )
        )
    }

    val listState = rememberLazyListState()
    val cloudMessages = (messagesState as? UiState.Success)?.data ?: emptyList()

    val itemCount = if (isSignedIn) cloudMessages.size + 1 else guestBubbles.size
    LaunchedEffect(itemCount) {
        if (itemCount > 0) {
            listState.animateScrollToItem(itemCount - 1)
        }
    }

    fun submitQuestion(rawQuestion: String) {
        val clean = InputSanitizer.sanitizeMultiLine(rawQuestion, 1000)
        if (clean.isBlank()) return
        val (category, reply) = SupportKnowledgeResponder.buildGuidedReply(clean, isSignedIn)
        if (isSignedIn) {
            onSendAuthenticatedMessage(category, clean, reply) {
                inputText = ""
            }
        } else {
            val ts = System.currentTimeMillis()
            guestBubbles.add(
                LocalGuestChatBubble(
                    id = "u_$ts",
                    fromUser = true,
                    text = clean,
                    categoryLabel = "You (Guest)"
                )
            )
            guestBubbles.add(
                LocalGuestChatBubble(
                    id = "g_${ts + 1}",
                    fromUser = false,
                    text = reply,
                    categoryLabel = "Support Desk Guide • ${category.label}"
                )
            )
            inputText = ""
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
    ) {
        // Header Banner
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = Emerald100,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SupportAgent,
                                contentDescription = null,
                                tint = Emerald700,
                                modifier = Modifier
                                    .padding(8.dp)
                                    .size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Customer Support Chat", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = if (isSignedIn) "Saved privately to your account" else "Guest Help Mode • Instant Guidance",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    TextButton(
                        onClick = onOpenPrivacyPolicy,
                        modifier = Modifier.testTag("support_privacy_link")
                    ) {
                        Icon(Icons.Filled.Policy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Privacy")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenComplaintForm,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("support_open_complaint_form")
                    ) {
                        Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Complaint Form", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onOpenPortals,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("support_open_portals")
                    ) {
                        Icon(Icons.Filled.AccountBalance, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("All 10 Portals", maxLines = 1)
                    }
                }

                if (!isSignedIn) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onRequireSignInForGrievance,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("support_guest_signin_cta")
                    ) {
                        Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sign in with Google to Raise a Grievance or Save Tickets")
                    }
                }
            }
        }

        // Quick-Topic Suggestion Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(SupportKnowledgeResponder.quickTopics) { topic ->
                AssistChip(
                    onClick = { submitQuestion(topic.question) },
                    label = { Text(topic.label) }
                )
            }
        }

        if (isSignedIn && messagesState is UiState.Error) {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                ErrorStateBanner(message = messagesState.message)
            }
        }

        // Chat Transcript
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isSignedIn) {
                item {
                    ChatBubbleCard(
                        fromUser = false,
                        senderLabel = "RefundRaksha Support Desk",
                        text = "Hello! Ask any question about organizing refund cases, uploading verified evidence, generating complaint PDFs, or privacy controls. Messages you send here are stored privately under your account."
                    )
                }
                if (messagesState is UiState.Loading) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) { CircularProgressIndicator(modifier = Modifier.size(24.dp)) }
                    }
                } else {
                    items(cloudMessages, key = { it.id }) { msg ->
                        ChatBubbleCard(
                            fromUser = msg.isFromUser,
                            senderLabel = if (msg.isFromUser) "You" else "Support Desk • ${msg.parsedCategory.label}",
                            text = msg.message
                        )
                    }
                }
            } else {
                items(guestBubbles, key = { it.id }) { bubble ->
                    ChatBubbleCard(
                        fromUser = bubble.fromUser,
                        senderLabel = bubble.categoryLabel,
                        text = bubble.text
                    )
                }
            }
        }

        // Safe Message Composer
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it.take(1000) },
                    placeholder = {
                        Text(
                            if (isSignedIn) "Ask support (never share passwords or OTPs)..."
                            else "Ask a help question..."
                        )
                    },
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("support_chat_input")
                )
                FilledIconButton(
                    onClick = { submitQuestion(inputText) },
                    enabled = inputText.isNotBlank() && !isBusy,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("support_chat_send_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send support message"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubbleCard(
    fromUser: Boolean,
    senderLabel: String,
    text: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (fromUser) Arrangement.End else Arrangement.Start
    ) {
        Card(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (fromUser) 16.dp else 4.dp,
                bottomEnd = if (fromUser) 4.dp else 16.dp
            ),
            colors = CardDefaults.cardColors(
                containerColor = if (fromUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
            ),
            border = if (fromUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.widthIn(max = 340.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = senderLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (fromUser) Color(0xFFD6E4F0) else MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (fromUser) Color.White else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
