package com.electrofurniture.mobile.data.api

import com.electrofurniture.mobile.data.model.*
import retrofit2.Response
import retrofit2.http.*

interface ApiService {

    // Version & Handshake
    @GET("api/v1/version")
    suspend fun getVersion(): Response<VersionResponse>

    // Device Pairing
    @POST("api/v1/devices/pair")
    suspend fun pairDevice(@Body request: PairDeviceRequest): Response<DeviceResponse>

    // Authentication & Profile
    @POST("api/v1/auth/login")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>

    @GET("api/v1/auth/me")
    suspend fun getMe(): Response<UserInfoResponse>

    @POST("api/v1/devices/register")
    suspend fun registerDevice(@Body request: DeviceRegisterRequest): Response<DeviceRegisterResponse>

    // Catalog & Stock
    @GET("api/v1/products")
    suspend fun getProducts(
        @Query("search") search: String? = null,
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 50
    ): Response<Map<String, Any>>

    @GET("api/v1/products/barcode/{barcode}")
    suspend fun getProductByBarcode(@Path("barcode") barcode: String): Response<ProductDto>

    @POST("api/v1/stock/adjust")
    suspend fun adjustStock(@Body request: StockAdjustRequest): Response<Map<String, Any>>

    // Deliveries
    @GET("api/v1/deliveries")
    suspend fun getDeliveries(
        @Query("status") status: String? = null,
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 50
    ): Response<List<DeliveryDto>>

    @PATCH("api/v1/deliveries/{id}/status")
    suspend fun updateDeliveryStatus(
        @Path("id") id: String,
        @Body request: DeliveryStatusUpdateRequest
    ): Response<DeliveryDto>

    // Sales POS
    @POST("api/v1/sales")
    suspend fun createSale(
        @Header("X-Idempotency-Key") idempotencyKey: String,
        @Body request: QuickSaleRequest
    ): Response<Map<String, Any>>

    // Approvals
    @GET("api/v1/approvals")
    suspend fun getApprovals(
        @Query("status") status: String? = null
    ): Response<List<ApprovalRequestDto>>

    @POST("api/v1/approvals")
    suspend fun createApproval(
        @Body request: CreateApprovalDto
    ): Response<ApprovalRequestDto>

    @POST("api/v1/approvals/{id}/approve")
    suspend fun approveRequest(
        @Path("id") id: String
    ): Response<ApprovalRequestDto>

    @POST("api/v1/approvals/{id}/reject")
    suspend fun rejectRequest(
        @Path("id") id: String,
        @Body request: RejectApprovalDto? = null
    ): Response<ApprovalRequestDto>

    // Incremental Sync
    @GET("api/v1/sync/changes")
    suspend fun getSyncChanges(
        @Query("since") since: String? = null,
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 100
    ): Response<SyncChangesResponse>

    // Two-way Offline Sync (Legacy / Batch Push & Pull)
    @POST("api/v1/sync/push")
    suspend fun pushSyncRecords(@Body request: SyncPushRequest): Response<SyncPushResponse>

    @GET("api/v1/sync/pull")
    suspend fun pullSyncRecords(
        @Query("since") since: String,
        @Query("deviceId") deviceId: String
    ): Response<Map<String, Any>>
}
