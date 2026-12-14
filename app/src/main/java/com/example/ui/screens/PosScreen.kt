package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCartCheckout
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.OrderEntity
import com.example.data.local.entity.OrderItemEntity
import com.example.util.QrCodeGenerator
import com.example.data.local.entity.ProductEntity
import com.example.domain.engine.PosCartCalculator
import com.example.domain.engine.PromptPayQrEngine
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppPermission
import com.example.domain.model.OrderChannel
import com.example.domain.model.PaymentMethod
import com.example.ui.components.LedgerCard
import com.example.ui.components.formatQty
import com.example.ui.components.formatThb
import com.example.ui.viewmodel.MenuCostUiState
import java.util.UUID
import kotlin.math.max

@Composable
fun PosScreen(
    uiState: MenuCostUiState,
    onCheckout: (
        idempotencyKey: String,
        cart: Map<ProductEntity, Double>,
        channel: OrderChannel,
        paymentMethod: PaymentMethod,
        discountAmount: Double,
        cashTendered: Double,
        slipReference: String,
        note: String,
        customerId: String?,
        cashierEmployeeId: String?,
        onSuccess: (OrderEntity) -> Unit
    ) -> Unit,
    onExportReceiptPdf: (storeName: String, order: OrderEntity, items: List<OrderItemEntity>) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isThai = uiState.language == AppLanguage.TH
    val canCheckout = AppPermission.POS_CHECKOUT in uiState.operations.activePermissions
    val context = LocalContext.current

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("ทั้งหมด") }
    val cartQtyByProductId = remember { mutableStateMapOf<String, Double>() }
    var channel by remember { mutableStateOf(OrderChannel.DINE_IN) }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var discountText by remember { mutableStateOf("0") }
    var cashTenderedText by remember { mutableStateOf("") }
    var slipReference by remember { mutableStateOf("") }
    var orderNote by remember { mutableStateOf("") }
    var selectedCustomerId by remember { mutableStateOf<String?>(null) }
    var selectedCashierId by remember { mutableStateOf<String?>(null) }
    var idempotencyKey by remember { mutableStateOf(UUID.randomUUID().toString()) }
    var showCheckoutDialog by remember { mutableStateOf(false) }
    var completedOrderDialog by remember { mutableStateOf<OrderEntity?>(null) }

    val productsById = remember(uiState.products) { uiState.products.associateBy { it.id } }
    val categories = remember(uiState.products) {
        listOf("ทั้งหมด") + uiState.products.map { it.category }.distinct().sorted()
    }
    val filteredProducts = remember(uiState.products, searchQuery, selectedCategory) {
        uiState.products.filter { prod ->
            val catOk = selectedCategory == "ทั้งหมด" || prod.category == selectedCategory
            val q = searchQuery.trim()
            val qOk = q.isEmpty() ||
                prod.name.contains(q, ignoreCase = true) ||
                prod.sku.contains(q, ignoreCase = true) ||
                prod.barcode.contains(q, ignoreCase = true)
            catOk && qOk
        }
    }

    val cartItemsMap: Map<ProductEntity, Double> = remember(cartQtyByProductId.toMap(), productsById) {
        cartQtyByProductId.entries.mapNotNull { (id, qty) ->
            val p = productsById[id]
            if (p != null && qty > 0.0) p to qty else null
        }.toMap()
    }
    val subtotal = cartItemsMap.entries.sumOf { (p, q) -> p.sellingPrice * q }
    val discount = (discountText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, subtotal)
    val grandTotal = max(0.0, subtotal - discount)
    val totalQtyCount = cartItemsMap.values.sum()

    fun incrementProduct(prod: ProductEntity) {
        val current = cartQtyByProductId[prod.id] ?: 0.0
        cartQtyByProductId[prod.id] = current + 1.0
    }

    fun decrementProduct(prodId: String) {
        val current = cartQtyByProductId[prodId] ?: 0.0
        if (current <= 1.0) cartQtyByProductId.remove(prodId)
        else cartQtyByProductId[prodId] = current - 1.0
    }

    fun clearCart() {
        cartQtyByProductId.clear()
        discountText = "0"
        cashTenderedText = ""
        slipReference = ""
        orderNote = ""
        idempotencyKey = UUID.randomUUID().toString()
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isSplitTablet = maxWidth >= 600.dp

        if (isSplitTablet) {
            Row(modifier = Modifier.fillMaxSize()) {
                // Left: Product Catalog
                Column(
                    modifier = Modifier
                        .weight(1.3f)
                        .fillMaxHeight()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PosSearchAndCategories(
                        searchQuery = searchQuery,
                        onSearchChange = { q ->
                            searchQuery = q
                            val exactBarcode = uiState.products.firstOrNull {
                                it.barcode.isNotBlank() && it.barcode.equals(q.trim(), ignoreCase = true)
                            }
                            if (exactBarcode != null) {
                                incrementProduct(exactBarcode)
                                searchQuery = ""
                            }
                        },
                        categories = categories,
                        selectedCategory = selectedCategory,
                        onSelectCategory = { selectedCategory = it },
                        isThai = isThai
                    )

                    PosCatalogList(
                        products = filteredProducts,
                        cartQtyByProductId = cartQtyByProductId,
                        uiState = uiState,
                        isThai = isThai,
                        onAdd = ::incrementProduct,
                        onRemove = ::decrementProduct,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Right: Live Cart & Payment Panel
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .weight(0.95f)
                        .fillMaxHeight()
                ) {
                    PosCartPanelContent(
                        uiState = uiState,
                        cartItemsMap = cartItemsMap,
                        subtotal = subtotal,
                        discount = discount,
                        grandTotal = grandTotal,
                        channel = channel,
                        onChannelChange = { channel = it },
                        paymentMethod = paymentMethod,
                        onPaymentMethodChange = { paymentMethod = it },
                        discountText = discountText,
                        onDiscountChange = { discountText = it },
                        cashTenderedText = cashTenderedText,
                        onCashTenderedChange = { cashTenderedText = it },
                        slipReference = slipReference,
                        onSlipReferenceChange = { slipReference = it },
                        orderNote = orderNote,
                        onOrderNoteChange = { orderNote = it },
                        selectedCustomerId = selectedCustomerId,
                        onSelectCustomer = { selectedCustomerId = it },
                        canCheckout = canCheckout,
                        isThai = isThai,
                        onIncrement = ::incrementProduct,
                        onDecrement = ::decrementProduct,
                        onClear = ::clearCart,
                        onOpenSettings = onOpenSettings,
                        onConfirmPay = {
                            val tendered = if (paymentMethod == PaymentMethod.CASH) {
                                (cashTenderedText.toDoubleOrNull() ?: grandTotal).coerceAtLeast(grandTotal)
                            } else grandTotal
                            onCheckout(
                                idempotencyKey,
                                cartItemsMap,
                                channel,
                                paymentMethod,
                                discount,
                                tendered,
                                slipReference,
                                orderNote,
                                selectedCustomerId,
                                selectedCashierId
                            ) { order ->
                                clearCart()
                                completedOrderDialog = order
                            }
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    )
                }
            }
        } else {
            // Handheld Phone Layout
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PosSearchAndCategories(
                    searchQuery = searchQuery,
                    onSearchChange = { q ->
                        searchQuery = q
                        val exactBarcode = uiState.products.firstOrNull {
                            it.barcode.isNotBlank() && it.barcode.equals(q.trim(), ignoreCase = true)
                        }
                        if (exactBarcode != null) {
                            incrementProduct(exactBarcode)
                            searchQuery = ""
                        }
                    },
                    categories = categories,
                    selectedCategory = selectedCategory,
                    onSelectCategory = { selectedCategory = it },
                    isThai = isThai
                )

                PosCatalogList(
                    products = filteredProducts,
                    cartQtyByProductId = cartQtyByProductId,
                    uiState = uiState,
                    isThai = isThai,
                    onAdd = ::incrementProduct,
                    onRemove = ::decrementProduct,
                    modifier = Modifier.weight(1f)
                )

                // Pinned Checkout Bar
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (isThai) "ตะกร้า (${formatQty(totalQtyCount)} ชิ้น)" else "Cart (${formatQty(totalQtyCount)} items)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = formatThb(grandTotal),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Button(
                            onClick = { showCheckoutDialog = true },
                            enabled = cartItemsMap.isNotEmpty() && canCheckout,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("pos_open_checkout_button")
                        ) {
                            Icon(Icons.Default.ShoppingCartCheckout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(if (isThai) "คิดเงิน" else "Checkout")
                        }
                    }
                }
            }
        }
    }

    if (showCheckoutDialog) {
        AlertDialog(
            onDismissRequest = { showCheckoutDialog = false },
            title = { Text(if (isThai) "ชำระเงิน POS" else "POS Checkout") },
            text = {
                PosCartPanelContent(
                    uiState = uiState,
                    cartItemsMap = cartItemsMap,
                    subtotal = subtotal,
                    discount = discount,
                    grandTotal = grandTotal,
                    channel = channel,
                    onChannelChange = { channel = it },
                    paymentMethod = paymentMethod,
                    onPaymentMethodChange = { paymentMethod = it },
                    discountText = discountText,
                    onDiscountChange = { discountText = it },
                    cashTenderedText = cashTenderedText,
                    onCashTenderedChange = { cashTenderedText = it },
                    slipReference = slipReference,
                    onSlipReferenceChange = { slipReference = it },
                    orderNote = orderNote,
                    onOrderNoteChange = { orderNote = it },
                    selectedCustomerId = selectedCustomerId,
                    onSelectCustomer = { selectedCustomerId = it },
                    canCheckout = canCheckout,
                    isThai = isThai,
                    onIncrement = ::incrementProduct,
                    onDecrement = ::decrementProduct,
                    onClear = {
                        clearCart()
                        showCheckoutDialog = false
                    },
                    onOpenSettings = {
                        showCheckoutDialog = false
                        onOpenSettings()
                    },
                    onConfirmPay = {
                        val tendered = if (paymentMethod == PaymentMethod.CASH) {
                            (cashTenderedText.toDoubleOrNull() ?: grandTotal).coerceAtLeast(grandTotal)
                        } else grandTotal
                        onCheckout(
                            idempotencyKey,
                            cartItemsMap,
                            channel,
                            paymentMethod,
                            discount,
                            tendered,
                            slipReference,
                            orderNote,
                            selectedCustomerId,
                            selectedCashierId
                        ) { order ->
                            showCheckoutDialog = false
                            clearCart()
                            completedOrderDialog = order
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showCheckoutDialog = false }) {
                    Text(if (isThai) "ปิด" else "Close")
                }
            }
        )
    }

    completedOrderDialog?.let { order ->
        val items = uiState.operations.orderItems.filter { it.orderId == order.id }
        val storeName = uiState.profile?.storeName ?: "Shop Manager"
        AlertDialog(
            onDismissRequest = { completedOrderDialog = null },
            icon = { Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text(if (isThai) "ชำระเงินสำเร็จ #${order.orderNumber}" else "Paid #${order.orderNumber}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${if (isThai) "ยอดสุทธิ" else "Total"}: ${formatThb(order.totalAmount)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (order.paymentMethod == PaymentMethod.CASH.wireValue) {
                        Text("${if (isThai) "รับเงิน" else "Tendered"}: ${formatThb(order.cashTendered)}  |  ${if (isThai) "เงินทอน" else "Change"}: ${formatThb(order.changeAmount)}")
                    }
                    if (order.slipReference.isNotBlank()) {
                        Text("Slip Ref: ${order.slipReference}")
                    }
                    Text(if (isThai) "ตัดสต็อกและบันทึกบัญชีแล้ว" else "Stock deducted and ledger recorded.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onExportReceiptPdf(storeName, order, items)
                        completedOrderDialog = null
                    },
                    modifier = Modifier.testTag("pos_share_receipt_pdf")
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(if (isThai) "ส่งออกใบเสร็จ PDF" else "Receipt PDF")
                }
            },
            dismissButton = {
                TextButton(onClick = { completedOrderDialog = null }) {
                    Text(if (isThai) "ขายบิลถัดไป" else "Next Sale")
                }
            }
        )
    }
}

@Composable
private fun PosSearchAndCategories(
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    categories: List<String>,
    selectedCategory: String,
    onSelectCategory: (String) -> Unit,
    isThai: Boolean
) {
    OutlinedTextField(
        value = searchQuery,
        onValueChange = onSearchChange,
        placeholder = { Text(if (isThai) "ค้นหาสินค้า, SKU หรือสแกนบาร์โค้ด..." else "Search product, SKU, or barcode...") },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pos_search_input")
    )
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(categories) { cat ->
            FilterChip(
                selected = selectedCategory == cat,
                onClick = { onSelectCategory(cat) },
                label = { Text(cat) }
            )
        }
    }
}

@Composable
private fun PosCatalogList(
    products: List<ProductEntity>,
    cartQtyByProductId: Map<String, Double>,
    uiState: MenuCostUiState,
    isThai: Boolean,
    onAdd: (ProductEntity) -> Unit,
    onRemove: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (products.isEmpty()) {
        LedgerCard(modifier = modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(if (isThai) "ไม่พบสินค้าที่ตรงกับคำค้นหา" else "No matching products", style = MaterialTheme.typography.titleMedium)
                Text(if (isThai) "เพิ่มสินค้าได้ที่เมนู Products เพื่อนำมาขายบนหน้า POS" else "Add products in Products tab to sell here.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    } else {
        LazyColumn(
            modifier = modifier.fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(products, key = { it.id }) { prod ->
                val qtyInCart = cartQtyByProductId[prod.id] ?: 0.0
                val unitCost = PosCartCalculator.unitCostForProduct(prod, uiState.analysesByMenuId)
                LedgerCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onAdd(prod) }
                        .testTag("pos_product_card_${prod.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(prod.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = "${prod.category} • ทุน ${formatThb(unitCost)} • ${if (prod.trackStock) "คงเหลือ ${formatQty(prod.currentStock)} ${prod.stockUnit}" else "ตัดตามสูตร"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = formatThb(prod.sellingPrice),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (qtyInCart > 0.0) {
                                IconButton(onClick = { onRemove(prod.id) }, modifier = Modifier.size(36.dp)) {
                                    Icon(Icons.Default.Remove, contentDescription = "Decrease")
                                }
                                Text(formatQty(qtyInCart), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            IconButton(
                                onClick = { onAdd(prod) },
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("pos_add_btn_${prod.id}")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Add", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PosCartPanelContent(
    uiState: MenuCostUiState,
    cartItemsMap: Map<ProductEntity, Double>,
    subtotal: Double,
    discount: Double,
    grandTotal: Double,
    channel: OrderChannel,
    onChannelChange: (OrderChannel) -> Unit,
    paymentMethod: PaymentMethod,
    onPaymentMethodChange: (PaymentMethod) -> Unit,
    discountText: String,
    onDiscountChange: (String) -> Unit,
    cashTenderedText: String,
    onCashTenderedChange: (String) -> Unit,
    slipReference: String,
    onSlipReferenceChange: (String) -> Unit,
    orderNote: String,
    onOrderNoteChange: (String) -> Unit,
    selectedCustomerId: String?,
    onSelectCustomer: (String?) -> Unit,
    canCheckout: Boolean,
    isThai: Boolean,
    onIncrement: (ProductEntity) -> Unit,
    onDecrement: (String) -> Unit,
    onClear: () -> Unit,
    onOpenSettings: () -> Unit,
    onConfirmPay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    val promptPayId = uiState.profile?.promptPayId.orEmpty()
    val qrResult = remember(promptPayId, grandTotal) {
        if (promptPayId.isNotBlank()) PromptPayQrEngine.generatePayload(promptPayId, grandTotal) else null
    }

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(if (isThai) "รายการในบิล" else "Current Ticket", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (cartItemsMap.isNotEmpty()) {
                TextButton(onClick = onClear) { Text(if (isThai) "ล้างตะกร้า" else "Clear") }
            }
        }

        if (cartItemsMap.isEmpty()) {
            Text(
                if (isThai) "แตะสินค้าเพื่อเพิ่มลงตะกร้า" else "Tap products to add to ticket",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            cartItemsMap.entries.forEach { (prod, qty) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${prod.name} x${formatQty(qty)}", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onDecrement(prod.id) }, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Default.Remove, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = { onIncrement(prod) }, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                        Text(formatThb(prod.sellingPrice * qty), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        // Channel chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(OrderChannel.entries) { ch ->
                FilterChip(
                    selected = channel == ch,
                    onClick = { onChannelChange(ch) },
                    label = { Text(ch.label(uiState.language)) }
                )
            }
        }

        // Optional Customer link
        if (uiState.operations.customers.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChip(
                        selected = selectedCustomerId == null,
                        onClick = { onSelectCustomer(null) },
                        label = { Text(if (isThai) "ลูกค้าทั่วไป" else "Walk-in") }
                    )
                }
                items(uiState.operations.customers.take(8), key = { it.id }) { cust ->
                    FilterChip(
                        selected = selectedCustomerId == cust.id,
                        onClick = { onSelectCustomer(cust.id) },
                        label = { Text(cust.name) }
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = discountText,
                onValueChange = onDiscountChange,
                label = { Text(if (isThai) "ส่วนลด (฿)" else "Discount (฿)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = orderNote,
                onValueChange = onOrderNoteChange,
                label = { Text(if (isThai) "หมายเหตุ" else "Note") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        // Payment Method Selection
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(PaymentMethod.entries) { pm ->
                FilterChip(
                    selected = paymentMethod == pm,
                    onClick = { onPaymentMethodChange(pm) },
                    label = { Text(pm.label(uiState.language)) },
                    modifier = Modifier.testTag("pos_pm_${pm.wireValue}")
                )
            }
        }

        if (paymentMethod == PaymentMethod.CASH) {
            val tendered = cashTenderedText.toDoubleOrNull() ?: grandTotal
            val change = max(0.0, tendered - grandTotal)
            OutlinedTextField(
                value = cashTenderedText,
                onValueChange = onCashTenderedChange,
                label = { Text(if (isThai) "รับเงินสด (ค่าว่าง = พอดี ${formatThb(grandTotal)})" else "Cash Tendered") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pos_cash_tendered_input")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(100, 500, 1000).forEach { bill ->
                    OutlinedButton(
                        onClick = { onCashTenderedChange(bill.toString()) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) { Text("฿$bill") }
                }
            }
            Text(
                text = "${if (isThai) "เงินทอน" else "Change"}: ${formatThb(change)}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        } else if (paymentMethod == PaymentMethod.PROMPTPAY_QR) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.QrCode2, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("PromptPay EMVCo Payload", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    if (promptPayId.isBlank()) {
                        Text(
                            if (isThai) "ยังไม่ได้ตั้งค่า PromptPay ID ใน Settings" else "Configure PromptPay ID in Settings first",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                        FilledTonalButton(onClick = onOpenSettings) {
                            Text(if (isThai) "ไปตั้งค่า PromptPay" else "Set PromptPay ID")
                        }
                    } else if (qrResult != null && qrResult.isValid) {
                        val qrBitmap = remember(qrResult.emvPayload) {
                            QrCodeGenerator.generateQrImageBitmap(qrResult.emvPayload, sizePx = 560)
                        }
                        if (qrBitmap != null) {
                            Surface(
                                color = Color.White,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Image(
                                        bitmap = qrBitmap,
                                        contentDescription = if (isThai) {
                                            "QR Code PromptPay ชำระเงินค่าสินค้าหน้าร้าน"
                                        } else {
                                            "PromptPay Retail Checkout QR Code"
                                        },
                                        filterQuality = FilterQuality.None,
                                        modifier = Modifier
                                            .size(200.dp)
                                            .testTag("pos_promptpay_qr_image")
                                    )
                                    Text(
                                        text = if (isThai) {
                                            "สแกนจ่าย ${formatThb(grandTotal)}"
                                        } else {
                                            "Scan to pay ${formatThb(grandTotal)}"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF111827)
                                    )
                                }
                            }
                        }
                        Text("Target: ${qrResult.normalizedTarget} | CRC-16: ${qrResult.crc16}", style = MaterialTheme.typography.labelSmall)
                        Text(
                            text = qrResult.emvPayload,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        OutlinedButton(
                            onClick = { clipboard.setText(AnnotatedString(qrResult.emvPayload)) },
                            modifier = Modifier.testTag("pos_copy_promptpay_payload_button")
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text(if (isThai) "คัดลอก EMVCo QR String" else "Copy EMVCo Payload")
                        }
                    } else {
                        Text(qrResult?.errorMessage ?: "Invalid PromptPay ID", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedTextField(
                        value = slipReference,
                        onValueChange = onSlipReferenceChange,
                        label = { Text(if (isThai) "เลขที่อ้างอิงสลิป (ถ้ามี)" else "Slip Reference") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else {
            OutlinedTextField(
                value = slipReference,
                onValueChange = onSlipReferenceChange,
                label = { Text(if (isThai) "เลขที่อ้างอิงการโอน" else "Transfer Reference") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(if (isThai) "ยอดสุทธิ (ส่วนลด ${formatThb(discount)})" else "Grand Total", style = MaterialTheme.typography.labelLarge)
            Text(formatThb(grandTotal), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }

        if (!canCheckout) {
            Text(
                if (isThai) "บทบาทปัจจุบันไม่มีสิทธิ์ขายหน้าร้าน POS" else "Current role lacks POS checkout permission",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }

        Button(
            onClick = onConfirmPay,
            enabled = cartItemsMap.isNotEmpty() && canCheckout,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("pos_confirm_checkout_button")
        ) {
            Icon(Icons.Default.PointOfSale, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(6.dp))
            Text(if (isThai) "ยืนยันรับชำระ & ตัดสต็อก" else "Confirm & Deduct Stock")
        }
    }
}
