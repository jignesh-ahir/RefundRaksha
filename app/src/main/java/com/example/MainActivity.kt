package com.example

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.security.UrlSafetyGuard
import com.example.data.RefundRakshaRepository
import com.example.data.authStateFlow
import com.example.data.onGoogleSignInClicked
import com.example.data.signOutSafely
import com.example.domain.model.UiState
import com.example.ui.RefundRakshaViewModel
import com.example.ui.UiOneShotEvent
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CaseDetailScreen
import com.example.ui.screens.CaseFormScreen
import com.example.ui.screens.CasesScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.PrivacyPolicyScreen
import com.example.ui.screens.RemindersScreen
import com.example.ui.screens.ResourcesAndSettingsScreen
import com.example.ui.screens.SupportChatScreen
import com.example.ui.theme.RefundRakshaTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RefundRakshaTheme {
                RefundRakshaRoot()
            }
        }
    }
}

private enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DASHBOARD("Home", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    CASES("Cases", Icons.Filled.Folder, Icons.Outlined.Folder),
    REMINDERS("Reminders", Icons.Filled.Notifications, Icons.Outlined.Notifications),
    SUPPORT("Support", Icons.Filled.SupportAgent, Icons.Outlined.SupportAgent),
    PORTALS("Portals", Icons.Filled.AccountBalance, Icons.Outlined.AccountBalance)
}

private enum class OverlayRoute {
    NONE,
    CREATE_CASE,
    EDIT_CASE,
    CASE_DETAIL,
    PRIVACY_POLICY
}

@Composable
private fun RefundRakshaRoot(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    var isGuestMode by rememberSaveable { mutableStateOf(false) }
    var showGuestPrivacyPolicy by rememberSaveable { mutableStateOf(false) }

    val user = currentUser
    if (user == null) {
        if (showGuestPrivacyPolicy) {
            PrivacyPolicyScreen(onBack = { showGuestPrivacyPolicy = false })
        } else if (!isGuestMode) {
            AuthScreen(
                onAuthSuccess = { isGuestMode = false },
                onSkipForNow = { isGuestMode = true },
                onOpenPrivacyPolicy = { showGuestPrivacyPolicy = true }
            )
        } else {
            // Guest Explore Shell: ZERO Firestore listeners or repository calls while unauthenticated.
            // Users can inspect all tabs, Support Chat, Official Portals, and Privacy Policy,
            // while creating/raising grievances cleanly gates behind Google Sign-In.
            GuestExploreShell(
                onOpenPrivacyPolicy = { showGuestPrivacyPolicy = true },
                onSignedIn = { isGuestMode = false }
            )
        }
    } else {
        key(user.uid) {
            RefundRakshaAuthenticatedShell(
                currentUserId = user.uid,
                userEmail = user.email ?: "",
                userDisplayName = user.displayName ?: "Consumer"
            )
        }
    }
}

@Composable
private fun GuestExploreShell(
    onOpenPrivacyPolicy: () -> Unit,
    onSignedIn: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var currentTab by rememberSaveable { mutableStateOf(MainTab.DASHBOARD) }
    var showGuestComplaintForm by rememberSaveable { mutableStateOf(false) }
    var preselectedRoute by rememberSaveable { mutableStateOf<String?>(null) }
    var signInPromptReason by remember { mutableStateOf<String?>(null) }

    if (showGuestComplaintForm) {
        CaseFormScreen(
            existingCase = null,
            isBusy = false,
            onBack = { showGuestComplaintForm = false },
            onSubmit = {},
            initialTargetRoute = preselectedRoute,
            isGuestMode = true,
            onOpenOfficialUrl = { url ->
                openVerifiedOfficialUrl(context, url) { msg ->
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                }
            },
            onRequireSignIn = {
                signInPromptReason = "Raising or saving a formal grievance requires a verified Google account so your complaint record and evidence remain strictly private under Row-Level Security."
            }
        )
        signInPromptReason?.let { reason ->
            SignInRequiredDialog(
                reason = reason,
                onDismiss = { signInPromptReason = null },
                onAuthSuccess = {
                    signInPromptReason = null
                    showGuestComplaintForm = false
                    onSignedIn()
                },
                onAuthError = { msg ->
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                }
            )
        }
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        MainTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        MainTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp)

                    when (currentTab) {
                        MainTab.DASHBOARD -> DashboardScreen(
                            displayName = "Guest",
                            casesState = UiState.Success(emptyList()),
                            remindersState = UiState.Success(emptyList()),
                            onCreateCaseClick = {
                                preselectedRoute = "nch"
                                showGuestComplaintForm = true
                            },
                            onOpenCase = {},
                            onViewAllCases = { currentTab = MainTab.CASES },
                            onViewReminders = { currentTab = MainTab.REMINDERS },
                            onOpenResources = { currentTab = MainTab.PORTALS },
                            onOpenSupportChat = { currentTab = MainTab.SUPPORT },
                            onOpenPrivacyPolicy = onOpenPrivacyPolicy,
                            onOpenOfficialUrl = { url ->
                                openVerifiedOfficialUrl(context, url) { msg ->
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                }
                            },
                            isGuestMode = true,
                            onSignInClick = {
                                signInPromptReason = "Sign in with Google to save cases, upload private evidence, and export complaint PDFs."
                            },
                            modifier = contentModifier
                        )

                        MainTab.CASES -> CasesScreen(
                            casesState = UiState.Success(emptyList()),
                            onCreateCaseClick = {
                                preselectedRoute = "nch"
                                showGuestComplaintForm = true
                            },
                            onOpenCase = {},
                            modifier = contentModifier
                        )

                        MainTab.REMINDERS -> RemindersScreen(
                            remindersState = UiState.Success(emptyList()),
                            cases = emptyList(),
                            isBusy = false,
                            onCreateReminder = { _, _, _, _, _ ->
                                signInPromptReason = "Sign in with Google to schedule follow-up reminders linked to your refund cases."
                            },
                            onUpdateReminderStatus = { _, _ -> },
                            onDeleteReminder = {},
                            onOpenCase = {},
                            modifier = contentModifier
                        )

                        MainTab.SUPPORT -> SupportChatScreen(
                            isSignedIn = false,
                            messagesState = UiState.Success(emptyList()),
                            isBusy = false,
                            onSendAuthenticatedMessage = { _, _, _, _ -> },
                            onOpenPrivacyPolicy = onOpenPrivacyPolicy,
                            onRequireSignInForGrievance = {
                                signInPromptReason = "Sign in with Google to raise a grievance or save formal customer support tickets to your account."
                            },
                            onOpenComplaintForm = {
                                preselectedRoute = "nch"
                                showGuestComplaintForm = true
                            },
                            onOpenPortals = { currentTab = MainTab.PORTALS },
                            modifier = contentModifier
                        )

                        MainTab.PORTALS -> ResourcesAndSettingsScreen(
                            isSignedIn = false,
                            userEmail = "",
                            profile = null,
                            auditLogsState = UiState.Success(emptyList()),
                            isBusy = false,
                            onOpenOfficialUrl = { url ->
                                openVerifiedOfficialUrl(context, url) { msg ->
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                }
                            },
                            onOpenPrivacyPolicy = onOpenPrivacyPolicy,
                            onSaveProfile = { _, _ -> },
                            onExportJsonData = {},
                            onSignInClick = {
                                signInPromptReason = "Sign in with Google to raise grievances, manage profile preferences, and back up your data."
                            },
                            onSignOut = {},
                            onDeleteAccountConfirmed = {},
                            onStartComplaintForPortal = { routeId ->
                                preselectedRoute = routeId
                                showGuestComplaintForm = true
                            },
                            modifier = contentModifier
                        )
                    }
                }
            }
        }
    }

    signInPromptReason?.let { reason ->
        SignInRequiredDialog(
            reason = reason,
            onDismiss = { signInPromptReason = null },
            onAuthSuccess = {
                signInPromptReason = null
                onSignedIn()
            },
            onAuthError = { msg ->
                scope.launch { snackbarHostState.showSnackbar(msg) }
            }
        )
    }
}

@Composable
private fun SignInRequiredDialog(
    reason: String,
    onDismiss: () -> Unit,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        icon = { Icon(Icons.Filled.Lock, contentDescription = null) },
        title = { Text("Account Required for Grievances") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(reason, style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = "You can continue browsing features, customer support chat, official portals, and our Privacy Policy as a guest anytime.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = Color.White
                ),
                onClick = {
                    isLoading = true
                    onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = {
                            isLoading = false
                            onAuthSuccess()
                        },
                        onAuthError = { msg ->
                            isLoading = false
                            onAuthError(msg)
                        },
                        scope = scope,
                        onAuthCancelled = { isLoading = false }
                    )
                },
                modifier = Modifier.testTag("dialog_google_sign_in_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Signing in...")
                } else {
                    Text("Sign in with Google")
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !isLoading, onClick = onDismiss) {
                Text("Keep Exploring")
            }
        }
    )
}

@Composable
private fun RefundRakshaAuthenticatedShell(
    currentUserId: String,
    userEmail: String,
    userDisplayName: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val viewModel: RefundRakshaViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "Application missing in CreationExtras" }
                RefundRakshaViewModel(
                    repository = RefundRakshaRepository(app.applicationContext),
                    currentUserId = currentUserId,
                    initialDisplayName = userDisplayName
                )
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val casesState by viewModel.casesState.collectAsStateWithLifecycle()
    val remindersState by viewModel.remindersState.collectAsStateWithLifecycle()
    val documentsState by viewModel.documentsState.collectAsStateWithLifecycle()
    val auditLogsState by viewModel.auditLogsState.collectAsStateWithLifecycle()
    val supportMessagesState by viewModel.supportMessagesState.collectAsStateWithLifecycle()
    val selectedCaseId by viewModel.selectedCaseId.collectAsStateWithLifecycle()
    val selectedCaseEventsState by viewModel.selectedCaseEventsState.collectAsStateWithLifecycle()
    val selectedCaseEvidenceState by viewModel.selectedCaseEvidenceState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(MainTab.DASHBOARD) }
    var overlayRoute by rememberSaveable { mutableStateOf(OverlayRoute.NONE) }
    var preselectedPortalRoute by rememberSaveable { mutableStateOf<String?>(null) }

    val cases = (casesState as? UiState.Success)?.data ?: emptyList()
    val documents = (documentsState as? UiState.Success)?.data ?: emptyList()
    val profile = (profileState as? UiState.Success)?.data
    val selectedCase = cases.firstOrNull { it.id == selectedCaseId }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { ev ->
            when (ev) {
                is UiOneShotEvent.Snackbar -> snackbarHostState.showSnackbar(ev.message)
                is UiOneShotEvent.OpenPdfUri -> launchShareOrViewUri(
                    context = context,
                    uri = ev.uri,
                    mimeType = "application/pdf",
                    chooserTitle = "Open or Share Complaint PDF",
                    onError = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                )
                is UiOneShotEvent.OpenEvidenceUri -> launchShareOrViewUri(
                    context = context,
                    uri = ev.uri,
                    mimeType = ev.mimeType,
                    chooserTitle = "Open Verified Evidence",
                    onError = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                )
                is UiOneShotEvent.ShareJsonExportUri -> launchShareOrViewUri(
                    context = context,
                    uri = ev.uri,
                    mimeType = "application/json",
                    chooserTitle = "Export RefundRaksha JSON Backup",
                    preferShare = true,
                    onError = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                )
                UiOneShotEvent.AccountErasedSignOut -> {
                    signOutSafely(credentialManager, scope)
                }
            }
        }
    }

    // Sub-screen overlays
    when (overlayRoute) {
        OverlayRoute.PRIVACY_POLICY -> {
            PrivacyPolicyScreen(onBack = { overlayRoute = OverlayRoute.NONE })
            return
        }

        OverlayRoute.CREATE_CASE -> {
            CaseFormScreen(
                existingCase = null,
                isBusy = isBusy,
                onBack = { overlayRoute = OverlayRoute.NONE },
                onSubmit = { input ->
                    viewModel.createCase(input) { newId ->
                        viewModel.selectCase(newId)
                        overlayRoute = OverlayRoute.CASE_DETAIL
                    }
                },
                defaultComplainantName = profile?.displayName ?: userDisplayName,
                defaultComplainantContact = userEmail,
                initialTargetRoute = preselectedPortalRoute,
                onOpenOfficialUrl = { url ->
                    openVerifiedOfficialUrl(context, url) { msg ->
                        scope.launch { snackbarHostState.showSnackbar(msg) }
                    }
                }
            )
            return
        }

        OverlayRoute.EDIT_CASE -> {
            if (selectedCase != null) {
                CaseFormScreen(
                    existingCase = selectedCase,
                    isBusy = isBusy,
                    onBack = { overlayRoute = OverlayRoute.CASE_DETAIL },
                    onSubmit = { input ->
                        viewModel.updateCaseDetails(selectedCase.id, input) {
                            overlayRoute = OverlayRoute.CASE_DETAIL
                        }
                    },
                    defaultComplainantName = profile?.displayName ?: userDisplayName,
                    defaultComplainantContact = userEmail,
                    onOpenOfficialUrl = { url ->
                        openVerifiedOfficialUrl(context, url) { msg ->
                            scope.launch { snackbarHostState.showSnackbar(msg) }
                        }
                    }
                )
                return
            } else {
                overlayRoute = OverlayRoute.NONE
            }
        }

        OverlayRoute.CASE_DETAIL -> {
            if (selectedCase != null) {
                val existingDoc = documents.firstOrNull { it.caseId == selectedCase.id }
                CaseDetailScreen(
                    refundCase = selectedCase,
                    consumerName = profile?.displayName ?: userDisplayName,
                    eventsState = selectedCaseEventsState,
                    evidenceState = selectedCaseEvidenceState,
                    existingDocument = existingDoc,
                    isBusy = isBusy,
                    onBack = {
                        viewModel.selectCase(null)
                        overlayRoute = OverlayRoute.NONE
                    },
                    onEditCase = { overlayRoute = OverlayRoute.EDIT_CASE },
                    onUpdateStatus = { st, amt -> viewModel.updateCaseStatus(selectedCase.id, st, amt) },
                    onToggleArchive = { archived -> viewModel.toggleArchiveCase(selectedCase.id, archived) },
                    onDeleteCase = {
                        viewModel.deleteCase(selectedCase.id) {
                            overlayRoute = OverlayRoute.NONE
                        }
                    },
                    onAddTimelineEvent = { type, title, desc, date, done ->
                        viewModel.addTimelineEvent(selectedCase.id, type, title, desc, date, done)
                    },
                    onAttachEvidenceUri = { uri -> viewModel.attachEvidenceFile(selectedCase.id, uri) },
                    onOpenEvidence = { ev -> viewModel.openEvidencePreview(ev) },
                    onDeleteEvidence = { ev -> viewModel.deleteEvidence(ev) },
                    onQuickAddReminder = { dueDate, msg, done ->
                        viewModel.createReminder(
                            caseId = selectedCase.id,
                            caseTitle = "${selectedCase.platformName} - ${selectedCase.productName}",
                            dueDateIso = dueDate,
                            message = msg,
                            onSuccess = done
                        )
                    },
                    onExportDraftPdf = { docId, title, body, version ->
                        viewModel.saveAndExportComplaintPdf(
                            caseId = selectedCase.id,
                            existingDocId = docId,
                            draftTitle = title,
                            draftBody = body,
                            templateVersion = version
                        )
                    },
                    onCopiedMessage = {
                        scope.launch { snackbarHostState.showSnackbar("Complaint draft copied to clipboard.") }
                    }
                )
                return
            } else {
                overlayRoute = OverlayRoute.NONE
            }
        }

        OverlayRoute.NONE -> Unit
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        MainTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        MainTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp)

                    when (currentTab) {
                        MainTab.DASHBOARD -> DashboardScreen(
                            displayName = profile?.displayName ?: userDisplayName,
                            casesState = casesState,
                            remindersState = remindersState,
                            onCreateCaseClick = {
                                preselectedPortalRoute = "nch"
                                overlayRoute = OverlayRoute.CREATE_CASE
                            },
                            onOpenCase = { id ->
                                viewModel.selectCase(id)
                                overlayRoute = OverlayRoute.CASE_DETAIL
                            },
                            onViewAllCases = { currentTab = MainTab.CASES },
                            onViewReminders = { currentTab = MainTab.REMINDERS },
                            onOpenResources = { currentTab = MainTab.PORTALS },
                            onOpenSupportChat = { currentTab = MainTab.SUPPORT },
                            onOpenPrivacyPolicy = { overlayRoute = OverlayRoute.PRIVACY_POLICY },
                            onOpenOfficialUrl = { url ->
                                openVerifiedOfficialUrl(context, url) { msg ->
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                }
                            },
                            modifier = contentModifier
                        )

                        MainTab.CASES -> CasesScreen(
                            casesState = casesState,
                            onCreateCaseClick = {
                                preselectedPortalRoute = "nch"
                                overlayRoute = OverlayRoute.CREATE_CASE
                            },
                            onOpenCase = { id ->
                                viewModel.selectCase(id)
                                overlayRoute = OverlayRoute.CASE_DETAIL
                            },
                            modifier = contentModifier
                        )

                        MainTab.REMINDERS -> RemindersScreen(
                            remindersState = remindersState,
                            cases = cases.filter { !it.archived },
                            isBusy = isBusy,
                            onCreateReminder = { caseId, title, dueDate, msg, done ->
                                viewModel.createReminder(caseId, title, dueDate, msg, done)
                            },
                            onUpdateReminderStatus = { id, status ->
                                viewModel.updateReminderStatus(id, status)
                            },
                            onDeleteReminder = { id -> viewModel.deleteReminder(id) },
                            onOpenCase = { caseId ->
                                viewModel.selectCase(caseId)
                                overlayRoute = OverlayRoute.CASE_DETAIL
                            },
                            modifier = contentModifier
                        )

                        MainTab.SUPPORT -> SupportChatScreen(
                            isSignedIn = true,
                            messagesState = supportMessagesState,
                            isBusy = isBusy,
                            onSendAuthenticatedMessage = { cat, text, reply, onSent ->
                                viewModel.sendSupportMessage(cat, text, reply, onSent)
                            },
                            onOpenPrivacyPolicy = { overlayRoute = OverlayRoute.PRIVACY_POLICY },
                            onRequireSignInForGrievance = {},
                            onOpenComplaintForm = {
                                preselectedPortalRoute = "nch"
                                overlayRoute = OverlayRoute.CREATE_CASE
                            },
                            onOpenPortals = { currentTab = MainTab.PORTALS },
                            modifier = contentModifier
                        )

                        MainTab.PORTALS -> ResourcesAndSettingsScreen(
                            isSignedIn = true,
                            userEmail = userEmail,
                            profile = profile,
                            auditLogsState = auditLogsState,
                            isBusy = isBusy,
                            onOpenOfficialUrl = { url ->
                                openVerifiedOfficialUrl(context, url) { msg ->
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                }
                            },
                            onOpenPrivacyPolicy = { overlayRoute = OverlayRoute.PRIVACY_POLICY },
                            onSaveProfile = { name, lang ->
                                viewModel.updateProfilePreferences(name, lang)
                            },
                            onExportJsonData = { viewModel.exportAllUserData() },
                            onSignInClick = {},
                            onSignOut = { signOutSafely(credentialManager, scope) },
                            onDeleteAccountConfirmed = { viewModel.deleteAccountAndAllData() },
                            onStartComplaintForPortal = { routeId ->
                                preselectedPortalRoute = routeId
                                overlayRoute = OverlayRoute.CREATE_CASE
                            },
                            modifier = contentModifier
                        )
                    }
                }
            }
        }
    }
}

private fun openVerifiedOfficialUrl(
    context: Context,
    url: String,
    onError: (String) -> Unit
) {
    if (UrlSafetyGuard.isSafeOfficialHttpsUrl(url)) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, url.toUri())
            context.startActivity(intent)
        } catch (_: Exception) {
            onError("No browser app found to open $url")
        }
    } else {
        onError("Blocked unverified external link.")
    }
}

private fun launchShareOrViewUri(
    context: Context,
    uri: Uri,
    mimeType: String,
    chooserTitle: String,
    preferShare: Boolean = false,
    onError: (String) -> Unit
) {
    try {
        val intent = if (preferShare) {
            Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    } catch (_: Exception) {
        try {
            val fallbackShare = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(fallbackShare, chooserTitle))
        } catch (_: Exception) {
            onError("File saved privately, but no viewer app is installed to open it.")
        }
    }
}
