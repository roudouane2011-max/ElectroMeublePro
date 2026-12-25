package com.electrofurniture.mobile.data.model

import com.google.gson.annotations.SerializedName
import java.util.UUID

data class LoginRequest(
    @SerializedName("storeId") val storeId: String,
    @SerializedName("username") val username: String,
    @SerializedName("password") val password: String
)

data class LoginResponse(
    @SerializedName("token") val token: String,
    @SerializedName("userId") val userId: String,
    @SerializedName("username") val username: String,
    @SerializedName("fullName") val fullName: String,
    @SerializedName("storeId") val storeId: String,
    @SerializedName("roles") val roles: List<String> = emptyList(),
    @SerializedName("permissions") val permissions: List<String> = emptyList()
)

data class DeviceRegisterRequest(
    @SerializedName("deviceFingerprint") val deviceFingerprint: String,
    @SerializedName("deviceName") val deviceName: String,
    @SerializedName("deviceType") val deviceType: String = "MOBILE",
    @SerializedName("appVersion") val appVersion: String = "1.0.0"
)

data class DeviceRegisterResponse(
    @SerializedName("deviceId") val deviceId: String,
    @SerializedName("deviceToken") val deviceToken: String,
    @SerializedName("status") val status: String
)

data class ProductDto(
    @SerializedName("id") val id: String,
    @SerializedName("sku") val sku: String,
    @SerializedName("barcode") val barcode: String?,
    @SerializedName("nameAr") val nameAr: String,
    @SerializedName("nameFr") val nameFr: String?,
    @SerializedName("nameEn") val nameEn: String?,
    @SerializedName("retailPrice") val retailPrice: Double,
    @SerializedName("categoryName") val categoryName: String?,
    @SerializedName("quantityAvailable") val quantityAvailable: Int = 0,
    @SerializedName("quantityReserved") val quantityReserved: Int = 0,
    @SerializedName("isSerialized") val isSerialized: Boolean = false
)

data class StockAdjustRequest(
    @SerializedName("productId") val productId: String,
    @SerializedName("warehouseId") val warehouseId: String,
    @SerializedName("quantityChange") val quantityChange: Int,
    @SerializedName("movementType") val movementType: String = "ADJUSTMENT",
    @SerializedName("notes") val notes: String? = null
)

data class DeliveryDto(
    @SerializedName("id") val id: String,
    @SerializedName("deliveryNumber") val deliveryNumber: String,
    @SerializedName("customerName") val customerName: String?,
    @SerializedName("customerPhone") val customerPhone: String?,
    @SerializedName("deliveryAddress") val deliveryAddress: String,
    @SerializedName("driverName") val driverName: String?,
    @SerializedName("status") val status: String,
    @SerializedName("deliveryFee") val deliveryFee: Double = 0.0,
    @SerializedName("scheduledDate") val scheduledDate: String? = null
)

data class DeliveryStatusUpdateRequest(
    @SerializedName("status") val status: String,
    @SerializedName("recipientName") val recipientName: String? = null,
    @SerializedName("notes") val notes: String? = null
)

data class QuickSaleRequest(
    @SerializedName("customerId") val customerId: String? = null,
    @SerializedName("warehouseId") val warehouseId: String,
    @SerializedName("items") val items: List<QuickSaleItemRequest>,
    @SerializedName("paidAmount") val paidAmount: Double,
    @SerializedName("paymentMethod") val paymentMethod: String = "CASH",
    @SerializedName("idempotencyKey") val idempotencyKey: String = UUID.randomUUID().toString()
)

data class QuickSaleItemRequest(
    @SerializedName("productId") val productId: String,
    @SerializedName("quantity") val quantity: Int,
    @SerializedName("unitPrice") val unitPrice: Double
)

// Delta Sync & Offline Models
data class SyncProductItem(
    @SerializedName("id") val id: String,
    @SerializedName("sku") val sku: String,
    @SerializedName("barcode") val barcode: String?,
    @SerializedName("nameAr") val nameAr: String,
    @SerializedName("nameFr") val nameFr: String?,
    @SerializedName("category") val category: String?,
    @SerializedName("salePrice") val salePrice: Double = 0.0,
    @SerializedName("costPrice") val costPrice: Double? = null,
    @SerializedName("isAppliance") val isAppliance: Boolean = false,
    @SerializedName("active") val active: Boolean = true
)

data class SyncStockItem(
    @SerializedName("productId") val productId: String,
    @SerializedName("warehouseId") val warehouseId: String,
    @SerializedName("quantity") val quantity: Double = 0.0,
    @SerializedName("reservedQuantity") val reservedQuantity: Double = 0.0
)

data class SyncCustomerItem(
    @SerializedName("id") val id: String,
    @SerializedName("name") val name: String,
    @SerializedName("phone") val phone: String?,
    @SerializedName("balance") val balance: Double = 0.0,
    @SerializedName("creditLimit") val creditLimit: Double = 0.0
)

data class SyncSaleItem(
    @SerializedName("id") val id: String,
    @SerializedName("invoiceNumber") val invoiceNumber: String,
    @SerializedName("customerId") val customerId: String?,
    @SerializedName("customerName") val customerName: String?,
    @SerializedName("totalAmount") val totalAmount: Double = 0.0,
    @SerializedName("paidAmount") val paidAmount: Double = 0.0,
    @SerializedName("paymentStatus") val paymentStatus: String = "UNPAID",
    @SerializedName("saleType") val saleType: String = "CASH",
    @SerializedName("createdAt") val createdAt: String?,
    @SerializedName("updatedAt") val updatedAt: String?
)

data class SyncInstallmentItem(
    @SerializedName("id") val id: String,
    @SerializedName("planId") val planId: String,
    @SerializedName("installmentNumber") val installmentNumber: Int = 1,
    @SerializedName("dueDate") val dueDate: String?,
    @SerializedName("amountDue") val amountDue: Double = 0.0,
    @SerializedName("amountPaid") val amountPaid: Double = 0.0,
    @SerializedName("status") val status: String = "PENDING",
    @SerializedName("updatedAt") val updatedAt: String?
)

data class SyncPaymentItem(
    @SerializedName("id") val id: String,
    @SerializedName("installmentId") val installmentId: String?,
    @SerializedName("amount") val amount: Double = 0.0,
    @SerializedName("paymentDate") val paymentDate: String?,
    @SerializedName("paymentMethod") val paymentMethod: String = "CASH",
    @SerializedName("updatedAt") val updatedAt: String?
)

data class SyncDeletionMarker(
    @SerializedName("entityType") val entityType: String,
    @SerializedName("entityId") val entityId: String,
    @SerializedName("deletedAt") val deletedAt: String?
)

data class SyncChangesResponse(
    @SerializedName("serverTime") val serverTime: String,
    @SerializedName("since") val since: String?,
    @SerializedName("hasMore") val hasMore: Boolean = false,
    @SerializedName("page") val page: Int = 0,
    @SerializedName("size") val size: Int = 100,
    @SerializedName("products") val products: List<SyncProductItem> = emptyList(),
    @SerializedName("stocks") val stocks: List<SyncStockItem> = emptyList(),
    @SerializedName("customers") val customers: List<SyncCustomerItem> = emptyList(),
    @SerializedName("sales") val sales: List<SyncSaleItem> = emptyList(),
    @SerializedName("installments") val installments: List<SyncInstallmentItem> = emptyList(),
    @SerializedName("payments") val payments: List<SyncPaymentItem> = emptyList(),
    @SerializedName("deletions") val deletions: List<SyncDeletionMarker> = emptyList()
)

// Offline Sale Push Structures
data class OfflineSaleItem(
    @SerializedName("productId") val productId: String,
    @SerializedName("serialNumber") val serialNumber: String? = null,
    @SerializedName("quantity") val quantity: Int = 1,
    @SerializedName("unitPrice") val unitPrice: Double,
    @SerializedName("discountAmount") val discountAmount: Double = 0.0
)

data class OfflinePaymentItem(
    @SerializedName("paymentMethod") val paymentMethod: String = "CASH",
    @SerializedName("amount") val amount: Double,
    @SerializedName("reference") val reference: String? = null
)

data class OfflineSale(
    @SerializedName("clientReferenceId") val clientReferenceId: String = UUID.randomUUID().toString(),
    @SerializedName("customerId") val customerId: String? = null,
    @SerializedName("warehouseId") val warehouseId: String? = null,
    @SerializedName("deliveryFee") val deliveryFee: Double = 0.0,
    @SerializedName("notes") val notes: String? = null,
    @SerializedName("items") val items: List<OfflineSaleItem> = emptyList(),
    @SerializedName("payments") val payments: List<OfflinePaymentItem> = emptyList(),
    @SerializedName("offlineCreatedAt") val offlineCreatedAt: String? = null
)

data class SyncPushRequest(
    @SerializedName("deviceId") val deviceId: String,
    @SerializedName("sales") val sales: List<OfflineSale>
)

data class SyncItemResult(
    @SerializedName("clientReferenceId") val clientReferenceId: String,
    @SerializedName("saleId") val saleId: String?,
    @SerializedName("invoiceNumber") val invoiceNumber: String?,
    @SerializedName("status") val status: String, // SUCCESS, ALREADY_SYNCED, FAILED
    @SerializedName("errorMessage") val errorMessage: String?
)

data class SyncPushResponse(
    @SerializedName("serverTime") val serverTime: String?,
    @SerializedName("syncedCount") val syncedCount: Int = 0,
    @SerializedName("failedCount") val failedCount: Int = 0,
    @SerializedName("results") val results: List<SyncItemResult> = emptyList()
)

// Legacy / Generic Sync Push Request (optional)
data class SyncItemDto(
    @SerializedName("id") val id: String,
    @SerializedName("entityType") val entityType: String,
    @SerializedName("entityId") val entityId: String,
    @SerializedName("clientOperation") val clientOperation: String,
    @SerializedName("payloadJson") val payloadJson: String,
    @SerializedName("clientTimestamp") val clientTimestamp: String
)

data class VersionResponse(
    @SerializedName("appVersion") val appVersion: String,
    @SerializedName("minMobileVersion") val minMobileVersion: String,
    @SerializedName("protocolVersion") val protocolVersion: Int,
    @SerializedName("serverTime") val serverTime: String,
    @SerializedName("hostName") val hostName: String?,
    @SerializedName("hostAddress") val hostAddress: String?,
    @SerializedName("environment") val environment: String?
)

data class PairDeviceRequest(
    @SerializedName("pairingCode") val pairingCode: String,
    @SerializedName("deviceId") val deviceId: String,
    @SerializedName("deviceName") val deviceName: String,
    @SerializedName("platform") val platform: String = "ANDROID",
    @SerializedName("model") val model: String? = null,
    @SerializedName("appVersion") val appVersion: String = "1.0.0",
    @SerializedName("deviceFingerprint") val deviceFingerprint: String? = null
)

data class DeviceResponse(
    @SerializedName("id") val id: String,
    @SerializedName("storeId") val storeId: String,
    @SerializedName("deviceId") val deviceId: String,
    @SerializedName("deviceName") val deviceName: String,
    @SerializedName("platform") val platform: String,
    @SerializedName("active") val active: Boolean,
    @SerializedName("revoked") val revoked: Boolean
)

data class UserInfoResponse(
    @SerializedName("id") val id: String,
    @SerializedName("username") val username: String,
    @SerializedName("fullName") val fullName: String?,
    @SerializedName("phone") val phone: String?,
    @SerializedName("storeId") val storeId: String,
    @SerializedName("storeName") val storeName: String?,
    @SerializedName("roles") val roles: Set<String> = emptySet(),
    @SerializedName("permissions") val permissions: Set<String> = emptySet(),
    @SerializedName("enabledModules") val enabledModules: Map<String, Boolean> = emptyMap()
)

data class CustomerDto(
    @SerializedName("id") val id: String,
    @SerializedName("name") val name: String,
    @SerializedName("phone") val phone: String?,
    @SerializedName("balance") val balance: Double = 0.0,
    @SerializedName("creditLimit") val creditLimit: Double = 0.0
)

data class ApprovalRequestDto(
    @SerializedName("id") val id: String,
    @SerializedName("storeId") val storeId: String,
    @SerializedName("requestType") val requestType: String,
    @SerializedName("status") val status: String,
    @SerializedName("requestedByName") val requestedByName: String?,
    @SerializedName("amount") val amount: Double?,
    @SerializedName("details") val details: String?,
    @SerializedName("rejectionReason") val rejectionReason: String?,
    @SerializedName("createdAt") val createdAt: String?
)

data class CreateApprovalDto(
    @SerializedName("requestType") val requestType: String,
    @SerializedName("amount") val amount: Double?,
    @SerializedName("details") val details: String?,
    @SerializedName("idempotencyKey") val idempotencyKey: String? = null
)

data class RejectApprovalDto(
    @SerializedName("reason") val reason: String?
)
