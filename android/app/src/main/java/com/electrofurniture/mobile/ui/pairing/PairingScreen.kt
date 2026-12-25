package com.electrofurniture.mobile.ui.pairing

import android.Manifest
import android.content.pm.PackageManager
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.electrofurniture.mobile.data.api.ApiClient
import com.electrofurniture.mobile.data.api.SessionManager
import com.electrofurniture.mobile.data.model.PairDeviceRequest
import com.electrofurniture.mobile.ui.theme.*
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.zxing.*
import com.google.zxing.common.HybridBinarizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.util.concurrent.Executors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PairingScreen(
    onPairingSuccess: () -> Unit
) {
    val context = LocalContext.current
    val sessionManager = remember { SessionManager(context) }
    val scope = rememberCoroutineScope()

    var serverUrl by remember { mutableStateOf(sessionManager.serverUrl) }
    var pairingCode by remember { mutableStateOf("") }
    var isManualMode by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }

    // Camera permission
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            hasCameraPermission = granted
        }
    )

    fun attemptPairing(targetUrl: String, code: String) {
        if (code.isBlank()) {
            errorMessage = "يرجى إدخال رمز الاقتران المكون من 6 أرقام"
            return
        }

        isLoading = true
        errorMessage = null
        successMessage = null

        val formattedUrl = if (targetUrl.endsWith("/")) targetUrl else "$targetUrl/"
        sessionManager.serverUrl = formattedUrl

        scope.launch {
            try {
                val api = ApiClient.getService(context)
                val response = withContext(Dispatchers.IO) {
                    api.pairDevice(
                        PairDeviceRequest(
                            pairingCode = code.trim(),
                            deviceId = sessionManager.deviceId,
                            deviceName = "Android Mobile Companion"
                        )
                    )
                }

                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    sessionManager.savePairing(
                        serverUrl = formattedUrl,
                        storeId = body.storeId,
                        storeName = "متجر إلكتروموبيليا"
                    )
                    successMessage = "تم الاقتران بنجاح! جاري الانتقال..."
                    isLoading = false
                    kotlinx.coroutines.delay(1000)
                    onPairingSuccess()
                } else {
                    isLoading = false
                    errorMessage = when (response.code()) {
                        400 -> "رمز الاقتران غير صالح أو منتهي الصلاحية"
                        404 -> "الخادم لم يتعرف على الرمز أو غير متاح"
                        else -> "فشل الاقتران (رمز الخطأ: ${response.code()})"
                    }
                }
            } catch (e: Exception) {
                isLoading = false
                errorMessage = "تعذر الاتصال بالخادم على $formattedUrl: ${e.localizedMessage}"
            }
        }
    }

    fun parseQrCode(qrContent: String) {
        try {
            // Check if JSON format
            if (qrContent.trim().startsWith("{")) {
                val json = Gson().fromJson(qrContent, JsonObject::class.java)
                val code = json.get("code")?.asString ?: json.get("pairingCode")?.asString ?: ""
                val host = json.get("host")?.asString
                val port = json.get("port")?.asInt ?: 8085
                val url = if (host != null) "http://$host:$port/" else serverUrl
                if (code.isNotBlank()) {
                    pairingCode = code
                    serverUrl = url
                    attemptPairing(url, code)
                    return
                }
            }
            // Check if format is URL with hash or query or plain code
            if (qrContent.contains("#")) {
                val parts = qrContent.split("#")
                serverUrl = parts[0]
                pairingCode = parts[1]
                attemptPairing(serverUrl, pairingCode)
            } else if (qrContent.length == 6 && qrContent.all { it.isDigit() }) {
                pairingCode = qrContent
                attemptPairing(serverUrl, qrContent)
            } else {
                errorMessage = "صيغة رمز QR غير معروفة: $qrContent"
            }
        } catch (e: Exception) {
            errorMessage = "خطأ في قراءة رمز QR: ${e.message}"
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.QrCodeScanner,
                    contentDescription = null,
                    tint = ElectricBlue,
                    modifier = Modifier.size(56.dp)
                )

                Text(
                    text = "اقتران التطبيق بالنظام",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = "امسح رمز QR المعروض على شاشة الحاسوب في المتجر أو أدخل الرمز يدوياً للربط عبر شبكة Wi-Fi المحلية.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 18.sp
                )

                // Toggle tabs: Camera Scanner vs Manual Code
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(DarkSlate800)
                        .padding(4.dp)
                ) {
                    Button(
                        onClick = { isManualMode = false },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (!isManualMode) ElectricBlue else Color.Transparent,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("مسح QR", fontSize = 13.sp)
                    }

                    Button(
                        onClick = { isManualMode = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isManualMode) ElectricBlue else Color.Transparent,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("إدخال يدوي", fontSize = 13.sp)
                    }
                }

                if (!isManualMode) {
                    // QR Scanner View
                    if (!hasCameraPermission) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Text(
                                text = "مطلوب إذن الكاميرا لمسح رمز QR",
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(onClick = { launcher.launch(Manifest.permission.CAMERA) }) {
                                Text("منح إذن الكاميرا")
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .border(2.dp, ElectricBlue, RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            CameraQrPreview(
                                onQrCodeScanned = { scanned ->
                                    if (!isLoading) {
                                        parseQrCode(scanned)
                                    }
                                }
                            )
                            // Aiming Target Box
                            Box(
                                modifier = Modifier
                                    .size(180.dp)
                                    .border(2.dp, AmberGold, RoundedCornerShape(12.dp))
                            )
                        }
                    }
                }

                // Connection Mode Selector (Wi-Fi vs USB)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !serverUrl.contains("127.0.0.1") && !serverUrl.contains("localhost"),
                        onClick = { serverUrl = "http://10.146.254.241:8085/" },
                        label = { Text("📶 واي فاي (Wi-Fi)") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = serverUrl.contains("127.0.0.1") || serverUrl.contains("localhost"),
                        onClick = { serverUrl = "http://127.0.0.1:8085/" },
                        label = { Text("🔌 كابل USB مباشر") },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Server Address Input (editable in both modes)
                OutlinedTextField(
                    value = serverUrl,
                    onValueChange = { serverUrl = it },
                    label = { Text("عنوان الخادم (Server URL)") },
                    placeholder = { Text("http://10.146.254.241:8085/ أو http://127.0.0.1:8085/") },
                    leadingIcon = { Icon(Icons.Default.Dns, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                if (isManualMode) {
                    OutlinedTextField(
                        value = pairingCode,
                        onValueChange = { if (it.length <= 10) pairingCode = it.trim() },
                        label = { Text("رمز الاقتران (كود الأرقام أو الحروف)") },
                        placeholder = { Text("مثال: 123456 أو EMP2026") },
                        leadingIcon = { Icon(Icons.Default.Pin, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Button(
                        onClick = { attemptPairing(serverUrl, pairingCode) },
                        enabled = !isLoading && pairingCode.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                color = Color.White,
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("تأكيد الاقتران والربط", fontSize = 16.sp, fontWeight = FontWeight.Bold)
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

                successMessage?.let { success ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = EmeraldGreen.copy(alpha = 0.2f))
                    ) {
                        Text(
                            text = success,
                            color = EmeraldGreen,
                            modifier = Modifier.padding(12.dp),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CameraQrPreview(
    onQrCodeScanned: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            val previewView = PreviewView(ctx)
            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)

            cameraProviderFuture.addListener({
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }

                val imageAnalysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()

                imageAnalysis.setAnalyzer(cameraExecutor) { imageProxy ->
                    val buffer = imageProxy.planes[0].buffer
                    val data = toByteArray(buffer)
                    val width = imageProxy.width
                    val height = imageProxy.height

                    val source = PlanarYUVLuminanceSource(
                        data, width, height, 0, 0, width, height, false
                    )
                    val bitmap = BinaryBitmap(HybridBinarizer(source))
                    val reader = MultiFormatReader()

                    try {
                        val result = reader.decode(bitmap)
                        result?.text?.let { text ->
                            ContextCompat.getMainExecutor(ctx).execute {
                                onQrCodeScanned(text)
                            }
                        }
                    } catch (_: NotFoundException) {
                        // QR not detected in current frame
                    } catch (e: Exception) {
                        Log.e("QrAnalyzer", "Error analyzing frame", e)
                    } finally {
                        imageProxy.close()
                    }
                }

                try {
                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        imageAnalysis
                    )
                } catch (exc: Exception) {
                    Log.e("CameraPreview", "Use case binding failed", exc)
                }
            }, ContextCompat.getMainExecutor(ctx))

            previewView
        }
    )
}

private fun toByteArray(buffer: ByteBuffer): ByteArray {
    buffer.rewind()
    val data = ByteArray(buffer.remaining())
    buffer.get(data)
    return data
}
