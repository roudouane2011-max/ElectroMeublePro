package com.electrofurniture.mobile.ui.login

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.electrofurniture.mobile.R
import com.electrofurniture.mobile.data.api.ApiClient
import com.electrofurniture.mobile.data.api.SessionManager
import com.electrofurniture.mobile.data.model.DeviceRegisterRequest
import com.electrofurniture.mobile.data.model.LoginRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun LoginScreen(
    onLoginSuccess: () -> Unit,
    onNavigateToPairing: () -> Unit
) {
    val context = LocalContext.current
    val sessionManager = remember { SessionManager(context) }
    val scope = rememberCoroutineScope()

    var serverUrl by remember { mutableStateOf(sessionManager.serverUrl) }
    var storeId by remember { mutableStateOf(sessionManager.storeId) }
    var username by remember { mutableStateOf("admin") }
    var password by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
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
                    imageVector = Icons.Default.Storefront,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(54.dp)
                )

                Text(
                    text = stringResource(R.string.login_title),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = sessionManager.storeName.ifBlank { stringResource(R.string.login_subtitle) },
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text(stringResource(R.string.username)) },
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(stringResource(R.string.password)) },
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                errorMessage?.let { error ->
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 13.sp
                    )
                }

                Button(
                    onClick = {
                        isLoading = true
                        errorMessage = null

                        scope.launch {
                            try {
                                val api = ApiClient.getService(context)
                                val response = withContext(Dispatchers.IO) {
                                    api.login(LoginRequest(storeId = storeId, username = username, password = password))
                                }
                                if (response.isSuccessful && response.body() != null) {
                                    val body = response.body()!!
                                    sessionManager.token = body.token
                                    sessionManager.username = body.username
                                    sessionManager.fullName = body.fullName

                                    // Fetch user info and permissions
                                    try {
                                        val meResponse = withContext(Dispatchers.IO) { api.getMe() }
                                        if (meResponse.isSuccessful && meResponse.body() != null) {
                                            val me = meResponse.body()!!
                                            sessionManager.roles = me.roles
                                            sessionManager.permissions = me.permissions
                                            sessionManager.fullName = me.fullName ?: body.fullName
                                            sessionManager.storeName = me.storeName ?: sessionManager.storeName
                                            sessionManager.enabledModules = me.enabledModules.filter { it.value }.keys
                                        } else {
                                            sessionManager.roles = body.roles.toSet()
                                            sessionManager.permissions = body.permissions.toSet()
                                        }
                                    } catch (_: Exception) {
                                        sessionManager.roles = body.roles.toSet()
                                        sessionManager.permissions = body.permissions.toSet()
                                    }

                                    // Register device
                                    try {
                                        withContext(Dispatchers.IO) {
                                            api.registerDevice(
                                                DeviceRegisterRequest(
                                                    deviceFingerprint = sessionManager.deviceId,
                                                    deviceName = "Android Mobile Companion"
                                                )
                                            )
                                        }
                                    } catch (_: Exception) {}

                                    isLoading = false
                                    onLoginSuccess()
                                } else {
                                    isLoading = false
                                    errorMessage = "خطأ في تسجيل الدخول (رمز: ${response.code()})"
                                }
                            } catch (e: Exception) {
                                isLoading = false
                                errorMessage = "تعذر الاتصال بالخادم: ${e.message}"
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(10.dp),
                    enabled = !isLoading && username.isNotBlank() && password.isNotBlank()
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(text = stringResource(R.string.btn_login), fontSize = 16.sp)
                    }
                }

                TextButton(
                    onClick = onNavigateToPairing,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("إعادة اقتران الجهاز عبر رمز QR", fontSize = 13.sp)
                }
            }
        }
    }
}
