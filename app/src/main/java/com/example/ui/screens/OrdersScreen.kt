package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.OrderEntity
import com.example.data.local.entity.OrderItemEntity
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppPermission
import com.example.domain.model.OrderChannel
import com.example.domain.model.OrderStatus
import com.example.domain.model.PaymentMethod
import com.example.ui.components.LedgerCard
import com.example.ui.components.SummaryMetricColumn
import com.example.ui.components.formatQty
import com.example.ui.components.formatThb
import com.example.ui.viewmodel.MenuCostUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun OrdersScreen(
    uiState: MenuCostUiState,
    onVoidOrRefund: (orderId: String, newStatus: OrderStatus, reason: String, restoreStock: Boolean) -> Unit,
    onExportReceiptPdf: (storeName: String, order: OrderEntity, items: List<OrderItemEntity>) -> Unit,
    modifier: Modifier = Modifier
) {
    val isThai = uiState.language == AppLanguage.TH
    val canVoid = AppPermission.VOID_REFUND in uiState.operations.activePermissions
    val dateFmt = remember { SimpleDateFormat("dd MMM yy HH:mm", Locale.getDefault()) }

    var statusFilter by remember { mutableStateOf<OrderStatus?>(null) }
    var channelFilter by remember { mutableStateOf<OrderChannel?>(null) }
    var voidDialogOrder by remember { mutableStateOf<OrderEntity?>(null) }

    val itemsByOrderId = remember(uiState.operations.orderItems) {
        uiState.operations.orderItems.groupBy { it.orderId }
    }

    val filteredOrders = remember(uiState.operations.orders, statusFilter, channelFilter) {
        uiState.operations.orders.filter { o ->
            val stOk = statusFilter == null || o.status == statusFilter!!.wireValue
            val chOk = channelFilter == null || o.channel == channelFilter!!.wireValue
            stOk && chOk
        }
    }

    val completedTotal = remember(filteredOrders) {
        filteredOrders.filter { it.status == OrderStatus.COMPLETED.wireValue }.sumOf { it.totalAmount }
    }
    val completedCount = remember(filteredOrders) {
        filteredOrders.count { it.status == OrderStatus.COMPLETED.wireValue }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LedgerCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SummaryMetricColumn(
                        label = if (isThai) "ยอดขายบิลสำเร็จ" else "Completed Sales",
                        value = formatThb(completedTotal),
                        color = MaterialTheme.colorScheme.primary
                    )
                    SummaryMetricColumn(
                        label = if (isThai) "บิลสำเร็จ" else "Completed",
                        value = "$completedCount",
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    SummaryMetricColumn(
                        label = if (isThai) "ทั้งหมด" else "Total Shown",
                        value = "${filteredOrders.size}",
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = statusFilter == null,
                            onClick = { statusFilter = null },
                            label = { Text(if (isThai) "ทุกสถานะ" else "All Status") }
                        )
                    }
                    items(OrderStatus.entries) { st ->
                        FilterChip(
                            selected = statusFilter == st,
                            onClick = { statusFilter = st },
                            label = { Text(st.label(uiState.language)) }
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = channelFilter == null,
                            onClick = { channelFilter = null },
                            label = { Text(if (isThai) "ทุกช่องทาง" else "All Channels") }
                        )
                    }
                    items(OrderChannel.entries) { ch ->
                        FilterChip(
                            selected = channelFilter == ch,
                            onClick = { channelFilter = ch },
                            label = { Text(ch.label(uiState.language)) }
                        )
                    }
                }
            }
        }

        if (filteredOrders.isEmpty()) {
            item {
                LedgerCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(if (isThai) "ยังไม่มีคำสั่งซื้อในระบบ" else "No orders recorded yet", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (isThai) "บิลขายทั้งหมดจากหน้า POS จะแสดงที่นี่พร้อมใบเสร็จและการยกเลิก/คืนสต็อก" else "Orders completed on POS appear here with receipts and void controls.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        } else {
            items(filteredOrders, key = { it.id }) { order ->
                val orderStatus = OrderStatus.fromWire(order.status)
                val channel = OrderChannel.fromWire(order.channel)
                val payment = PaymentMethod.fromWire(order.paymentMethod)
                val items = itemsByOrderId[order.id].orEmpty()
                val statusColor = when (orderStatus) {
                    OrderStatus.COMPLETED -> MaterialTheme.colorScheme.primaryContainer
                    OrderStatus.VOIDED, OrderStatus.REFUNDED -> MaterialTheme.colorScheme.errorContainer
                }
                val statusFg = when (orderStatus) {
                    OrderStatus.COMPLETED -> MaterialTheme.colorScheme.onPrimaryContainer
                    OrderStatus.VOIDED, OrderStatus.REFUNDED -> MaterialTheme.colorScheme.onErrorContainer
                }

                LedgerCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(order.orderNumber, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${dateFmt.format(Date(order.createdAt))} • ${channel.label(uiState.language)} • ${payment.label(uiState.language)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(color = statusColor, shape = RoundedCornerShape(999.dp)) {
                                Text(
                                    text = orderStatus.label(uiState.language),
                                    color = statusFg,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        if (items.isNotEmpty()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                            items.forEach { item ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("${item.productName} x${formatQty(item.quantity)}", style = MaterialTheme.typography.bodySmall)
                                    Text(formatThb(item.lineTotal), style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "${if (isThai) "รวมสุทธิ" else "Total"} ${formatThb(order.totalAmount)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "${if (isThai) "ต้นทุน" else "Cost"} ${formatThb(order.costAmount)} • ${order.customerName.ifBlank { if (isThai) "ลูกค้าทั่วไป" else "Walk-in" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        onExportReceiptPdf(uiState.profile?.storeName ?: "Shop Manager", order, items)
                                    },
                                    modifier = Modifier.height(40.dp)
                                ) {
                                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(4.dp))
                                    Text("PDF")
                                }
                                if (orderStatus == OrderStatus.COMPLETED && canVoid) {
                                    OutlinedButton(
                                        onClick = { voidDialogOrder = order },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                        modifier = Modifier
                                            .height(40.dp)
                                            .testTag("void_order_btn_${order.id}")
                                    ) {
                                        Icon(Icons.Default.Cancel, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text(if (isThai) "ยกเลิก" else "Void")
                                    }
                                }
                            }
                        }

                        if (order.voidReason.isNotBlank()) {
                            Text(
                                text = "${if (isThai) "เหตุผล" else "Reason"}: ${order.voidReason}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }

    voidDialogOrder?.let { targetOrder ->
        var chosenStatus by remember { mutableStateOf(OrderStatus.VOIDED) }
        var reason by remember { mutableStateOf("") }
        var restoreStock by remember { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { voidDialogOrder = null },
            title = { Text(if (isThai) "ยกเลิก / คืนเงิน ${targetOrder.orderNumber}" else "Void / Refund ${targetOrder.orderNumber}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(OrderStatus.VOIDED, OrderStatus.REFUNDED).forEach { st ->
                            FilterChip(
                                selected = chosenStatus == st,
                                onClick = { chosenStatus = st },
                                label = { Text(st.label(uiState.language)) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text(if (isThai) "เหตุผลในการยกเลิก/คืนเงิน" else "Reason") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (isThai) "คืนสต็อกสินค้า & วัตถุดิบตามสูตร" else "Restore product & recipe stock", modifier = Modifier.weight(1f))
                        Switch(checked = restoreStock, onCheckedChange = { restoreStock = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onVoidOrRefund(targetOrder.id, chosenStatus, reason, restoreStock)
                        voidDialogOrder = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(if (isThai) "ยืนยัน" else "Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { voidDialogOrder = null }) {
                    Text(if (isThai) "ปิด" else "Cancel")
                }
            }
        )
    }
}
