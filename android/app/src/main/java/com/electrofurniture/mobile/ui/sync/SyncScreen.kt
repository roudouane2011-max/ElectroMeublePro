package com.electrofurniture.mobile.ui.sync

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.electrofurniture.mobile.R
import com.electrofurniture.mobile.data.api.SessionManager
import com.electrofurniture.mobile.data.repository.SyncRepository
import com.electrofurniture.mobile.data.sync.SyncExecutionReport
import com.electrofurniture.mobile.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun SyncScreen() {
    val context = LocalContext.current
    val syncRepository = remember { SyncRepository(context) }
    val sessionManager = remember { SessionManager(context) }
    val scope = rememberCoroutineScope()

    val pendingCount by syncRepository.pendingCountFlow.collectAsState(initial = 0)
    var isSyncing by remember { mutableStateOf(false) }
    var syncReport by remember { mutableStateOf<SyncExecutionReport?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        syncRepository.scheduleBackgroundSync()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "محرك المزامنة غير المتصلة (Offline Sync Engine)",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (pendingCount == 0) Icons.Default.CloudDone else Icons.Default.CloudQueue,
                        contentDescription = null,
                        tint = if (pendingCount == 0) EmeraldGreen else AmberGold,
                        modifier = Modifier.size(38.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = if (pendingCount == 0) "جميع البيانات متزامنة بالكامل" else "توجد عمليات محلية بانتظار الرفع",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "طابور العمليات غير المرفوعة: $pendingCount",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                Text(
                    text = "آخر مزامنة ناجحة:",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = sessionManager.lastSyncTimestamp ?: "لم تتم المزامنة بعد",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ElectricBlueLight
                )

                Text(
                    text = "خادم الربط المحلي (LAN Server):",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = sessionManager.serverUrl,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = "بصمة الجهاز (Device UUID):",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = sessionManager.deviceId,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                syncReport?.let { report ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = DarkSlate800)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "تقرير المزامنة الأخير:",
                                fontWeight = FontWeight.Bold,
                                color = EmeraldGreen,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "• تم رفع $report.pushedCount عملية محلية إلى الخادم",
                                fontSize = 12.sp,
                                color = Color.White
                            )
                            Text(
                                text = "• تم تحديث $report.pulledProducts منتج و $report.pulledCustomers عميل",
                                fontSize = 12.sp,
                                color = Color.White
                            )
                            Text(
                                text = "• تم جلب $report.pulledSales مبيعات و $report.pulledInstallments أقساط",
                                fontSize = 12.sp,
                                color = Color.White
                            )
                            if (report.deletionsApplied > 0) {
                                Text(
                                    text = "• تم تطبيق $report.deletionsApplied حذف من الخادم",
                                    fontSize = 12.sp,
                                    color = AmberGold
                                )
                            }
                        }
                    }
                }

                errorMessage?.let { error ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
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

                Spacer(modifier = Modifier.height(6.dp))

                Button(
                    onClick = {
                        isSyncing = true
                        errorMessage = null
                        scope.launch {
                            val res = syncRepository.syncNow()
                            res.fold(
                                onSuccess = { report ->
                                    syncReport = report
                                },
                                onFailure = { ex ->
                                    errorMessage = "تعذر إتمام المزامنة مع الخادم: ${ex.message}"
                                }
                            )
                            isSyncing = false
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(12.dp),
                    enabled = !isSyncing
                ) {
                    if (isSyncing) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.Sync, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("مزامنة فورية الآن (Push & Pull)", fontSize = 15.sp)
                    }
                }
            }
        }
    }
}
