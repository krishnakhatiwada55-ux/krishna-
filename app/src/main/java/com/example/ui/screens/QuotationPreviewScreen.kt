package com.example.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TextSnippet
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CompanyProfileEntity
import com.example.data.QuotationWithItems
import com.example.ui.components.CompanyLogoBox
import com.example.ui.components.StatusPill
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.IndigoInk
import com.example.util.DiscountType
import com.example.util.DocLanguage
import com.example.util.NepaliDateConverter
import com.example.util.PdfGenerator
import com.example.util.QuotationStatus
import com.example.util.VatMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuotationPreviewScreen(
    qwi: QuotationWithItems,
    profile: CompanyProfileEntity,
    onEdit: () -> Unit,
    onUpdateStatus: (QuotationStatus) -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val activity = context as? Activity
    val q = qwi.quotation
    val items = remember(qwi.items) { qwi.items.sortedBy { it.sortOrder } }
    val status = runCatching { QuotationStatus.valueOf(q.status) }.getOrDefault(QuotationStatus.DRAFT)
    val lang = runCatching { DocLanguage.valueOf(q.docLanguage) }.getOrDefault(DocLanguage.DUAL)
    val np = q.useNepaliDigits
    val cur = profile.currencySymbol.ifBlank { "Rs." }
    var showStatusMenu by remember { mutableStateOf(false) }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            val res = PdfGenerator.writePdfToUri(context, uri, qwi, profile)
            if (res.isSuccess) onShowMessage("A4 PDF saved successfully")
            else onShowMessage("Failed to save PDF: ${res.exceptionOrNull()?.message ?: "Error"}")
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(q.quoteNumber, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Text("A4 Print Preview", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("preview_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    Box {
                        Surface(
                            onClick = { showStatusMenu = true },
                            shape = RoundedCornerShape(10.dp),
                            color = Color.Transparent,
                        ) {
                            Box(modifier = Modifier.padding(4.dp)) {
                                StatusPill(status = status)
                            }
                        }
                        DropdownMenu(expanded = showStatusMenu, onDismissRequest = { showStatusMenu = false }) {
                            QuotationStatus.entries.forEach { st ->
                                DropdownMenuItem(
                                    text = { Text("${st.labelEn} (${st.labelNe})") },
                                    onClick = {
                                        onUpdateStatus(st)
                                        showStatusMenu = false
                                    }
                                )
                            }
                        }
                    }
                    IconButton(onClick = onEdit, modifier = Modifier.testTag("preview_edit_btn")) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit quotation")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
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
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = {
                            val res = PdfGenerator.sharePdf(context, qwi, profile)
                            if (res.isFailure) onShowMessage("Could not share PDF")
                        },
                        modifier = Modifier.testTag("share_pdf_btn")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share PDF")
                    }
                    OutlinedButton(
                        onClick = {
                            val safeName = q.quoteNumber.replace(Regex("[^a-zA-Z0-9_-]"), "_")
                            savePdfLauncher.launch("$safeName.pdf")
                        },
                        modifier = Modifier.testTag("save_pdf_btn")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save PDF")
                    }
                    if (activity != null) {
                        OutlinedButton(
                            onClick = { PdfGenerator.printQuotation(activity, qwi, profile) },
                            modifier = Modifier.testTag("print_pdf_btn")
                        ) {
                            Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Print")
                        }
                    }
                    OutlinedButton(
                        onClick = { PdfGenerator.shareTextSummary(context, qwi, profile) },
                        modifier = Modifier.testTag("share_text_btn")
                    ) {
                        Icon(Icons.Default.TextSnippet, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Text")
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Crisp White A4 Paper Sheet Preview
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(6.dp),
                color = Color.White,
                shadowElevation = 6.dp,
            ) {
                Column {
                    // Navy + Crimson Accent Header Strip
                    Row(modifier = Modifier.fillMaxWidth().height(7.dp)) {
                        Box(modifier = Modifier.weight(0.78f).height(7.dp).background(IndigoInk))
                        Box(modifier = Modifier.weight(0.22f).height(7.dp).background(CrimsonAccent))
                    }

                    Column(modifier = Modifier.padding(16.dp)) {
                        // Company Header + Quotation Badge
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (profile.logoPath.isNotBlank()) {
                                    CompanyLogoBox(logoPath = profile.logoPath, size = 44.dp, backgroundColor = Color(0xFFF3F4F6))
                                }
                                Column {
                                    Text(
                                        text = when (lang) {
                                            DocLanguage.NEPALI -> profile.companyNameNe.ifBlank { profile.companyName.ifBlank { "कम्पनीको नाम" } }
                                            else -> profile.companyName.ifBlank { profile.companyNameNe.ifBlank { "Your Company Name" } }
                                        },
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = IndigoInk,
                                        lineHeight = 18.sp,
                                    )
                                    if (lang == DocLanguage.DUAL && profile.companyNameNe.isNotBlank()) {
                                        Text(profile.companyNameNe, fontSize = 11.5.sp, color = CrimsonAccent, fontWeight = FontWeight.Medium)
                                    }
                                    if (profile.tagline.isNotBlank()) {
                                        Text(profile.tagline, fontSize = 9.5.sp, color = Color(0xFF6B7280))
                                    }
                                    if (profile.address.isNotBlank()) {
                                        Text(profile.address, fontSize = 9.5.sp, color = Color(0xFF4B5563))
                                    }
                                    val contact = listOfNotNull(
                                        profile.phone.takeIf { it.isNotBlank() }?.let { "Ph: $it" },
                                        profile.email.takeIf { it.isNotBlank() }
                                    ).joinToString(" | ")
                                    if (contact.isNotBlank()) Text(contact, fontSize = 9.sp, color = Color(0xFF4B5563))
                                    if (profile.panVatNumber.isNotBlank()) {
                                        Text(
                                            "PAN/VAT: ${if (np) NepaliDateConverter.toDevanagariDigits(profile.panVatNumber) else profile.panVatNumber}",
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = IndigoInk
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.width(8.dp))

                            Column(horizontalAlignment = Alignment.End) {
                                Surface(color = IndigoInk, shape = RoundedCornerShape(4.dp)) {
                                    Text(
                                        text = when (lang) {
                                            DocLanguage.NEPALI -> "कोटेशन"
                                            DocLanguage.ENGLISH -> "QUOTATION"
                                            DocLanguage.DUAL -> "कोटेशन / QUOTE"
                                        },
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                val bsObj = NepaliDateConverter.parseIsoBs(q.issueDateBs)
                                val adObj = NepaliDateConverter.parseIsoAd(q.issueDateAd)
                                val vBsObj = NepaliDateConverter.parseIsoBs(q.validUntilBs)
                                Text(q.quoteNumber, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1F2937))
                                Text(
                                    "BS: ${bsObj?.let { NepaliDateConverter.formatBsNumeric(it, np) } ?: q.issueDateBs}",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = CrimsonAccent
                                )
                                Text(
                                    "AD: ${adObj?.let { NepaliDateConverter.formatAdPretty(it) } ?: q.issueDateAd}",
                                    fontSize = 8.5.sp,
                                    color = Color(0xFF6B7280)
                                )
                                Text(
                                    "Valid: ${vBsObj?.let { NepaliDateConverter.formatBsNumeric(it, np) } ?: q.validUntilBs} BS",
                                    fontSize = 8.5.sp,
                                    color = Color(0xFF4B5563)
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        HorizontalDivider(color = Color(0xFFE5E7EB))
                        Spacer(Modifier.height(10.dp))

                        // Bill To & Subject Box
                        Surface(
                            color = Color(0xFFF9F7F4),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(0.8.dp, Color(0xFFE4DDD2)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    if (lang == DocLanguage.NEPALI) "ग्राहकको विवरण" else "QUOTATION TO",
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CrimsonAccent
                                )
                                val custPrimary = q.customerCompany.ifBlank { q.customerName.ifBlank { "—" } }
                                Text(custPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF111827))
                                if (q.customerCompany.isNotBlank() && q.customerName.isNotBlank()) {
                                    Text("Attn: ${q.customerName}", fontSize = 9.5.sp, color = Color(0xFF374151))
                                }
                                if (q.customerAddress.isNotBlank()) Text(q.customerAddress, fontSize = 9.5.sp, color = Color(0xFF4B5563))
                                val cMeta = listOfNotNull(
                                    q.customerPhone.takeIf { it.isNotBlank() }?.let { "Ph: $it" },
                                    q.customerPanVat.takeIf { it.isNotBlank() }?.let { "PAN/VAT: $it" }
                                ).joinToString(" • ")
                                if (cMeta.isNotBlank()) Text(cMeta, fontSize = 9.sp, color = Color(0xFF4B5563))
                                if (q.subject.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "${if (lang == DocLanguage.NEPALI) "विषय" else "Subject"}: ${q.subject}",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = IndigoInk
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        // Table Header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(IndigoInk)
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                        ) {
                            Text(if (lang == DocLanguage.NEPALI) "क्र." else "#", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.width(22.dp))
                            Text(if (lang == DocLanguage.NEPALI) "विवरण" else "ITEM", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(1.8f))
                            Text(if (lang == DocLanguage.NEPALI) "परि." else "QTY", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White, textAlign = TextAlign.End, modifier = Modifier.weight(0.6f))
                            Text(if (lang == DocLanguage.NEPALI) "दर" else "RATE", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White, textAlign = TextAlign.End, modifier = Modifier.weight(0.8f))
                            Text(if (lang == DocLanguage.NEPALI) "जम्मा" else "AMT", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White, textAlign = TextAlign.End, modifier = Modifier.weight(0.9f))
                        }

                        // Line Items
                        items.forEachIndexed { idx, itm ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (idx % 2 == 1) Color(0xFFF9F7F4) else Color.White)
                                    .padding(horizontal = 8.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Text(
                                    if (np) NepaliDateConverter.toDevanagariDigits((idx + 1).toString()) else (idx + 1).toString(),
                                    fontSize = 9.sp,
                                    color = Color(0xFF4B5563),
                                    modifier = Modifier.width(22.dp)
                                )
                                Column(modifier = Modifier.weight(1.8f)) {
                                    Text(itm.description, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF111827), lineHeight = 12.sp)
                                    if (itm.note.isNotBlank()) {
                                        Text(itm.note, fontSize = 8.sp, color = Color(0xFF6B7280), lineHeight = 10.sp)
                                    }
                                }
                                Text(
                                    "${NepaliDateConverter.formatQty(itm.quantity, np)} ${itm.unit}",
                                    fontSize = 8.5.sp,
                                    color = Color(0xFF374151),
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(0.6f)
                                )
                                Text(
                                    NepaliDateConverter.formatAmount(itm.rate, np),
                                    fontSize = 8.5.sp,
                                    color = Color(0xFF374151),
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(0.8f)
                                )
                                Text(
                                    NepaliDateConverter.formatAmount(itm.amount, np),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF111827),
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(0.9f)
                                )
                            }
                            HorizontalDivider(color = Color(0xFFE5E7EB), thickness = 0.6.dp)
                        }

                        Spacer(Modifier.height(10.dp))

                        // Totals Section
                        val vatMode = runCatching { VatMode.valueOf(q.vatMode) }.getOrDefault(VatMode.EXCLUSIVE)
                        Column(
                            modifier = Modifier.fillMaxWidth(0.68f).align(Alignment.End),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            PaperTotalRow(if (lang == DocLanguage.NEPALI) "उप-जम्मा" else "Subtotal", NepaliDateConverter.formatNpr(q.subtotal, cur, np))
                            if (q.discountAmount > 0.0) {
                                val dLbl = if (q.discountType == DiscountType.PERCENT.name) "Discount (${NepaliDateConverter.formatQty(q.discountValue, np)}%)" else "Discount"
                                PaperTotalRow(dLbl, "- " + NepaliDateConverter.formatNpr(q.discountAmount, cur, np))
                            }
                            if (vatMode != VatMode.NONE) {
                                PaperTotalRow(if (lang == DocLanguage.NEPALI) "करयोग्य रकम" else "Taxable Amount", NepaliDateConverter.formatNpr(q.taxableAmount, cur, np))
                                val vl = if (vatMode == VatMode.INCLUSIVE) "VAT (${NepaliDateConverter.formatQty(q.vatPercent, np)}% Incl.)" else "VAT (${NepaliDateConverter.formatQty(q.vatPercent, np)}%)"
                                PaperTotalRow(vl, NepaliDateConverter.formatNpr(q.vatAmount, cur, np))
                            }
                            if (q.extraCharge > 0.0) {
                                PaperTotalRow(q.extraChargeLabel.ifBlank { "Delivery" }, NepaliDateConverter.formatNpr(q.extraCharge, cur, np))
                            }
                            Spacer(Modifier.height(2.dp))
                            Surface(color = Color(0xFFEDF1F8), shape = RoundedCornerShape(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(if (lang == DocLanguage.NEPALI) "कुल जम्मा" else "Grand Total", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = IndigoInk)
                                    Text(NepaliDateConverter.formatNpr(q.grandTotal, cur, np), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = IndigoInk)
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        // Amount in words
                        Text(
                            if (lang == DocLanguage.NEPALI) "अक्षरेपी रकम" else "AMOUNT IN WORDS",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = CrimsonAccent
                        )
                        if (lang != DocLanguage.NEPALI) {
                            Text(NepaliDateConverter.amountInWordsEnglish(q.grandTotal), fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1F2937))
                        }
                        if (lang != DocLanguage.ENGLISH) {
                            Text(NepaliDateConverter.amountInWordsNepali(q.grandTotal), fontSize = 9.5.sp, color = Color(0xFF374151))
                        }

                        if (q.notes.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text("NOTES", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color(0xFF6B7280))
                            Text(q.notes, fontSize = 9.sp, color = Color(0xFF4B5563), lineHeight = 12.sp)
                        }

                        if (q.terms.isNotBlank()) {
                            Spacer(Modifier.height(10.dp))
                            HorizontalDivider(color = Color(0xFFE5E7EB))
                            Spacer(Modifier.height(8.dp))
                            Text(if (lang == DocLanguage.NEPALI) "नियम तथा शर्तहरू" else "TERMS & CONDITIONS", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = IndigoInk)
                            Text(q.terms, fontSize = 8.5.sp, color = Color(0xFF4B5563), lineHeight = 12.sp)
                        }

                        if (profile.bankDetails.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(if (lang == DocLanguage.NEPALI) "बैंक विवरण" else "BANK DETAILS", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = IndigoInk)
                            Text(profile.bankDetails, fontSize = 8.5.sp, color = Color(0xFF4B5563), lineHeight = 12.sp)
                        }

                        Spacer(Modifier.height(26.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(150.dp)) {
                                HorizontalDivider(color = Color(0xFF6B7280), thickness = 0.8.dp)
                                Spacer(Modifier.height(3.dp))
                                if (profile.signatoryName.isNotBlank()) {
                                    Text(profile.signatoryName, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF111827))
                                }
                                Text(profile.signatoryTitle.ifBlank { "Authorized Signatory" }, fontSize = 8.sp, color = Color(0xFF6B7280))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PaperTotalRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, fontSize = 9.5.sp, color = Color(0xFF4B5563))
        Text(value, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF111827))
    }
}
