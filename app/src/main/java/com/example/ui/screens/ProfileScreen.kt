package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.CompanyProfileEntity
import com.example.ui.components.CompanyLogoBox
import com.example.ui.components.SectionCard
import com.example.util.DocLanguage
import com.example.util.NepaliDateConverter
import com.example.util.VatMode

@Composable
fun ProfileScreen(
    profile: CompanyProfileEntity,
    onSaveProfile: (CompanyProfileEntity) -> Unit,
    onUpdateThemeMode: (String) -> Unit,
    onPickLogo: (Uri) -> Unit,
    onRemoveLogo: () -> Unit,
    onExportBackup: (Uri) -> Unit,
    onImportBackup: (Uri, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    var companyName by remember(profile.id, profile.companyName) { mutableStateOf(profile.companyName) }
    var companyNameNe by remember(profile.id, profile.companyNameNe) { mutableStateOf(profile.companyNameNe) }
    var tagline by remember(profile.id, profile.tagline) { mutableStateOf(profile.tagline) }
    var panVat by remember(profile.id, profile.panVatNumber) { mutableStateOf(profile.panVatNumber) }
    var phone by remember(profile.id, profile.phone) { mutableStateOf(profile.phone) }
    var email by remember(profile.id, profile.email) { mutableStateOf(profile.email) }
    var website by remember(profile.id, profile.website) { mutableStateOf(profile.website) }
    var address by remember(profile.id, profile.address) { mutableStateOf(profile.address) }
    var signatoryName by remember(profile.id, profile.signatoryName) { mutableStateOf(profile.signatoryName) }
    var signatoryTitle by remember(profile.id, profile.signatoryTitle) { mutableStateOf(profile.signatoryTitle) }
    var bankDetails by remember(profile.id, profile.bankDetails) { mutableStateOf(profile.bankDetails) }
    var quotePrefix by remember(profile.id, profile.quotePrefix) { mutableStateOf(profile.quotePrefix) }
    var currencySymbol by remember(profile.id, profile.currencySymbol) { mutableStateOf(profile.currencySymbol) }
    var defaultVatText by remember(profile.id, profile.defaultVatPercent) { mutableStateOf(NepaliDateConverter.formatQty(profile.defaultVatPercent, false)) }
    var defaultVatMode by remember(profile.id, profile.defaultVatMode) { mutableStateOf(profile.defaultVatMode) }
    var validityDaysText by remember(profile.id, profile.defaultValidityDays) { mutableStateOf(profile.defaultValidityDays.toString()) }
    var defaultTerms by remember(profile.id, profile.defaultTerms) { mutableStateOf(profile.defaultTerms) }
    var defaultLanguage by remember(profile.id, profile.defaultLanguage) { mutableStateOf(profile.defaultLanguage) }
    var useNepaliDigits by remember(profile.id, profile.useNepaliDigits) { mutableStateOf(profile.useNepaliDigits) }

    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }

    // Keep synced when profile initially loads from Room
    LaunchedEffect(profile.companyName, profile.companyNameNe, profile.defaultTerms) {
        if (companyName.isEmpty() && profile.companyName.isNotEmpty()) companyName = profile.companyName
        if (companyNameNe.isEmpty() && profile.companyNameNe.isNotEmpty()) companyNameNe = profile.companyNameNe
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onPickLogo(uri) }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) onExportBackup(uri) }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) pendingRestoreUri = uri }

    fun saveAll() {
        onSaveProfile(
            profile.copy(
                companyName = companyName.trim(),
                companyNameNe = companyNameNe.trim(),
                tagline = tagline.trim(),
                panVatNumber = panVat.trim(),
                phone = phone.trim(),
                email = email.trim(),
                website = website.trim(),
                address = address.trim(),
                signatoryName = signatoryName.trim(),
                signatoryTitle = signatoryTitle.trim().ifBlank { "Authorized Signatory" },
                bankDetails = bankDetails.trim(),
                quotePrefix = quotePrefix.trim().ifBlank { "QT" },
                currencySymbol = currencySymbol.trim().ifBlank { "Rs." },
                defaultVatPercent = NepaliDateConverter.toEnglishDigits(defaultVatText).toDoubleOrNull() ?: 13.0,
                defaultVatMode = defaultVatMode,
                defaultValidityDays = NepaliDateConverter.toEnglishDigits(validityDaysText).toIntOrNull()?.coerceIn(1, 365) ?: 15,
                defaultTerms = defaultTerms.trim(),
                defaultLanguage = defaultLanguage,
                useNepaliDigits = useNepaliDigits,
            )
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Company Profile", style = MaterialTheme.typography.headlineMedium)
                    Text("कम्पनीको विवरण तथा सेटिङ", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button(onClick = { saveAll() }, modifier = Modifier.testTag("save_profile_btn")) {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save")
                }
            }
        }

        // Branding & Logo Card
        item(key = "logo") {
            SectionCard(title = "Company Logo", subtitle = "Shown on A4 PDF quotation header") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    CompanyLogoBox(
                        logoPath = profile.logoPath,
                        size = 72.dp,
                        fallbackIcon = Icons.Default.Business,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.testTag("pick_logo_btn")
                        ) {
                            Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (profile.logoPath.isBlank()) "Choose Logo" else "Change Logo")
                        }
                        if (profile.logoPath.isNotBlank()) {
                            TextButton(onClick = onRemoveLogo) {
                                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.secondary)
                                Spacer(Modifier.width(4.dp))
                                Text("Remove Logo", color = MaterialTheme.colorScheme.secondary)
                            }
                        }
                    }
                }
            }
        }

        // Business Identity
        item(key = "identity") {
            SectionCard(title = "Business Details", subtitle = "व्यापारको विवरण") {
                OutlinedTextField(
                    value = companyName,
                    onValueChange = { companyName = it },
                    label = { Text("Company Name (English)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("profile_company_name"),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = companyNameNe,
                    onValueChange = { companyNameNe = it },
                    label = { Text("कम्पनीको नाम (नेपालीमा)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("profile_company_name_ne"),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = tagline,
                    onValueChange = { tagline = it },
                    label = { Text("Tagline / Subtitle") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = panVat,
                    onValueChange = { panVat = it },
                    label = { Text("PAN / VAT Number (पान / भ्याट नं.)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("profile_pan_vat"),
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Phone") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Business Address (ठेगाना)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = website,
                    onValueChange = { website = it },
                    label = { Text("Website (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // Signatory & Bank Details
        item(key = "signatory") {
            SectionCard(title = "Signatory & Bank Details", subtitle = "हस्ताक्षर तथा बैंक विवरण") {
                OutlinedTextField(
                    value = signatoryName,
                    onValueChange = { signatoryName = it },
                    label = { Text("Authorized Signatory Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = signatoryTitle,
                    onValueChange = { signatoryTitle = it },
                    label = { Text("Designation / Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = bankDetails,
                    onValueChange = { bankDetails = it },
                    label = { Text("Bank / eSewa / Khalti Payment Details") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // Quotation Defaults
        item(key = "defaults") {
            SectionCard(title = "Quotation Defaults", subtitle = "नयाँ कोटेशनका पूर्वनिर्धारित सेटिङ") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = quotePrefix,
                        onValueChange = { quotePrefix = it },
                        label = { Text("Number Prefix") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = currencySymbol,
                        onValueChange = { currencySymbol = it },
                        label = { Text("Currency") },
                        singleLine = true,
                        modifier = Modifier.weight(0.8f),
                    )
                    OutlinedTextField(
                        value = validityDaysText,
                        onValueChange = { validityDaysText = it },
                        label = { Text("Valid Days") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.9f),
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text("Default VAT Mode", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    VatMode.entries.forEach { vm ->
                        FilterChip(
                            selected = defaultVatMode == vm.name,
                            onClick = { defaultVatMode = vm.name },
                            label = {
                                Text(
                                    when (vm) {
                                        VatMode.EXCLUSIVE -> "Exclusive"
                                        VatMode.INCLUSIVE -> "Inclusive"
                                        VatMode.NONE -> "No VAT"
                                    }
                                )
                            }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = defaultVatText,
                    onValueChange = { defaultVatText = it },
                    label = { Text("Default VAT % (Nepal standard: 13%)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                Text("Default Quotation Language", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DocLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = defaultLanguage == lang.name,
                            onClick = { defaultLanguage = lang.name },
                            label = { Text(lang.label) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text("Use Nepali Digits (१२३४)", style = MaterialTheme.typography.bodyMedium)
                        Text("Default digit style for new quotes & totals", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = useNepaliDigits, onCheckedChange = { useNepaliDigits = it })
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = defaultTerms,
                    onValueChange = { defaultTerms = it },
                    label = { Text("Default Terms & Conditions") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // Theme Selector
        item(key = "theme") {
            SectionCard(title = "Appearance", subtitle = "एपको रङ्ग/थिम") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("SYSTEM" to "System", "LIGHT" to "Light", "DARK" to "Dark").forEach { (key, label) ->
                        FilterChip(
                            selected = profile.themeMode == key,
                            onClick = { onUpdateThemeMode(key) },
                            label = { Text(label) },
                        )
                    }
                }
            }
        }

        // Local Offline JSON Backup & Restore
        item(key = "backup") {
            SectionCard(
                title = "Backup & Restore (JSON)",
                subtitle = "All data stays offline on your device. Export anytime to back up."
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            val todayBs = NepaliDateConverter.todayBs().toIsoKey()
                            exportBackupLauncher.launch("mero_quotation_backup_$todayBs.json")
                        },
                        modifier = Modifier.weight(1f).testTag("export_backup_btn")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Export")
                    }
                    OutlinedButton(
                        onClick = { importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                        modifier = Modifier.weight(1f).testTag("import_backup_btn")
                    ) {
                        Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Restore")
                    }
                }
            }
        }

        item(key = "save_bottom") {
            Button(
                onClick = { saveAll() },
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) {
                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Save Company Profile")
            }
        }
    }

    pendingRestoreUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingRestoreUri = null },
            title = { Text("Restore Backup") },
            text = { Text("Would you like to merge the backup into your existing records, or replace all current data?") },
            confirmButton = {
                TextButton(onClick = {
                    onImportBackup(uri, false)
                    pendingRestoreUri = null
                }) { Text("Merge") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        onImportBackup(uri, true)
                        pendingRestoreUri = null
                    }) { Text("Replace All", color = MaterialTheme.colorScheme.secondary) }
                    TextButton(onClick = { pendingRestoreUri = null }) { Text("Cancel") }
                }
            }
        )
    }
}
