package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.config.LegalConfig
import com.example.domain.model.AppLanguage
import com.example.domain.model.LegalDocumentType
import com.example.domain.model.PdpaConsentState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Settings Section 6: PDPA & Legal Privacy Center.
 * Covers Privacy Policy & Terms reader, granular consent updates/withdrawal,
 * Data Portability (JSON & CSV export), and Right to Erasure.
 */
@Composable
fun PdpaPrivacySettingsCard(
    consentState: PdpaConsentState,
    language: AppLanguage,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onOpenLegalDocument: (LegalDocumentType) -> Unit,
    onUpdateConsent: (cloudBackup: Boolean, diagnostics: Boolean, actionType: String) -> Unit,
    onWithdrawOptionalConsents: () -> Unit,
    onExportPortabilityJson: () -> Unit,
    onExportPortabilityCsv: () -> Unit,
    onRequestEraseAllData: () -> Unit
) {
    val context = LocalContext.current
    val isThai = language == AppLanguage.TH
    var cloudBackupToggle by remember { mutableStateOf(consentState.cloudBackupConsent) }
    var diagnosticsToggle by remember { mutableStateOf(consentState.diagnosticsConsent) }

    LaunchedEffect(consentState.cloudBackupConsent, consentState.diagnosticsConsent) {
        cloudBackupToggle = consentState.cloudBackupConsent
        diagnosticsToggle = consentState.diagnosticsConsent
    }

    val consentedTimeLabel = remember(consentState.consentedAt) {
        if (consentState.consentedAt <= 0L) "-"
        else SimpleDateFormat("dd MMM yy HH:mm", Locale.getDefault()).format(Date(consentState.consentedAt))
    }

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
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                    Column {
                        Text(
                            text = if (isThai) "6. ความเป็นส่วนตัวและกฎหมาย (PDPA & Legal)" else "6. Privacy Center (PDPA & Legal)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (isThai) {
                                "นโยบาย v${consentState.policyVersion} • บันทึกล่าสุด: $consentedTimeLabel"
                            } else {
                                "Policy v${consentState.policyVersion} • Updated: $consentedTimeLabel"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onToggleExpand,
                    modifier = Modifier.testTag("settings_pdpa_expand_button")
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = if (expanded) "Collapse PDPA" else "Expand PDPA"
                    )
                }
            }

            if (expanded) {
                HorizontalDivider()

                // 1. Read Privacy Policy & Terms of Service
                Text(
                    text = if (isThai) "เอกสารทางกฎหมายและนโยบาย" else "Legal Policies & Contact",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onOpenLegalDocument(LegalDocumentType.PRIVACY_POLICY) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("settings_open_privacy_policy_button"),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.Default.PrivacyTip, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(
                            text = if (isThai) "นโยบายส่วนตัว" else "Privacy Policy",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = { onOpenLegalDocument(LegalDocumentType.TERMS_OF_SERVICE) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("settings_open_terms_button"),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.Default.Gavel, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(
                            text = if (isThai) "ข้อกำหนดใช้งาน" else "Terms of Use",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            LegalConfig.openExternalUrl(context, LegalConfig.PRIVACY_POLICY_URL)
                                .onFailure {
                                    Toast.makeText(
                                        context,
                                        if (isThai) "ไม่พบเบราว์เซอร์สำหรับเปิดลิงก์" else "No browser found to open URL",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("settings_external_privacy_url_button"),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(
                            text = if (isThai) "เปิด Privacy (เว็บ)" else "Open Privacy URL",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    FilledTonalButton(
                        onClick = {
                            LegalConfig.openExternalUrl(context, LegalConfig.TERMS_URL)
                                .onFailure {
                                    Toast.makeText(
                                        context,
                                        if (isThai) "ไม่พบเบราว์เซอร์สำหรับเปิดลิงก์" else "No browser found to open URL",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("settings_external_terms_url_button"),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(
                            text = if (isThai) "เปิด Terms (เว็บ)" else "Open Terms URL",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = if (isThai) "URL สาธารณะสำหรับ Google Play Console:" else "Public URLs (Google Play Console):",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Privacy: ${LegalConfig.PRIVACY_POLICY_URL}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Terms: ${LegalConfig.TERMS_URL}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                HorizontalDivider()

                // 2. Manage Granular Consent
                Text(
                    text = if (isThai) "จัดการความยินยอมรายหมวดหมู่ (Manage Consent)" else "Manage Granular Consent",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isThai) "การสำรองข้อมูลบน Google Drive ส่วนตัว" else "Personal Google Drive Backup",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = if (isThai) "ซิงก์เฉพาะ appDataFolder ของบัญชีคุณ" else "Scoped strictly to your hidden appDataFolder",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = cloudBackupToggle,
                                onCheckedChange = { cloudBackupToggle = it },
                                modifier = Modifier.testTag("settings_pdpa_cloud_switch")
                            )
                        }
                        HorizontalDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isThai) "ข้อมูลวิเคราะห์เสถียรภาพแอป (Diagnostics)" else "App Stability Diagnostics",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = if (isThai) "ไม่ส่งข้อมูลสูตรอาหารหรือยอดขาย" else "Never transmits recipes or sales figures",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = diagnosticsToggle,
                                onCheckedChange = { diagnosticsToggle = it },
                                modifier = Modifier.testTag("settings_pdpa_diagnostics_switch")
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onUpdateConsent(cloudBackupToggle, diagnosticsToggle, "custom") },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("settings_pdpa_save_consent_button"),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(if (isThai) "บันทึกความยินยอม" else "Save Consent", maxLines = 1)
                    }
                    TextButton(
                        onClick = onWithdrawOptionalConsents,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("settings_pdpa_withdraw_button")
                    ) {
                        Text(if (isThai) "ถอนความยินยอมเสริม" else "Withdraw Optional", maxLines = 1)
                    }
                }

                HorizontalDivider()

                // 3. Right to Data Portability
                Text(
                    text = if (isThai) "สิทธิ์ขอรับและโอนย้ายข้อมูล (Data Portability)" else "Right to Data Portability",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = onExportPortabilityJson,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("settings_pdpa_export_json_button"),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(if (isThai) "Export JSON" else "Export JSON", maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = onExportPortabilityCsv,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("settings_pdpa_export_csv_button"),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(if (isThai) "Export CSV" else "Export CSV", maxLines = 1)
                    }
                }

                HorizontalDivider()

                // 4. Right to Erasure
                Text(
                    text = if (isThai) "สิทธิ์ในการลบข้อมูลทั้งหมด (Right to Erasure)" else "Right to Erasure",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.error
                )
                Text(
                    text = if (isThai) {
                        "ล้างฐานข้อมูลในเครื่อง ไฟล์สำรองอัตโนมัติ ลบไฟล์สำรองบน Google Drive (appDataFolder) และออกจากระบบบัญชี Google ทันที"
                    } else {
                        "Wipes local SQLite database, auto-backups, personal Google Drive appDataFolder backup, and signs out."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = onRequestEraseAllData,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_pdpa_erase_all_button")
                ) {
                    Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(if (isThai) "ลบบัญชีและข้อมูลทั้งหมด (Delete All Data)" else "Delete Account & All Data")
                }
            }
        }
    }
}
