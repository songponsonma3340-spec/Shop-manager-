package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.WorkspacePremium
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.config.AppConfig
import com.example.data.local.entity.DEFAULT_STORE_ID
import com.example.data.local.entity.MenuEntity
import com.example.data.remote.DriveAuthOutcome
import com.example.data.remote.PersonalDriveBackupService
import com.example.domain.model.AppLanguage
import com.example.domain.model.BillingSku
import com.example.domain.model.LegalDocumentType
import com.example.domain.model.MenuCostAnalysis
import com.example.domain.model.PlanTier
import com.example.domain.model.PrivacyDisclosureType
import com.example.domain.model.ReferralEngine
import com.example.ui.auth.signOutFromGoogle
import com.example.ui.components.DataErasureConfirmationDialog
import com.example.ui.components.LedgerCard
import com.example.ui.components.LegalDocumentDialog
import com.example.ui.components.PdpaPrivacySettingsCard
import com.example.ui.components.PlanEntitlementsCard
import com.example.ui.components.ProminentDisclosureDialog
import com.example.ui.components.RecommendedGearSection
import com.example.ui.components.ReferralProgramCard
import com.example.ui.components.formatQty
import com.example.ui.components.formatThb
import com.example.ui.localization.AppStrings
import com.example.ui.viewmodel.MenuCostUiState
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class PendingDriveAction { SYNC, RESTORE, ERASE_ALL }

@Composable
fun SettingsScreen(
    uiState: MenuCostUiState,
    strings: AppStrings,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSyncNow: () -> Unit,
    onResolveConflictsLocalWins: () -> Unit,
    onSaveBusinessDefaults: (gp: Double, vat: Double, overhead: Double, targetFc: Double) -> Unit,
    onSaveStoreConfig: (storeName: String, storeId: String, promptPayId: String) -> Unit,
    onSavePersonalProfile: (displayName: String, email: String) -> Unit,
    onSaveShopProfile: (storeName: String, storeId: String, storeAddress: String, storePhone: String, promptPayId: String) -> Unit,
    onExportMenuPdf: (MenuEntity, MenuCostAnalysis) -> Unit,
    onSelectSimulatedTier: (PlanTier) -> Unit = {},
    onPreviewBillingUpgrade: (BillingSku) -> Unit = {},
    onRestorePurchases: () -> Unit = {},
    onApplyReferralCode: (String) -> Unit = {},
    onExportBackup: (Uri) -> Unit = {},
    onImportBackup: (Uri) -> Unit = {},
    onExportPortabilityCsv: (Uri) -> Unit = {},
    onSyncToPersonalDrive: (String) -> Unit = {},
    onRestoreFromPersonalDrive: (String) -> Unit = {},
    onDriveAuthMessage: (String) -> Unit = {},
    onUpdatePdpaConsent: (cloudBackup: Boolean, diagnostics: Boolean, actionType: String) -> Unit = { _, _, _ -> },
    onWithdrawOptionalConsents: () -> Unit = {},
    onEraseAllUserData: (CredentialManager, String?) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val isThai = uiState.language == AppLanguage.TH

    val profile = uiState.profile

    // Personal Profile local states
    var displayNameText by remember { mutableStateOf("เจ้าของร้าน") }
    var emailText by remember { mutableStateOf("") }

    // Shop Profile & Payment local states
    var storeNameText by remember { mutableStateOf("ร้านของฉัน") }
    var storeIdText by remember { mutableStateOf(DEFAULT_STORE_ID) }
    var storeAddressText by remember { mutableStateOf("") }
    var storePhoneText by remember { mutableStateOf("") }
    var promptPayIdText by remember { mutableStateOf("") }

    // Business Defaults local states
    var gpText by remember { mutableStateOf("30") }
    var vatText by remember { mutableStateOf("7") }
    var overheadText by remember { mutableStateOf("10") }
    var targetFcText by remember { mutableStateOf("35") }

    // Accordion expand/collapse states (Section 1 expanded by default, others collapsible)
    var expandSection1 by remember { mutableStateOf(true) }
    var expandSection2 by remember { mutableStateOf(false) }
    var expandSection3 by remember { mutableStateOf(false) }
    var expandSection4 by remember { mutableStateOf(false) }
    var expandSection5 by remember { mutableStateOf(false) }
    var expandSection6 by remember { mutableStateOf(false) }

    // Sub-tab for Section 4 (0 = Referral, 1 = Recommended Gear)
    var referralGearTab by remember { mutableStateOf(0) }

    var pendingDriveAction by remember { mutableStateOf<PendingDriveAction?>(null) }
    var activeLegalDoc by remember { mutableStateOf<LegalDocumentType?>(null) }
    var showEraseDialog by remember { mutableStateOf(false) }
    var pendingDisclosure by remember { mutableStateOf<Pair<PrivacyDisclosureType, () -> Unit>?>(null) }

    val driveAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { activityResult ->
        val action = pendingDriveAction
        pendingDriveAction = null
        if (activityResult.resultCode == Activity.RESULT_OK) {
            PersonalDriveBackupService.extractAccessTokenFromIntent(context, activityResult.data).fold(
                onSuccess = { token ->
                    when (action) {
                        PendingDriveAction.SYNC -> onSyncToPersonalDrive(token)
                        PendingDriveAction.RESTORE -> onRestoreFromPersonalDrive(token)
                        PendingDriveAction.ERASE_ALL -> {
                            showEraseDialog = false
                            onEraseAllUserData(credentialManager, token)
                        }
                        null -> onDriveAuthMessage("เชื่อมต่อ Google Drive appDataFolder สำเร็จ")
                    }
                },
                onFailure = { err ->
                    if (action == PendingDriveAction.ERASE_ALL) {
                        showEraseDialog = false
                        onEraseAllUserData(credentialManager, null)
                    } else {
                        onDriveAuthMessage("ขอสิทธิ์ Google Drive ไม่สำเร็จ: ${err.message}")
                    }
                }
            )
        } else {
            if (action == PendingDriveAction.ERASE_ALL) {
                showEraseDialog = false
                onEraseAllUserData(credentialManager, null)
            } else {
                onDriveAuthMessage("ยกเลิกการเชื่อมต่อ Google Drive")
            }
        }
    }

    fun triggerDriveAction(action: PendingDriveAction) {
        scope.launch {
            when (val auth = PersonalDriveBackupService.authorizeDriveAccess(context)) {
                is DriveAuthOutcome.Authorized -> {
                    when (action) {
                        PendingDriveAction.SYNC -> onSyncToPersonalDrive(auth.accessToken)
                        PendingDriveAction.RESTORE -> onRestoreFromPersonalDrive(auth.accessToken)
                        PendingDriveAction.ERASE_ALL -> {
                            showEraseDialog = false
                            onEraseAllUserData(credentialManager, auth.accessToken)
                        }
                    }
                }
                is DriveAuthOutcome.NeedsConsent -> {
                    pendingDriveAction = action
                    driveAuthLauncher.launch(IntentSenderRequest.Builder(auth.intentSender).build())
                }
                is DriveAuthOutcome.Failed -> {
                    if (action == PendingDriveAction.ERASE_ALL) {
                        showEraseDialog = false
                        onEraseAllUserData(credentialManager, null)
                    } else {
                        onDriveAuthMessage(auth.message)
                    }
                }
            }
        }
    }

    fun requestDriveActionWithDisclosure(action: PendingDriveAction) {
        if (!uiState.pdpaConsent.cloudBackupConsent) {
            expandSection6 = true
            onDriveAuthMessage(
                if (isThai) {
                    "กรุณาเปิดความยินยอม \"การสำรองข้อมูลบน Google Drive ส่วนตัว\" ในหมวด 6 (PDPA) ก่อนใช้งาน"
                } else {
                    "Please enable Personal Google Drive Backup consent in Section 6 (PDPA) first."
                }
            )
            return
        }
        pendingDisclosure = PrivacyDisclosureType.GOOGLE_DRIVE_APPDATA to {
            triggerDriveAction(action)
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportBackup(uri)
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) onExportPortabilityCsv(uri)
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportBackup(uri)
    }

    LaunchedEffect(profile) {
        if (profile != null) {
            displayNameText = profile.displayName.ifBlank { "เจ้าของร้าน" }
            emailText = profile.email
            storeNameText = profile.storeName.ifBlank { "ร้านของฉัน" }
            storeIdText = profile.storeId.ifBlank { DEFAULT_STORE_ID }
            storeAddressText = profile.storeAddress
            storePhoneText = profile.storePhone
            promptPayIdText = profile.promptPayId
            gpText = formatQty(profile.defaultGpPercent).replace(",", "")
            vatText = formatQty(profile.defaultVatPercent).replace(",", "")
            overheadText = formatQty(profile.defaultOverheadPercent).replace(",", "")
            targetFcText = formatQty(profile.targetFoodCostPercent).replace(",", "")
        }
    }

    val lastSyncedLabel = remember(uiState.session.lastSyncedAt) {
        if (uiState.session.lastSyncedAt == 0L) "กำลังเตรียมข้อมูล..."
        else SimpleDateFormat("dd MMM yy HH:mm", Locale.getDefault()).format(Date(uiState.session.lastSyncedAt))
    }
    val persistedDriveTime = remember(uiState.lastDriveSyncedAt) {
        maxOf(uiState.lastDriveSyncedAt, PersonalDriveBackupService.getLastDriveSyncTime(context))
    }
    val lastDriveLabel = remember(persistedDriveTime) {
        if (persistedDriveTime <= 0L) {
            if (isThai) "ยังไม่เคยสำรองขึ้น Drive" else "Not yet backed up to Drive"
        } else {
            SimpleDateFormat("dd MMM yy HH:mm", Locale.getDefault()).format(Date(persistedDriveTime))
        }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val horizontalPad = if (maxWidth >= 720.dp) 24.dp else 14.dp
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 880.dp),
            contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
        item {
            Text(
                text = if (isThai) "ตั้งค่าระบบ & บัญชีร้านค้า" else "Settings & Shop Manager",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }

        // ==========================================
        // 1. บัญชีส่วนตัวและการซิงก์ (Personal Account & Auto-Sync)
        // ==========================================
        item {
            LedgerCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                            Column {
                                Text(
                                    text = if (isThai) "1. บัญชีส่วนตัวและการซิงก์ (Personal Account)" else "1. Personal Account & Auto-Sync",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${uiState.session.displayName} • ${uiState.session.email.ifBlank { "Guest Mode" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(onClick = { expandSection1 = !expandSection1 }) {
                            Icon(
                                imageVector = if (expandSection1) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = null
                            )
                        }
                    }

                    if (expandSection1) {
                        HorizontalDivider()

                        OutlinedTextField(
                            value = displayNameText,
                            onValueChange = { displayNameText = it },
                            label = { Text(if (isThai) "ชื่อผู้ใช้งานส่วนตัว" else "Display Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("settings_display_name_input")
                        )

                        OutlinedTextField(
                            value = emailText,
                            onValueChange = { emailText = it },
                            label = { Text(if (isThai) "อีเมลบัญชี" else "Email Address") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            modifier = Modifier.fillMaxWidth().testTag("settings_email_input")
                        )

                        Button(
                            onClick = { onSavePersonalProfile(displayNameText, emailText) },
                            modifier = Modifier.fillMaxWidth().height(46.dp).testTag("save_personal_profile_button")
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(if (isThai) "บันทึกบัญชีส่วนตัว" else "Save Personal Profile")
                        }

                        Text(
                            text = if (isThai) {
                                "สถานะเครื่อง: บันทึกอัตโนมัติ (Room Local-First) • ล่าสุด: $lastSyncedLabel\n" +
                                    "Google Drive ส่วนตัว (${AppConfig.DRIVE_BACKUP_FILENAME}): $lastDriveLabel"
                            } else {
                                "Local Room DB: Auto-saved • Last: $lastSyncedLabel\n" +
                                    "Personal Google Drive (appDataFolder): $lastDriveLabel"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { requestDriveActionWithDisclosure(PendingDriveAction.SYNC) },
                                enabled = !uiState.isDriveSyncing,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("drive_sync_button"),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(4.dp))
                                Text(
                                    if (uiState.isDriveSyncing) "กำลังซิงก์..." else if (isThai) "สำรองขึ้น Drive" else "Drive Sync",
                                    maxLines = 1
                                )
                            }
                            FilledTonalButton(
                                onClick = { requestDriveActionWithDisclosure(PendingDriveAction.RESTORE) },
                                enabled = !uiState.isDriveSyncing,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("drive_restore_button"),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(4.dp))
                                Text(if (isThai) "กู้คืนจาก Drive" else "Drive Restore", maxLines = 1)
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    pendingDisclosure = PrivacyDisclosureType.STORAGE_EXPORT to {
                                        val filename = "shop_manager_backup_${System.currentTimeMillis()}.json"
                                        exportBackupLauncher.launch(filename)
                                    }
                                },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("export_backup_button"),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(4.dp))
                                Text(if (isThai) "ส่งออกไฟล์ JSON" else "Export JSON", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    pendingDisclosure = PrivacyDisclosureType.STORAGE_EXPORT to {
                                        importBackupLauncher.launch(arrayOf("application/json", "*/*"))
                                    }
                                },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("import_backup_button"),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(4.dp))
                                Text(if (isThai) "นำเข้าไฟล์ JSON" else "Import JSON", maxLines = 1)
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                signOutFromGoogle(credentialManager = credentialManager, scope = scope)
                            },
                            modifier = Modifier.fillMaxWidth().height(46.dp).testTag("settings_logout_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("ออกจากระบบบัญชี Google")
                        }
                    }
                }
            }
        }

        // ==========================================
        // 2. ข้อมูลร้านค้าและการรับเงิน (Shop Profile & Payment)
        // ==========================================
        item {
            LedgerCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                                imageVector = Icons.Default.Storefront,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                            Column {
                                Text(
                                    text = if (isThai) "2. ข้อมูลร้านค้าและการรับเงิน (Shop Profile & Payment)" else "2. Shop Profile & Payment",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "$storeNameText (${storeIdText})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(onClick = { expandSection2 = !expandSection2 }) {
                            Icon(
                                imageVector = if (expandSection2) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = null
                            )
                        }
                    }

                    if (expandSection2) {
                        HorizontalDivider()

                        OutlinedTextField(
                            value = storeNameText,
                            onValueChange = { storeNameText = it },
                            label = { Text(if (isThai) "ชื่อร้านค้า (หัวเอกสาร/ใบเสร็จ PDF)" else "Store Name (Receipts)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("settings_store_name_input")
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = storeIdText,
                                onValueChange = { storeIdText = it },
                                label = { Text(if (isThai) "รหัสสาขา (store_id)" else "Branch ID") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("settings_store_id_input")
                            )
                            OutlinedTextField(
                                value = storePhoneText,
                                onValueChange = { storePhoneText = it },
                                label = { Text(if (isThai) "เบอร์โทรติดต่อร้าน" else "Store Phone") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier.weight(1f).testTag("settings_store_phone_input")
                            )
                        }

                        OutlinedTextField(
                            value = storeAddressText,
                            onValueChange = { storeAddressText = it },
                            label = { Text(if (isThai) "ที่อยู่ร้านค้า (สำหรับหัวบิล/ใบเสร็จ)" else "Store Address") },
                            singleLine = false,
                            maxLines = 2,
                            modifier = Modifier.fillMaxWidth().testTag("settings_store_address_input")
                        )

                        OutlinedTextField(
                            value = promptPayIdText,
                            onValueChange = { promptPayIdText = it },
                            label = { Text(if (isThai) "PromptPay QR (เบอร์โทร / เลขภาษี)" else "PromptPay ID") },
                            leadingIcon = { Icon(Icons.Default.QrCode2, contentDescription = null) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("settings_promptpay_input")
                        )

                        Text(
                            text = if (isThai) "ค่าเริ่มต้นธุรกิจ (สำหรับสูตรอาหารและเมนูใหม่)" else "Business Defaults for New Recipes",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 4.dp)
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = gpText,
                                onValueChange = { gpText = it },
                                label = { Text("GP เดลิเวอรี (%)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("default_gp_input")
                            )
                            OutlinedTextField(
                                value = vatText,
                                onValueChange = { vatText = it },
                                label = { Text("VAT บน GP (%)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("default_vat_input")
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = overheadText,
                                onValueChange = { overheadText = it },
                                label = { Text("Overhead (%)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("default_overhead_input")
                            )
                            OutlinedTextField(
                                value = targetFcText,
                                onValueChange = { targetFcText = it },
                                label = { Text("เป้า Food Cost (%)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("default_fc_input")
                            )
                        }

                        Button(
                            onClick = {
                                val executeSave = {
                                    onSaveShopProfile(storeNameText, storeIdText, storeAddressText, storePhoneText, promptPayIdText)
                                    onSaveBusinessDefaults(
                                        gpText.toDoubleOrNull() ?: 30.0,
                                        vatText.toDoubleOrNull() ?: 7.0,
                                        overheadText.toDoubleOrNull() ?: 10.0,
                                        targetFcText.toDoubleOrNull() ?: 35.0
                                    )
                                }
                                if (promptPayIdText.isNotBlank()) {
                                    pendingDisclosure = PrivacyDisclosureType.PROMPTPAY_ID to executeSave
                                } else {
                                    executeSave()
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(46.dp).testTag("save_shop_profile_button")
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(if (isThai) "บันทึกข้อมูลร้านค้า & ค่าเริ่มต้น" else "Save Shop Profile & Defaults")
                        }
                    }
                }
            }
        }

        // ==========================================
        // 3. แพ็กเกจและสิทธิ์การใช้งาน (Plan & Entitlements) - Ad-Free
        // ==========================================
        item {
            LedgerCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                                imageVector = Icons.Default.WorkspacePremium,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                            Column {
                                Text(
                                    text = if (isThai) "3. แพ็กเกจและสิทธิ์การใช้งาน (Plan Entitlements)" else "3. Plan Entitlements",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "แพ็กเกจปัจจุบัน: ${uiState.planEntitlements.effectiveTier.label(uiState.language)} (${uiState.planEntitlements.effectiveTier.shortPrice(uiState.language)})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(onClick = { expandSection3 = !expandSection3 }) {
                            Icon(
                                imageVector = if (expandSection3) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = null
                            )
                        }
                    }

                    if (expandSection3) {
                        HorizontalDivider()
                        PlanEntitlementsCard(
                            entitlements = uiState.planEntitlements,
                            mainMenuCount = uiState.regularMenus.size,
                            ingredientCount = uiState.ingredients.size,
                            language = uiState.language,
                            onSelectSimulatedTier = onSelectSimulatedTier,
                            onPreviewBillingUpgrade = onPreviewBillingUpgrade,
                            embedded = true,
                            billingState = uiState.billingState,
                            onRestorePurchases = onRestorePurchases
                        )
                    }
                }
            }
        }

        // ==========================================
        // 4. ระบบแนะนำเพื่อนและอุปกรณ์แนะนำ (Referral & Recommended Gear)
        // ==========================================
        item {
            LedgerCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                                imageVector = Icons.Default.CardGiftcard,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                            Column {
                                Text(
                                    text = if (isThai) "4. ระบบแนะนำเพื่อน & อุปกรณ์แนะนำ (Referral & Gear)" else "4. Referral & Recommended Gear",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (isThai) "รับ Pro ฟรี 7 วัน และเลือกดูอุปกรณ์ร้านค้าคุณภาพ" else "7-day Pro bonus & curated equipment",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(onClick = { expandSection4 = !expandSection4 }) {
                            Icon(
                                imageVector = if (expandSection4) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = null
                            )
                        }
                    }

                    if (expandSection4) {
                        HorizontalDivider()
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = referralGearTab == 0,
                                onClick = { referralGearTab = 0 },
                                label = { Text(if (isThai) "รหัสแนะนำเพื่อน" else "Referral Program") },
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = referralGearTab == 1,
                                onClick = { referralGearTab = 1 },
                                label = { Text(if (isThai) "อุปกรณ์แนะนำสำหรับร้าน" else "Recommended Gear") },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (referralGearTab == 0) {
                            val myReferralCode = profile?.referralCode?.takeIf { it.isNotBlank() }
                                ?: ReferralEngine.generateReferralCode(uiState.session.userId)
                            ReferralProgramCard(
                                referralCode = myReferralCode,
                                referredBy = profile?.referredBy.orEmpty(),
                                referralCount = profile?.referralCount ?: 0,
                                language = uiState.language,
                                onApplyReferralCode = onApplyReferralCode,
                                embedded = true
                            )
                        } else {
                            if (uiState.recommendedItems.isNotEmpty()) {
                                RecommendedGearSection(
                                    items = uiState.recommendedItems,
                                    language = uiState.language
                                )
                            } else {
                                Text(
                                    if (isThai) "กำลังโหลดรายการอุปกรณ์..." else "Loading gear catalog...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // ==========================================
        // 5. ภาษาและการตั้งค่าทั่วไปของแอป (Language & App Preferences)
        // ==========================================
        item {
            LedgerCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                                imageVector = Icons.Default.Translate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                            Column {
                                Text(
                                    text = if (isThai) "5. ภาษาและการตั้งค่าทั่วไป (Language & Preferences)" else "5. Language & Preferences",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = strings.languageSettingSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(onClick = { expandSection5 = !expandSection5 }) {
                            Icon(
                                imageVector = if (expandSection5) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = null
                            )
                        }
                    }

                    if (expandSection5) {
                        HorizontalDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(strings.languageSettingTitle, style = MaterialTheme.typography.titleSmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                AppLanguage.entries.forEach { lang ->
                                    FilterChip(
                                        selected = uiState.language == lang,
                                        onClick = { onSelectLanguage(lang) },
                                        label = { Text(lang.label) },
                                        modifier = Modifier.testTag("settings_lang_${lang.code}")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // ==========================================
        // 6. ความเป็นส่วนตัวและกฎหมาย (PDPA & Legal Privacy Center)
        // ==========================================
        item {
            PdpaPrivacySettingsCard(
                consentState = uiState.pdpaConsent,
                language = uiState.language,
                expanded = expandSection6,
                onToggleExpand = { expandSection6 = !expandSection6 },
                onOpenLegalDocument = { doc -> activeLegalDoc = doc },
                onUpdateConsent = onUpdatePdpaConsent,
                onWithdrawOptionalConsents = onWithdrawOptionalConsents,
                onExportPortabilityJson = {
                    pendingDisclosure = PrivacyDisclosureType.STORAGE_EXPORT to {
                        val filename = "shop_manager_data_export_${System.currentTimeMillis()}.json"
                        exportBackupLauncher.launch(filename)
                    }
                },
                onExportPortabilityCsv = {
                    pendingDisclosure = PrivacyDisclosureType.STORAGE_EXPORT to {
                        val filename = "shop_manager_data_export_${System.currentTimeMillis()}.csv"
                        exportCsvLauncher.launch(filename)
                    }
                },
                onRequestEraseAllData = { showEraseDialog = true }
            )
        }

        // Export PDF Section
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(if (isThai) "ส่งออกใบสรุปสูตรมาตรฐาน (PDF)" else "Export Standard Recipe PDF", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                if (!uiState.planEntitlements.canExportRecipePdf) {
                    Text(
                        text = if (isThai) "ฟีเจอร์สำหรับแพ็กเกจ Pro / Lifetime (หรือรับสิทธิ์ทดลอง 7 วันด้วยรหัสแนะนำ)"
                        else "Included in Pro / Lifetime (or 7-day referral bonus)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        items(uiState.menus, key = { "pdf-${it.id}" }) { menu ->
            val analysis = uiState.analysesByMenuId[menu.id]
            if (analysis != null) {
                LedgerCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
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
                            modifier = Modifier.height(42.dp).testTag("export_pdf_${menu.id}")
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text(if (uiState.planEntitlements.canExportRecipePdf) "ส่งออก PDF" else "PDF (Pro)")
                        }
                    }
                }
            }
        }
    }
    }

    pendingDisclosure?.let { (type, action) ->
        ProminentDisclosureDialog(
            type = type,
            language = uiState.language,
            onConfirm = {
                pendingDisclosure = null
                action()
            },
            onDismiss = { pendingDisclosure = null }
        )
    }

    activeLegalDoc?.let { docType ->
        LegalDocumentDialog(
            documentType = docType,
            initialLanguage = uiState.language,
            onDismiss = { activeLegalDoc = null }
        )
    }

    if (showEraseDialog) {
        DataErasureConfirmationDialog(
            language = uiState.language,
            isDriveConnected = PersonalDriveBackupService.isDriveConnected(context),
            isProcessing = uiState.isErasingData,
            onConfirmEraseAll = {
                if (PersonalDriveBackupService.isDriveConnected(context)) {
                    triggerDriveAction(PendingDriveAction.ERASE_ALL)
                } else {
                    showEraseDialog = false
                    onEraseAllUserData(credentialManager, null)
                }
            },
            onDismiss = { showEraseDialog = false }
        )
    }
}
