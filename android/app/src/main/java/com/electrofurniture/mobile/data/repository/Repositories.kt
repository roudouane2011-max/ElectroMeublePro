package com.electrofurniture.mobile.data.repository

import android.content.Context
import com.electrofurniture.mobile.data.api.ApiClient
import com.electrofurniture.mobile.data.api.SessionManager
import com.electrofurniture.mobile.data.db.*
import com.electrofurniture.mobile.data.model.*
import com.electrofurniture.mobile.data.sync.SyncEngine
import com.electrofurniture.mobile.data.sync.SyncExecutionReport
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.time.Instant
import java.util.UUID

class ProductRepository(context: Context) {
    private val apiService = ApiClient.getService(context)
    private val db = AppDatabase.getInstance(context)
    private val productDao = db.productDao()

    val productsFlow: Flow<List<ProductEntity>> = productDao.getAllProducts()

    fun searchProducts(query: String): Flow<List<ProductEntity>> {
        return productDao.searchProducts(query)
    }

    suspend fun findByBarcodeOrSku(barcode: String): ProductEntity? = withContext(Dispatchers.IO) {
        try {
            val response = apiService.getProductByBarcode(barcode)
            if (response.isSuccessful && response.body() != null) {
                val dto = response.body()!!
                val entity = ProductEntity(
                    id = dto.id,
                    sku = dto.sku,
                    barcode = dto.barcode,
                    nameAr = dto.nameAr,
                    nameFr = dto.nameFr,
                    nameEn = dto.nameEn,
                    retailPrice = dto.retailPrice,
                    categoryName = dto.categoryName,
                    quantityAvailable = dto.quantityAvailable,
                    quantityReserved = dto.quantityReserved,
                    isSerialized = dto.isSerialized
                )
                productDao.insertAll(listOf(entity))
                return@withContext entity
            }
        } catch (_: Exception) {
            // Offline fallback
        }
        return@withContext productDao.findByBarcodeOrSku(barcode)
    }
}

class CustomerRepository(context: Context) {
    private val db = AppDatabase.getInstance(context)
    private val customerDao = db.customerDao()

    val customersFlow: Flow<List<CustomerEntity>> = customerDao.getAllCustomers()

    fun searchCustomers(query: String): Flow<List<CustomerEntity>> {
        return customerDao.searchCustomers(query)
    }

    suspend fun findById(id: String): CustomerEntity? = withContext(Dispatchers.IO) {
        customerDao.findById(id)
    }
}

class SaleRepository(context: Context) {
    private val apiService = ApiClient.getService(context)
    private val db = AppDatabase.getInstance(context)
    private val saleDao = db.saleDao()
    private val syncQueueDao = db.syncQueueDao()
    private val gson = Gson()

    val salesFlow: Flow<List<SaleEntity>> = saleDao.getAllSales()

    suspend fun recordSale(request: QuickSaleRequest): Result<String> = withContext(Dispatchers.IO) {
        val invoiceNo = "INV-MOB-${System.currentTimeMillis() % 100000}"
        val total = request.items.sumOf { it.quantity * it.unitPrice }

        // Optimistic local entry in Room
        val localSale = SaleEntity(
            id = request.idempotencyKey,
            invoiceNumber = invoiceNo,
            customerId = request.customerId,
            customerName = null,
            totalAmount = total,
            paidAmount = request.paidAmount,
            remainingAmount = total - request.paidAmount,
            status = if (request.paidAmount >= total) "PAID" else "PARTIAL",
            saleDate = Instant.now().toString()
        )
        saleDao.insertAll(listOf(localSale))

        try {
            val response = apiService.createSale(request.idempotencyKey, request)
            if (response.isSuccessful) {
                return@withContext Result.success(invoiceNo)
            }
        } catch (_: Exception) {
            // Offline: queue in sync_queue for automatic drain
            val offlineSale = OfflineSale(
                clientReferenceId = request.idempotencyKey,
                customerId = request.customerId,
                warehouseId = request.warehouseId,
                items = request.items.map {
                    OfflineSaleItem(
                        productId = it.productId,
                        quantity = it.quantity,
                        unitPrice = it.unitPrice
                    )
                },
                payments = listOf(
                    OfflinePaymentItem(
                        paymentMethod = request.paymentMethod,
                        amount = request.paidAmount
                    )
                ),
                offlineCreatedAt = Instant.now().toString()
            )

            syncQueueDao.insert(
                SyncQueueEntity(
                    id = request.idempotencyKey,
                    entityType = "SALE",
                    entityId = request.idempotencyKey,
                    clientOperation = "CREATE_SALE",
                    payloadJson = gson.toJson(offlineSale)
                )
            )
            return@withContext Result.success("$invoiceNo (مخزن محلياً)")
        }

        return@withContext Result.success(invoiceNo)
    }
}

class InstallmentRepository(context: Context) {
    private val db = AppDatabase.getInstance(context)
    private val installmentDao = db.installmentDao()

    val installmentsFlow: Flow<List<InstallmentEntity>> = installmentDao.getAllInstallments()

    suspend fun findById(id: String): InstallmentEntity? = withContext(Dispatchers.IO) {
        installmentDao.findById(id)
    }
}

class DeliveryRepository(context: Context) {
    private val apiService = ApiClient.getService(context)
    private val db = AppDatabase.getInstance(context)
    private val deliveryDao = db.deliveryDao()
    private val syncQueueDao = db.syncQueueDao()
    private val gson = Gson()

    val deliveriesFlow: Flow<List<DeliveryEntity>> = deliveryDao.getAllDeliveries()

    suspend fun refreshDeliveries(): Result<List<DeliveryEntity>> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.getDeliveries()
            if (response.isSuccessful && response.body() != null) {
                val entities = response.body()!!.map { dto ->
                    DeliveryEntity(
                        id = dto.id,
                        deliveryNumber = dto.deliveryNumber,
                        customerName = dto.customerName,
                        customerPhone = dto.customerPhone,
                        deliveryAddress = dto.deliveryAddress,
                        driverName = dto.driverName,
                        status = dto.status,
                        deliveryFee = dto.deliveryFee,
                        scheduledDate = dto.scheduledDate
                    )
                }
                deliveryDao.clearAll()
                deliveryDao.insertAll(entities)
                return@withContext Result.success(entities)
            }
            return@withContext Result.failure(Exception("HTTP ${response.code()}"))
        } catch (e: Exception) {
            return@withContext Result.failure(e)
        }
    }

    suspend fun updateStatus(id: String, newStatus: String, recipient: String?, notes: String?): Result<Boolean> = withContext(Dispatchers.IO) {
        val req = DeliveryStatusUpdateRequest(status = newStatus, recipientName = recipient, notes = notes)

        val existing = deliveryDao.findById(id)
        if (existing != null) {
            deliveryDao.update(existing.copy(status = newStatus))
        }

        try {
            val response = apiService.updateDeliveryStatus(id, req)
            if (response.isSuccessful) {
                return@withContext Result.success(true)
            }
        } catch (_: Exception) {
            syncQueueDao.insert(
                SyncQueueEntity(
                    entityType = "DELIVERY",
                    entityId = id,
                    clientOperation = "UPDATE_STATUS",
                    payloadJson = gson.toJson(req)
                )
            )
            return@withContext Result.success(true)
        }
        return@withContext Result.success(true)
    }
}

class SyncRepository(context: Context) {
    private val syncEngine = SyncEngine(context)

    val pendingCountFlow: Flow<Int> = syncEngine.pendingQueueCountFlow

    suspend fun syncNow(): Result<SyncExecutionReport> {
        return syncEngine.performFullSync()
    }

    fun scheduleBackgroundSync() {
        syncEngine.schedulePeriodicBackgroundSync()
    }

    fun triggerOneTimeSync() {
        syncEngine.triggerOneTimeSync()
    }
}
