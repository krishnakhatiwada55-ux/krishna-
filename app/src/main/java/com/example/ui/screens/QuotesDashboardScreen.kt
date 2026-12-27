package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CompanyProfileEntity
import com.example.data.QuotationWithItems
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusPill
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.IndigoInk
import com.example.ui.theme.IndigoInkLight
import com.example.util.NepaliDateConverter
import com.example.util.PdfGenerator
import com.example.util.QuotationStatus

@Composable
fun QuotesDashboardScreen(
    quotations: List<QuotationWithItems>,
    profile: CompanyProfileEntity,
    onCreateNew: () -> Unit,
    onOpenPreview: (Long) -> Unit,
    onEditQuotation: (QuotationWithItems) -> Unit,
    onDuplicateQuotation: (QuotationWithItems) -> Unit,
    onDeleteQuotation: (Long) -> Unit,
    onUpdateStatus: (Long, QuotationStatus) -> Unit,
    onOpenProfileSetup: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf<QuotationStatus?>(null) }
    var deleteCandidate by remember { mutableStateOf<QuotationWithItems?>(null) }

    val todayBs = remember { NepaliDateConverter.todayBs() }
    val todayAd = remember { NepaliDateConverter.todayAd() }
    val todayDow = remember { NepaliDateConverter.dayOfWeek(todayAd) }

    val filtered by remember(quotations, searchQuery, selectedFilter) {
        derivedStateOf {
            quotations.filter { qwi ->
                val q = qwi.quotation
                val matchesStatus = selectedFilter == null || q.status == selectedFilter?.name
                val query = searchQuery.trim().lowercase()
                val matchesSearch = query.isEmpty() ||
                    q.quoteNumber.lowercase().contains(query) ||
                    q.customerName.lowercase().contains(query) ||
                    q.customerCompany.lowercase().contains(query) ||
                    q.subject.lowercase().contains(query) ||
                    q.issueDateBs.contains(query)
                matchesStatus && matchesSearch
            }
        }
    }

    val totalQuoted = remember(quotations) { quotations.sumOf { it.quotation.grandTotal } }
    val approvedTotal = remember(quotations) {
        quotations.filter { it.quotation.status == QuotationStatus.APPROVED.name }
            .sumOf { it.quotation.grandTotal }
    }
    val currency = profile.currencySymbol.ifBlank { "Rs." }
    val npDigits = profile.useNepaliDigits

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Executive Hero Banner with today's BS date & summary metrics
        item(key = "hero") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(IndigoInk, IndigoInkLight)
                        )
                    )
                    .drawBehind {
                        // Subtle geometric mountain/paper accent arcs
                        drawCircle(
                            color = Color.White.copy(alpha = 0.06f),
                            radius = size.height * 0.85f,
                            center = Offset(size.width * 0.92f, size.height * 0.1f)
                        )
                        drawCircle(
                            color = CrimsonAccent.copy(alpha = 0.22f),
                            radius = size.height * 0.42f,
                            center = Offset(size.width * 1.02f, size.height * 0.92f)
                        )
                    }
                    .padding(20.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.companyName.ifBlank { "Mero Quotation" },
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = profile.companyNameNe.ifBlank { "नेपाली कोटेशन निर्माता" },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        // Today's BS Date Badge
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Default.CalendarMonth,
                                    contentDescription = "Today's Nepali date",
                                    tint = Color(0xFFF6C868),
                                    modifier = Modifier.size(16.dp)
                                )
                                Column {
                                    Text(
                                        text = NepaliDateConverter.formatBsPrettyNe(todayBs),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                    )
                                    Text(
                                        text = "${NepaliDateConverter.WEEKDAYS_SHORT_NE[todayDow]} • ${NepaliDateConverter.formatAdPretty(todayAd)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.78f),
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    // Stats row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HeroMetricTile(
                            label = "Total Quoted",
                            value = NepaliDateConverter.formatNpr(totalQuoted, currency, npDigits, showDecimals = false),
                            sub = "${quotations.size} quote${if (quotations.size == 1) "" else "s"}",
                            modifier = Modifier.weight(1f),
                        )
                        HeroMetricTile(
                            label = "Approved",
                            value = NepaliDateConverter.formatNpr(approvedTotal, currency, npDigits, showDecimals = false),
                            sub = "${quotations.count { it.quotation.status == QuotationStatus.APPROVED.name }} accepted",
                            accentColor = Color(0xFF6CE5B5),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        // Gentle setup prompt if business name hasn't been configured yet
        if (profile.companyName.isBlank() && profile.companyNameNe.isBlank()) {
            item(key = "setup_banner") {
                Surface(
                    onClick = onOpenProfileSetup,
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("setup_profile_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Business,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Set up your company profile",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            Text(
                                "Add business name, PAN/VAT & logo for your A4 PDF header.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                            )
                        }
                        Text(
                            "Setup",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }
            }
        }

        // Search & Filter Chips
        if (quotations.isNotEmpty()) {
            item(key = "search") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quotes_search_input"),
                    placeholder = { Text("Search quote #, customer, BS date...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    )
                )
            }

            item(key = "filters") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedFilter == null,
                        onClick = { selectedFilter = null },
                        label = { Text("All (${quotations.size})") },
                        modifier = Modifier.testTag("filter_all")
                    )
                    QuotationStatus.entries.forEach { st ->
                        val cnt = quotations.count { it.quotation.status == st.name }
                        FilterChip(
                            selected = selectedFilter == st,
                            onClick = { selectedFilter = if (selectedFilter == st) null else st },
                            label = { Text("${st.labelEn} ($cnt)") },
                            modifier = Modifier.testTag("filter_${st.name.lowercase()}")
                        )
                    }
                }
            }
        }

        // Empty State or Quotation Cards
        if (quotations.isEmpty()) {
            item(key = "empty") {
                EmptyStateView(
                    icon = Icons.Outlined.Description,
                    title = "No quotations yet",
                    message = "Create your first professional Nepali BS & AD quotation with automatic VAT calculation and crisp A4 PDF export.",
                    actionLabel = "Create First Quotation",
                    onAction = onCreateNew,
                )
            }
        } else if (filtered.isEmpty()) {
            item(key = "no_match") {
                EmptyStateView(
                    icon = Icons.Default.Search,
                    title = "No matching quotes",
                    message = "Try a different search term or status filter.",
                )
            }
        } else {
            items(filtered, key = { it.quotation.id }) { qwi ->
                QuotationCard(
                    qwi = qwi,
                    currency = currency,
                    onClick = { onOpenPreview(qwi.quotation.id) },
                    onEdit = { onEditQuotation(qwi) },
                    onDuplicate = { onDuplicateQuotation(qwi) },
                    onSharePdf = { PdfGenerator.sharePdf(context, qwi, profile) },
                    onShareText = { PdfGenerator.shareTextSummary(context, qwi, profile) },
                    onUpdateStatus = { st -> onUpdateStatus(qwi.quotation.id, st) },
                    onDeleteRequest = { deleteCandidate = qwi },
                )
            }
        }
    }

    deleteCandidate?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Delete Quotation?") },
            text = { Text("Delete ${target.quotation.quoteNumber}? This action cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteQuotation(target.quotation.id)
                        deleteCandidate = null
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.secondary)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun HeroMetricTile(
    label: String,
    value: String,
    sub: String,
    accentColor: Color = Color.White,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.11f),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.72f),
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.65f),
            )
        }
    }
}

@Composable
private fun QuotationCard(
    qwi: QuotationWithItems,
    currency: String,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onSharePdf: () -> Unit,
    onShareText: () -> Unit,
    onUpdateStatus: (QuotationStatus) -> Unit,
    onDeleteRequest: () -> Unit,
) {
    val q = qwi.quotation
    val status = runCatching { QuotationStatus.valueOf(q.status) }.getOrDefault(QuotationStatus.DRAFT)
    val npDigits = q.useNepaliDigits
    val bsObj = remember(q.issueDateBs) { NepaliDateConverter.parseIsoBs(q.issueDateBs) }
    val adObj = remember(q.issueDateAd) { NepaliDateConverter.parseIsoAd(q.issueDateAd) }
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("quotation_card_${q.id}")
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = q.quoteNumber,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    StatusPill(status = status)
                }

                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "More options")
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("Preview & PDF") },
                            leadingIcon = { Icon(Icons.Default.PictureAsPdf, contentDescription = null) },
                            onClick = { menuExpanded = false; onClick() }
                        )
                        DropdownMenuItem(
                            text = { Text("Edit") },
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                            onClick = { menuExpanded = false; onEdit() }
                        )
                        DropdownMenuItem(
                            text = { Text("Duplicate") },
                            leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                            onClick = { menuExpanded = false; onDuplicate() }
                        )
                        DropdownMenuItem(
                            text = { Text("Share PDF") },
                            leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                            onClick = { menuExpanded = false; onSharePdf() }
                        )
                        DropdownMenuItem(
                            text = { Text("Share Text Summary") },
                            leadingIcon = { Icon(Icons.Default.Description, contentDescription = null) },
                            onClick = { menuExpanded = false; onShareText() }
                        )
                        QuotationStatus.entries.filter { it != status }.forEach { st ->
                            DropdownMenuItem(
                                text = { Text("Mark as ${st.labelEn}") },
                                onClick = { menuExpanded = false; onUpdateStatus(st) }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Delete", color = MaterialTheme.colorScheme.secondary) },
                            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) },
                            onClick = { menuExpanded = false; onDeleteRequest() }
                        )
                    }
                }
            }

            Text(
                text = q.customerCompany.ifBlank { q.customerName.ifBlank { "Unnamed Customer" } },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (q.subject.isNotBlank()) {
                Text(
                    text = q.subject,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Default.CalendarMonth,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = buildString {
                                append(bsObj?.let { "${NepaliDateConverter.formatBsNumeric(it, npDigits)} BS" } ?: q.issueDateBs)
                                if (adObj != null) {
                                    append(" • ")
                                    append(NepaliDateConverter.formatAdPretty(adObj))
                                }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = NepaliDateConverter.formatNpr(q.grandTotal, currency, npDigits),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${qwi.items.size} item${if (qwi.items.size == 1) "" else "s"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
