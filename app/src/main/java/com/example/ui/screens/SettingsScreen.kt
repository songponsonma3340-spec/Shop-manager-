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
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.MenuEntity
import com.example.domain.model.MenuCostAnalysis
import com.example.domain.model.SyncStatus
import com.example.ui.components.LedgerCard
import com.example.ui.components.SyncStatusPill
import com.example.ui.components.formatQty
import com.example.ui.components.formatThb
import com.example.ui.viewmodel.MenuCostUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    uiState: MenuCostUiState,
    onOpenAuthDialog: () -> Unit,
    onSignOutToGuest: () -> Unit,
    onSyncNow: () -> Unit,
    onResolveConflictsLocalWins: () -> Unit,
    onSaveBusinessDefaults: (gp: Double, vat: Double, overhead: Double, targetFc: Double) -> Unit,
    onExportMenuPdf: (MenuEntity, MenuCostAnalysis) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val profile = uiState.profile
    var gpText by remember { mutableStateOf("30") }
    var vatText by remember { mutableStateOf("7") }
    var overheadText by remember { mutableStateOf("10") }
    var targetFcText by remember { mutableStateOf("35") }

    LaunchedEffect(profile) {
        if (profile != null) {
            gpText = formatQty(profile.defaultGpPercent).replace(",", "")
            vatText = formatQty(profile.defaultVatPercent).replace(",", "")
            overheadText = formatQty(profile.defaultOverheadPercent).replace(",", "")
            targetFcText = formatQty(profile.targetFoodCostPercent).replace(",", "")
        }
    }

    val lastSyncedLabel = remember(uiState.session.lastSyncedAt) {
        if (uiState.session.lastSyncedAt == 0L) "ยังไม่เคยซิงก์คลาวด์"
        else SimpleDateFormat("dd MMM yy HH:mm", Locale.getDefault()).format(Date(uiState.session.lastSyncedAt))
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("ตั้งค่า & บัญชีร้านค้า", style = MaterialTheme.typography.headlineSmall)
        }

        // Account & Two-Way Sync Card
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountCircle,
                                contentDescription = "บัญชีผู้ใช้",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Column {
                                Text(
                                    text = uiState.session.displayName,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = if (uiState.session.isGuest) {
                                        "Guest Local Session • พร้อมผูกบัญชีตลอดเวลา"
                                    } else {
                                        "${uiState.session.email} • แพ็กเกจ ${profile?.planTier ?: "free"}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        SyncStatusPill(
                            session = uiState.session,
                            syncStatus = uiState.overallSyncStatus,
                            pendingCount = uiState.pendingSyncCount,
                            onClick = if (uiState.session.isGuest) onOpenAuthDialog else onSyncNow
                        )
                    }

                    Text(
                        text = "ซิงก์ล่าสุด: $lastSyncedLabel  |  รอซิงก์: ${uiState.pendingSyncCount} รายการ",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (uiState.overallSyncStatus == SyncStatus.CONFLICT) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = MaterialTheme.shapes.small
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                                    Text(
                                        "พบ ${uiState.conflictCount} รายการที่แก้ไขพร้อมกันบนคลาวด์",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                                FilledTonalButton(onClick = onResolveConflictsLocalWins) {
                                    Text("ยึดข้อมูลเครื่อง")
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (uiState.session.isGuest) {
                            Button(
                                onClick = onOpenAuthDialog,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_login_button")
                            ) {
                                Text("ล็อกอิน / ผูกบัญชี (Google / Email)")
                            }
                        } else {
                            Button(
                                onClick = onSyncNow,
                                enabled = !uiState.isSyncing,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_sync_now_button")
                            ) {
                                Icon(Icons.Default.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text(if (uiState.isSyncing) "กำลังซิงก์..." else "ซิงก์ข้อมูล (Two-Way)")
                            }
                            OutlinedButton(
                                onClick = onSignOutToGuest,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("settings_logout_button")
                            ) {
                                Icon(Icons.Default.Logout, contentDescription = "ออกจากระบบ", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // Business Defaults Card
        item {
            LedgerCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("ค่าเริ่มต้นธุรกิจ (สำหรับเมนูใหม่)", style = MaterialTheme.typography.titleMedium)

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = gpText,
                            onValueChange = { gpText = it },
                            label = { Text("GP เดลิเวอรี (%)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("default_gp_input")
                        )
                        OutlinedTextField(
                            value = vatText,
                            onValueChange = { vatText = it },
                            label = { Text("VAT บน GP (%)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("default_vat_input")
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = overheadText,
                            onValueChange = { overheadText = it },
                            label = { Text("ค่าใช้จ่ายแฝง Overhead (%)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("default_overhead_input")
                        )
                        OutlinedTextField(
                            value = targetFcText,
                            onValueChange = { targetFcText = it },
                            label = { Text("เป้า Food Cost (%)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("default_fc_input")
                        )
                    }

                    Button(
                        onClick = {
                            onSaveBusinessDefaults(
                                gpText.toDoubleOrNull() ?: 30.0,
                                vatText.toDoubleOrNull() ?: 7.0,
                                overheadText.toDoubleOrNull() ?: 10.0,
                                targetFcText.toDoubleOrNull() ?: 35.0
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_defaults_button")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("บันทึกค่าเริ่มต้น")
                    }
                }
            }
        }

        // Export Standard Recipe PDF Section
        item {
            Text("ส่งออกใบสรุปสูตรมาตรฐาน (PDF)", style = MaterialTheme.typography.titleMedium)
        }

        items(uiState.menus, key = { "pdf-${it.id}" }) { menu ->
            val analysis = uiState.analysesByMenuId[menu.id]
            if (analysis != null) {
                LedgerCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(menu.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "ต้นทุน ${formatThb(analysis.totalCost)} • ${analysis.itemBreakdowns.size} ส่วนผสม",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledTonalButton(
                            onClick = { onExportMenuPdf(menu, analysis) },
                            modifier = Modifier
                                .height(42.dp)
                                .testTag("export_pdf_${menu.id}")
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("ส่งออก PDF")
                        }
                    }
                }
            }
        }
    }
}
