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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.CustomerEntity
import com.example.domain.model.AppLanguage
import com.example.ui.components.LedgerCard
import com.example.ui.components.formatThb
import com.example.ui.viewmodel.MenuCostUiState

@Composable
fun CustomersScreen(
    uiState: MenuCostUiState,
    onSaveCustomer: (existingId: String?, name: String, phone: String, email: String, points: Int, note: String) -> Unit,
    onDeleteCustomer: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isThai = uiState.language == AppLanguage.TH
    var search by remember { mutableStateOf("") }
    var editingCustomer by remember { mutableStateOf<CustomerEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    val filtered = remember(uiState.operations.customers, search) {
        val q = search.trim()
        uiState.operations.customers.filter {
            q.isEmpty() || it.name.contains(q, ignoreCase = true) || it.phone.contains(q, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text(if (isThai) "ค้นหาชื่อหรือเบอร์โทร..." else "Search name or phone...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        editingCustomer = null
                        showEditor = true
                    },
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("add_customer_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(4.dp))
                    Text(if (isThai) "เพิ่มลูกค้า" else "Add")
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                LedgerCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(if (isThai) "ยังไม่มีข้อมูลลูกค้าสมาชิก" else "No customers added yet", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (isThai) "เพิ่มลูกค้าเพื่อสะสมแต้มและเชื่อมประวัติการสั่งซื้อบนหน้า POS" else "Add members to track loyalty points and POS order history.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { cust ->
                LedgerCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(cust.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${cust.phone.ifBlank { "-" }} • ${cust.visitCount} ${if (isThai) "ครั้ง" else "visits"} • ${formatThb(cust.totalSpent)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${if (isThai) "แต้มสะสม" else "Loyalty"}: ${cust.loyaltyPoints} pts",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Row {
                            IconButton(onClick = {
                                editingCustomer = cust
                                showEditor = true
                            }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit")
                            }
                            IconButton(onClick = { onDeleteCustomer(cust.id) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        val initial = editingCustomer
        var name by remember(initial) { mutableStateOf(initial?.name ?: "") }
        var phone by remember(initial) { mutableStateOf(initial?.phone ?: "") }
        var email by remember(initial) { mutableStateOf(initial?.email ?: "") }
        var pointsText by remember(initial) { mutableStateOf((initial?.loyaltyPoints ?: 0).toString()) }
        var note by remember(initial) { mutableStateOf(initial?.note ?: "") }

        AlertDialog(
            onDismissRequest = { showEditor = false },
            title = { Text(if (initial == null) (if (isThai) "เพิ่มลูกค้าใหม่" else "New Customer") else (if (isThai) "แก้ไขข้อมูลลูกค้า" else "Edit Customer")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(if (isThai) "ชื่อลูกค้า" else "Name") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("customer_name_input"))
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(if (isThai) "เบอร์โทร" else "Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = pointsText,
                        onValueChange = { pointsText = it },
                        label = { Text(if (isThai) "แต้มสะสม" else "Loyalty Points") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text(if (isThai) "หมายเหตุ" else "Note") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveCustomer(initial?.id, name, phone, email, pointsText.toIntOrNull() ?: 0, note)
                        showEditor = false
                    },
                    enabled = name.isNotBlank()
                ) { Text(if (isThai) "บันทึก" else "Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditor = false }) { Text(if (isThai) "ยกเลิก" else "Cancel") }
            }
        )
    }
}
