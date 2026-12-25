package com.electrofurniture.mobile.data.sync

import android.content.Context
import android.util.Log
import androidx.work.*
import com.electrofurniture.mobile.data.api.ApiClient
import com.electrofurniture.mobile.data.api.SessionManager
import com.electrofurniture.mobile.data.db.*
import com.electrofurniture.mobile.data.model.*
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

data class SyncExecutionReport(
    val pushedCount: Int = 0,
    val pulledProducts: Int = 0,
    val pulledCustomers: Int = 0,
    val pulledSales: Int = 0,
    val pulledInstallments: Int = 0,
    val deletionsApplied: Int = 0,
    val serverTime: String? = null,
    val success: Boolean = true,
    val errorMessage: String? = null
)

class SyncEngine(private val context: Context) {
    private val db = AppDatabase.getInstance(context)
    private val apiService = ApiClient.getService(context)
    private val sessionManager = SessionManager(context)
    private val gson = Gson()

    val pendingQueueCountFlow: Flow<Int> = db.syncQueueDao().getPendingCountFlow()

    suspend fun performFullSync(): Result<SyncExecutionReport> = withContext(Dispatchers.IO) {
        if (!sessionManager.isPaired || !sessionManager.isLoggedIn) {
            return@withContext Result.failure(IllegalStateException("Device is not paired or logged in"))
        }

        var pushedCount = 0
        var pulledProducts = 0
        var pulledCustomers = 0
        var pulledSales = 0
        var pulledInstallments = 0
        var deletionsApplied = 0
        var latestServerTime: String? = null

        // 1. Push Phase: Drain pending sync queue
        try {
            val pendingItems = db.syncQueueDao().getPendingItems()
            if (pendingItems.isNotEmpty()) {
                val offlineSales = mutableListOf<OfflineSale>()

                for (item in pendingItems) {
                    if (item.entityType == "SALE" && item.clientOperation == "CREATE_SALE") {
                        try {
                            val sale = gson.fromJson(item.payloadJson, OfflineSale::class.java)
                            offlineSales.add(sale)
                        } catch (e: Exception) {
                            Log.e("SyncEngine", "Error parsing offline sale payload", e)
                        }
                    } else if (item.entityType == "DELIVERY" && item.clientOperation == "UPDATE_STATUS") {
                        try {
                            val updateReq = gson.fromJson(item.payloadJson, DeliveryStatusUpdateRequest::class.java)
                            val res = apiService.updateDeliveryStatus(item.entityId, updateReq)
                            if (res.isSuccessful) {
                                db.syncQueueDao().markAsSynced(item.id)
                                pushedCount++
                            } else {
                                db.syncQueueDao().incrementRetry(item.id)
                            }
                        } catch (_: Exception) {
                            db.syncQueueDao().incrementRetry(item.id)
                        }
                    }
                }

                if (offlineSales.isNotEmpty()) {
                    val pushReq = SyncPushRequest(
                        deviceId = sessionManager.deviceId,
                        sales = offlineSales
                    )
                    val pushRes = apiService.pushSyncRecords(pushReq)
                    if (pushRes.isSuccessful && pushRes.body() != null) {
                        val body = pushRes.body()!!
                        pushedCount += body.syncedCount
                        body.results.forEach { res ->
                            if (res.status == "SUCCESS" || res.status == "ALREADY_SYNCED") {
                                pendingItems.find { it.payloadJson.contains(res.clientReferenceId) }?.let {
                                    db.syncQueueDao().markAsSynced(it.id)
                                }
                            }
                        }
                    }
                }

                db.syncQueueDao().clearSynced()
            }
        } catch (e: Exception) {
            Log.e("SyncEngine", "Push phase error: ${e.message}", e)
        }

        // 2. Delta Pull Phase: Fetch incremental changes since lastSyncTimestamp
        try {
            var currentPage = 0
            var hasMore = true
            val sinceTimestamp = sessionManager.lastSyncTimestamp

            while (hasMore) {
                val deltaResponse = apiService.getSyncChanges(
                    since = sinceTimestamp,
                    page = currentPage,
                    size = 100
                )

                if (!deltaResponse.isSuccessful || deltaResponse.body() == null) {
                    return@withContext Result.failure(Exception("Delta sync failed with code ${deltaResponse.code()}"))
                }

                val delta = deltaResponse.body()!!
                latestServerTime = delta.serverTime

                // Upsert Products
                if (delta.products.isNotEmpty()) {
                    val productEntities = delta.products.map { p ->
                        ProductEntity(
                            id = p.id,
                            sku = p.sku,
                            barcode = p.barcode,
                            nameAr = p.nameAr,
                            nameFr = p.nameFr,
                            nameEn = null,
                            retailPrice = p.salePrice,
                            categoryName = p.category,
                            quantityAvailable = 0,
                            quantityReserved = 0,
                            isSerialized = p.isAppliance
                        )
                    }
                    db.productDao().insertAll(productEntities)
                    pulledProducts += productEntities.size
                }

                // Update stock levels
                if (delta.stocks.isNotEmpty()) {
                    delta.stocks.forEach { st ->
                        db.productDao().updateStock(st.productId, st.quantity.toInt())
                    }
                }

                // Upsert Customers
                if (delta.customers.isNotEmpty()) {
                    val customerEntities = delta.customers.map { c ->
                        CustomerEntity(
                            id = c.id,
                            name = c.name,
                            phone = c.phone,
                            balance = c.balance,
                            creditLimit = c.creditLimit
                        )
                    }
                    db.customerDao().insertAll(customerEntities)
                    pulledCustomers += customerEntities.size
                }

                // Upsert Sales
                if (delta.sales.isNotEmpty()) {
                    val saleEntities = delta.sales.map { s ->
                        SaleEntity(
                            id = s.id,
                            invoiceNumber = s.invoiceNumber,
                            customerId = s.customerId,
                            customerName = s.customerName,
                            totalAmount = s.totalAmount,
                            paidAmount = s.paidAmount,
                            remainingAmount = s.totalAmount - s.paidAmount,
                            status = s.paymentStatus,
                            saleDate = s.createdAt ?: s.updatedAt ?: ""
                        )
                    }
                    db.saleDao().insertAll(saleEntities)
                    pulledSales += saleEntities.size
                }

                // Upsert Installments
                if (delta.installments.isNotEmpty()) {
                    val installmentEntities = delta.installments.map { inst ->
                        InstallmentEntity(
                            id = inst.id,
                            planNumber = "PLAN-${inst.planId.take(8)}",
                            customerId = null,
                            customerName = null,
                            totalAmount = inst.amountDue,
                            paidAmount = inst.amountPaid,
                            remainingAmount = inst.amountDue - inst.amountPaid,
                            status = inst.status,
                            nextDueDate = inst.dueDate
                        )
                    }
                    db.installmentDao().insertAll(installmentEntities)
                    pulledInstallments += installmentEntities.size
                }

                // Process Deletions
                if (delta.deletions.isNotEmpty()) {
                    val productDeletions = delta.deletions.filter { it.entityType.equals("PRODUCT", ignoreCase = true) }.map { it.entityId }
                    val customerDeletions = delta.deletions.filter { it.entityType.equals("CUSTOMER", ignoreCase = true) }.map { it.entityId }
                    val saleDeletions = delta.deletions.filter { it.entityType.equals("SALE", ignoreCase = true) }.map { it.entityId }
                    val installmentDeletions = delta.deletions.filter { it.entityType.equals("INSTALLMENT", ignoreCase = true) }.map { it.entityId }

                    if (productDeletions.isNotEmpty()) db.productDao().deleteByIds(productDeletions)
                    if (customerDeletions.isNotEmpty()) db.customerDao().deleteByIds(customerDeletions)
                    if (saleDeletions.isNotEmpty()) db.saleDao().deleteByIds(saleDeletions)
                    if (installmentDeletions.isNotEmpty()) db.installmentDao().deleteByIds(installmentDeletions)

                    deletionsApplied += delta.deletions.size
                }

                hasMore = delta.hasMore
                currentPage++
            }

            // Update last sync timestamp
            if (latestServerTime != null) {
                sessionManager.lastSyncTimestamp = latestServerTime
            }

            return@withContext Result.success(
                SyncExecutionReport(
                    pushedCount = pushedCount,
                    pulledProducts = pulledProducts,
                    pulledCustomers = pulledCustomers,
                    pulledSales = pulledSales,
                    pulledInstallments = pulledInstallments,
                    deletionsApplied = deletionsApplied,
                    serverTime = latestServerTime,
                    success = true
                )
            )
        } catch (e: Exception) {
            Log.e("SyncEngine", "Pull phase error: ${e.message}", e)
            return@withContext Result.failure(e)
        }
    }

    fun schedulePeriodicBackgroundSync() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val syncWorkRequest = PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "ElectroFurnitureBackgroundSync",
            ExistingPeriodicWorkPolicy.KEEP,
            syncWorkRequest
        )
    }

    fun triggerOneTimeSync() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val oneTimeWork = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(context).enqueue(oneTimeWork)
    }
}
