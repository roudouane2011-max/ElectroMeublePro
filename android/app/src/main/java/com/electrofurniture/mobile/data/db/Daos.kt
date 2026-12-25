package com.electrofurniture.mobile.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {
    @Query("SELECT * FROM cached_products ORDER BY nameAr ASC")
    fun getAllProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM cached_products WHERE barcode = :barcode OR sku = :barcode LIMIT 1")
    suspend fun findByBarcodeOrSku(barcode: String): ProductEntity?

    @Query("SELECT * FROM cached_products WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): ProductEntity?

    @Query("SELECT * FROM cached_products WHERE nameAr LIKE '%' || :query || '%' OR sku LIKE '%' || :query || '%' OR barcode LIKE '%' || :query || '%'")
    fun searchProducts(query: String): Flow<List<ProductEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(products: List<ProductEntity>)

    @Query("UPDATE cached_products SET quantityAvailable = :quantity WHERE id = :productId")
    suspend fun updateStock(productId: String, quantity: Int)

    @Query("DELETE FROM cached_products WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)

    @Query("DELETE FROM cached_products")
    suspend fun clearAll()
}

@Dao
interface DeliveryDao {
    @Query("SELECT * FROM cached_deliveries ORDER BY deliveryNumber DESC")
    fun getAllDeliveries(): Flow<List<DeliveryEntity>>

    @Query("SELECT * FROM cached_deliveries WHERE status = :status ORDER BY deliveryNumber DESC")
    fun getDeliveriesByStatus(status: String): Flow<List<DeliveryEntity>>

    @Query("SELECT * FROM cached_deliveries WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): DeliveryEntity?

    @Query("SELECT COUNT(*) FROM cached_deliveries WHERE status != 'DELIVERED'")
    fun getPendingDeliveriesCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(deliveries: List<DeliveryEntity>)

    @Update
    suspend fun update(delivery: DeliveryEntity)

    @Query("DELETE FROM cached_deliveries WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)

    @Query("DELETE FROM cached_deliveries")
    suspend fun clearAll()
}

@Dao
interface CustomerDao {
    @Query("SELECT * FROM cached_customers ORDER BY name ASC")
    fun getAllCustomers(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM cached_customers WHERE name LIKE '%' || :query || '%' OR phone LIKE '%' || :query || '%'")
    fun searchCustomers(query: String): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM cached_customers WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): CustomerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(customers: List<CustomerEntity>)

    @Query("DELETE FROM cached_customers WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)

    @Query("DELETE FROM cached_customers")
    suspend fun clearAll()
}

@Dao
interface SaleDao {
    @Query("SELECT * FROM cached_sales ORDER BY invoiceNumber DESC")
    fun getAllSales(): Flow<List<SaleEntity>>

    @Query("SELECT COALESCE(SUM(totalAmount), 0.0) FROM cached_sales")
    fun getTotalSales(): Flow<Double>

    @Query("SELECT COALESCE(SUM(paidAmount), 0.0) FROM cached_sales")
    fun getTotalCollected(): Flow<Double>

    @Query("SELECT COUNT(*) FROM cached_sales")
    fun getSalesCount(): Flow<Int>

    @Query("SELECT * FROM cached_sales WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): SaleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(sales: List<SaleEntity>)

    @Query("DELETE FROM cached_sales WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)

    @Query("DELETE FROM cached_sales")
    suspend fun clearAll()
}

@Dao
interface InstallmentDao {
    @Query("SELECT * FROM cached_installments ORDER BY planNumber DESC")
    fun getAllInstallments(): Flow<List<InstallmentEntity>>

    @Query("SELECT COALESCE(SUM(remainingAmount), 0.0) FROM cached_installments WHERE status != 'PAID'")
    fun getTotalDueInstallments(): Flow<Double>

    @Query("SELECT COUNT(*) FROM cached_installments WHERE status != 'PAID'")
    fun getPendingInstallmentsCount(): Flow<Int>

    @Query("SELECT * FROM cached_installments WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): InstallmentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(installments: List<InstallmentEntity>)

    @Query("DELETE FROM cached_installments WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)

    @Query("DELETE FROM cached_installments")
    suspend fun clearAll()
}

@Dao
interface ApprovalDao {
    @Query("SELECT * FROM cached_approvals ORDER BY createdAt DESC")
    fun getAllApprovals(): Flow<List<ApprovalEntity>>

    @Query("SELECT * FROM cached_approvals WHERE status = 'PENDING' ORDER BY createdAt DESC")
    fun getPendingApprovals(): Flow<List<ApprovalEntity>>

    @Query("SELECT * FROM cached_approvals WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): ApprovalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(approvals: List<ApprovalEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(approval: ApprovalEntity)

    @Update
    suspend fun update(approval: ApprovalEntity)

    @Query("DELETE FROM cached_approvals WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)

    @Query("DELETE FROM cached_approvals")
    suspend fun clearAll()
}

@Dao
interface SyncQueueDao {
    @Query("SELECT * FROM sync_queue WHERE isSynced = 0 ORDER BY timestamp ASC")
    suspend fun getPendingItems(): List<SyncQueueEntity>

    @Query("SELECT COUNT(*) FROM sync_queue WHERE isSynced = 0")
    fun getPendingCountFlow(): Flow<Int>

    @Query("SELECT COUNT(*) FROM sync_queue WHERE isSynced = 0")
    suspend fun getPendingCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: SyncQueueEntity)

    @Query("UPDATE sync_queue SET isSynced = 1 WHERE id = :id")
    suspend fun markAsSynced(id: String)

    @Query("UPDATE sync_queue SET retryCount = retryCount + 1 WHERE id = :id")
    suspend fun incrementRetry(id: String)

    @Query("DELETE FROM sync_queue WHERE isSynced = 1")
    suspend fun clearSynced()
}
