package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.config.LegalConfig
import com.example.domain.model.AppLanguage
import com.example.domain.model.LegalDocumentContent
import com.example.domain.model.LegalDocumentType
import com.example.domain.model.PdpaConstants
import com.example.domain.model.PrivacyDisclosureType

/**
 * First-run PDPA & Google Play User Data Policy Consent Gate.
 * Shown immediately on first launch with granular, non-bundled controls.
 */
@Composable
fun PdpaFirstRunConsentModal(
    initialLanguage: AppLanguage = AppLanguage.TH,
    onSaveConsent: (cloudBackup: Boolean, diagnostics: Boolean, actionType: String) -> Unit
) {
    val context = LocalContext.current
    var language by remember { mutableStateOf(initialLanguage) }
    var cloudBackupConsent by remember { mutableStateOf(false) }
    var diagnosticsConsent by remember { mutableStateOf(false) }
    var activeLegalDoc by remember { mutableStateOf<LegalDocumentType?>(null) }

    val isThai = language == AppLanguage.TH

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 640.dp)
                    .verticalScroll(rememberScrollState()),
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
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.VerifiedUser,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier
                                    .padding(10.dp)
                                    .size(26.dp)
                            )
                        }
                        Column {
                            Text(
                                text = if (isThai) "ความเป็นส่วนตัวและความยินยอม (PDPA)" else "Privacy & Consent (PDPA)",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isThai) {
                                    "เวอร์ชันนโยบาย ${PdpaConstants.CURRENT_POLICY_VERSION} • ไม่มีโฆษณา"
                                } else {
                                    "Policy v${PdpaConstants.CURRENT_POLICY_VERSION} • No Ads"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = language == lang,
                                onClick = { language = lang },
                                label = { Text(lang.code.uppercase()) },
                                modifier = Modifier.testTag("pdpa_gate_lang_${lang.code}")
                            )
                        }
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Text(
                        text = if (isThai) {
                            "เพื่อปฏิบัติตาม พ.ร.บ. คุ้มครองข้อมูลส่วนบุคคล พ.ศ. 2562 (PDPA) และนโยบายข้อมูลผู้ใช้ Google Play ข้อมูลร้านค้า สูตรอาหาร และยอดขายของคุณจะถูกเก็บไว้ในเครื่องเป็นหลัก คุณสามารถเลือกเปิด/ปิดความยินยอมรายหมวดหมู่ได้อย่างอิสระ"
                        } else {
                            "In compliance with Thai PDPA B.E. 2562 and Google Play User Data Policy, your recipes, inventory, and sales are stored locally on your device. You may configure each optional consent independently below."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                // 1. Strictly Necessary (Always ON)
                GranularConsentItemCard(
                    title = if (isThai) "1. ข้อมูลที่จำเป็นต่อการทำงานของแอป (บังคับเปิด)" else "1. Strictly Necessary (Required)",
                    subtitle = if (isThai) {
                        "การคำนวณต้นทุน สูตรอาหาร สต็อก การขายหน้าร้าน การบันทึกในเครื่อง และระบบชำระเงิน Google Play Billing"
                    } else {
                        "Core recipe costing, inventory, POS, local storage, and Google Play Billing entitlements."
                    },
                    badgeText = if (isThai) "จำเป็น" else "Required",
                    checked = true,
                    enabled = false,
                    onCheckedChange = {},
                    switchTestTag = "pdpa_necessary_switch"
                )

                // 2. Personal Google Drive Cloud Backup (Optional)
                GranularConsentItemCard(
                    title = if (isThai) "2. การสำรองข้อมูลบนคลาวด์ส่วนตัว (เลือกได้)" else "2. Personal Cloud Backup (Optional)",
                    subtitle = if (isThai) {
                        "Google Sign-In และ Google Drive appDataFolder เพื่อสำรองและกู้คืนข้อมูลขึ้นโฟลเดอร์ลับในบัญชีของคุณเอง"
                    } else {
                        "Google Sign-In & Google Drive appDataFolder to sync backups solely to your own private Drive space."
                    },
                    badgeText = if (isThai) "เลือกเปิด/ปิดได้" else "Optional",
                    checked = cloudBackupConsent,
                    enabled = true,
                    onCheckedChange = { cloudBackupConsent = it },
                    switchTestTag = "pdpa_cloud_backup_switch"
                )

                // 3. Diagnostics & Crash Logs (Optional)
                GranularConsentItemCard(
                    title = if (isThai) "3. ข้อมูลวิเคราะห์เพื่อปรับปรุงเสถียรภาพแอป (เลือกได้)" else "3. Diagnostics & Stability Logs (Optional)",
                    subtitle = if (isThai) {
                        "ช่วยปรับปรุงความเสถียรของแอปและตรวจจับข้อผิดพลาด โดยไม่ส่งข้อมูลสูตรอาหาร ต้นทุน หรือยอดขายออกนอกเครื่อง"
                    } else {
                        "Helps diagnose technical errors without ever sending your recipes, costs, or sales figures off-device."
                    },
                    badgeText = if (isThai) "เลือกเปิด/ปิดได้" else "Optional",
                    checked = diagnosticsConsent,
                    enabled = true,
                    onCheckedChange = { diagnosticsConsent = it },
                    switchTestTag = "pdpa_diagnostics_switch"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TextButton(
                        onClick = { activeLegalDoc = LegalDocumentType.PRIVACY_POLICY },
                        modifier = Modifier.weight(1f).testTag("pdpa_gate_privacy_link")
                    ) {
                        Icon(Icons.Default.PrivacyTip, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(
                            text = if (isThai) "นโยบายความเป็นส่วนตัว" else "Privacy Policy",
                            textDecoration = TextDecoration.Underline,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    TextButton(
                        onClick = { activeLegalDoc = LegalDocumentType.TERMS_OF_SERVICE },
                        modifier = Modifier.weight(1f).testTag("pdpa_gate_terms_link")
                    ) {
                        Icon(Icons.Default.Gavel, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(
                            text = if (isThai) "ข้อกำหนดการใช้งาน" else "Terms of Service",
                            textDecoration = TextDecoration.Underline,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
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
                            .testTag("pdpa_gate_privacy_external_link"),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(
                            text = if (isThai) "เปิดนโยบาย (เว็บ)" else "Privacy URL",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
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
                            .testTag("pdpa_gate_terms_external_link"),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(
                            text = if (isThai) "เปิดข้อกำหนด (เว็บ)" else "Terms URL",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Column(
                modifier = Modifier.widthIn(max = 640.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onSaveConsent(true, true, "accept_all") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pdpa_accept_all_button")
                ) {
                    Text(
                        text = if (isThai) "ยอมรับทั้งหมด" else "Accept All",
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onSaveConsent(false, false, "essential_only") },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pdpa_essential_only_button"),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Text(
                            text = if (isThai) "ยอมรับเฉพาะที่จำเป็น" else "Essential Only",
                            maxLines = 1
                        )
                    }
                    OutlinedButton(
                        onClick = { onSaveConsent(cloudBackupConsent, diagnosticsConsent, "custom") },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pdpa_save_selected_button"),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Text(
                            text = if (isThai) "บันทึกการตั้งค่าที่เลือก" else "Save Preferences",
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }

    activeLegalDoc?.let { docType ->
        LegalDocumentDialog(
            documentType = docType,
            initialLanguage = language,
            onDismiss = { activeLegalDoc = null }
        )
    }
}

@Composable
private fun GranularConsentItemCard(
    title: String,
    subtitle: String,
    badgeText: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    switchTestTag: String
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (checked) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (enabled) Modifier.clickable { onCheckedChange(!checked) } else Modifier
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                Surface(
                    color = if (enabled) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (enabled) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = if (enabled) onCheckedChange else null,
                enabled = enabled,
                modifier = Modifier.testTag(switchTestTag)
            )
        }
    }
}

/**
 * In-app Bilingual Privacy Policy & Terms of Service Reader.
 */
@Composable
fun LegalDocumentDialog(
    documentType: LegalDocumentType,
    initialLanguage: AppLanguage = AppLanguage.TH,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var lang by remember { mutableStateOf(initialLanguage) }
    val isThai = lang == AppLanguage.TH
    val sections = remember(documentType, lang) {
        when (documentType) {
            LegalDocumentType.PRIVACY_POLICY -> LegalDocumentContent.privacyPolicySections(lang)
            LegalDocumentType.TERMS_OF_SERVICE -> LegalDocumentContent.termsSections(lang)
        }
    }
    val docTitle = when (documentType) {
        LegalDocumentType.PRIVACY_POLICY -> if (isThai) "นโยบายความเป็นส่วนตัว (Privacy Policy)" else "Privacy Policy"
        LegalDocumentType.TERMS_OF_SERVICE -> if (isThai) "ข้อกำหนดการใช้งาน (Terms of Service)" else "Terms of Service"
    }
    val externalUrl = when (documentType) {
        LegalDocumentType.PRIVACY_POLICY -> LegalConfig.PRIVACY_POLICY_URL
        LegalDocumentType.TERMS_OF_SERVICE -> LegalConfig.TERMS_URL
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 680.dp)
                .widthIn(max = 720.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = docTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        AppLanguage.entries.forEach { option ->
                            FilterChip(
                                selected = lang == option,
                                onClick = { lang = option },
                                label = { Text(option.code.uppercase()) }
                            )
                        }
                    }
                }
                HorizontalDivider()
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    sections.forEach { (heading, body) ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = heading,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = body,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = {
                        LegalConfig.openExternalUrl(context, externalUrl)
                            .onFailure {
                                Toast.makeText(
                                    context,
                                    if (isThai) "ไม่พบเบราว์เซอร์สำหรับเปิดลิงก์" else "No browser found to open URL",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("legal_dialog_open_external_url_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(if (isThai) "เปิดหน้าเว็บสาธารณะบนเบราว์เซอร์" else "Open Public Web Page")
                }
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("close_legal_document_button")
                ) {
                    Text(if (isThai) "ปิดหน้าต่าง" else "Close")
                }
            }
        }
    }
}

/**
 * Prominent Disclosure Modal shown Just-in-Time right before requesting sensitive system/data flows.
 */
@Composable
fun ProminentDisclosureDialog(
    type: PrivacyDisclosureType,
    language: AppLanguage,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val isThai = language == AppLanguage.TH
    val icon = when (type) {
        PrivacyDisclosureType.GOOGLE_DRIVE_APPDATA -> Icons.Default.CloudQueue
        PrivacyDisclosureType.CAMERA_BARCODE -> Icons.Default.Security
        PrivacyDisclosureType.STORAGE_EXPORT -> Icons.Default.Description
        PrivacyDisclosureType.PROMPTPAY_ID -> Icons.Default.QrCode2
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp)
            )
        },
        title = {
            Text(
                text = type.title(language),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DisclosureDetailRow(
                    icon = Icons.Default.Lock,
                    label = if (isThai) "แอปขอเข้าถึงข้อมูล/สิทธิ์นี้เพื่ออะไร" else "Purpose",
                    body = type.purpose(language)
                )
                DisclosureDetailRow(
                    icon = Icons.Default.Security,
                    label = if (isThai) "เก็บข้อมูลอย่างไร" else "How It Is Stored",
                    body = type.storage(language)
                )
                DisclosureDetailRow(
                    icon = Icons.Default.Share,
                    label = if (isThai) "การแชร์ให้บุคคลที่สาม" else "Third-Party Sharing",
                    body = type.sharing(language)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.testTag("disclosure_acknowledge_button")
            ) {
                Text(if (isThai) "รับทราบและดำเนินการต่อ" else "Acknowledge & Continue")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("disclosure_later_button")
            ) {
                Text(if (isThai) "ไว้ทีหลัง" else "Not Now")
            }
        }
    )
}

@Composable
private fun DisclosureDetailRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    body: String
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/**
 * 2-Step Confirmation Dialog for PDPA Right to Erasure.
 */
@Composable
fun DataErasureConfirmationDialog(
    language: AppLanguage,
    isDriveConnected: Boolean,
    isProcessing: Boolean,
    onConfirmEraseAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val isThai = language == AppLanguage.TH
    var step by remember { mutableStateOf(1) }
    var acknowledgedBox by remember { mutableStateOf(false) }
    var confirmationPhrase by remember { mutableStateOf("") }

    val phraseMatches = confirmationPhrase.trim().equals("DELETE", ignoreCase = true) ||
        confirmationPhrase.trim() == "ลบข้อมูล"

    AlertDialog(
        onDismissRequest = { if (!isProcessing) onDismiss() },
        icon = {
            Icon(
                imageVector = if (step == 1) Icons.Default.Warning else Icons.Default.DeleteForever,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(
                text = if (step == 1) {
                    if (isThai) "ยืนยันการลบข้อมูลทั้งหมด (ขั้นที่ 1/2)" else "Erase All Data (Step 1/2)"
                } else {
                    if (isThai) "ยืนยันถาวร (ขั้นที่ 2/2)" else "Final Confirmation (Step 2/2)"
                },
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.error
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (step == 1) {
                    Text(
                        text = if (isThai) {
                            "การดำเนินการนี้เป็นไปตามสิทธิ์ในการลบข้อมูล (Right to Erasure) ภายใต้ PDPA และไม่สามารถกู้คืนได้:"
                        } else {
                            "This permanently fulfills your PDPA Right to Erasure and cannot be undone:"
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (isThai) {
                                    "• ลบสูตรอาหาร วัตถุดิบ สต็อก บิลขาย POS ลูกค้า พนักงาน รายจ่าย และโปรไฟล์ร้านในเครื่องทั้งหมด\n" +
                                        "• ลบไฟล์สำรองอัตโนมัติในเครื่องและประวัติความยินยอม\n" +
                                        (if (isDriveConnected) "• ลบไฟล์ shop_manager_backup.json ใน Google Drive (appDataFolder) ของคุณ\n" else "") +
                                        "• ออกจากระบบบัญชี Google ทันที"
                                } else {
                                    "• Wipe all recipes, ingredients, inventory, POS orders, CRM, HR, expenses, and profile data\n" +
                                        "• Delete local auto-backup files and consent records\n" +
                                        (if (isDriveConnected) "• Delete shop_manager_backup.json from your Google Drive appDataFolder\n" else "") +
                                        "• Sign out of Google immediately"
                                },
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                } else {
                    Text(
                        text = if (isThai) {
                            "กรุณาติ๊กยืนยันและพิมพ์คำว่า DELETE (หรือ ลบข้อมูล) เพื่อดำเนินการลบข้อมูลถาวร"
                        } else {
                            "Check the acknowledgment box and type DELETE to permanently erase all data."
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { acknowledgedBox = !acknowledgedBox }
                    ) {
                        Checkbox(
                            checked = acknowledgedBox,
                            onCheckedChange = { acknowledgedBox = it },
                            modifier = Modifier.testTag("erase_acknowledge_checkbox")
                        )
                        Text(
                            text = if (isThai) "ฉันเข้าใจว่าข้อมูลทั้งหมดจะถูกลบถาวรและกู้คืนไม่ได้" else "I understand all data will be permanently deleted",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    OutlinedTextField(
                        value = confirmationPhrase,
                        onValueChange = { confirmationPhrase = it },
                        label = { Text(if (isThai) "พิมพ์ DELETE เพื่อยืนยัน" else "Type DELETE to confirm") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("erase_confirm_phrase_input")
                    )
                }
            }
        },
        confirmButton = {
            if (step == 1) {
                Button(
                    onClick = { step = 2 },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("erase_next_step_button")
                ) {
                    Text(if (isThai) "ดำเนินการต่อ (ขั้นที่ 2)" else "Continue (Step 2)")
                }
            } else {
                Button(
                    onClick = onConfirmEraseAll,
                    enabled = acknowledgedBox && phraseMatches && !isProcessing,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_erase_all_data_button")
                ) {
                    Text(if (isProcessing) "..." else if (isThai) "ยืนยันลบข้อมูลถาวร" else "Permanently Erase All")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isProcessing,
                modifier = Modifier.testTag("cancel_erase_all_data_button")
            ) {
                Text(if (isThai) "ยกเลิก" else "Cancel")
            }
        }
    )
}
