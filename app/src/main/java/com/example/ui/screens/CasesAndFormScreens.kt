package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.security.CurrencyFormatter
import com.example.core.security.InputSanitizer
import com.example.data.CaseInput
import com.example.domain.model.CaseIssueType
import com.example.domain.model.CaseStatus
import com.example.domain.model.DesiredResolution
import com.example.domain.model.OfficialGrievanceDirectory
import com.example.domain.model.PaymentMethod
import com.example.domain.model.RefundCase
import com.example.domain.model.UiState
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ErrorStateBanner
import com.example.ui.components.RefundCaseCard

private enum class CaseFilterTab(val label: String) {
    ACTIVE("Active"),
    ESCALATION("Follow-Up / Escalation"),
    RESOLVED("Resolved / Closed"),
    ARCHIVED("Archived"),
    ALL("All")
}

@Composable
fun CasesScreen(
    casesState: UiState<List<RefundCase>>,
    onCreateCaseClick: () -> Unit,
    onOpenCase: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable { mutableStateOf(CaseFilterTab.ACTIVE) }

    val allCases = (casesState as? UiState.Success)?.data ?: emptyList()
    val filtered = allCases.filter { c ->
        val matchesTab = when (selectedFilter) {
            CaseFilterTab.ACTIVE -> !c.archived && c.parsedStatus != CaseStatus.RESOLVED && c.parsedStatus != CaseStatus.CLOSED
            CaseFilterTab.ESCALATION -> !c.archived && (c.parsedStatus == CaseStatus.FOLLOW_UP_DUE || c.parsedStatus == CaseStatus.ESCALATION_CONSIDERED)
            CaseFilterTab.RESOLVED -> !c.archived && (c.parsedStatus == CaseStatus.RESOLVED || c.parsedStatus == CaseStatus.CLOSED)
            CaseFilterTab.ARCHIVED -> c.archived
            CaseFilterTab.ALL -> true
        }
        val q = searchQuery.trim().lowercase()
        val matchesQuery = q.isEmpty() ||
            c.productName.lowercase().contains(q) ||
            c.platformName.lowercase().contains(q) ||
            (c.orderReference?.lowercase()?.contains(q) == true) ||
            (c.complaintReference?.lowercase()?.contains(q) == true)
        matchesTab && matchesQuery
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "Refund Cases",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Search, filter, and track every consumer dispute",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it.take(80) },
                    placeholder = { Text("Search product, platform, order or ticket ID...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cases_search_input")
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(CaseFilterTab.entries) { tab ->
                        FilterChip(
                            selected = selectedFilter == tab,
                            onClick = { selectedFilter = tab },
                            label = { Text(tab.label) },
                            modifier = Modifier.testTag("case_filter_${tab.name.lowercase()}")
                        )
                    }
                }
            }

            if (casesState is UiState.Error) {
                item { ErrorStateBanner(message = casesState.message) }
            }

            if (casesState is UiState.Loading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) { CircularProgressIndicator() }
                }
            } else if (filtered.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Filled.FolderOpen,
                        title = "No matching cases",
                        description = if (allCases.isEmpty()) {
                            "Tap the button below to log your first online shopping refund or return case."
                        } else {
                            "Try clearing your search or switching to another status filter."
                        },
                        action = if (allCases.isEmpty()) {
                            {
                                Button(onClick = onCreateCaseClick) {
                                    Icon(Icons.Filled.Add, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Create Case")
                                }
                            }
                        } else null
                    )
                }
            } else {
                items(filtered, key = { it.id }) { refundCase ->
                    RefundCaseCard(
                        refundCase = refundCase,
                        onClick = { onOpenCase(refundCase.id) }
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = onCreateCaseClick,
            containerColor = MaterialTheme.colorScheme.secondary,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("cases_fab_add")
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Create new refund case")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CaseFormScreen(
    existingCase: RefundCase?,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSubmit: (CaseInput) -> Unit,
    defaultComplainantName: String = "",
    defaultComplainantContact: String = "",
    initialTargetRoute: String? = null,
    isGuestMode: Boolean = false,
    onOpenOfficialUrl: (String) -> Unit = {},
    onRequireSignIn: () -> Unit = {}
) {
    BackHandler(onBack = onBack)

    var targetRoute by rememberSaveable {
        mutableStateOf(existingCase?.targetGrievanceRoute ?: initialTargetRoute ?: "nch")
    }
    var complainantName by rememberSaveable {
        mutableStateOf(existingCase?.complainantName ?: defaultComplainantName)
    }
    var complainantContact by rememberSaveable {
        mutableStateOf(existingCase?.complainantContact ?: defaultComplainantContact)
    }
    var complainantCityState by rememberSaveable {
        mutableStateOf(existingCase?.complainantCityState ?: "")
    }
    var platformName by rememberSaveable { mutableStateOf(existingCase?.platformName ?: "") }
    var sellerName by rememberSaveable { mutableStateOf(existingCase?.sellerName ?: "") }
    var productName by rememberSaveable { mutableStateOf(existingCase?.productName ?: "") }
    var orderReference by rememberSaveable { mutableStateOf(existingCase?.orderReference ?: "") }
    var transactionReference by rememberSaveable { mutableStateOf(existingCase?.transactionReference ?: "") }
    var paymentMethod by rememberSaveable {
        mutableStateOf(existingCase?.parsedPaymentMethod ?: PaymentMethod.UPI)
    }
    var amountRupees by rememberSaveable {
        mutableStateOf(
            existingCase?.let { CurrencyFormatter.formatPaiseAsEditableRupees(it.orderAmountPaise) } ?: ""
        )
    }
    var issueType by rememberSaveable {
        mutableStateOf(existingCase?.parsedIssueType ?: CaseIssueType.REFUND_PENDING)
    }
    var desiredResolution by rememberSaveable {
        mutableStateOf(existingCase?.parsedDesiredResolution ?: DesiredResolution.FULL_REFUND)
    }
    var description by rememberSaveable { mutableStateOf(existingCase?.description ?: "") }
    var complaintReference by rememberSaveable { mutableStateOf(existingCase?.complaintReference ?: "") }
    var purchaseDate by rememberSaveable { mutableStateOf(existingCase?.purchaseDate ?: "") }
    var complaintDate by rememberSaveable { mutableStateOf(existingCase?.complaintDate ?: "") }
    var expectedRefundDate by rememberSaveable { mutableStateOf(existingCase?.expectedRefundDate ?: "") }
    var truthDeclarationAccepted by rememberSaveable { mutableStateOf(existingCase != null) }
    var validationError by rememberSaveable { mutableStateOf<String?>(null) }

    val selectedPortal = OfficialGrievanceDirectory.findById(targetRoute)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (existingCase == null) "Formal Complaint Filing Form"
                        else "Edit Complaint Details"
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("case_form_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Go back")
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
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (isGuestMode) {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Previewing the complete complaint filing form in Guest Mode. Sign in with Google at the bottom when ready to save & raise your grievance.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            Text(
                text = "Complete the necessary factual information below to prepare your formal complaint record and PDF. Never enter Aadhaar, PAN, bank passwords, OTPs, or card CVV.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (validationError != null) {
                ErrorStateBanner(message = validationError!!)
            }

            // Section 1: Where to File
            FormSectionCard(
                title = "1. Where to File This Complaint",
                subtitle = "Select your target grievance portal or seller escalation route"
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = targetRoute == "seller_support",
                        onClick = { targetRoute = "seller_support" },
                        label = { Text("Seller Support") }
                    )
                    OfficialGrievanceDirectory.channels.forEach { ch ->
                        FilterChip(
                            selected = targetRoute == ch.id,
                            onClick = { targetRoute = ch.id },
                            label = { Text(ch.shortName) }
                        )
                    }
                }
                if (selectedPortal != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${selectedPortal.title}: ${selectedPortal.whenToUse}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = { onOpenOfficialUrl(selectedPortal.httpsUrl) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("form_open_selected_portal")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open Official ${selectedPortal.shortName} Website")
                    }
                }
            }

            // Section 2: Complainant Information
            FormSectionCard(
                title = "2. Complainant Information",
                subtitle = "Used on your formal complaint draft and PDF for portal follow-up"
            ) {
                OutlinedTextField(
                    value = complainantName,
                    onValueChange = { complainantName = it.take(80) },
                    label = { Text("Complainant Full Name *") },
                    placeholder = { Text("Your full name as on the invoice") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_complainant_name")
                )
                OutlinedTextField(
                    value = complainantContact,
                    onValueChange = { complainantContact = it.take(100) },
                    label = { Text("Contact Email or Mobile Number *") },
                    placeholder = { Text("e.g., name@email.com or +91 98XXXXXXXX") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_complainant_contact")
                )
                OutlinedTextField(
                    value = complainantCityState,
                    onValueChange = { complainantCityState = it.take(80) },
                    label = { Text("City & State (For Jurisdiction)") },
                    placeholder = { Text("e.g., Ahmedabad, Gujarat") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Section 3: Order, Merchant & Payment Details
            FormSectionCard(
                title = "3. Order, Merchant & Payment Details",
                subtitle = "Essential identifiers required by grievance officers & banks"
            ) {
                OutlinedTextField(
                    value = platformName,
                    onValueChange = { platformName = it.take(80) },
                    label = { Text("Platform / Company / Bank Name *") },
                    placeholder = { Text("e.g., Amazon India, Flipkart, Swiggy, Airline, Bank") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_platform_name")
                )

                OutlinedTextField(
                    value = productName,
                    onValueChange = { productName = it.take(120) },
                    label = { Text("Product or Service Name *") },
                    placeholder = { Text("e.g., Wireless Earbuds, Flight Ticket, Policy") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_product_name")
                )

                OutlinedTextField(
                    value = amountRupees,
                    onValueChange = { amountRupees = it.take(15) },
                    label = { Text("Disputed / Order Amount in INR (₹) *") },
                    placeholder = { Text("e.g., 2499 or 2499.50") },
                    prefix = { Text("₹ ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_order_amount")
                )

                Column {
                    Text(
                        text = "Payment Method",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PaymentMethod.entries.forEach { method ->
                            FilterChip(
                                selected = paymentMethod == method,
                                onClick = { paymentMethod = method },
                                label = { Text(method.label) }
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = orderReference,
                        onValueChange = { orderReference = it.take(80) },
                        label = { Text("Order / Policy ID") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = transactionReference,
                        onValueChange = { transactionReference = it.take(80) },
                        label = { Text("UTR / Payment ID") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = complaintReference,
                        onValueChange = { complaintReference = it.take(100) },
                        label = { Text("Prior Ticket / Docket ID") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = sellerName,
                        onValueChange = { sellerName = it.take(100) },
                        label = { Text("Seller / Branch") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Section 4: Complaint Narrative, Dates & Desired Resolution
            FormSectionCard(
                title = "4. Grievance Details, Dates & Relief Sought",
                subtitle = "State clear, chronological facts without exaggeration"
            ) {
                Column {
                    Text(
                        text = "Issue Category *",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        CaseIssueType.entries.forEach { type ->
                            FilterChip(
                                selected = issueType == type,
                                onClick = { issueType = type },
                                label = { Text(type.label) }
                            )
                        }
                    }
                }

                Column {
                    Text(
                        text = "Desired Resolution *",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        DesiredResolution.entries.forEach { res ->
                            FilterChip(
                                selected = desiredResolution == res,
                                onClick = { desiredResolution = res },
                                label = { Text(res.label) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(2000) },
                    label = { Text("Factual Description of Issue *") },
                    placeholder = { Text("State what was ordered, what went wrong, dates you contacted support, and current status...") },
                    supportingText = { Text("${description.length}/2000 characters") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_case_description")
                )

                Text(
                    text = "Key Dates (Optional • YYYY-MM-DD)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                DateInputRow(
                    label = "Purchase / Transaction Date",
                    value = purchaseDate,
                    onValueChange = { purchaseDate = it.take(10) }
                )
                DateInputRow(
                    label = "First Complaint Date",
                    value = complaintDate,
                    onValueChange = { complaintDate = it.take(10) }
                )
                DateInputRow(
                    label = "Promised / Expected Refund Date",
                    value = expectedRefundDate,
                    onValueChange = { expectedRefundDate = it.take(10) }
                )
            }

            // Section 5: Truthfulness & Zero-Harm Declaration
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = truthDeclarationAccepted,
                        onCheckedChange = { truthDeclarationAccepted = it },
                        modifier = Modifier.testTag("input_truth_declaration_checkbox")
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "I confirm that the details entered above are factual and truthful, and do not include passwords, OTPs, or card CVV.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Button(
                onClick = {
                    if (isGuestMode) {
                        onRequireSignIn()
                        return@Button
                    }
                    val cName = InputSanitizer.sanitizeSingleLine(complainantName, 80)
                    val cContact = InputSanitizer.sanitizeSingleLine(complainantContact, 100)
                    val pName = InputSanitizer.sanitizeSingleLine(platformName, 80)
                    val prName = InputSanitizer.sanitizeSingleLine(productName, 120)
                    val desc = InputSanitizer.sanitizeMultiLine(description, 2000)
                    val paiseRes = InputSanitizer.parseRupeesToPaise(amountRupees)
                    val pDateRes = InputSanitizer.sanitizeOptionalIsoDate(purchaseDate)
                    val cDateRes = InputSanitizer.sanitizeOptionalIsoDate(complaintDate)
                    val eDateRes = InputSanitizer.sanitizeOptionalIsoDate(expectedRefundDate)

                    val err = when {
                        cName.isBlank() -> "Please enter the complainant's full name."
                        cContact.isBlank() -> "Please enter a contact email or mobile number for complaint follow-up."
                        pName.isBlank() -> "Please enter the platform, company, or bank name."
                        prName.isBlank() -> "Please enter the product or service name."
                        paiseRes.isFailure -> paiseRes.exceptionOrNull()?.message
                        desc.isBlank() -> "Please provide a factual summary of the issue."
                        pDateRes.isFailure -> "Purchase date: ${pDateRes.exceptionOrNull()?.message}"
                        cDateRes.isFailure -> "Complaint date: ${cDateRes.exceptionOrNull()?.message}"
                        eDateRes.isFailure -> "Expected refund date: ${eDateRes.exceptionOrNull()?.message}"
                        !truthDeclarationAccepted -> "Please confirm the truthfulness & zero-harm declaration before saving."
                        else -> InputSanitizer.validateDateOrder(pDateRes.getOrNull(), cDateRes.getOrNull())
                    }

                    if (err != null) {
                        validationError = err
                    } else {
                        validationError = null
                        onSubmit(
                            CaseInput(
                                platformName = pName,
                                sellerName = sellerName.ifBlank { null },
                                productName = prName,
                                orderReference = orderReference.ifBlank { null },
                                amountInputRupees = amountRupees,
                                issueType = issueType,
                                description = desc,
                                complaintReference = complaintReference.ifBlank { null },
                                purchaseDate = pDateRes.getOrNull(),
                                complaintDate = cDateRes.getOrNull(),
                                expectedRefundDate = eDateRes.getOrNull(),
                                complainantName = cName,
                                complainantContact = cContact,
                                complainantCityState = complainantCityState.ifBlank { null },
                                paymentMethod = paymentMethod,
                                transactionReference = transactionReference.ifBlank { null },
                                targetGrievanceRoute = targetRoute,
                                desiredResolution = desiredResolution
                            )
                        )
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_case_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                } else if (isGuestMode) {
                    Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sign in with Google to Raise Grievance")
                } else {
                    Text(if (existingCase == null) "Save & Prepare Complaint Record" else "Save Complaint Changes")
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun FormSectionCard(
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            content()
        }
    }
}

@Composable
private fun DateInputRow(
    label: String,
    value: String,
    onValueChange: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            placeholder = { Text("YYYY-MM-DD") },
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        TextButton(onClick = { onValueChange(InputSanitizer.todayIsoDate()) }) {
            Icon(Icons.Filled.Today, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Today")
        }
    }
}
