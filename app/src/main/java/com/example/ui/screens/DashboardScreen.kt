package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.engine.DashboardMetrics
import com.example.ui.components.DashboardKpiCard
import com.example.ui.components.LedgerCard
import com.example.ui.components.LowStockCard
import com.example.ui.components.ProfitHealthBadge
import com.example.ui.components.SalesComparisonCard
import com.example.ui.components.SummaryMetricColumn
import com.example.ui.components.TopProfitableMenusCard
import com.example.ui.components.TopSellingProductsCard
import com.example.ui.components.formatPercent
import com.example.ui.components.formatShortThb
import com.example.ui.components.formatThb
import com.example.ui.localization.AppStrings
import com.example.ui.viewmodel.MenuCostUiState

@Composable
fun DashboardScreen(
    uiState: MenuCostUiState,
    strings: AppStrings,
    onOpenMenuDetail: (String) -> Unit,
    onOpenNewMenuDialog: () -> Unit,
    onOpenNewIngredientDialog: () -> Unit,
    onOpenModulesDrawer: () -> Unit,
    onDismissPriceImpact: () -> Unit,
    modifier: Modifier = Modifier
) {
    val metrics = uiState.dashboardMetrics

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 600.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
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
                                    imageVector = if (isUp) Icons.Default.WarningAmber else Icons.AutoMirrored.Filled.TrendingDown,
                                    contentDescription = "Price alert",
                                    tint = if (isUp) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${impact.ingredientName}: ${formatThb(impact.oldPrice)} → ${formatThb(impact.newPrice)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (isUp) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = if (impact.affectedMenuNames.isEmpty()) {
                                            "Saved to price history"
                                        } else {
                                            "${impact.affectedMenuNames.size}: ${impact.affectedMenuNames.joinToString(", ")}"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isUp) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                IconButton(
                                    onClick = onDismissPriceImpact,
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Dismiss")
                                }
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                        Text(strings.createNewMenu, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                        Text(strings.addIngredient, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (!isWide) {
                        OutlinedButton(
                            onClick = onOpenModulesDrawer,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("dashboard_all_modules_button"),
                            shape = MaterialTheme.shapes.small
                        ) {
                            Icon(Icons.Default.Apps, contentDescription = strings.openNavigationMenu, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = strings.salesSummaryTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    val kpis = buildPrimaryKpis(metrics, uiState.profile?.targetFoodCostPercent ?: 35.0, strings)
                    val columns = if (isWide) 3 else 2
                    kpis.chunked(columns).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { kpi ->
                                DashboardKpiCard(
                                    title = kpi.title,
                                    value = kpi.value,
                                    subtitle = kpi.subtitle,
                                    icon = kpi.icon,
                                    accentColor = kpi.accentColor,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            item {
                LedgerCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.costingSummaryTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "${metrics.regularMenusCount} ${strings.menusCountLabel} • ${metrics.productsCount} ${strings.productsCountLabel} • ${metrics.ingredientsCount} ${strings.ingredientsCountLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            SummaryMetricColumn(
                                label = strings.avgRecipeCostLabel,
                                value = formatThb(metrics.averageMenuUnitCost),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            SummaryMetricColumn(
                                label = strings.avgFoodCostLabel,
                                value = formatPercent(metrics.averageFoodCostPercent),
                                color = MaterialTheme.colorScheme.secondary
                            )
                            SummaryMetricColumn(
                                label = strings.inventoryValueLabel,
                                value = formatShortThb(metrics.totalInventoryValue),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            item {
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        SalesComparisonCard(metrics = metrics, strings = strings, modifier = Modifier.weight(1f))
                        LowStockCard(metrics = metrics, strings = strings, modifier = Modifier.weight(1f))
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SalesComparisonCard(metrics = metrics, strings = strings, modifier = Modifier.fillMaxWidth())
                        LowStockCard(metrics = metrics, strings = strings, modifier = Modifier.fillMaxWidth())
                    }
                }
            }

            item {
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        TopSellingProductsCard(metrics = metrics, strings = strings, modifier = Modifier.weight(1f))
                        TopProfitableMenusCard(
                            metrics = metrics,
                            strings = strings,
                            onOpenMenuDetail = onOpenMenuDetail,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        TopSellingProductsCard(metrics = metrics, strings = strings, modifier = Modifier.fillMaxWidth())
                        TopProfitableMenusCard(
                            metrics = metrics,
                            strings = strings,
                            onOpenMenuDetail = onOpenMenuDetail,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            if (metrics.attentionMenus.isNotEmpty()) {
                item {
                    LedgerCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.WarningAmber,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                                Text(
                                    text = strings.attentionMenusTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            metrics.attentionMenus.forEach { (menu, analysis) ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenMenuDetail(menu.id) }
                                        .testTag("attention_menu_card_${menu.id}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = menu.name,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                ProfitHealthBadge(health = analysis.profitHealth)
                                            }
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = "Cost ${formatThb(analysis.totalCost)} • ${formatShortThb(analysis.sellingPrice)} (Rec ${formatShortThb(analysis.recommendedDineInPrice)})",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                            contentDescription = "Open menu",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class DashboardKpiSpec(
    val title: String,
    val value: String,
    val subtitle: String,
    val icon: ImageVector,
    val accentColor: Color
)

@Composable
private fun buildPrimaryKpis(
    metrics: DashboardMetrics,
    targetFoodCost: Double,
    strings: AppStrings
): List<DashboardKpiSpec> = listOf(
    DashboardKpiSpec(
        title = strings.todaySalesLabel,
        value = formatThb(metrics.todaySales),
        subtitle = if (metrics.billCount == 0) "POS Phase 3" else "${metrics.billCount} ${strings.billsUnit}",
        icon = Icons.Default.PointOfSale,
        accentColor = MaterialTheme.colorScheme.primary
    ),
    DashboardKpiSpec(
        title = strings.orderCountLabel,
        value = "${metrics.billCount} ${strings.billsUnit}",
        subtitle = if (metrics.billCount == 0) "POS Phase 3" else "${strings.avgOrderValueLabel}: ${formatShortThb(metrics.averageOrderValue)}",
        icon = Icons.AutoMirrored.Filled.ReceiptLong,
        accentColor = MaterialTheme.colorScheme.secondary
    ),
    DashboardKpiSpec(
        title = strings.avgOrderValueLabel,
        value = formatThb(metrics.averageOrderValue),
        subtitle = if (metrics.billCount == 0) "POS Phase 3" else "${metrics.billCount} ${strings.billsUnit}",
        icon = Icons.Default.ShoppingBag,
        accentColor = MaterialTheme.colorScheme.secondary
    ),
    DashboardKpiSpec(
        title = strings.totalCostLabel,
        value = formatThb(if (metrics.billCount > 0) metrics.totalPosCost else metrics.totalCatalogRecipeCost),
        subtitle = if (metrics.billCount > 0) {
            "POS COGS"
        } else {
            "${metrics.regularMenusCount} ${strings.menusCountLabel} (FC ${formatPercent(metrics.averageFoodCostPercent)} / ≤${formatPercent(targetFoodCost)})"
        },
        icon = Icons.Default.RestaurantMenu,
        accentColor = MaterialTheme.colorScheme.tertiary
    ),
    DashboardKpiSpec(
        title = strings.grossProfitLabel,
        value = formatThb(metrics.grossProfit),
        subtitle = "${strings.avgProfitPerMenuLabel}: ${formatShortThb(metrics.averageDineInProfitPerMenu)}",
        icon = Icons.AutoMirrored.Filled.TrendingUp,
        accentColor = MaterialTheme.colorScheme.primary
    ),
    DashboardKpiSpec(
        title = strings.expensesLabel,
        value = formatThb(metrics.expensesTotal),
        subtitle = "Phase 5 Expenses",
        icon = Icons.Default.AccountBalanceWallet,
        accentColor = MaterialTheme.colorScheme.error
    )
)
