package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.engine.PermissionGuard
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppPermission
import com.example.domain.model.ShopModule
import com.example.domain.model.StaffRole
import com.example.ui.components.LedgerCard
import com.example.ui.viewmodel.MenuCostUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AdminSecurityScreen(
    uiState: MenuCostUiState,
    activeSecurityModule: ShopModule,
    onSelectSecurityModule: (ShopModule) -> Unit,
    onSwitchActiveRole: (StaffRole) -> Unit,
    onUpdateRolePermission: (StaffRole, Set<AppPermission>) -> Unit,
    modifier: Modifier = Modifier
) {
    val isThai = uiState.language == AppLanguage.TH
    val canManagePermissions = AppPermission.MANAGE_PERMISSIONS in uiState.operations.activePermissions
    val dateFmt = remember { SimpleDateFormat("dd MMM yy HH:mm:ss", Locale.getDefault()) }

    var editingRole by remember { mutableStateOf(StaffRole.CASHIER) }
    var logSearch by remember { mutableStateOf("") }

    val tabs = listOf(
        ShopModule.PERMISSIONS to (if (isThai) "สิทธิ์ผู้ใช้ (RBAC)" else "Permissions"),
        ShopModule.AUDIT_LOGS to (if (isThai) "ประวัติ Audit Log" else "Audit Logs")
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tabs.forEach { (mod, label) ->
                    FilterChip(
                        selected = activeSecurityModule == mod,
                        onClick = { onSelectSecurityModule(mod) },
                        label = { Text(label) },
                        modifier = Modifier.testTag("security_tab_${mod.id}")
                    )
                }
            }
        }

        if (activeSecurityModule == ShopModule.PERMISSIONS) {
            item {
                LedgerCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                if (isThai) "บทบาทผู้ใช้งานเครื่องปัจจุบัน" else "Active Operator Role",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            if (isThai) "เลือกบทบาทเพื่อจำกัดสิทธิ์เมนู POS, คืนเงิน, อนุมัติเงินเดือน และแก้ไขสิทธิ์บนเครื่องนี้"
                            else "Switch the active operator role on this terminal to enforce RBAC across POS, voiding, HR, and finance.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(StaffRole.entries) { role ->
                                val selected = uiState.operations.activeRole == role
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSwitchActiveRole(role) },
                                    label = { Text(role.label(uiState.language)) },
                                    modifier = Modifier.testTag("switch_role_${role.wireValue.lowercase()}")
                                )
                            }
                        }
                        if (!canManagePermissions) {
                            Surface(color = MaterialTheme.colorScheme.errorContainer, shape = MaterialTheme.shapes.small) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(18.dp))
                                    Text(
                                        if (isThai) "บทบาทปัจจุบันไม่สามารถแก้ไขตารางสิทธิ์ได้ (ต้องเป็น OWNER หรือได้รับ MANAGE_PERMISSIONS)"
                                        else "Current role cannot edit permission matrix (requires MANAGE_PERMISSIONS).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    if (isThai) "กำหนดสิทธิ์ตามบทบาท" else "Role Permission Matrix",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(StaffRole.entries) { role ->
                        FilterChip(
                            selected = editingRole == role,
                            onClick = { editingRole = role },
                            label = { Text(role.label(uiState.language)) },
                            modifier = Modifier.testTag("edit_matrix_role_${role.wireValue.lowercase()}")
                        )
                    }
                }
            }

            item {
                val resolved = PermissionGuard.resolvedPermissions(editingRole, uiState.operations.rolePermissions)
                LedgerCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "${editingRole.label(uiState.language)} (${resolved.size}/${AppPermission.entries.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        AppPermission.entries.forEach { perm ->
                            val isOwnerLocked = editingRole == StaffRole.OWNER && perm == AppPermission.MANAGE_PERMISSIONS
                            val checked = perm in resolved
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(perm.label(uiState.language), style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        perm.wireValue,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Checkbox(
                                    checked = checked,
                                    enabled = canManagePermissions && !isOwnerLocked,
                                    onCheckedChange = { shouldEnable ->
                                        val nextSet = if (shouldEnable) resolved + perm else resolved - perm
                                        onUpdateRolePermission(editingRole, nextSet)
                                    },
                                    modifier = Modifier.testTag("perm_check_${editingRole.wireValue.lowercase()}_${perm.wireValue}")
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // IMMUTABLE AUDIT LOGS
            item {
                OutlinedTextField(
                    value = logSearch,
                    onValueChange = { logSearch = it },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    label = { Text(if (isThai) "ค้นหา Action, พนักงาน หรือรายละเอียด..." else "Search action, actor, or details...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("audit_log_search")
                )
            }

            if (!canManagePermissions) {
                item {
                    LedgerCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                if (isThai) "จำกัดการเข้าถึง Audit Log" else "Audit Log Restricted",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                            Text(
                                if (isThai) "ต้องมีสิทธิ์ MANAGE_PERMISSIONS เพื่อดูบันทึกตรวจสอบระบบ"
                                else "MANAGE_PERMISSIONS is required to inspect immutable security logs.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            } else {
                val filteredLogs = uiState.operations.auditLogs.filter { log ->
                    logSearch.isBlank() ||
                        log.actionType.contains(logSearch, ignoreCase = true) ||
                        log.actorName.contains(logSearch, ignoreCase = true) ||
                        log.summary.contains(logSearch, ignoreCase = true) ||
                        log.details.contains(logSearch, ignoreCase = true)
                }

                if (filteredLogs.isEmpty()) {
                    item {
                        LedgerCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.History, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(32.dp))
                                Text(if (isThai) "ยังไม่มีบันทึก Audit Log" else "No audit log entries", style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }
                } else {
                    items(filteredLogs, key = { it.id }) { log ->
                        LedgerCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(log.actionType, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    Text(dateFmt.format(Date(log.createdAt)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(log.summary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                if (log.details.isNotBlank()) {
                                    Text(log.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    "${log.actorName} (${log.actorRole}) • ${log.storeId}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
