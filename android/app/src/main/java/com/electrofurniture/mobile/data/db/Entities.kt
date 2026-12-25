package com.electrofurniture.mobile.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "cached_products")
data class ProductEntity(
    @PrimaryKey val id: String,
    val sku: String,
    val barcode: String?,
    val nameAr: String,
    val nameFr: String?,
    val nameEn: String?,
    val retailPrice: Double,
    val categoryName: String?,
    val quantityAvailable: Int,
    val quantityReserved: Int,
    val isSerialized: Boolean,
    val cachedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "cached_deliveries")
data class DeliveryEntity(
    @PrimaryKey val id: String,
    val deliveryNumber: String,
    val customerName: String?,
    val customerPhone: String?,
    val deliveryAddress: String,
    val driverName: String?,
    val status: String,
    val deliveryFee: Double,
    val scheduledDate: String?,
    val cachedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "cached_customers")
data class CustomerEntity(
    @PrimaryKey val id: String,
    val name: String,
    val phone: String?,
    val balance: Double = 0.0,
    val creditLimit: Double = 0.0,
    val cachedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "cached_sales")
data class SaleEntity(
    @PrimaryKey val id: String,
    val invoiceNumber: String,
    val customerId: String?,
    val customerName: String?,
    val totalAmount: Double,
    val paidAmount: Double,
    val remainingAmount: Double,
    val status: String,
    val saleDate: String,
    val cachedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "cached_installments")
data class InstallmentEntity(
    @PrimaryKey val id: String,
    val planNumber: String,
    val customerId: String?,
    val customerName: String?,
    val totalAmount: Double,
    val paidAmount: Double,
    val remainingAmount: Double,
    val status: String,
    val nextDueDate: String?,
    val cachedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "cached_approvals")
data class ApprovalEntity(
    @PrimaryKey val id: String,
    val storeId: String,
    val requestType: String,
    val status: String,
    val requestedByName: String?,
    val amount: Double?,
    val details: String?,
    val rejectionReason: String?,
    val createdAt: String?,
    val cachedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "sync_queue")
data class SyncQueueEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val entityType: String,
    val entityId: String,
    val clientOperation: String,
    val payloadJson: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false,
    val retryCount: Int = 0
)
