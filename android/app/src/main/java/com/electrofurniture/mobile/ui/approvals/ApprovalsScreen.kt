package com.electrofurniture.mobile.ui.approvals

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
import com.electrofurniture.mobile.data.db.AppDatabase
import com.electrofurniture.mobile.data.model.ApprovalRequestDto
import com.electrofurniture.mobile.data.model.RejectApprovalDto
import com.electrofurniture.mobile.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApprovalsScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val db = remember { AppDatabase.getInstance(context) }

    // Offline & Live KPI metrics
    val totalSales by db.saleDao().getTotalSales().collectAsState(initial = 0.0)
    val totalCollected by db.saleDao().getTotalCollected().collectAsState(initial = 0.0)
    val pendingDeliveries by db.deliveryDao().getPendingDeliveriesCount().collectAsState(initial = 0)
    val pendingInstallments by db.installmentDao().getPendingInstallmentsCount().collectAsState(initial = 0)

    var approvals by remember { mutableStateOf<List<ApprovalRequestDto>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var selectedFilter by remember { mutableStateOf<String?>("PENDING") }
    var actionInProgressId by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun loadApprovals() {
        isLoading = true
        errorMessage = null
        scope.launch {
            try {
                val api = ApiClient.getService(context)
                val response = withContext(Dispatchers.IO) {
                    api.getApprovals(status = selectedFilter)
                }
                if (response.isSuccessful && response.body() != null) {
                    approvals = response.body()!!
                } else {
                    errorMessage = "فشل تحميل طلبات الموافقة (${response.code()})"
                }
            } catch (e: Exception) {
                errorMessage = "تعذر الاتصال بالخادم: ${e.message}"
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(selectedFilter) {
        loadApprovals()
    }

    fun handleApprove(id: String) {
        actionInProgressId = id
        scope.launch {
            try {
                val api = ApiClient.getService(context)
                val response = withContext(Dispatchers.IO) { api.approveRequest(id) }
                if (response.isSuccessful) {
                    loadApprovals()
                } else {
                    errorMessage = "فشل الموافقة على الطلب"
                }
            } catch (e: Exception) {
                errorMessage = e.message
            } finally {
                actionInProgressId = null
            }
        }
    }

    fun handleReject(id: String) {
        actionInProgressId = id
        scope.launch {
            try {
                val api = ApiClient.getService(context)
                val response = withContext(Dispatchers.IO) {
                    api.rejectRequest(id, RejectApprovalDto("مرفوض من الهاتف المحمول"))
                }
                if (response.isSuccessful) {
                    loadApprovals()
                } else {
                    errorMessage = "فشل رفض الطلب"
                }
            } catch (e: Exception) {
                errorMessage = e.message
            } finally {
                actionInProgressId = null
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
                    text = "لوحة تحكم المالك والموافقات",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "مؤشرات الأداء اللحظية والموافقة على الخصومات والائتمان",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(onClick = { loadApprovals() }) {
                Icon(Icons.Default.Refresh, contentDescription = "تحديث", tint = ElectricBlue)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Executive KPI Cards Grid (2x2)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            KpiCard(
                title = "إجمالي المبيعات",
                value = "%,.0f د.ج".format(totalSales),
                icon = Icons.Default.MonetizationOn,
                iconTint = AmberGold,
                modifier = Modifier.weight(1f)
            )
            KpiCard(
                title = "النقد المحصل",
                value = "%,.0f د.ج".format(totalCollected),
                icon = Icons.Default.AccountBalanceWallet,
                iconTint = EmeraldGreen,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            KpiCard(
                title = "توصيلات قيد التنفيذ",
                value = "$pendingDeliveries طلب",
                icon = Icons.Default.LocalShipping,
                iconTint = ElectricBlue,
                modifier = Modifier.weight(1f)
            )
            KpiCard(
                title = "أقساط مستحقة",
                value = "$pendingInstallments قسط",
                icon = Icons.Default.Schedule,
                iconTint = CrimsonRed,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Filter chips: PENDING, APPROVED, REJECTED, ALL
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedFilter == "PENDING",
                onClick = { selectedFilter = "PENDING" },
                label = { Text("المعلقة (${approvals.count { it.status == "PENDING" }})") }
            )
            FilterChip(
                selected = selectedFilter == "APPROVED",
                onClick = { selectedFilter = "APPROVED" },
                label = { Text("المقبولة") }
            )
            FilterChip(
                selected = selectedFilter == "REJECTED",
                onClick = { selectedFilter = "REJECTED" },
                label = { Text("المرفوضة") }
            )
            FilterChip(
                selected = selectedFilter == null,
                onClick = { selectedFilter = null },
                label = { Text("الكل") }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        errorMessage?.let { error ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
            ) {
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(12.dp),
                    fontSize = 13.sp
                )
            }
        }

        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = ElectricBlue)
            }
        } else if (approvals.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.CheckCircleOutline,
                        contentDescription = null,
                        tint = EmeraldGreen,
                        modifier = Modifier.size(54.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "لا توجد طلبات موافقة في هذه القائمة",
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
                items(approvals, key = { it.id }) { item ->
                    ApprovalCard(
                        item = item,
                        isBusy = actionInProgressId == item.id,
                        onApprove = { handleApprove(item.id) },
                        onReject = { handleReject(item.id) }
                    )
                }
            }
        }
    }
}

@Composable
fun KpiCard(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSlate800)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = value,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
fun ApprovalCard(
    item: ApprovalRequestDto,
    isBusy: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when (item.requestType) {
                        "DISCOUNT_OVERRIDE" -> "طلب تجاوز نسبة الخصم"
                        "CREDIT_LIMIT_OVERRIDE" -> "طلب تجاوز سقف الائتمان"
                        "PRICE_OVERRIDE" -> "طلب تعديل سعر بيع"
                        "RETURN_REFUND" -> "طلب إرجاع بمبلغ نقدي"
                        else -> item.requestType
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = when (item.status) {
                        "APPROVED" -> EmeraldGreen.copy(alpha = 0.2f)
                        "REJECTED" -> CrimsonRed.copy(alpha = 0.2f)
                        else -> AmberGold.copy(alpha = 0.2f)
                    }
                ) {
                    Text(
                        text = when (item.status) {
                            "APPROVED" -> "مقبول"
                            "REJECTED" -> "مرفوض"
                            else -> "معلق"
                        },
                        color = when (item.status) {
                            "APPROVED" -> EmeraldGreen
                            "REJECTED" -> CrimsonRed
                            else -> AmberGold
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            item.requestedByName?.let { name ->
                Text(
                    text = "مقدم الطلب: $name",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            item.amount?.let { amt ->
                Text(
                    text = "المبلغ المطلوب: %,.2f د.ج".format(amt),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AmberGold
                )
            }

            item.details?.let { details ->
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = details,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (item.status == "PENDING") {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onApprove,
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("موافقة")
                    }

                    Button(
                        onClick = onReject,
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("رفض")
                    }
                }
            }
        }
    }
}
