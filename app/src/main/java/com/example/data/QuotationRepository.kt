package com.example.data

import com.example.util.NepaliDateConverter
import com.example.util.QuotationStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

class QuotationRepository(private val dao: QuotationDao) {

    val companyProfile: Flow<CompanyProfileEntity> =
        dao.observeCompanyProfile().map { it ?: CompanyProfileEntity() }

    val customers: Flow<List<CustomerEntity>> = dao.observeCustomers()

    val catalogItems: Flow<List<CatalogItemEntity>> = dao.observeCatalogItems()

    val quotationsWithItems: Flow<List<QuotationWithItems>> =
        dao.observeQuotationsWithItems().map { list ->
            list.map { qwi ->
                qwi.copy(items = qwi.items.sortedBy { it.sortOrder })
            }
        }

    fun observeQuotation(id: Long): Flow<QuotationWithItems?> =
        dao.observeQuotationWithItems(id).map { qwi ->
            qwi?.copy(items = qwi.items.sortedBy { it.sortOrder })
        }

    suspend fun getCompanyProfileOnce(): CompanyProfileEntity =
        dao.getCompanyProfileOnce() ?: CompanyProfileEntity()

    suspend fun saveCompanyProfile(profile: CompanyProfileEntity) =
        dao.upsertCompanyProfile(profile.copy(id = 1))

    suspend fun saveCustomer(customer: CustomerEntity): Long =
        if (customer.id == 0L) dao.insertCustomer(customer)
        else {
            dao.updateCustomer(customer)
            customer.id
        }

    suspend fun deleteCustomer(customer: CustomerEntity) = dao.deleteCustomer(customer)

    suspend fun saveCatalogItem(item: CatalogItemEntity): Long =
        if (item.id == 0L) dao.insertCatalogItem(item)
        else {
            dao.updateCatalogItem(item)
            item.id
        }

    suspend fun deleteCatalogItem(item: CatalogItemEntity) = dao.deleteCatalogItem(item)

    suspend fun generateNextQuoteNumber(prefix: String, bsYear: Int): String {
        val existingCount = dao.countQuotationsForBsYear("$bsYear-%")
        val cleanPrefix = prefix.trim().ifEmpty { "QT" }
        var seq = existingCount + 1
        val existingNumbers = dao.getAllQuotationsWithItemsOnce().map { it.quotation.quoteNumber }.toSet()
        while (true) {
            val candidate = String.format(Locale.US, "%s-%d-%03d", cleanPrefix, bsYear, seq)
            if (candidate !in existingNumbers) return candidate
            seq++
        }
    }

    suspend fun saveQuotation(
        quotation: QuotationEntity,
        items: List<QuotationItemEntity>,
    ): Long = dao.saveQuotationWithItems(
        quotation.copy(updatedAt = System.currentTimeMillis()),
        items
    )

    suspend fun updateQuotationStatus(id: Long, status: QuotationStatus) =
        dao.updateQuotationStatus(id, status.name, System.currentTimeMillis())

    suspend fun deleteQuotation(id: Long) = dao.deleteQuotationById(id)

    suspend fun duplicateQuotation(source: QuotationWithItems): Long {
        val profile = getCompanyProfileOnce()
        val todayBs = NepaliDateConverter.todayBs()
        val todayAd = NepaliDateConverter.bsToAd(todayBs)
        val validBs = NepaliDateConverter.addDaysToBs(todayBs, profile.defaultValidityDays.coerceAtLeast(1))
        val validAd = NepaliDateConverter.bsToAd(validBs)
        val nextNum = generateNextQuoteNumber(profile.quotePrefix, todayBs.year)
        val now = System.currentTimeMillis()

        val copyQuote = source.quotation.copy(
            id = 0L,
            quoteNumber = nextNum,
            issueDateBs = todayBs.toIsoKey(),
            issueDateAd = todayAd.toIsoKey(),
            validUntilBs = validBs.toIsoKey(),
            validUntilAd = validAd.toIsoKey(),
            status = QuotationStatus.DRAFT.name,
            createdAt = now,
            updatedAt = now
        )
        val copyItems = source.items.map { it.copy(id = 0L, quotationId = 0L) }
        return dao.saveQuotationWithItems(copyQuote, copyItems)
    }

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val root = JSONObject()
        root.put("format", "mero_quotation_backup")
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())

        val profile = getCompanyProfileOnce()
        root.put("companyProfile", JSONObject().apply {
            put("companyName", profile.companyName)
            put("companyNameNe", profile.companyNameNe)
            put("tagline", profile.tagline)
            put("panVatNumber", profile.panVatNumber)
            put("phone", profile.phone)
            put("email", profile.email)
            put("website", profile.website)
            put("address", profile.address)
            put("signatoryName", profile.signatoryName)
            put("signatoryTitle", profile.signatoryTitle)
            put("bankDetails", profile.bankDetails)
            put("quotePrefix", profile.quotePrefix)
            put("currencySymbol", profile.currencySymbol)
            put("defaultVatPercent", profile.defaultVatPercent)
            put("defaultVatMode", profile.defaultVatMode)
            put("defaultValidityDays", profile.defaultValidityDays)
            put("defaultTerms", profile.defaultTerms)
            put("defaultLanguage", profile.defaultLanguage)
            put("useNepaliDigits", profile.useNepaliDigits)
            put("themeMode", profile.themeMode)
        })

        val customersArr = JSONArray()
        dao.getAllCustomersOnce().forEach { c ->
            customersArr.put(JSONObject().apply {
                put("name", c.name)
                put("companyName", c.companyName)
                put("panVatNumber", c.panVatNumber)
                put("phone", c.phone)
                put("email", c.email)
                put("address", c.address)
                put("notes", c.notes)
                put("createdAt", c.createdAt)
            })
        }
        root.put("customers", customersArr)

        val catalogArr = JSONArray()
        dao.getAllCatalogItemsOnce().forEach { item ->
            catalogArr.put(JSONObject().apply {
                put("name", item.name)
                put("description", item.description)
                put("unit", item.unit)
                put("defaultRate", item.defaultRate)
                put("category", item.category)
                put("createdAt", item.createdAt)
            })
        }
        root.put("catalogItems", catalogArr)

        val quotesArr = JSONArray()
        dao.getAllQuotationsWithItemsOnce().forEach { qwi ->
            val q = qwi.quotation
            val qObj = JSONObject().apply {
                put("quoteNumber", q.quoteNumber)
                put("subject", q.subject)
                put("issueDateBs", q.issueDateBs)
                put("issueDateAd", q.issueDateAd)
                put("validUntilBs", q.validUntilBs)
                put("validUntilAd", q.validUntilAd)
                put("customerName", q.customerName)
                put("customerCompany", q.customerCompany)
                put("customerPanVat", q.customerPanVat)
                put("customerPhone", q.customerPhone)
                put("customerEmail", q.customerEmail)
                put("customerAddress", q.customerAddress)
                put("discountType", q.discountType)
                put("discountValue", q.discountValue)
                put("vatMode", q.vatMode)
                put("vatPercent", q.vatPercent)
                put("extraCharge", q.extraCharge)
                put("extraChargeLabel", q.extraChargeLabel)
                put("notes", q.notes)
                put("terms", q.terms)
                put("status", q.status)
                put("docLanguage", q.docLanguage)
                put("useNepaliDigits", q.useNepaliDigits)
                put("subtotal", q.subtotal)
                put("discountAmount", q.discountAmount)
                put("taxableAmount", q.taxableAmount)
                put("vatAmount", q.vatAmount)
                put("grandTotal", q.grandTotal)
                put("createdAt", q.createdAt)
                put("updatedAt", q.updatedAt)

                val itemsArr = JSONArray()
                qwi.items.sortedBy { it.sortOrder }.forEach { itx ->
                    itemsArr.put(JSONObject().apply {
                        put("sortOrder", itx.sortOrder)
                        put("description", itx.description)
                        put("note", itx.note)
                        put("unit", itx.unit)
                        put("quantity", itx.quantity)
                        put("rate", itx.rate)
                        put("amount", itx.amount)
                    })
                }
                put("items", itemsArr)
            }
            quotesArr.put(qObj)
        }
        root.put("quotations", quotesArr)
        root.toString(2)
    }

    suspend fun importBackupJson(json: String, replaceExisting: Boolean = false): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                val root = JSONObject(json)
                if (root.optString("format") != "mero_quotation_backup") {
                    throw IllegalArgumentException("Invalid backup file format")
                }

                if (replaceExisting) {
                    dao.clearQuotations()
                    dao.clearCustomers()
                    dao.clearCatalogItems()
                }

                val existingProfile = getCompanyProfileOnce()
                root.optJSONObject("companyProfile")?.let { p ->
                    dao.upsertCompanyProfile(
                        CompanyProfileEntity(
                            id = 1,
                            companyName = p.optString("companyName"),
                            companyNameNe = p.optString("companyNameNe"),
                            tagline = p.optString("tagline"),
                            panVatNumber = p.optString("panVatNumber"),
                            phone = p.optString("phone"),
                            email = p.optString("email"),
                            website = p.optString("website"),
                            address = p.optString("address"),
                            signatoryName = p.optString("signatoryName"),
                            signatoryTitle = p.optString("signatoryTitle", "Authorized Signatory"),
                            bankDetails = p.optString("bankDetails"),
                            logoPath = existingProfile.logoPath,
                            quotePrefix = p.optString("quotePrefix", "QT"),
                            currencySymbol = p.optString("currencySymbol", "Rs."),
                            defaultVatPercent = p.optDouble("defaultVatPercent", 13.0),
                            defaultVatMode = p.optString("defaultVatMode", "EXCLUSIVE"),
                            defaultValidityDays = p.optInt("defaultValidityDays", 15),
                            defaultTerms = p.optString("defaultTerms"),
                            defaultLanguage = p.optString("defaultLanguage", "DUAL"),
                            useNepaliDigits = p.optBoolean("useNepaliDigits", false),
                            themeMode = p.optString("themeMode", "SYSTEM"),
                        )
                    )
                }

                var restoredCount = 0
                root.optJSONArray("customers")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val c = arr.getJSONObject(i)
                        val name = c.optString("name").trim()
                        if (name.isNotEmpty()) {
                            dao.insertCustomer(
                                CustomerEntity(
                                    name = name,
                                    companyName = c.optString("companyName"),
                                    panVatNumber = c.optString("panVatNumber"),
                                    phone = c.optString("phone"),
                                    email = c.optString("email"),
                                    address = c.optString("address"),
                                    notes = c.optString("notes"),
                                    createdAt = c.optLong("createdAt", System.currentTimeMillis())
                                )
                            )
                            restoredCount++
                        }
                    }
                }

                root.optJSONArray("catalogItems")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val item = arr.getJSONObject(i)
                        val name = item.optString("name").trim()
                        if (name.isNotEmpty()) {
                            dao.insertCatalogItem(
                                CatalogItemEntity(
                                    name = name,
                                    description = item.optString("description"),
                                    unit = item.optString("unit", "Pcs"),
                                    defaultRate = item.optDouble("defaultRate", 0.0),
                                    category = item.optString("category"),
                                    createdAt = item.optLong("createdAt", System.currentTimeMillis())
                                )
                            )
                            restoredCount++
                        }
                    }
                }

                root.optJSONArray("quotations")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val qObj = arr.getJSONObject(i)
                        val qEntity = QuotationEntity(
                            quoteNumber = qObj.optString("quoteNumber", "QT-IMPORT-$i"),
                            subject = qObj.optString("subject"),
                            issueDateBs = qObj.optString("issueDateBs", NepaliDateConverter.todayBs().toIsoKey()),
                            issueDateAd = qObj.optString("issueDateAd", NepaliDateConverter.todayAd().toIsoKey()),
                            validUntilBs = qObj.optString("validUntilBs", NepaliDateConverter.todayBs().toIsoKey()),
                            validUntilAd = qObj.optString("validUntilAd", NepaliDateConverter.todayAd().toIsoKey()),
                            customerName = qObj.optString("customerName"),
                            customerCompany = qObj.optString("customerCompany"),
                            customerPanVat = qObj.optString("customerPanVat"),
                            customerPhone = qObj.optString("customerPhone"),
                            customerEmail = qObj.optString("customerEmail"),
                            customerAddress = qObj.optString("customerAddress"),
                            discountType = qObj.optString("discountType", "NONE"),
                            discountValue = qObj.optDouble("discountValue", 0.0),
                            vatMode = qObj.optString("vatMode", "EXCLUSIVE"),
                            vatPercent = qObj.optDouble("vatPercent", 13.0),
                            extraCharge = qObj.optDouble("extraCharge", 0.0),
                            extraChargeLabel = qObj.optString("extraChargeLabel", "Delivery / Charge"),
                            notes = qObj.optString("notes"),
                            terms = qObj.optString("terms"),
                            status = qObj.optString("status", "DRAFT"),
                            docLanguage = qObj.optString("docLanguage", "DUAL"),
                            useNepaliDigits = qObj.optBoolean("useNepaliDigits", false),
                            subtotal = qObj.optDouble("subtotal", 0.0),
                            discountAmount = qObj.optDouble("discountAmount", 0.0),
                            taxableAmount = qObj.optDouble("taxableAmount", 0.0),
                            vatAmount = qObj.optDouble("vatAmount", 0.0),
                            grandTotal = qObj.optDouble("grandTotal", 0.0),
                            createdAt = qObj.optLong("createdAt", System.currentTimeMillis()),
                            updatedAt = qObj.optLong("updatedAt", System.currentTimeMillis()),
                        )
                        val itemsList = mutableListOf<QuotationItemEntity>()
                        qObj.optJSONArray("items")?.let { iArr ->
                            for (j in 0 until iArr.length()) {
                                val itObj = iArr.getJSONObject(j)
                                itemsList.add(
                                    QuotationItemEntity(
                                        sortOrder = itObj.optInt("sortOrder", j),
                                        description = itObj.optString("description"),
                                        note = itObj.optString("note"),
                                        unit = itObj.optString("unit", "Pcs"),
                                        quantity = itObj.optDouble("quantity", 1.0),
                                        rate = itObj.optDouble("rate", 0.0),
                                        amount = itObj.optDouble("amount", 0.0),
                                    )
                                )
                            }
                        }
                        dao.saveQuotationWithItems(qEntity, itemsList)
                        restoredCount++
                    }
                }
                restoredCount
            }
        }
}
