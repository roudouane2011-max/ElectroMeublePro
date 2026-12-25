package com.electrofurniture.mobile.ui.sales

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import com.electrofurniture.mobile.data.api.SessionManager
import com.electrofurniture.mobile.data.db.CustomerEntity
import com.electrofurniture.mobile.data.model.QuickSaleItemRequest
import com.electrofurniture.mobile.data.model.QuickSaleRequest
import com.electrofurniture.mobile.data.repository.CustomerRepository
import com.electrofurniture.mobile.data.repository.ProductRepository
import com.electrofurniture.mobile.data.repository.SaleRepository
import com.electrofurniture.mobile.ui.theme.*
import kotlinx.coroutines.launch
import java.util.UUID

data class CartItemUi(
    val productId: String,
    val sku: String,
    val name: String,
    val price: Double,
    var quantity: Int,
    val isSerialized: Boolean = false,
    var serialNumber: String? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickSaleScreen(
    initialSku: String? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sessionManager = remember { SessionManager(context) }
    val productRepo = remember { ProductRepository(context) }
    val customerRepo = remember { CustomerRepository(context) }
    val saleRepo = remember { SaleRepository(context) }

    val cartItems = remember { mutableStateListOf<CartItemUi>() }
    var scanInput by remember { mutableStateOf(initialSku ?: "") }
    var isCheckingOut by remember { mutableStateOf(false) }

    // Customer Selection
    var selectedCustomer by remember { mutableStateOf<CustomerEntity?>(null) }
    var showCustomerPicker by remember { mutableStateOf(false) }
    var customerSearchQuery by remember { mutableStateOf("") }
    val allCustomers by customerRepo.customersFlow.collectAsState(initial = emptyList())

    val filteredCustomers = remember(allCustomers, customerSearchQuery) {
        if (customerSearchQuery.isBlank()) allCustomers
        else allCustomers.filter {
            it.name.contains(customerSearchQuery, ignoreCase = true) ||
            (it.phone != null && it.phone.contains(customerSearchQuery))
        }
    }

    // Payment options
    var paymentMethod by remember { mutableStateOf("CASH") }
    var paidAmountText by remember { mutableStateOf("") }
    var receiptResult by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val grandTotal = remember(cartItems.toList()) {
        cartItems.sumOf { it.price * it.quantity }
    }

    val paidAmount = paidAmountText.toDoubleOrNull() ?: grandTotal
    val remainingBalance = grandTotal - paidAmount

    // Add initial product if given
    LaunchedEffect(initialSku) {
        if (!initialSku.isNullOrBlank()) {
            val product = productRepo.findByBarcodeOrSku(initialSku)
            if (product != null) {
                cartItems.add(
                    CartItemUi(
                        productId = product.id,
                        sku = product.sku,
                        name = product.nameAr,
                        price = product.retailPrice,
                        quantity = 1,
                        isSerialized = product.isSerialized
                    )
                )
            }
        }
    }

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
                    text = "نقطة البيع السريعة (POS)",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "إنشاء فواتير نقدية وبالأجل مع دعم المزامنة دون اتصال",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Customer Selection Bar
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showCustomerPicker = true },
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (selectedCustomer != null) Icons.Default.Person else Icons.Default.PersonOutline,
                        contentDescription = null,
                        tint = if (selectedCustomer != null) ElectricBlue else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = selectedCustomer?.name ?: "زبون عابر (نقدي)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        selectedCustomer?.phone?.let { phone ->
                            Text(text = "الهاتف: $phone", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                Text(
                    text = if (selectedCustomer == null) "تغيير العميل" else "الرصيد: %,.0f د.ج".format(selectedCustomer!!.balance),
                    fontSize = 12.sp,
                    color = if (selectedCustomer != null && selectedCustomer!!.balance > 0) CrimsonRed else ElectricBlue,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Barcode / SKU Add Input
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = scanInput,
                onValueChange = { scanInput = it },
                placeholder = { Text("أدخل الباركود أو SKU لإضافته للسلة...") },
                leadingIcon = { Icon(Icons.Default.AddShoppingCart, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.width(8.dp))

            Button(
                onClick = {
                    if (scanInput.isNotBlank()) {
                        scope.launch {
                            val product = productRepo.findByBarcodeOrSku(scanInput.trim())
                            if (product != null) {
                                val existing = cartItems.find { it.productId == product.id }
                                if (existing != null) {
                                    val index = cartItems.indexOf(existing)
                                    cartItems[index] = existing.copy(quantity = existing.quantity + 1)
                                } else {
                                    cartItems.add(
                                        CartItemUi(
                                            productId = product.id,
                                            sku = product.sku,
                                            name = product.nameAr,
                                            price = product.retailPrice,
                                            quantity = 1,
                                            isSerialized = product.isSerialized
                                        )
                                    )
                                }
                                scanInput = ""
                                errorMessage = null
                            } else {
                                errorMessage = "المنتج غير موجود في قاعدة البيانات!"
                            }
                        }
                    }
                },
                modifier = Modifier.height(56.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("إضافة")
            }
        }

        errorMessage?.let { error ->
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = error, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Cart items list
        if (cartItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.ShoppingCartCheckout,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(54.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "السلة فارغة. ابحث عن منتج أو امسح الباركود للبدء.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(cartItems, key = { it.productId }) { item ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text("%,.2f د.ج".format(item.price), color = AmberGold, fontSize = 13.sp)
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = {
                                            if (item.quantity > 1) {
                                                val idx = cartItems.indexOf(item)
                                                cartItems[idx] = item.copy(quantity = item.quantity - 1)
                                            } else {
                                                cartItems.remove(item)
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Default.RemoveCircleOutline, contentDescription = "-")
                                    }

                                    Text(
                                        text = "${item.quantity}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        modifier = Modifier.padding(horizontal = 4.dp)
                                    )

                                    IconButton(
                                        onClick = {
                                            val idx = cartItems.indexOf(item)
                                            cartItems[idx] = item.copy(quantity = item.quantity + 1)
                                        }
                                    ) {
                                        Icon(Icons.Default.AddCircleOutline, contentDescription = "+")
                                    }
                                }
                            }

                            if (item.isSerialized) {
                                Spacer(modifier = Modifier.height(6.dp))
                                OutlinedTextField(
                                    value = item.serialNumber ?: "",
                                    onValueChange = { sn ->
                                        val idx = cartItems.indexOf(item)
                                        cartItems[idx] = item.copy(serialNumber = sn)
                                    },
                                    label = { Text("الرقم التسلسلي (Serial Number)", fontSize = 11.sp) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Payment Method & Summary Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Payment Method Chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = paymentMethod == "CASH",
                        onClick = { paymentMethod = "CASH" },
                        label = { Text("نقداً", fontSize = 12.sp) }
                    )
                    FilterChip(
                        selected = paymentMethod == "CARD",
                        onClick = { paymentMethod = "CARD" },
                        label = { Text("بطاقة", fontSize = 12.sp) }
                    )
                    FilterChip(
                        selected = paymentMethod == "CREDIT",
                        onClick = { paymentMethod = "CREDIT" },
                        label = { Text("أجل / دين", fontSize = 12.sp) }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("المجموع النهائي:", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text("%,.2f د.ج".format(grandTotal), fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = AmberGold)
                }

                if (paymentMethod == "CREDIT") {
                    OutlinedTextField(
                        value = paidAmountText,
                        onValueChange = { paidAmountText = it },
                        label = { Text("المبلغ المدفوع تسبيقاً (د.ج)") },
                        placeholder = { Text("0.0") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (remainingBalance > 0) {
                        Text(
                            text = "المبلغ المتبقي كدين على العميل: %,.2f د.ج".format(remainingBalance),
                            color = CrimsonRed,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Button(
                    onClick = {
                        if (cartItems.isEmpty()) return@Button
                        isCheckingOut = true
                        errorMessage = null

                        scope.launch {
                            val request = QuickSaleRequest(
                                customerId = selectedCustomer?.id,
                                warehouseId = sessionManager.defaultWarehouseId.ifBlank { "00000000-0000-0000-0000-000000000001" },
                                items = cartItems.map {
                                    QuickSaleItemRequest(
                                        productId = it.productId,
                                        quantity = it.quantity,
                                        unitPrice = it.price
                                    )
                                },
                                paidAmount = if (paymentMethod == "CREDIT") paidAmount else grandTotal,
                                paymentMethod = paymentMethod,
                                idempotencyKey = UUID.randomUUID().toString()
                            )

                            val res = saleRepo.recordSale(request)
                            res.fold(
                                onSuccess = { invoiceNumber ->
                                    receiptResult = invoiceNumber
                                    cartItems.clear()
                                    paidAmountText = ""
                                },
                                onFailure = { ex ->
                                    errorMessage = "فشل تسجيل الفاتورة: ${ex.message}"
                                }
                            )
                            isCheckingOut = false
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(10.dp),
                    enabled = !isCheckingOut && cartItems.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen)
                ) {
                    if (isCheckingOut) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.CheckCircle, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("تأكيد وإتمام الفاتورة", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    // Customer Picker Dialog
    if (showCustomerPicker) {
        AlertDialog(
            onDismissRequest = { showCustomerPicker = false },
            title = { Text("اختر العميل", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp)
                ) {
                    OutlinedTextField(
                        value = customerSearchQuery,
                        onValueChange = { customerSearchQuery = it },
                        placeholder = { Text("ابحث باسم العميل أو هاتفه...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedCustomer = null
                                        showCustomerPicker = false
                                    },
                                shape = RoundedCornerShape(8.dp),
                                color = if (selectedCustomer == null) ElectricBlue.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface
                            ) {
                                Text("زبون عابر (بدون حساب ائتماني)", modifier = Modifier.padding(12.dp), fontWeight = FontWeight.SemiBold)
                            }
                        }

                        items(filteredCustomers) { cust ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedCustomer = cust
                                        showCustomerPicker = false
                                    },
                                shape = RoundedCornerShape(8.dp),
                                color = if (selectedCustomer?.id == cust.id) ElectricBlue.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(cust.name, fontWeight = FontWeight.Bold)
                                        cust.phone?.let { Text(it, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                    }
                                    Text("%,.0f د.ج".format(cust.balance), color = if (cust.balance > 0) CrimsonRed else EmeraldGreen, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCustomerPicker = false }) {
                    Text("إغلاق")
                }
            }
        )
    }

    // Receipt Confirmation Dialog
    receiptResult?.let { invoiceNo ->
        AlertDialog(
            onDismissRequest = { receiptResult = null },
            icon = {
                Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = EmeraldGreen, modifier = Modifier.size(48.dp))
            },
            title = {
                Text("تمت الفاتورة بنجاح!", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("رقم الفاتورة: $invoiceNo", fontWeight = FontWeight.Bold, color = AmberGold)
                    Text("العميل: ${selectedCustomer?.name ?: "زبون عابر"}")
                    Text("طريقة الدفع: ${when(paymentMethod) { "CASH" -> "نقداً"; "CARD" -> "بطاقة"; else -> "أجل / دين" }}")
                    Text("المبلغ: %,.2f د.ج".format(grandTotal), fontWeight = FontWeight.Bold)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        receiptResult = null
                        selectedCustomer = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen)
                ) {
                    Text("فاتورة جديدة")
                }
            }
        )
    }
}
