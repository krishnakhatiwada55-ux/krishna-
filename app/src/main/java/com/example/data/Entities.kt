package com.example.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "company_profile")
data class CompanyProfileEntity(
    @PrimaryKey val id: Int = 1,
    val companyName: String = "",
    val companyNameNe: String = "",
    val tagline: String = "",
    val panVatNumber: String = "",
    val phone: String = "",
    val email: String = "",
    val website: String = "",
    val address: String = "",
    val signatoryName: String = "",
    val signatoryTitle: String = "Authorized Signatory",
    val bankDetails: String = "",
    val logoPath: String = "",
    val quotePrefix: String = "QT",
    val currencySymbol: String = "Rs.",
    val defaultVatPercent: Double = 13.0,
    val defaultVatMode: String = "EXCLUSIVE",
    val defaultValidityDays: Int = 15,
    val defaultTerms: String = "1. Prices are quoted in NPR.\n2. Goods once sold will not be returned without prior approval.\n3. Delivery within 7–15 days from order confirmation.\n4. Payment terms: 50% advance, 50% upon delivery.",
    val defaultLanguage: String = "DUAL",
    val useNepaliDigits: Boolean = false,
    val themeMode: String = "SYSTEM", // SYSTEM, LIGHT, DARK
)

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val companyName: String = "",
    val panVatNumber: String = "",
    val phone: String = "",
    val email: String = "",
    val address: String = "",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "catalog_items")
data class CatalogItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val unit: String = "Pcs",
    val defaultRate: Double = 0.0,
    val category: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "quotations")
data class QuotationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val quoteNumber: String,
    val subject: String = "",
    val issueDateBs: String,     // YYYY-MM-DD (BS)
    val issueDateAd: String,     // YYYY-MM-DD (AD)
    val validUntilBs: String,    // YYYY-MM-DD (BS)
    val validUntilAd: String,    // YYYY-MM-DD (AD)
    val customerId: Long? = null,
    val customerName: String = "",
    val customerCompany: String = "",
    val customerPanVat: String = "",
    val customerPhone: String = "",
    val customerEmail: String = "",
    val customerAddress: String = "",
    val discountType: String = "NONE",      // NONE, PERCENT, FLAT
    val discountValue: Double = 0.0,
    val vatMode: String = "EXCLUSIVE",      // EXCLUSIVE, INCLUSIVE, NONE
    val vatPercent: Double = 13.0,
    val extraCharge: Double = 0.0,
    val extraChargeLabel: String = "Delivery / Charge",
    val notes: String = "",
    val terms: String = "",
    val status: String = "DRAFT",           // DRAFT, SENT, APPROVED, REJECTED
    val docLanguage: String = "DUAL",       // DUAL, NEPALI, ENGLISH
    val useNepaliDigits: Boolean = false,
    val subtotal: Double = 0.0,
    val discountAmount: Double = 0.0,
    val taxableAmount: Double = 0.0,
    val vatAmount: Double = 0.0,
    val grandTotal: Double = 0.0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "quotation_items",
    foreignKeys = [
        ForeignKey(
            entity = QuotationEntity::class,
            parentColumns = ["id"],
            childColumns = ["quotationId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("quotationId")]
)
data class QuotationItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val quotationId: Long = 0,
    val sortOrder: Int = 0,
    val description: String,
    val note: String = "",
    val unit: String = "Pcs",
    val quantity: Double = 1.0,
    val rate: Double = 0.0,
    val amount: Double = 0.0,
)

data class QuotationWithItems(
    @Embedded val quotation: QuotationEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "quotationId"
    )
    val items: List<QuotationItemEntity> = emptyList(),
)
