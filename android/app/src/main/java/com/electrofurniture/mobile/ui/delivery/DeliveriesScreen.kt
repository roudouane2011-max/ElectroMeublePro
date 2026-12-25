package com.electrofurniture.mobile.ui.delivery

import android.content.Intent
import android.net.Uri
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.electrofurniture.mobile.data.db.DeliveryEntity
import com.electrofurniture.mobile.data.repository.DeliveryRepository
import com.electrofurniture.mobile.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeliveriesScreen() {
    val context = LocalContext.current
    val repository = remember { DeliveryRepository(context) }
    val scope = rememberCoroutineScope()

    val deliveries by repository.deliveriesFlow.collectAsState(initial = emptyList())
    var selectedStatusFilter by remember { mutableStateOf("ALL") }
    var isRefreshing by remember { mutableStateOf(false) }

    // Dialog state for confirming delivery
    var activeDeliveryForStatusUpdate by remember { mutableStateOf<DeliveryEntity?>(null) }
    var targetStatus by remember { mutableStateOf("DELIVERED") }
    var recipientName by remember { mutableStateOf("") }
    var deliveryNotes by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        repository.refreshDeliveries()
    }

    val filteredDeliveries = remember(deliveries, selectedStatusFilter) {
        if (selectedStatusFilter == "ALL") deliveries
        else deliveries.filter { it.status == selectedStatusFilter }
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
            Text(
                text = "إدارة التوصيل والطلبيات",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )

            IconButton(
                onClick = {
                    scope.launch {
                        isRefreshing = true
                        repository.refreshDeliveries()
                        isRefreshing = false
                    }
                }
            ) {
                if (isRefreshing) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Default.Refresh, contentDescription = "تحديث")
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Status Filter Chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = (selectedStatusFilter == "ALL"),
                onClick = { selectedStatusFilter = "ALL" },
                label = { Text("الكل (${deliveries.size})") }
            )
            FilterChip(
                selected = (selectedStatusFilter == "SCHEDULED"),
                onClick = { selectedStatusFilter = "SCHEDULED" },
                label = { Text("مجدولة") }
            )
            FilterChip(
                selected = (selectedStatusFilter == "IN_TRANSIT"),
                onClick = { selectedStatusFilter = "IN_TRANSIT" },
                label = { Text("في الطريق") }
            )
            FilterChip(
                selected = (selectedStatusFilter == "DELIVERED"),
                onClick = { selectedStatusFilter = "DELIVERED" },
                label = { Text("تم التسليم") }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (filteredDeliveries.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "لا توجد مهام توصيل حالية في هذه الفئة",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredDeliveries, key = { it.id }) { delivery ->
                    DeliveryCard(
                        delivery = delivery,
                        onCallClick = { phone ->
                            if (!phone.isNullOrBlank()) {
                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
                                context.startActivity(intent)
                            }
                        },
                        onUpdateStatusClick = { status ->
                            activeDeliveryForStatusUpdate = delivery
                            targetStatus = status
                            recipientName = delivery.customerName ?: ""
                        }
                    )
                }
            }
        }
    }

    // Status Update Dialog
    activeDeliveryForStatusUpdate?.let { delivery ->
        AlertDialog(
            onDismissRequest = { activeDeliveryForStatusUpdate = null },
            title = {
                Text(
                    text = if (targetStatus == "DELIVERED") "تأكيد تسليم الطلبية" else "تحديث حالة التوصيل"
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("رقم التوصيل: ${delivery.deliveryNumber}", fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = recipientName,
                        onValueChange = { recipientName = it },
                        label = { Text("اسم الشخص المستلم") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = deliveryNotes,
                        onValueChange = { deliveryNotes = it },
                        label = { Text("ملاحظات السائق") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            repository.updateStatus(
                                id = delivery.id,
                                newStatus = targetStatus,
                                recipient = recipientName.ifBlank { null },
                                notes = deliveryNotes.ifBlank { null }
                            )
                            activeDeliveryForStatusUpdate = null
                        }
                    }
                ) {
                    Text("حفظ التحديث")
                }
            },
            dismissButton = {
                TextButton(onClick = { activeDeliveryForStatusUpdate = null }) {
                    Text("إلغاء")
                }
            }
        )
    }
}

@Composable
fun DeliveryCard(
    delivery: DeliveryEntity,
    onCallClick: (String?) -> Unit,
    onUpdateStatusClick: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = delivery.deliveryNumber,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                val (badgeColor, statusLabel) = when (delivery.status) {
                    "DELIVERED" -> Pair(EmeraldGreen, "تم التسليم")
                    "IN_TRANSIT" -> Pair(ElectricBlue, "في الطريق")
                    "FAILED" -> Pair(CrimsonRed, "تعذر التسليم")
                    else -> Pair(AmberGold, "مجدولة")
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = badgeColor.copy(alpha = 0.2f)
                ) {
                    Text(
                        text = statusLabel,
                        color = badgeColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = "العميل: ${delivery.customerName ?: "عميل مجهول"}",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = delivery.deliveryAddress,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!delivery.customerPhone.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = { onCallClick(delivery.customerPhone) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("اتصال", fontSize = 13.sp)
                    }
                }

                if (delivery.status != "DELIVERED") {
                    if (delivery.status == "SCHEDULED") {
                        Button(
                            onClick = { onUpdateStatusClick("IN_TRANSIT") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
                        ) {
                            Text("بدء الرحلة", fontSize = 13.sp)
                        }
                    } else if (delivery.status == "IN_TRANSIT") {
                        Button(
                            onClick = { onUpdateStatusClick("DELIVERED") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen)
                        ) {
                            Text("تم التسليم", fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}
