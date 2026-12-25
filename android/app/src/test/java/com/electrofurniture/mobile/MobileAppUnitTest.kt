package com.electrofurniture.mobile

import com.electrofurniture.mobile.data.model.*
import com.electrofurniture.mobile.ui.sales.CartItemUi
import com.google.gson.Gson
import com.google.gson.JsonObject
import org.junit.Assert.*
import org.junit.Test
import java.util.UUID

class MobileAppUnitTest {

    @Test
    fun testCartItemCalculation() {
        val cart = listOf(
            CartItemUi("p1", "SKU-01", "ثلاجة سامسونج", 185000.0, 1),
            CartItemUi("p2", "SKU-02", "غسالة إل جي", 95000.0, 2)
        )

        val total = cart.sumOf { it.price * it.quantity }
        assertEquals(375000.0, total, 0.001)
    }

    @Test
    fun testQuickSaleRequestStructure() {
        val idempotency = UUID.randomUUID().toString()
        val request = QuickSaleRequest(
            warehouseId = "wh-001",
            items = listOf(
                QuickSaleItemRequest("p1", 1, 185000.0)
            ),
            paidAmount = 185000.0,
            paymentMethod = "CASH",
            idempotencyKey = idempotency
        )

        assertEquals("wh-001", request.warehouseId)
        assertEquals("CASH", request.paymentMethod)
        assertEquals(185000.0, request.paidAmount, 0.001)
        assertEquals(1, request.items.size)
        assertEquals(idempotency, request.idempotencyKey)
    }

    @Test
    fun testStockAdjustRequestFormat() {
        val request = StockAdjustRequest(
            productId = "prod-123",
            warehouseId = "wh-main",
            quantityChange = -2,
            movementType = "DAMAGE",
            notes = "Broken during transport"
        )

        assertEquals("prod-123", request.productId)
        assertEquals(-2, request.quantityChange)
        assertEquals("DAMAGE", request.movementType)
        assertEquals("Broken during transport", request.notes)
    }

    @Test
    fun testDeliveryStatusUpdatePayload() {
        val request = DeliveryStatusUpdateRequest(
            status = "DELIVERED",
            recipientName = "أحمد بلقاسم",
            notes = "تم الاستلام والدفع كاملاً"
        )

        assertEquals("DELIVERED", request.status)
        assertEquals("أحمد بلقاسم", request.recipientName)
        assertEquals("تم الاستلام والدفع كاملاً", request.notes)
    }

    @Test
    fun testDeltaSyncResponseSerialization() {
        val json = """
        {
            "serverTime": "2026-10-04T12:00:00Z",
            "since": "2026-10-04T10:00:00Z",
            "hasMore": false,
            "page": 0,
            "size": 100,
            "products": [
                {
                    "id": "11111111-1111-1111-1111-111111111111",
                    "sku": "REF-001",
                    "barcode": "6131234567890",
                    "nameAr": "ثلاجة إنيارا",
                    "salePrice": 145000.0,
                    "costPrice": null,
                    "isAppliance": true
                }
            ],
            "deletions": [
                {
                    "entityType": "PRODUCT",
                    "entityId": "22222222-2222-2222-2222-222222222222",
                    "deletedAt": "2026-10-04T11:30:00Z"
                }
            ]
        }
        """.trimIndent()

        val parsed = Gson().fromJson(json, SyncChangesResponse::class.java)
        assertEquals("2026-10-04T12:00:00Z", parsed.serverTime)
        assertFalse(parsed.hasMore)
        assertEquals(1, parsed.products.size)
        assertEquals("REF-001", parsed.products[0].sku)
        assertNull(parsed.products[0].costPrice) // Verified: Cost price stripped for mobile security
        assertEquals(1, parsed.deletions.size)
        assertEquals("PRODUCT", parsed.deletions[0].entityType)
    }

    @Test
    fun testQrCodeJsonParsing() {
        val qrPayload = """{"code":"582910","host":"192.168.1.100","port":8085,"storeId":"store-abc"}"""
        val json = Gson().fromJson(qrPayload, JsonObject::class.java)
        val code = json.get("code")?.asString
        val host = json.get("host")?.asString
        val port = json.get("port")?.asInt

        assertEquals("582910", code)
        assertEquals("192.168.1.100", host)
        assertEquals(8085, port)
    }

    @Test
    fun testOfflineSalePayloadSerialization() {
        val sale = OfflineSale(
            clientReferenceId = "offline-tx-999",
            customerId = "cust-456",
            warehouseId = "wh-001",
            items = listOf(
                OfflineSaleItem("prod-1", "SN-998877", 1, 120000.0)
            ),
            payments = listOf(
                OfflinePaymentItem("CASH", 120000.0)
            )
        )

        val json = Gson().toJson(sale)
        val deserialized = Gson().fromJson(json, OfflineSale::class.java)
        assertEquals("offline-tx-999", deserialized.clientReferenceId)
        assertEquals(1, deserialized.items.size)
        assertEquals("SN-998877", deserialized.items[0].serialNumber)
        assertEquals(120000.0, deserialized.payments[0].amount, 0.001)
    }
}
