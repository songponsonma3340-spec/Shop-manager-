package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppLanguage
import com.example.domain.model.ModuleGroup
import com.example.domain.model.ModuleStatus
import com.example.domain.model.ShopModule
import com.example.ui.localization.AppStrings

@Composable
fun ShopModalDrawerSheet(
    activeModule: ShopModule,
    language: AppLanguage,
    strings: AppStrings,
    onSelectModule: (ShopModule) -> Unit
) {
    ModalDrawerSheet(
        drawerContainerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.widthIn(max = 310.dp)
    ) {
        ShopDrawerInnerContent(
            activeModule = activeModule,
            language = language,
            strings = strings,
            onSelectModule = onSelectModule
        )
    }
}

@Composable
fun ShopPermanentDrawerSheet(
    activeModule: ShopModule,
    language: AppLanguage,
    strings: AppStrings,
    onSelectModule: (ShopModule) -> Unit
) {
    PermanentDrawerSheet(
        drawerContainerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.widthIn(min = 260.dp, max = 285.dp)
    ) {
        ShopDrawerInnerContent(
            activeModule = activeModule,
            language = language,
            strings = strings,
            onSelectModule = onSelectModule
        )
    }
}

@Composable
private fun ShopDrawerInnerContent(
    activeModule: ShopModule,
    language: AppLanguage,
    strings: AppStrings,
    onSelectModule: (ShopModule) -> Unit
) {
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(vertical = 12.dp, horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = strings.appName,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = strings.appSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        Spacer(Modifier.height(4.dp))

        ModuleGroup.entries.forEach { group ->
            val modulesInGroup = ShopModule.entries.filter { it.group == group }
            Text(
                text = if (language == AppLanguage.TH) group.titleTh else group.titleEn,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
            modulesInGroup.forEach { module ->
                val selected = activeModule == module
                NavigationDrawerItem(
                    selected = selected,
                    onClick = { onSelectModule(module) },
                    icon = {
                        Icon(
                            imageVector = moduleIcon(module),
                            contentDescription = module.title(language),
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    label = {
                        Text(
                            text = module.title(language),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelLarge
                        )
                    },
                    colors = NavigationDrawerItemDefaults.colors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        unselectedContainerColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("drawer_module_${module.id}")
                )
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

fun moduleIcon(module: ShopModule): ImageVector = when (module) {
    ShopModule.DASHBOARD -> Icons.Default.Dashboard
    ShopModule.POS -> Icons.Default.PointOfSale
    ShopModule.ORDERS -> Icons.AutoMirrored.Filled.ReceiptLong
    ShopModule.PRODUCTS -> Icons.Default.ShoppingBag
    ShopModule.INVENTORY -> Icons.Default.Inventory2
    ShopModule.MENU_RECIPE -> Icons.Default.RestaurantMenu
    ShopModule.CUSTOMERS -> Icons.Default.Groups
    ShopModule.EMPLOYEES -> Icons.Default.Badge
    ShopModule.ATTENDANCE -> Icons.Default.Schedule
    ShopModule.LEAVE_MANAGEMENT -> Icons.Default.EventBusy
    ShopModule.PAYROLL -> Icons.Default.Payments
    ShopModule.EXPENSES -> Icons.Default.AccountBalanceWallet
    ShopModule.REPORTS -> Icons.Default.Assessment
    ShopModule.PERMISSIONS -> Icons.Default.AdminPanelSettings
    ShopModule.AUDIT_LOGS -> Icons.Default.HistoryEdu
    ShopModule.SETTINGS -> Icons.Default.Settings
}
