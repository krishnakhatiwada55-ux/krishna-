package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.CatalogItemEntity
import com.example.data.CompanyProfileEntity
import com.example.data.CustomerEntity
import com.example.ui.EditorLineItem
import com.example.ui.QuotationEditorState
import com.example.ui.components.BsDatePickerDialog
import com.example.ui.components.SectionCard
import com.example.util.AdDate
import com.example.util.COMMON_UNITS
import com.example.util.DiscountType
import com.example.util.DocLanguage
import com.example.util.NepaliDateConverter
import com.example.util.QuotationStatus
import com.example.util.VatMode

private enum class DateTarget { ISSUE, VALID }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuotationEditorScreen(
    state: QuotationEditorState,
    profile: CompanyProfileEntity,
    customers: List<CustomerEntity>,
    catalogItems: List<CatalogItemEntity>,
    onUpdateState: ((QuotationEditorState) -> QuotationEditorState) -> Unit,
    onSelectCustomer: (CustomerEntity) -> Unit,
    onSaveCustomerToDirectory: () -> Unit,
    onAddLineItem: (CatalogItemEntity?) -> Unit,
    onUpdateLineItem: (String, (EditorLineItem) -> EditorLineItem) -> Unit,
    onRemoveLineItem: (String) -> Unit,
    onSave: (openPreviewAfter: Boolean) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }

    var bsPickerTarget by remember { mutableStateOf<DateTarget?>(null) }
    var adPickerTarget by remember { mutableStateOf<DateTarget?>(null) }
    var showCustomerPicker by remember { mutableStateOf(false) }
    var showCatalogPicker by remember { mutableStateOf(false) }

    val totals = state.totals
    val currency = profile.currencySymbol.ifBlank { "Rs." }
    val np = state.useNepaliDigits

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (state.editingId == 0L) "New Quotation" else "Edit Quotation",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = state.quoteNumber.ifBlank { "Draft" },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("editor_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { onSave(false) }, modifier = Modifier.testTag("editor_save_top_btn")) {
                        Icon(Icons.Default.Save, contentDescription = "Save quotation")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                tonalElevation = 4.dp,
                shadowElevation = 8.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Grand Total",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = NepaliDateConverter.formatNpr(totals.grandTotal, currency, np),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onSave(false) },
                            modifier = Modifier.testTag("editor_save_btn"),
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save")
                        }
                        Button(
                            onClick = { onSave(true) },
                            modifier = Modifier.testTag("editor_preview_btn"),
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("PDF")
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 1. Quote Header & Language
            item(key = "header") {
                SectionCard(title = "Quotation Details", subtitle = "कोटेशन विवरण") {
                    OutlinedTextField(
                        value = state.quoteNumber,
                        onValueChange = { v -> onUpdateState { it.copy(quoteNumber = v) } },
                        label = { Text("Quotation Number (कोटेशन नं.)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("editor_quote_number"),
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = state.subject,
                        onValueChange = { v -> onUpdateState { it.copy(subject = v) } },
                        label = { Text("Subject / Title (विषय)") },
                        placeholder = { Text("e.g., Supply of Solar Panels") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("editor_subject"),
                    )
                    Spacer(Modifier.height(12.dp))
                    Text("Status", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        QuotationStatus.entries.forEach { st ->
                            FilterChip(
                                selected = state.status == st,
                                onClick = { onUpdateState { it.copy(status = st) } },
                                label = { Text("${st.labelEn} (${st.labelNe})") }
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Document Language", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DocLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = state.docLanguage == lang,
                                onClick = { onUpdateState { it.copy(docLanguage = lang) } },
                                label = { Text(lang.label) }
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text("Nepali Digits (देवनागरी अङ्क)", style = MaterialTheme.typography.bodyMedium)
                            Text("Show dates & amounts as १२३४ instead of 1234", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = state.useNepaliDigits,
                            onCheckedChange = { v -> onUpdateState { it.copy(useNepaliDigits = v) } },
                            modifier = Modifier.testTag("editor_nepali_digits_switch")
                        )
                    }
                }
            }

            // 2. Dual Nepali BS & English AD Dates Card
            item(key = "dates") {
                SectionCard(
                    title = "Nepali (BS) & English (AD) Dates",
                    subtitle = "Auto-converted • स्वचालित रूपान्तरण",
                ) {
                    DateDualRow(
                        label = "Issue Date (मिति)",
                        bsDate = state.issueDateBs,
                        nepaliDigits = np,
                        onPickBs = { bsPickerTarget = DateTarget.ISSUE },
                        onPickAd = { adPickerTarget = DateTarget.ISSUE },
                        bsTag = "pick_issue_bs_btn",
                        adTag = "pick_issue_ad_btn",
                    )
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(12.dp))
                    DateDualRow(
                        label = "Valid Until (मान्य अवधि)",
                        bsDate = state.validUntilBs,
                        nepaliDigits = np,
                        onPickBs = { bsPickerTarget = DateTarget.VALID },
                        onPickAd = { adPickerTarget = DateTarget.VALID },
                        bsTag = "pick_valid_bs_btn",
                        adTag = "pick_valid_ad_btn",
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(7, 15, 30, 45).forEach { days ->
                            AssistChip(
                                onClick = {
                                    onUpdateState {
                                        it.copy(validUntilBs = NepaliDateConverter.addDaysToBs(it.issueDateBs, days))
                                    }
                                },
                                label = { Text("+$days days") },
                            )
                        }
                    }
                }
            }

            // 3. Customer Details Card
            item(key = "customer") {
                SectionCard(
                    title = "Customer Details",
                    subtitle = "ग्राहकको विवरण",
                    trailing = {
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            IconButton(
                                onClick = { showCustomerPicker = true },
                                modifier = Modifier.testTag("pick_customer_btn")
                            ) {
                                Icon(Icons.Default.People, contentDescription = "Pick saved customer", tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(
                                onClick = onSaveCustomerToDirectory,
                                modifier = Modifier.testTag("save_customer_dir_btn")
                            ) {
                                Icon(Icons.Default.BookmarkAdd, contentDescription = "Save customer to directory", tint = MaterialTheme.colorScheme.secondary)
                            }
                        }
                    }
                ) {
                    OutlinedTextField(
                        value = state.customerCompany,
                        onValueChange = { v -> onUpdateState { it.copy(customerCompany = v) } },
                        label = { Text("Company / Organization") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("editor_customer_company"),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = state.customerName,
                        onValueChange = { v -> onUpdateState { it.copy(customerName = v) } },
                        label = { Text("Contact Person (नाम)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("editor_customer_name"),
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = state.customerPanVat,
                            onValueChange = { v -> onUpdateState { it.copy(customerPanVat = v) } },
                            label = { Text("PAN / VAT") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = state.customerPhone,
                            onValueChange = { v -> onUpdateState { it.copy(customerPhone = v) } },
                            label = { Text("Phone (फोन)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = state.customerAddress,
                        onValueChange = { v -> onUpdateState { it.copy(customerAddress = v) } },
                        label = { Text("Address (ठेगाना)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            // 4. Line Items Section
            item(key = "items_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text("Line Items (विवरण)", style = MaterialTheme.typography.titleMedium)
                        Text("${state.items.size} item${if (state.items.size == 1) "" else "s"}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (catalogItems.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { showCatalogPicker = true },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("pick_catalog_btn"),
                            ) {
                                Icon(Icons.Default.Inventory2, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Catalog")
                            }
                        }
                        Button(
                            onClick = { onAddLineItem(null) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("add_line_item_btn"),
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add Item")
                        }
                    }
                }
            }

            items(state.items, key = { it.localId }) { item ->
                val idx = state.items.indexOf(item)
                LineItemEditorCard(
                    index = idx,
                    item = item,
                    currency = currency,
                    nepaliDigits = np,
                    canDelete = state.items.size > 1,
                    onUpdate = { transform -> onUpdateLineItem(item.localId, transform) },
                    onDelete = { onRemoveLineItem(item.localId) },
                )
            }

            // 5. Discount, VAT & Extra Charge
            item(key = "tax_discount") {
                SectionCard(title = "Discount & VAT", subtitle = "छुट र भ्याट") {
                    Text("Discount", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DiscountType.entries.forEach { dt ->
                            val lbl = when (dt) {
                                DiscountType.NONE -> "None"
                                DiscountType.PERCENT -> "Percent (%)"
                                DiscountType.FLAT -> "Flat ($currency)"
                            }
                            FilterChip(
                                selected = state.discountType == dt,
                                onClick = { onUpdateState { it.copy(discountType = dt) } },
                                label = { Text(lbl) },
                            )
                        }
                    }
                    if (state.discountType != DiscountType.NONE) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = state.discountValueText,
                            onValueChange = { v -> onUpdateState { it.copy(discountValueText = v) } },
                            label = { Text(if (state.discountType == DiscountType.PERCENT) "Discount %" else "Discount Amount ($currency)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth().testTag("editor_discount_input"),
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    Text("VAT (भ्याट)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        VatMode.entries.forEach { vm ->
                            val lbl = when (vm) {
                                VatMode.EXCLUSIVE -> "Exclusive (+VAT)"
                                VatMode.INCLUSIVE -> "Inclusive"
                                VatMode.NONE -> "No VAT"
                            }
                            FilterChip(
                                selected = state.vatMode == vm,
                                onClick = { onUpdateState { it.copy(vatMode = vm) } },
                                label = { Text(lbl) },
                            )
                        }
                    }
                    if (state.vatMode != VatMode.NONE) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = state.vatPercentText,
                            onValueChange = { v -> onUpdateState { it.copy(vatPercentText = v) } },
                            label = { Text("VAT Percentage (%)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth().testTag("editor_vat_input"),
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = state.extraChargeLabel,
                            onValueChange = { v -> onUpdateState { it.copy(extraChargeLabel = v) } },
                            label = { Text("Extra Label") },
                            singleLine = true,
                            modifier = Modifier.weight(1.2f),
                        )
                        OutlinedTextField(
                            value = state.extraChargeText,
                            onValueChange = { v -> onUpdateState { it.copy(extraChargeText = v) } },
                            label = { Text("Charge ($currency)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // 6. Live Calculation Summary
            item(key = "summary") {
                SectionCard(title = "Summary", subtitle = "कुल हिसाब") {
                    SummaryRow("Subtotal (उप-जम्मा)", NepaliDateConverter.formatNpr(totals.subtotal, currency, np))
                    if (totals.discountAmount > 0.0) {
                        SummaryRow("Discount (छुट)", "- " + NepaliDateConverter.formatNpr(totals.discountAmount, currency, np), MaterialTheme.colorScheme.secondary)
                    }
                    if (state.vatMode != VatMode.NONE) {
                        SummaryRow("Taxable Amount (करयोग्य)", NepaliDateConverter.formatNpr(totals.taxableAmount, currency, np))
                        val vLabel = if (state.vatMode == VatMode.INCLUSIVE) "VAT ${state.vatPercentText}% (Incl.)" else "VAT ${state.vatPercentText}%"
                        SummaryRow(vLabel, NepaliDateConverter.formatNpr(totals.vatAmount, currency, np))
                    }
                    if (totals.extraCharge > 0.0) {
                        SummaryRow(state.extraChargeLabel.ifBlank { "Extra Charge" }, NepaliDateConverter.formatNpr(totals.extraCharge, currency, np))
                    }
                    Spacer(Modifier.height(6.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Grand Total (कुल जम्मा)", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Text(
                            NepaliDateConverter.formatNpr(totals.grandTotal, currency, np),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = NepaliDateConverter.amountInWordsEnglish(totals.grandTotal),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            )
                            Text(
                                text = NepaliDateConverter.amountInWordsNepali(totals.grandTotal),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // 7. Notes & Terms
            item(key = "terms") {
                SectionCard(title = "Notes & Terms", subtitle = "टिप्पणी तथा शर्तहरू") {
                    OutlinedTextField(
                        value = state.notes,
                        onValueChange = { v -> onUpdateState { it.copy(notes = v) } },
                        label = { Text("Notes (टिप्पणी)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = state.terms,
                        onValueChange = { v -> onUpdateState { it.copy(terms = v) } },
                        label = { Text("Terms & Conditions (नियम तथा शर्तहरू)") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }

    // --- BS Date Picker Dialog ---
    bsPickerTarget?.let { target ->
        val initial = if (target == DateTarget.ISSUE) state.issueDateBs else state.validUntilBs
        BsDatePickerDialog(
            initialDate = initial,
            title = if (target == DateTarget.ISSUE) "Issue Date (वि.सं. मिति)" else "Valid Until (मान्य अवधि)",
            onDismiss = { bsPickerTarget = null },
            onDateSelected = { chosen ->
                onUpdateState { st ->
                    if (target == DateTarget.ISSUE) st.copy(issueDateBs = chosen)
                    else st.copy(validUntilBs = chosen)
                }
                bsPickerTarget = null
            }
        )
    }

    // --- Material 3 AD Date Picker Dialog (auto-syncs BS date!) ---
    adPickerTarget?.let { target ->
        val initialAd = if (target == DateTarget.ISSUE) state.issueDateAd else state.validUntilAd
        val dpState = rememberDatePickerState(initialSelectedDateMillis = initialAd.toEpochMillis())
        DatePickerDialog(
            onDismissRequest = { adPickerTarget = null },
            confirmButton = {
                TextButton(onClick = {
                    dpState.selectedDateMillis?.let { millis ->
                        val pickedAd = AdDate.fromEpochMillis(millis)
                        val convertedBs = NepaliDateConverter.adToBs(pickedAd)
                        onUpdateState { st ->
                            if (target == DateTarget.ISSUE) st.copy(issueDateBs = convertedBs)
                            else st.copy(validUntilBs = convertedBs)
                        }
                    }
                    adPickerTarget = null
                }) { Text("Select") }
            },
            dismissButton = {
                TextButton(onClick = { adPickerTarget = null }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = dpState)
        }
    }

    // --- Pick Customer Dialog ---
    if (showCustomerPicker) {
        Dialog(onDismissRequest = { showCustomerPicker = false }) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Select Customer", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(10.dp))
                    if (customers.isEmpty()) {
                        Text(
                            "No saved customers yet. Fill details manually and tap the bookmark icon to save.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 16.dp)
                        )
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(customers, key = { it.id }) { cust ->
                                Surface(
                                    onClick = {
                                        onSelectCustomer(cust)
                                        showCustomerPicker = false
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(cust.companyName.ifBlank { cust.name }, style = MaterialTheme.typography.titleSmall)
                                        if (cust.companyName.isNotBlank() && cust.name.isNotBlank()) {
                                            Text(cust.name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        val meta = listOfNotNull(
                                            cust.phone.takeIf { it.isNotBlank() },
                                            cust.panVatNumber.takeIf { it.isNotBlank() }?.let { "PAN: $it" }
                                        ).joinToString(" • ")
                                        if (meta.isNotBlank()) {
                                            Text(meta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { showCustomerPicker = false }, modifier = Modifier.align(Alignment.End)) {
                        Text("Close")
                    }
                }
            }
        }
    }

    // --- Pick Catalog Item Dialog ---
    if (showCatalogPicker) {
        Dialog(onDismissRequest = { showCatalogPicker = false }) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Add from Catalog", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(10.dp))
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(catalogItems, key = { it.id }) { cat ->
                            Surface(
                                onClick = {
                                    onAddLineItem(cat)
                                    showCatalogPicker = false
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(cat.name, style = MaterialTheme.typography.titleSmall)
                                        if (cat.description.isNotBlank()) {
                                            Text(cat.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            NepaliDateConverter.formatNpr(cat.defaultRate, currency, np),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text("per ${cat.unit}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { showCatalogPicker = false }, modifier = Modifier.align(Alignment.End)) {
                        Text("Close")
                    }
                }
            }
        }
    }
}

@Composable
private fun DateDualRow(
    label: String,
    bsDate: com.example.util.BsDate,
    nepaliDigits: Boolean,
    onPickBs: () -> Unit,
    onPickAd: () -> Unit,
    bsTag: String,
    adTag: String,
) {
    val adDate = remember(bsDate) { NepaliDateConverter.bsToAd(bsDate) }
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                onClick = onPickBs,
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier.weight(1.15f).testTag(bsTag),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = "Pick Nepali BS date", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Column {
                        Text("वि.सं. (BS)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text(
                            text = NepaliDateConverter.formatBsNumeric(bsDate, nepaliDigits),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = NepaliDateConverter.formatBsPrettyNe(bsDate),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                        )
                    }
                }
            }

            Surface(
                onClick = onPickAd,
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.weight(0.85f).testTag(adTag),
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Text("ई.सं. (AD)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = NepaliDateConverter.formatAdPretty(adDate),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = NepaliDateConverter.formatAdNumeric(adDate),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun LineItemEditorCard(
    index: Int,
    item: EditorLineItem,
    currency: String,
    nepaliDigits: Boolean,
    canDelete: Boolean,
    onUpdate: ((EditorLineItem) -> EditorLineItem) -> Unit,
    onDelete: () -> Unit,
) {
    var showUnitMenu by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Item #${index + 1}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = NepaliDateConverter.formatNpr(item.amount, currency, nepaliDigits),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (canDelete) {
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove item", tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = item.description,
                onValueChange = { v -> onUpdate { it.copy(description = v) } },
                label = { Text("Description (सामान / सेवाको विवरण)") },
                singleLine = false,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth().testTag("line_item_desc_$index"),
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = item.quantityText,
                    onValueChange = { v -> onUpdate { it.copy(quantityText = v) } },
                    label = { Text("Qty") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(0.75f).testTag("line_item_qty_$index"),
                )
                Box(modifier = Modifier.weight(0.9f)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clickable { showUnitMenu = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(item.unit, style = MaterialTheme.typography.bodyMedium)
                            Icon(Icons.Default.ArrowDropDown, contentDescription = "Select unit", modifier = Modifier.size(18.dp))
                        }
                    }
                    DropdownMenu(expanded = showUnitMenu, onDismissRequest = { showUnitMenu = false }) {
                        COMMON_UNITS.forEach { u ->
                            DropdownMenuItem(
                                text = { Text(u) },
                                onClick = {
                                    onUpdate { it.copy(unit = u) }
                                    showUnitMenu = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = item.rateText,
                    onValueChange = { v -> onUpdate { it.copy(rateText = v) } },
                    label = { Text("Rate ($currency)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1.2f).testTag("line_item_rate_$index"),
                )
            }
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = item.note,
                onValueChange = { v -> onUpdate { it.copy(note = v) } },
                label = { Text("Optional spec / note (ब्राण्ड / नोट)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun SummaryRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = valueColor)
    }
}
