package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface QuotationDao {
    // Company Profile
    @Query("SELECT * FROM company_profile WHERE id = 1")
    fun observeCompanyProfile(): Flow<CompanyProfileEntity?>

    @Query("SELECT * FROM company_profile WHERE id = 1")
    suspend fun getCompanyProfileOnce(): CompanyProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCompanyProfile(profile: CompanyProfileEntity)

    // Customers
    @Query("SELECT * FROM customers ORDER BY name COLLATE NOCASE ASC")
    fun observeCustomers(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers ORDER BY name COLLATE NOCASE ASC")
    suspend fun getAllCustomersOnce(): List<CustomerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomer(customer: CustomerEntity): Long

    @Update
    suspend fun updateCustomer(customer: CustomerEntity)

    @Delete
    suspend fun deleteCustomer(customer: CustomerEntity)

    @Query("DELETE FROM customers")
    suspend fun clearCustomers()

    // Catalog Items
    @Query("SELECT * FROM catalog_items ORDER BY name COLLATE NOCASE ASC")
    fun observeCatalogItems(): Flow<List<CatalogItemEntity>>

    @Query("SELECT * FROM catalog_items ORDER BY name COLLATE NOCASE ASC")
    suspend fun getAllCatalogItemsOnce(): List<CatalogItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCatalogItem(item: CatalogItemEntity): Long

    @Update
    suspend fun updateCatalogItem(item: CatalogItemEntity)

    @Delete
    suspend fun deleteCatalogItem(item: CatalogItemEntity)

    @Query("DELETE FROM catalog_items")
    suspend fun clearCatalogItems()

    // Quotations
    @Transaction
    @Query("SELECT * FROM quotations ORDER BY updatedAt DESC, id DESC")
    fun observeQuotationsWithItems(): Flow<List<QuotationWithItems>>

    @Transaction
    @Query("SELECT * FROM quotations ORDER BY updatedAt DESC, id DESC")
    suspend fun getAllQuotationsWithItemsOnce(): List<QuotationWithItems>

    @Transaction
    @Query("SELECT * FROM quotations WHERE id = :id")
    fun observeQuotationWithItems(id: Long): Flow<QuotationWithItems?>

    @Transaction
    @Query("SELECT * FROM quotations WHERE id = :id")
    suspend fun getQuotationWithItemsOnce(id: Long): QuotationWithItems?

    @Query("SELECT COUNT(*) FROM quotations WHERE issueDateBs LIKE :bsYearPrefix")
    suspend fun countQuotationsForBsYear(bsYearPrefix: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuotation(quotation: QuotationEntity): Long

    @Update
    suspend fun updateQuotation(quotation: QuotationEntity)

    @Query("UPDATE quotations SET status = :status, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateQuotationStatus(id: Long, status: String, updatedAt: Long)

    @Query("DELETE FROM quotations WHERE id = :id")
    suspend fun deleteQuotationById(id: Long)

    @Query("DELETE FROM quotations")
    suspend fun clearQuotations()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuotationItems(items: List<QuotationItemEntity>)

    @Query("DELETE FROM quotation_items WHERE quotationId = :quotationId")
    suspend fun deleteItemsForQuotation(quotationId: Long)

    @Transaction
    suspend fun saveQuotationWithItems(
        quotation: QuotationEntity,
        items: List<QuotationItemEntity>,
    ): Long {
        val savedId = if (quotation.id == 0L) {
            insertQuotation(quotation)
        } else {
            updateQuotation(quotation)
            deleteItemsForQuotation(quotation.id)
            quotation.id
        }
        val stamped = items.mapIndexed { index, item ->
            item.copy(id = 0, quotationId = savedId, sortOrder = index)
        }
        if (stamped.isNotEmpty()) {
            insertQuotationItems(stamped)
        }
        return savedId
    }
}
