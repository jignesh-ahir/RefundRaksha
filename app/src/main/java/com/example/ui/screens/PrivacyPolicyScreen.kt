package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.DataUsage
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.Emerald100
import com.example.ui.theme.Emerald700

/**
 * Comprehensive Privacy Policy, Terms of Responsible Use & Zero-Harm Consumer Safety Charter.
 * Accessible to both Guest explorers and signed-in users so every consumer knows exact boundaries
 * before saving data or raising a grievance.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyPolicyScreen(
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Privacy Policy & Safety Charter") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("privacy_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Go back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Surface(
                    color = Emerald100,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Filled.GppGood,
                            contentDescription = null,
                            tint = Emerald700,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Zero-Harm & Consumer-First Commitment",
                                style = MaterialTheme.typography.titleMedium,
                                color = Emerald700
                            )
                            Text(
                                text = "Effective Date: December 2026  •  Version 1.0 (India)\nBuilt to protect consumers, respect sellers' fair-dispute process, and protect your personal privacy with minimal data collection.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Emerald700
                            )
                        }
                    }
                }
            }

            item {
                PolicySectionCard(
                    icon = Icons.Filled.Balance,
                    title = "1. Independent Tool — No Legal Advice or Guarantees",
                    bullets = listOf(
                        "RefundRaksha is an independent personal case organization tool operated privately. It is not affiliated with Amazon, Flipkart, any seller, bank, payment gateway, regulator, or government body.",
                        "This app does not provide legal representation, legal advice, or guaranteed refund outcomes. Generated drafts are strictly factual templates based solely on details you enter.",
                        "RefundRaksha never files complaints automatically on your behalf. You review, edit, and independently submit complaints through official seller or government grievance channels."
                    )
                )
            }

            item {
                PolicySectionCard(
                    icon = Icons.Filled.VerifiedUser,
                    title = "2. Zero-Harm & Responsible Use Charter",
                    bullets = listOf(
                        "Truthful Records Only: Record only accurate dates, transaction amounts, and genuine order communications. Never fabricate claims, alter invoices, or enter defamatory statements.",
                        "No Harassment or Abuse: Do not use generated drafts to threaten, dox, or harass customer support staff or individuals.",
                        "No Unauthorized Automation: RefundRaksha never scrapes marketplaces, accesses your email inbox, or asks for shopping account passwords.",
                        "Account Required for Grievances: Exploring features is open in Guest Mode, while creating cases, saving private evidence, or raising formal grievances requires verified Google Sign-In so every record is strictly owner-isolated."
                    )
                )
            }

            item {
                PolicySectionCard(
                    icon = Icons.Filled.DataUsage,
                    title = "3. Strict Data Minimization (What We Never Collect)",
                    bullets = listOf(
                        "We collect only the minimum information you choose to save: your Google account UID, display name, language preference, case summaries, timeline notes, reminders, drafts, and support messages.",
                        "We NEVER request or store Aadhaar numbers, PAN numbers, bank login credentials, UPI PINs, OTPs, debit/credit card numbers, CVV, or marketplace passwords.",
                        "Safety Tip: Before attaching an invoice or screenshot to your private vault, blur or crop unrelated sensitive personal details (such as full home address or card digits)."
                    )
                )
            }

            item {
                PolicySectionCard(
                    icon = Icons.Filled.Lock,
                    title = "4. Private Evidence Vault & Row-Level Security",
                    bullets = listOf(
                        "Cloud Isolation: All saved cloud records are protected by strict Row-Level Security (Firestore rules) tied exclusively to your verified Google UID. No other user can read, modify, or delete your records.",
                        "Private On-Device Vault: Attached invoices and screenshots (PDF, JPEG, PNG, WebP up to 5 MB) are verified by actual file signatures (magic bytes), SHA-256 checksummed, and stored strictly inside app-private internal storage — never uploaded to public URLs and excluded from unencrypted device backups.",
                        "HTTPS Everywhere: All network communication enforces TLS encryption, and external links are restricted to verified official HTTPS Indian grievance portals.",
                        "Redacted Logs: Security activity logs never record document contents, complaint descriptions, passwords, or private tokens."
                    )
                )
            }

            item {
                PolicySectionCard(
                    icon = Icons.Filled.DeleteSweep,
                    title = "5. Your Rights (India DPDP-Aligned Controls)",
                    bullets = listOf(
                        "Right to Access & Correction: View and edit open cases, profile preferences, and complaint drafts anytime. Historical timeline events stay append-only so you can add transparent corrections.",
                        "Right to Data Portability: Export your entire account dataset as a structured JSON file anytime from Portals & Privacy.",
                        "Right to Erasure: Permanently delete individual cases, evidence files, or your entire account dataset and local private vault with typed confirmation.",
                        "Withdrawal & Sign-Out: Signing out clears your local credential session immediately without leaving background listeners active."
                    )
                )
            }

            item {
                PolicySectionCard(
                    icon = Icons.Filled.WarningAmber,
                    title = "6. Free-Tier Transparency & User Backup Responsibility",
                    bullets = listOf(
                        "RefundRaksha operates on free-tier infrastructure for personal consumer organization and beta usage. Service quotas may apply during high traffic.",
                        "Because evidence files are stored privately on your device for maximum privacy, uninstalling the app or erasing app data removes local evidence files. Always retain personal copies of original invoices and exported A4 complaint PDFs.",
                        "Grievance & Privacy Contact: Use the in-app Customer Support Chat (signed-in ticket desk) for privacy requests, corrections, or security reports."
                    )
                )
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun PolicySectionCard(
    icon: ImageVector,
    title: String,
    bullets: List<String>
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            bullets.forEach { bullet ->
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    Text(
                        text = bullet,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
