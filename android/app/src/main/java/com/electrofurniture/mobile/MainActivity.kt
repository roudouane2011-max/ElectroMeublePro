package com.electrofurniture.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.electrofurniture.mobile.data.api.SessionManager
import com.electrofurniture.mobile.ui.approvals.ApprovalsScreen
import com.electrofurniture.mobile.ui.delivery.DeliveriesScreen
import com.electrofurniture.mobile.ui.inventory.InventoryScreen
import com.electrofurniture.mobile.ui.login.LoginScreen
import com.electrofurniture.mobile.ui.navigation.Screen
import com.electrofurniture.mobile.ui.navigation.getNavItemsForUser
import com.electrofurniture.mobile.ui.pairing.PairingScreen
import com.electrofurniture.mobile.ui.sales.QuickSaleScreen
import com.electrofurniture.mobile.ui.scanner.ScannerScreen
import com.electrofurniture.mobile.ui.sync.SyncScreen
import com.electrofurniture.mobile.ui.theme.ElectroFurnitureTheme
import com.electrofurniture.mobile.ui.theme.AmberGold

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ElectroFurnitureTheme(darkTheme = true) {
                MainAppHost()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppHost() {
    val context = LocalContext.current
    val sessionManager = remember { SessionManager(context) }
    val navController = rememberNavController()

    var isPaired by remember { mutableStateOf(sessionManager.isPaired) }
    var isLoggedIn by remember { mutableStateOf(sessionManager.isLoggedIn) }
    var isRePairing by remember { mutableStateOf(false) }
    var passingSkuToInventory by remember { mutableStateOf<String?>(null) }
    var passingSkuToSale by remember { mutableStateOf<String?>(null) }

    if (!isPaired || isRePairing) {
        PairingScreen(
            onPairingSuccess = {
                isPaired = true
                isRePairing = false
            }
        )
    } else if (!isLoggedIn) {
        LoginScreen(
            onLoginSuccess = {
                isLoggedIn = true
            },
            onNavigateToPairing = {
                isRePairing = true
            }
        )
    } else {
        val syncEngine = remember { com.electrofurniture.mobile.data.sync.SyncEngine(context) }
        LaunchedEffect(isLoggedIn) {
            syncEngine.schedulePeriodicBackgroundSync()
            syncEngine.triggerOneTimeSync()
        }

        val navItems = remember(sessionManager.roles, sessionManager.permissions, sessionManager.enabledModules) {
            getNavItemsForUser(sessionManager)
        }
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route ?: Screen.Scanner.route

        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Row {
                                Text(
                                    text = sessionManager.storeName.ifBlank { "إلكتروموبيليا برو" },
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (sessionManager.isOwner) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "(المالك)",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AmberGold
                                    )
                                }
                            }
                            sessionManager.fullName?.let {
                                Text(
                                    text = "المستخدم: $it",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                sessionManager.logout()
                                isLoggedIn = false
                            }
                        ) {
                            Icon(Icons.Default.Logout, contentDescription = "خروج")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            },
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp
                ) {
                    navItems.forEach { screen ->
                        NavigationBarItem(
                            icon = { screen.icon?.let { Icon(it, contentDescription = screen.title) } },
                            label = { Text(screen.title, fontSize = 11.sp) },
                            selected = currentRoute == screen.route,
                            onClick = {
                                if (currentRoute != screen.route) {
                                    navController.navigate(screen.route) {
                                        popUpTo(Screen.Scanner.route) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            }
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(modifier = Modifier.padding(innerPadding)) {
                NavHost(
                    navController = navController,
                    startDestination = Screen.Scanner.route
                ) {
                    composable(Screen.Scanner.route) {
                        ScannerScreen(
                            onNavigateToInventoryWithSku = { sku ->
                                passingSkuToInventory = sku
                                navController.navigate(Screen.Inventory.route)
                            },
                            onNavigateToSalesWithSku = { sku ->
                                passingSkuToSale = sku
                                navController.navigate(Screen.QuickSale.route)
                            }
                        )
                    }
                    composable(Screen.Inventory.route) {
                        InventoryScreen(initialSku = passingSkuToInventory)
                    }
                    composable(Screen.QuickSale.route) {
                        QuickSaleScreen(initialSku = passingSkuToSale)
                    }
                    composable(Screen.Deliveries.route) {
                        DeliveriesScreen()
                    }
                    composable(Screen.Approvals.route) {
                        ApprovalsScreen()
                    }
                    composable(Screen.Sync.route) {
                        SyncScreen()
                    }
                }
            }
        }
    }
}
