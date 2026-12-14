package com.example.data.repository

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import com.example.data.local.SessionPreferences
import com.example.data.local.dao.MenuCostDao
import com.example.data.local.dao.ShopOperationsDao
import com.example.data.local.entity.PdpaConsentEntity
import com.example.data.remote.PersonalDriveBackupService
import com.example.domain.model.PdpaConsentState
import com.example.domain.model.PdpaConstants
import com.example.util.LocalBackupManager
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID

class PdpaRepository(
    private val appContext: Context,
    private val dao: MenuCostDao,
    private val opsDao: ShopOperationsDao?,
    private val sessionPrefs: SessionPreferences
) {
    /**
     * Emits `null` only if no valid current-version consent record exists yet in Room,
     * or the resolved [PdpaConsentState] once loaded.
     */
    val consentStateFlow: Flow<PdpaConsentState> = dao.observeLatestPdpaConsent().map { entity ->
        if (entity == null || entity.policyVersion != PdpaConstants.CURRENT_POLICY_VERSION) {
            PdpaConsentState(hasConsented = false)
        } else {
            PdpaConsentState(
                hasConsented = true,
                policyVersion = entity.policyVersion,
                strictlyNecessary = entity.strictlyNecessary,
                cloudBackupConsent = entity.cloudBackupConsent,
                diagnosticsConsent = entity.diagnosticsConsent,
                actionType = entity.actionType,
                consentedAt = entity.consentedAt
            )
        }
    }

    suspend fun saveConsent(
        userId: String,
        cloudBackupConsent: Boolean,
        diagnosticsConsent: Boolean,
        actionType: String
    ) {
        val now = System.currentTimeMillis()
        val entity = PdpaConsentEntity(
            id = UUID.randomUUID().toString(),
            userId = userId,
            policyVersion = PdpaConstants.CURRENT_POLICY_VERSION,
            strictlyNecessary = true,
            cloudBackupConsent = cloudBackupConsent,
            diagnosticsConsent = diagnosticsConsent,
            actionType = actionType,
            consentedAt = now
        )
        dao.insertPdpaConsent(entity)
        PersonalDriveBackupService.setCloudBackupConsent(appContext, cloudBackupConsent)
        PersonalDriveBackupService.setDiagnosticsConsent(appContext, diagnosticsConsent)
        if (!cloudBackupConsent) {
            PersonalDriveBackupService.markDriveConnected(appContext, false)
        }
        LocalBackupManager.autoSaveLocal(appContext, dao, opsDao)
    }

    suspend fun withdrawOptionalConsents(userId: String) {
        saveConsent(
            userId = userId,
            cloudBackupConsent = false,
            diagnosticsConsent = false,
            actionType = "withdrawn"
        )
    }

    /**
     * Right to Erasure (PDPA):
     * 1. Deletes `shop_manager_backup.json` from personal Google Drive `appDataFolder` (if authorized)
     * 2. Deletes local internal auto-backup file and preferences
     * 3. Wipes all tables in local Room database
     * 4. Resets DataStore session, clears Credential Manager state, and signs out Firebase Auth
     */
    suspend fun eraseAllUserDataAndAccount(
        credentialManager: CredentialManager,
        driveAccessToken: String? = null
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            val driveDeleted = if (!driveAccessToken.isNullOrBlank()) {
                PersonalDriveBackupService.deletePersonalDriveBackup(appContext, driveAccessToken).isSuccess
            } else {
                PersonalDriveBackupService.trySilentDeleteDriveBackup(appContext)
            }

            LocalBackupManager.deleteLocalAutoBackup(appContext)
            appContext.getSharedPreferences(PersonalDriveBackupService.PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .clear()
                .apply()

            dao.clearAllMenuCostTables()
            opsDao?.clearAllOperationsTables()
            sessionPrefs.clearSession()

            withContext(NonCancellable + Dispatchers.Main.immediate) {
                runCatching { credentialManager.clearCredentialState(ClearCredentialStateRequest()) }
                runCatching { Firebase.auth.signOut() }
            }
            driveDeleted
        }
    }
}
