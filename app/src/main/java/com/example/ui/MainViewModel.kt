package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.CatalogItemEntity
import com.example.data.CompanyProfileEntity
import com.example.data.CustomerEntity
import com.example.data.QuotationEntity
import com.example.data.QuotationItemEntity
import com.example.data.QuotationRepository
import com.example.data.QuotationWithItems
import com.example.util.AdDate
import com.example.util.BsDate
import com.example.util.CalculatedTotals
import com.example.util.DiscountType
import com.example.util.DocLanguage
import com.example.util.NepaliDateConverter
import com.example.util.QuotationCalculator
import com.example.util.QuotationStatus
import com.example.util.VatMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class EditorLineItem(
    val localId: String = UUID.randomUUID().toString(),
    val description: String = "",
    val note: String = "",
    val unit: String = "Pcs",
    val quantityText: String = "1",
    val rateText: String = "",
) {
    val quantity: Double get() = NepaliDateConverter.toEnglishDigits(quantityText).toDoubleOrNull() ?: 0.0
    val rate: Double get() = NepaliDateConverter.toEnglishDigits(rateText).toDoubleOrNull() ?: 0.0
    val amount: Double get() = Math.round(quantity * rate * 100.0) / 100.0
}

data class QuotationEditorState(
    val editingId: Long = 0L,
    val quoteNumber: String = "",
    val subject: String = "",
    val issueDateBs: BsDate = NepaliDateConverter.todayBs(),
    val validUntilBs: BsDate = NepaliDateConverter.addDaysToBs(NepaliDateConverter.todayBs(), 15),
    val customerId: Long? = null,
    val customerName: String = "",
    val customerCompany: String = "",
    val customerPanVat: String = "",
    val customerPhone: String = "",
    val customerEmail: String = "",
    val customerAddress: String = "",
    val items: List<EditorLineItem> = listOf(EditorLineItem()),
    val discountType: DiscountType = DiscountType.NONE,
    val discountValueText: String = "",
    val vatMode: VatMode = VatMode.EXCLUSIVE,
    val vatPercentText: String = "13",
    val extraChargeText: String = "",
    val extraChargeLabel: String = "Delivery / Charge",
    val notes: String = "",
    val terms: String = "",
    val status: QuotationStatus = QuotationStatus.DRAFT,
    val docLanguage: DocLanguage = DocLanguage.DUAL,
    val useNepaliDigits: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
) {
    val issueDateAd: AdDate get() = NepaliDateConverter.bsToAd(issueDateBs)
    val validUntilAd: AdDate get() = NepaliDateConverter.bsToAd(validUntilBs)

    val totals: CalculatedTotals
        get() = QuotationCalculator.calculate(
            lineAmounts = items.map { it.amount },
            discountType = discountType,
            discountValue = NepaliDateConverter.toEnglishDigits(discountValueText).toDoubleOrNull() ?: 0.0,
            vatMode = vatMode,
            vatPercent = NepaliDateConverter.toEnglishDigits(vatPercentText).toDoubleOrNull() ?: 0.0,
            extraCharge = NepaliDateConverter.toEnglishDigits(extraChargeText).toDoubleOrNull() ?: 0.0,
        )
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = QuotationRepository(AppDatabase.getInstance(application).quotationDao())

    val companyProfile: StateFlow<CompanyProfileEntity> = repository.companyProfile
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CompanyProfileEntity())

    val quotations: StateFlow<List<QuotationWithItems>> = repository.quotationsWithItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customers: StateFlow<List<CustomerEntity>> = repository.customers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val catalogItems: StateFlow<List<CatalogItemEntity>> = repository.catalogItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _editorState = MutableStateFlow(QuotationEditorState())
    val editorState: StateFlow<QuotationEditorState> = _editorState.asStateFlow()

    private val _messages = MutableSharedFlow<String>()
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    fun emitMessage(msg: String) {
        viewModelScope.launch { _messages.emit(msg) }
    }

    // --- Editor Initialization ---
    fun startNewQuotation(prefillCustomer: CustomerEntity? = null) {
        viewModelScope.launch {
            val profile = repository.getCompanyProfileOnce()
            val todayBs = NepaliDateConverter.todayBs()
            val validBs = NepaliDateConverter.addDaysToBs(todayBs, profile.defaultValidityDays.coerceAtLeast(1))
            val nextNum = repository.generateNextQuoteNumber(profile.quotePrefix, todayBs.year)
            _editorState.value = QuotationEditorState(
                editingId = 0L,
                quoteNumber = nextNum,
                issueDateBs = todayBs,
                validUntilBs = validBs,
                customerId = prefillCustomer?.id,
                customerName = prefillCustomer?.name.orEmpty(),
                customerCompany = prefillCustomer?.companyName.orEmpty(),
                customerPanVat = prefillCustomer?.panVatNumber.orEmpty(),
                customerPhone = prefillCustomer?.phone.orEmpty(),
                customerEmail = prefillCustomer?.email.orEmpty(),
                customerAddress = prefillCustomer?.address.orEmpty(),
                items = listOf(EditorLineItem()),
                vatMode = runCatching { VatMode.valueOf(profile.defaultVatMode) }.getOrDefault(VatMode.EXCLUSIVE),
                vatPercentText = NepaliDateConverter.formatQty(profile.defaultVatPercent, false),
                terms = profile.defaultTerms,
                docLanguage = runCatching { DocLanguage.valueOf(profile.defaultLanguage) }.getOrDefault(DocLanguage.DUAL),
                useNepaliDigits = profile.useNepaliDigits,
                createdAt = System.currentTimeMillis(),
            )
        }
    }

    fun loadQuotationForEdit(qwi: QuotationWithItems) {
        val q = qwi.quotation
        val issueBs = NepaliDateConverter.parseIsoBs(q.issueDateBs) ?: NepaliDateConverter.todayBs()
        val validBs = NepaliDateConverter.parseIsoBs(q.validUntilBs) ?: NepaliDateConverter.addDaysToBs(issueBs, 15)
        _editorState.value = QuotationEditorState(
            editingId = q.id,
            quoteNumber = q.quoteNumber,
            subject = q.subject,
            issueDateBs = issueBs,
            validUntilBs = validBs,
            customerId = q.customerId,
            customerName = q.customerName,
            customerCompany = q.customerCompany,
            customerPanVat = q.customerPanVat,
            customerPhone = q.customerPhone,
            customerEmail = q.customerEmail,
            customerAddress = q.customerAddress,
            items = qwi.items.sortedBy { it.sortOrder }.map {
                EditorLineItem(
                    description = it.description,
                    note = it.note,
                    unit = it.unit,
                    quantityText = NepaliDateConverter.formatQty(it.quantity, false),
                    rateText = if (it.rate == 0.0) "" else NepaliDateConverter.formatQty(it.rate, false),
                )
            }.ifEmpty { listOf(EditorLineItem()) },
            discountType = runCatching { DiscountType.valueOf(q.discountType) }.getOrDefault(DiscountType.NONE),
            discountValueText = if (q.discountValue == 0.0) "" else NepaliDateConverter.formatQty(q.discountValue, false),
            vatMode = runCatching { VatMode.valueOf(q.vatMode) }.getOrDefault(VatMode.EXCLUSIVE),
            vatPercentText = NepaliDateConverter.formatQty(q.vatPercent, false),
            extraChargeText = if (q.extraCharge == 0.0) "" else NepaliDateConverter.formatQty(q.extraCharge, false),
            extraChargeLabel = q.extraChargeLabel.ifBlank { "Delivery / Charge" },
            notes = q.notes,
            terms = q.terms,
            status = runCatching { QuotationStatus.valueOf(q.status) }.getOrDefault(QuotationStatus.DRAFT),
            docLanguage = runCatching { DocLanguage.valueOf(q.docLanguage) }.getOrDefault(DocLanguage.DUAL),
            useNepaliDigits = q.useNepaliDigits,
            createdAt = q.createdAt,
        )
    }

    fun updateEditor(transform: (QuotationEditorState) -> QuotationEditorState) {
        _editorState.update(transform)
    }

    fun selectCustomerInEditor(customer: CustomerEntity) {
        _editorState.update {
            it.copy(
                customerId = customer.id,
                customerName = customer.name,
                customerCompany = customer.companyName,
                customerPanVat = customer.panVatNumber,
                customerPhone = customer.phone,
                customerEmail = customer.email,
                customerAddress = customer.address,
            )
        }
    }

    fun addLineItem(fromCatalog: CatalogItemEntity? = null) {
        val newItem = if (fromCatalog != null) {
            EditorLineItem(
                description = fromCatalog.name,
                note = fromCatalog.description,
                unit = fromCatalog.unit.ifBlank { "Pcs" },
                quantityText = "1",
                rateText = if (fromCatalog.defaultRate == 0.0) "" else NepaliDateConverter.formatQty(fromCatalog.defaultRate, false),
            )
        } else {
            EditorLineItem()
        }
        _editorState.update { state ->
            val cleaned = if (fromCatalog != null && state.items.size == 1 && state.items.first().description.isBlank() && state.items.first().rateText.isBlank()) {
                listOf(newItem)
            } else {
                state.items + newItem
            }
            state.copy(items = cleaned)
        }
    }

    fun updateLineItem(localId: String, transform: (EditorLineItem) -> EditorLineItem) {
        _editorState.update { state ->
            state.copy(items = state.items.map { if (it.localId == localId) transform(it) else it })
        }
    }

    fun removeLineItem(localId: String) {
        _editorState.update { state ->
            val remaining = state.items.filterNot { it.localId == localId }
            state.copy(items = remaining.ifEmpty { listOf(EditorLineItem()) })
        }
    }

    fun saveEditorCustomerToDirectory() {
        val st = _editorState.value
        val name = st.customerName.trim().ifBlank { st.customerCompany.trim() }
        if (name.isEmpty()) {
            emitMessage("Enter a customer name first")
            return
        }
        viewModelScope.launch {
            val id = repository.saveCustomer(
                CustomerEntity(
                    name = name,
                    companyName = st.customerCompany.trim(),
                    panVatNumber = st.customerPanVat.trim(),
                    phone = st.customerPhone.trim(),
                    email = st.customerEmail.trim(),
                    address = st.customerAddress.trim(),
                )
            )
            _editorState.update { it.copy(customerId = id) }
            emitMessage("Customer saved to directory")
        }
    }

    fun saveCurrentQuotation(onSaved: (Long) -> Unit) {
        val st = _editorState.value
        if (st.quoteNumber.isBlank()) {
            emitMessage("Quotation number is required")
            return
        }
        val validItems = st.items.filter { it.description.isNotBlank() || it.rate > 0.0 }
        if (validItems.isEmpty()) {
            emitMessage("Add at least one line item")
            return
        }
        viewModelScope.launch {
            val totals = st.totals
            val qEntity = QuotationEntity(
                id = st.editingId,
                quoteNumber = st.quoteNumber.trim(),
                subject = st.subject.trim(),
                issueDateBs = st.issueDateBs.toIsoKey(),
                issueDateAd = st.issueDateAd.toIsoKey(),
                validUntilBs = st.validUntilBs.toIsoKey(),
                validUntilAd = st.validUntilAd.toIsoKey(),
                customerId = st.customerId,
                customerName = st.customerName.trim(),
                customerCompany = st.customerCompany.trim(),
                customerPanVat = st.customerPanVat.trim(),
                customerPhone = st.customerPhone.trim(),
                customerEmail = st.customerEmail.trim(),
                customerAddress = st.customerAddress.trim(),
                discountType = st.discountType.name,
                discountValue = NepaliDateConverter.toEnglishDigits(st.discountValueText).toDoubleOrNull() ?: 0.0,
                vatMode = st.vatMode.name,
                vatPercent = NepaliDateConverter.toEnglishDigits(st.vatPercentText).toDoubleOrNull() ?: 0.0,
                extraCharge = NepaliDateConverter.toEnglishDigits(st.extraChargeText).toDoubleOrNull() ?: 0.0,
                extraChargeLabel = st.extraChargeLabel.trim().ifBlank { "Delivery / Charge" },
                notes = st.notes.trim(),
                terms = st.terms.trim(),
                status = st.status.name,
                docLanguage = st.docLanguage.name,
                useNepaliDigits = st.useNepaliDigits,
                subtotal = totals.subtotal,
                discountAmount = totals.discountAmount,
                taxableAmount = totals.taxableAmount,
                vatAmount = totals.vatAmount,
                grandTotal = totals.grandTotal,
                createdAt = st.createdAt,
                updatedAt = System.currentTimeMillis(),
            )
            val itemEntities = validItems.mapIndexed { idx, li ->
                QuotationItemEntity(
                    sortOrder = idx,
                    description = li.description.trim().ifBlank { "Item ${idx + 1}" },
                    note = li.note.trim(),
                    unit = li.unit.ifBlank { "Pcs" },
                    quantity = li.quantity,
                    rate = li.rate,
                    amount = li.amount,
                )
            }
            val savedId = repository.saveQuotation(qEntity, itemEntities)
            _editorState.update { it.copy(editingId = savedId) }
            emitMessage("Quotation saved")
            onSaved(savedId)
        }
    }

    // --- Quotation Actions ---
    fun updateQuotationStatus(id: Long, status: QuotationStatus) {
        viewModelScope.launch {
            repository.updateQuotationStatus(id, status)
            emitMessage("Marked as ${status.labelEn}")
        }
    }

    fun duplicateQuotation(qwi: QuotationWithItems, onCreated: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val newId = repository.duplicateQuotation(qwi)
            emitMessage("Quotation duplicated")
            onCreated(newId)
        }
    }

    fun deleteQuotation(id: Long) {
        viewModelScope.launch {
            repository.deleteQuotation(id)
            emitMessage("Quotation deleted")
        }
    }

    // --- Customers ---
    fun saveCustomer(customer: CustomerEntity) {
        viewModelScope.launch {
            repository.saveCustomer(customer)
            emitMessage(if (customer.id == 0L) "Customer added" else "Customer updated")
        }
    }

    fun deleteCustomer(customer: CustomerEntity) {
        viewModelScope.launch {
            repository.deleteCustomer(customer)
            emitMessage("Customer deleted")
        }
    }

    // --- Catalog ---
    fun saveCatalogItem(item: CatalogItemEntity) {
        viewModelScope.launch {
            repository.saveCatalogItem(item)
            emitMessage(if (item.id == 0L) "Item added to catalog" else "Item updated")
        }
    }

    fun deleteCatalogItem(item: CatalogItemEntity) {
        viewModelScope.launch {
            repository.deleteCatalogItem(item)
            emitMessage("Item deleted")
        }
    }

    // --- Company Profile & Logo ---
    fun saveCompanyProfile(profile: CompanyProfileEntity) {
        viewModelScope.launch {
            repository.saveCompanyProfile(profile)
            emitMessage("Company profile saved")
        }
    }

    fun updateThemeMode(mode: String) {
        viewModelScope.launch {
            val current = repository.getCompanyProfileOnce()
            repository.saveCompanyProfile(current.copy(themeMode = mode))
        }
    }

    fun saveLogoFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val savedPath = withContext(Dispatchers.IO) {
                runCatching {
                    val dir = File(context.filesDir, "branding").apply { mkdirs() }
                    val file = File(dir, "company_logo_${System.currentTimeMillis()}.png")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(file).use { output -> input.copyTo(output) }
                    }
                    // Delete older logos
                    dir.listFiles()?.filter { it.absolutePath != file.absolutePath }?.forEach { it.delete() }
                    file.absolutePath
                }.getOrNull()
            }
            if (savedPath != null) {
                val current = repository.getCompanyProfileOnce()
                repository.saveCompanyProfile(current.copy(logoPath = savedPath))
                emitMessage("Company logo updated")
            } else {
                emitMessage("Could not load logo image")
            }
        }
    }

    fun removeLogo() {
        viewModelScope.launch {
            val current = repository.getCompanyProfileOnce()
            if (current.logoPath.isNotBlank()) {
                withContext(Dispatchers.IO) { runCatching { File(current.logoPath).delete() } }
            }
            repository.saveCompanyProfile(current.copy(logoPath = ""))
            emitMessage("Logo removed")
        }
    }

    // --- JSON Backup / Restore ---
    fun exportBackupToUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val json = repository.exportBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Could not open backup destination")
                }
            }
            if (result.isSuccess) emitMessage("Backup saved successfully")
            else emitMessage("Backup failed: ${result.exceptionOrNull()?.message ?: "Unknown error"}")
        }
    }

    fun importBackupFromUri(context: Context, uri: Uri, replaceExisting: Boolean) {
        viewModelScope.launch {
            val jsonResult = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                        it.readText()
                    } ?: error("Could not read backup file")
                }
            }
            val json = jsonResult.getOrElse {
                emitMessage("Could not read backup file")
                return@launch
            }
            val importResult = repository.importBackupJson(json, replaceExisting)
            if (importResult.isSuccess) {
                emitMessage("Restored ${importResult.getOrDefault(0)} records")
            } else {
                emitMessage("Restore failed: ${importResult.exceptionOrNull()?.message ?: "Invalid JSON"}")
            }
        }
    }
}
