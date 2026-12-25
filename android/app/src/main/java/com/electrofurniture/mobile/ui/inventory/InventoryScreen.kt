package com.electrofurniture.mobile.ui.inventory

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.electrofurniture.mobile.data.api.ApiClient
import com.electrofurniture.mobile.data.api.SessionManager
import com.electrofurniture.mobile.data.db.AppDatabase
import com.electrofurniture.mobile.data.db.ProductEntity
import com.electrofurniture.mobile.data.db.SyncQueueEntity
import com.electrofurniture.mobile.data.model.StockAdjustRequest
import com.electrofurniture.mobile.data.repository.ProductRepository
import com.electrofurniture.mobile.ui.theme.*
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryScreen(
    initialSku: String? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sessionManager = remember { SessionManager(context) }
    val productRepo = remember { ProductRepository(context) }
    val db = remember { AppDatabase.getInstance(context) }

    var searchQuery by remember { mutableStateOf(initialSku ?: "") }
    val allProducts by productRepo.productsFlow.collectAsState(initial = emptyList())

    val filteredProducts = remember(allProducts, searchQuery) {
        if (searchQuery.isBlank()) allProducts
        else allProducts.filter {
            it.nameAr.contains(searchQuery, ignoreCase = true) ||
            (it.nameFr != null && it.nameFr.contains(searchQuery, ignoreCase = true)) ||
            it.sku.contains(searchQuery, ignoreCase = true) ||
            (it.barcode != null && it.barcode.contains(searchQuery, ignoreCase = true))
        }
    }

    var selectedProductForAdjustment by remember { mutableStateOf<ProductEntity?>(null) }
    var adjustmentWarehouseId by remember { mutableStateOf(sessionManager.defaultWarehouseId) }
    var quantityChangeText by remember { mutableStateOf("1") }
    var notes by remember { mutableStateOf("") }
    var movementType by remember { mutableStateOf("ADJUSTMENT") }

    var isSubmitting by remember { mutableStateOf(false) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "دليل المنتجات والمخزون",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "إجمالي الأصناف المتوفرة محلياً: ${allProducts.size}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Search bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("ابحث بالاسم، SKU أو الباركود...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotBlank()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Default.Close, contentDescription = "مسح")
                    }
                }
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        )

        Spacer(modifier = Modifier.height(14.dp))

        feedbackMessage?.let { msg ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isError) MaterialTheme.colorScheme.errorContainer else EmeraldGreen.copy(alpha = 0.2f)
                )
            ) {
                Text(
                    text = msg,
                    color = if (isError) MaterialTheme.colorScheme.onErrorContainer else EmeraldGreen,
                    modifier = Modifier.padding(12.dp),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        if (filteredProducts.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Inventory2,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(54.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (allProducts.isEmpty()) "لا توجد منتجات مسجلة. قم بالمزامنة مع الخادم أولاً." else "لم يتم العثور على منتجات مطابقة للبحث",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 14.sp
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredProducts, key = { it.id }) { product ->
                    ProductStockCard(
                        product = product,
                        onAdjustClick = {
                            selectedProductForAdjustment = product
                            quantityChangeText = "1"
                            notes = ""
                            movementType = "ADJUSTMENT"
                            feedbackMessage = null
                        }
                    )
                }
            }
        }
    }

    // Stock Adjustment Dialog
    selectedProductForAdjustment?.let { product ->
        AlertDialog(
            onDismissRequest = { if (!isSubmitting) selectedProductForAdjustment = null },
            title = {
                Text(
                    text = "جرد وتعديل مخزون: ${product.nameAr}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "الكمية المتوفرة حالياً: ${product.quantityAvailable} قطعة",
                        fontWeight = FontWeight.SemiBold,
                        color = if (product.quantityAvailable > 0) EmeraldGreen else CrimsonRed,
                        fontSize = 13.sp
                    )

                    OutlinedTextField(
                        value = adjustmentWarehouseId,
                        onValueChange = {
                            adjustmentWarehouseId = it
                            sessionManager.defaultWarehouseId = it
                        },
                        label = { Text("معرف المستودع") },
                        placeholder = { Text("مثال: main-warehouse") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = quantityChangeText,
                        onValueChange = { quantityChangeText = it },
                        label = { Text("الكمية (+ للإضافة، - للتسوية/التلف)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(text = "نوع الحركة:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = movementType == "ADJUSTMENT",
                            onClick = { movementType = "ADJUSTMENT" },
                            label = { Text("جرد", fontSize = 11.sp) }
                        )
                        FilterChip(
                            selected = movementType == "DAMAGE",
                            onClick = { movementType = "DAMAGE" },
                            label = { Text("تلف", fontSize = 11.sp) }
                        )
                        FilterChip(
                            selected = movementType == "RETURN_RESTOCK",
                            onClick = { movementType = "RETURN_RESTOCK" },
                            label = { Text("إرجاع", fontSize = 11.sp) }
                        )
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("ملاحظات") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val qty = quantityChangeText.toIntOrNull()
                        if (qty == null) return@Button

                        isSubmitting = true
                        scope.launch {
                            val request = StockAdjustRequest(
                                productId = product.id,
                                warehouseId = adjustmentWarehouseId.ifBlank { "main" },
                                quantityChange = qty,
                                movementType = movementType,
                                notes = notes.ifBlank { null }
                            )

                            // Optimistic local stock update in Room
                            db.productDao().updateStock(product.id, maxOf(0, product.quantityAvailable + qty))

                            try {
                                val api = ApiClient.getService(context)
                                val res = withContext(Dispatchers.IO) { api.adjustStock(request) }
                                if (res.isSuccessful) {
                                    feedbackMessage = "تم حفظ حركة المخزون بنجاح!"
                                    isError = false
                                } else {
                                    queueOfflineAdjustment(db, request)
                                    feedbackMessage = "تم حفظ التعديل محلياً وسيتم رفعه تلقائياً عند الاتصال."
                                    isError = false
                                }
                            } catch (_: Exception) {
                                queueOfflineAdjustment(db, request)
                                feedbackMessage = "وضع عدم الاتصال: تم تخزين حركة المخزون في طابور المزامنة."
                                isError = false
                            } finally {
                                isSubmitting = false
                                selectedProductForAdjustment = null
                            }
                        }
                    },
                    enabled = !isSubmitting && quantityChangeText.toIntOrNull() != null
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Text("تأكيد التعديل")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { selectedProductForAdjustment = null },
                    enabled = !isSubmitting
                ) {
                    Text("إلغاء")
                }
            }
        )
    }
}

@Composable
fun ProductStockCard(
    product: ProductEntity,
    onAdjustClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = product.nameAr,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    product.nameFr?.let { fr ->
                        Text(
                            text = fr,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (product.quantityAvailable > 0) EmeraldGreen.copy(alpha = 0.2f) else CrimsonRed.copy(alpha = 0.2f)
                ) {
                    Text(
                        text = "${product.quantityAvailable} متوفر",
                        color = if (product.quantityAvailable > 0) EmeraldGreen else CrimsonRed,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SKU: ${product.sku} ${if (!product.barcode.isNullOrBlank()) "| ${product.barcode}" else ""}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = "%,.2f د.ج".format(product.retailPrice),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    color = AmberGold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Button(
                onClick = onAdjustClick,
                colors = ButtonDefaults.buttonColors(containerColor = DarkSlate800),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(Icons.Default.Tune, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("جرد / تعديل الكمية", color = Color.White, fontSize = 12.sp)
            }
        }
    }
}

private suspend fun queueOfflineAdjustment(db: AppDatabase, request: StockAdjustRequest) {
    withContext(Dispatchers.IO) {
        db.syncQueueDao().insert(
            SyncQueueEntity(
                entityType = "STOCK_ADJUSTMENT",
                entityId = request.productId,
                clientOperation = "ADJUST_STOCK",
                payloadJson = Gson().toJson(request)
            )
        )
    }
}
