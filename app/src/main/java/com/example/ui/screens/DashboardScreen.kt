package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.ProfitHealth
import com.example.ui.components.LedgerCard
import com.example.ui.components.ProfitHealthBadge
import com.example.ui.components.SyncStatusPill
import com.example.ui.components.formatPercent
import com.example.ui.components.formatShortThb
import com.example.ui.components.formatThb
import com.example.ui.viewmodel.MenuCostUiState

@Composable
fun DashboardScreen(
    uiState: MenuCostUiState,
    onOpenMenuDetail: (String) -> Unit,
    onOpenNewMenuDialog: () -> Unit,
    onOpenNewIngredientDialog: () -> Unit,
    onOpenSyncOrAuth: () -> Unit,
    onDismissPriceImpact: () -> Unit,
    modifier: Modifier = Modifier
) {
    val attentionMenus = uiState.regularMenus.filter { menu ->
        val health = uiState.analysesByMenuId[menu.id]?.profitHealth
        health == ProfitHealth.LOSS || health == ProfitHealth.TIGHT
    }
    val topProfitableMenus = uiState.regularMenus
        .sortedByDescending { uiState.analysesByMenuId[it.id]?.dineInProfit ?: 0.0 }
        .take(3)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "MenuCost",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (uiState.session.isGuest) {
                            "เริ่มคำนวณได้ทันที • ${uiState.session.displayName}"
                        } else {
                            "บัญชี: ${uiState.session.email.ifBlank { uiState.session.displayName }}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                SyncStatusPill(
                    session = uiState.session,
                    syncStatus = uiState.overallSyncStatus,
                    pendingCount = uiState.pendingSyncCount,
                    onClick = onOpenSyncOrAuth
                )
            }
        }

        // Price Impact Alert Banner
        item {
            val impact = uiState.latestPriceImpact
            AnimatedVisibility(visible = impact != null) {
                if (impact != null) {
                    val isUp = impact.newPrice > impact.oldPrice
                    Surface(
                        color = if (isUp) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer,
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (isUp) Icons.Default.WarningAmber else Icons.Default.TrendingDown,
                                contentDescription = "แจ้งเตือนราคาเปลี่ยน",
                                tint = if (isUp) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "ราคา \"${impact.ingredientName}\" เปลี่ยนเป็น ${formatThb(impact.newPrice)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isUp) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = if (impact.affectedMenuNames.isEmpty()) {
                                        "บันทึกประวัติราคาแล้ว"
                                    } else {
                                        "กระทบ ${impact.affectedMenuNames.size} เมนู: ${impact.affectedMenuNames.joinToString(", ")}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isUp) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            IconButton(
                                onClick = onDismissPriceImpact,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "ปิดแจ้งเตือน")
                            }
                        }
                    }
                }
            }
        }

        // 2x2 Minimalist KPI Cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DashboardKpiCard(
                        title = "เมนูทั้งหมด",
                        value = "${uiState.regularMenus.size}",
                        subtitle = "+ ${uiState.subRecipes.size} สูตรย่อย",
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    DashboardKpiCard(
                        title = "Food Cost เฉลี่ย",
                        value = formatPercent(uiState.averageFoodCostPercent),
                        subtitle = "เป้า ≤ ${formatPercent(uiState.profile?.targetFoodCostPercent ?: 35.0)}",
                        accentColor = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DashboardKpiCard(
                        title = "เมนูกำไรดี",
                        value = "${uiState.healthyMenusCount}",
                        subtitle = "อยู่ในเป้า Food Cost",
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    DashboardKpiCard(
                        title = "เสี่ยงขาดทุน / ตึง",
                        value = "${uiState.attentionMenusCount}",
                        subtitle = if (uiState.attentionMenusCount > 0) "ควรปรับราคาขาย" else "ทุกเมนูปลอดภัย",
                        accentColor = if (uiState.attentionMenusCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Quick Actions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onOpenNewMenuDialog,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("dashboard_new_menu_button"),
                    shape = MaterialTheme.shapes.small
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("สร้างเมนูใหม่", maxLines = 1)
                }
                FilledTonalButton(
                    onClick = onOpenNewIngredientDialog,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("dashboard_new_ingredient_button"),
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    )
                ) {
                    Icon(Icons.Default.Inventory2, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("เพิ่มวัตถุดิบ", maxLines = 1)
                }
            }
        }

        // Attention Needed Section
        if (attentionMenus.isNotEmpty()) {
            item {
                Text(
                    text = "เมนูที่ควรตรวจสอบราคา",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
            items(attentionMenus, key = { "attn-${it.id}" }) { menu ->
                val analysis = uiState.analysesByMenuId[menu.id]
                if (analysis != null) {
                    LedgerCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenMenuDetail(menu.id) }
                            .testTag("attention_menu_card_${menu.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(menu.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    ProfitHealthBadge(health = analysis.profitHealth)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "ต้นทุน ${formatThb(analysis.totalCost)} • ขาย ${formatShortThb(analysis.sellingPrice)} (แนะนำ ${formatShortThb(analysis.recommendedDineInPrice)})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "เปิดรายละเอียดเมนู",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Top Profitable Menus
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("เมนูทำกำไรเด่น", style = MaterialTheme.typography.titleMedium)
                Icon(Icons.Default.TrendingUp, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
        }

        if (topProfitableMenus.isEmpty()) {
            item {
                LedgerCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.RestaurantMenu,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                        Text("ยังไม่มีเมนูในระบบ", style = MaterialTheme.typography.titleSmall)
                        Text("แตะ \"สร้างเมนูใหม่\" เพื่อเริ่มคำนวณต้นทุนอาหาร", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        } else {
            items(topProfitableMenus, key = { "top-${it.id}" }) { menu ->
                val analysis = uiState.analysesByMenuId[menu.id]
                if (analysis != null) {
                    LedgerCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenMenuDetail(menu.id) }
                            .testTag("top_menu_card_${menu.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(menu.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${menu.category} • Food Cost ${formatPercent(analysis.foodCostPercent)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "+${formatThb(analysis.dineInProfit)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "เดลิเวอรี +${formatThb(analysis.deliveryProfit)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Guest Mode Quick Link Callout
        if (uiState.session.isGuest) {
            item {
                LedgerCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("สำรองสูตรขึ้นคลาวด์ไม่ให้หาย", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "ข้อมูล Guest ทั้งหมดจะถูกผูกเข้าบัญชีอัตโนมัติเมื่อล็อกอิน",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = onOpenSyncOrAuth) {
                            Text("ผูกบัญชี")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardKpiCard(
    title: String,
    value: String,
    subtitle: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    LedgerCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.displaySmall,
                color = accentColor
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
