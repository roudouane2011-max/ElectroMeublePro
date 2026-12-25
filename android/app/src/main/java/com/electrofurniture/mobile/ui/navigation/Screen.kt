package com.electrofurniture.mobile.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector
import com.electrofurniture.mobile.data.api.SessionManager

sealed class Screen(
    val route: String,
    val title: String,
    val icon: ImageVector? = null,
    val requiredPermission: String? = null,
    val requiredModule: String? = null
) {
    object Pairing : Screen("pairing", "الاقتران")
    object Login : Screen("login", "الدخول")
    object Scanner : Screen("scanner", "الماسح", Icons.Default.QrCodeScanner)
    object Inventory : Screen("inventory", "المخزون", Icons.Default.Inventory2, requiredModule = "inventory")
    object QuickSale : Screen("quicksale", "البيع", Icons.Default.ShoppingCart, requiredModule = "pos")
    object Deliveries : Screen("deliveries", "التوصيل", Icons.Default.LocalShipping, requiredModule = "deliveries")
    object Approvals : Screen("approvals", "الموافقات", Icons.Default.VerifiedUser, requiredPermission = "APPROVE_DISCOUNTS")
    object Sync : Screen("sync", "المزامنة", Icons.Default.Sync)
}

fun getNavItemsForUser(sessionManager: SessionManager): List<Screen> {
    val items = mutableListOf<Screen>()
    // Scanner is always available for quick lookups
    items.add(Screen.Scanner)

    // Inventory & Catalog
    if (sessionManager.isOwner || sessionManager.isModuleEnabled("inventory") || sessionManager.hasPermission("PRODUCTS_READ")) {
        items.add(Screen.Inventory)
    }

    // Quick POS Sale
    if (sessionManager.isOwner || sessionManager.isModuleEnabled("pos") || sessionManager.hasPermission("SALES_CREATE")) {
        items.add(Screen.QuickSale)
    }

    // Deliveries
    if (sessionManager.isOwner || sessionManager.isModuleEnabled("deliveries") || sessionManager.hasPermission("DELIVERIES_READ")) {
        items.add(Screen.Deliveries)
    }

    // Approvals (Owner, Managers, or users with APPROVE_DISCOUNTS permission)
    if (sessionManager.isOwner || sessionManager.hasPermission("APPROVE_DISCOUNTS") || sessionManager.hasPermission("MANAGE_USERS")) {
        items.add(Screen.Approvals)
    }

    // Offline Sync Monitor
    items.add(Screen.Sync)

    return items
}
