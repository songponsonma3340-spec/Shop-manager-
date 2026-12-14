package com.example.data.remote

import android.content.Context
import android.content.Intent
import android.content.IntentSender
import com.example.config.AppConfig
import com.example.data.local.dao.MenuCostDao
import com.example.data.local.dao.ShopOperationsDao
import com.example.util.LocalBackupManager
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

sealed class DriveAuthOutcome {
    data class Authorized(val accessToken: String) : DriveAuthOutcome()
    data class NeedsConsent(val intentSender: IntentSender) : DriveAuthOutcome()
    data class Failed(val message: String) : DriveAuthOutcome()
}

/**
 * Production Google Drive API v3 backup client targeting ONLY the user's hidden
 * personal `appDataFolder` (`https://www.googleapis.com/auth/drive.appdata`).
 *
 * Zero central server cost — every customer owns and stores their own backup JSON.
 */
object PersonalDriveBackupService {
    const val PREFS_NAME = "shop_manager_prefs"
    private const val KEY_DRIVE_CONNECTED = "drive_appdata_connected"
    private const val KEY_LAST_DRIVE_SYNC = "last_drive_sync_time"
    private const val KEY_CLOUD_BACKUP_CONSENT = "pdpa_cloud_backup_consent"
    private const val KEY_DIAGNOSTICS_CONSENT = "pdpa_diagnostics_consent"

    private const val DRIVE_FILES_URL = "https://www.googleapis.com/drive/v3/files"
    private const val DRIVE_UPLOAD_URL = "https://www.googleapis.com/upload/drive/v3/files"

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .build()
    }

    fun isDriveConnected(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_DRIVE_CONNECTED, false)
    }

    fun hasCloudBackupConsent(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_CLOUD_BACKUP_CONSENT, false)
    }

    fun setCloudBackupConsent(context: Context, granted: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_CLOUD_BACKUP_CONSENT, granted)
            .apply()
    }

    fun setDiagnosticsConsent(context: Context, granted: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_DIAGNOSTICS_CONSENT, granted)
            .apply()
    }

    fun getLastDriveSyncTime(context: Context): Long {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getLong(KEY_LAST_DRIVE_SYNC, 0L)
    }

    private fun markDriveSyncSuccess(context: Context, timestamp: Long) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_DRIVE_CONNECTED, true)
            .putLong(KEY_LAST_DRIVE_SYNC, timestamp)
            .apply()
    }

    fun markDriveConnected(context: Context, connected: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_DRIVE_CONNECTED, connected)
            .apply()
    }

    /**
     * Checks existing OAuth authorization for `drive.appdata` or returns an [IntentSender]
     * to launch Google's official OAuth consent sheet.
     */
    suspend fun authorizeDriveAccess(context: Context): DriveAuthOutcome {
        return try {
            val request = AuthorizationRequest.builder()
                .setRequestedScopes(listOf(Scope(AppConfig.DRIVE_APP_DATA_SCOPE)))
                .build()
            val result = Identity.getAuthorizationClient(context)
                .authorize(request)
                .await()
            if (result.hasResolution()) {
                val pendingIntent = result.pendingIntent
                if (pendingIntent != null) {
                    DriveAuthOutcome.NeedsConsent(pendingIntent.intentSender)
                } else {
                    DriveAuthOutcome.Failed("Google Drive authorization required but PendingIntent was null")
                }
            } else {
                val token = result.accessToken
                if (!token.isNullOrBlank()) {
                    markDriveConnected(context, true)
                    DriveAuthOutcome.Authorized(token)
                } else {
                    DriveAuthOutcome.Failed("ไม่ได้รับ Access Token จาก Google Drive")
                }
            }
        } catch (e: Exception) {
            DriveAuthOutcome.Failed(e.localizedMessage ?: "ไม่สามารถขอสิทธิ์ Google Drive ได้")
        }
    }

    fun extractAccessTokenFromIntent(context: Context, intent: Intent?): Result<String> {
        return runCatching {
            val authResult = Identity.getAuthorizationClient(context)
                .getAuthorizationResultFromIntent(intent)
            val token = authResult.accessToken
            if (token.isNullOrBlank()) {
                throw IllegalStateException("ไม่ได้รับสิทธิ์เข้าถึง Google Drive appDataFolder")
            }
            markDriveConnected(context, true)
            token
        }
    }

    /**
     * Uploads `shop_manager_backup.json` into the user's hidden personal Google Drive `appDataFolder`.
     * Updates the existing file via `PATCH` if found, or creates a new file via `POST`.
     */
    suspend fun syncToPersonalDrive(
        context: Context,
        accessToken: String,
        dao: MenuCostDao,
        opsDao: ShopOperationsDao?
    ): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            val backupJson = LocalBackupManager.exportToJsonString(dao, opsDao)
            val existingFileId = findBackupFileId(accessToken)
            val jsonMediaType = "application/json; charset=utf-8".toMediaType()

            val metadataJson = JSONObject().apply {
                put("name", AppConfig.DRIVE_BACKUP_FILENAME)
                put("mimeType", "application/json")
                if (existingFileId == null) {
                    put("parents", org.json.JSONArray(listOf("appDataFolder")))
                }
            }.toString()

            val multipartBody = MultipartBody.Builder()
                .setType("multipart/related".toMediaType())
                .addPart(metadataJson.toRequestBody(jsonMediaType))
                .addPart(backupJson.toRequestBody(jsonMediaType))
                .build()

            val requestBuilder = Request.Builder()
                .header("Authorization", "Bearer $accessToken")

            val request = if (existingFileId != null) {
                requestBuilder
                    .url("$DRIVE_UPLOAD_URL/$existingFileId?uploadType=multipart&fields=id,modifiedTime")
                    .patch(multipartBody)
                    .build()
            } else {
                requestBuilder
                    .url("$DRIVE_UPLOAD_URL?uploadType=multipart&fields=id,modifiedTime")
                    .post(multipartBody)
                    .build()
            }

            httpClient.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException("Google Drive sync failed (${response.code}): ${rawBody.take(180)}")
                }
            }
            val now = System.currentTimeMillis()
            markDriveSyncSuccess(context, now)
            now
        }
    }

    /**
     * Fetches the latest `shop_manager_backup.json` from the user's personal Google Drive `appDataFolder`
     * and restores all records into the local Room database.
     */
    suspend fun restoreFromPersonalDrive(
        context: Context,
        accessToken: String,
        dao: MenuCostDao,
        opsDao: ShopOperationsDao?,
        currentUserId: String
    ): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            val fileId = findBackupFileId(accessToken)
                ?: throw IllegalStateException("ไม่พบไฟล์สำรองใน Google Drive (appDataFolder) ของบัญชีนี้")

            val downloadReq = Request.Builder()
                .url("$DRIVE_FILES_URL/$fileId?alt=media")
                .header("Authorization", "Bearer $accessToken")
                .get()
                .build()

            val backupJson = httpClient.newCall(downloadReq).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException("ดาวน์โหลดไฟล์จาก Google Drive ไม่สำเร็จ (${response.code})")
                }
                body
            }

            val exportedAt = LocalBackupManager.restoreFromJsonString(
                jsonString = backupJson,
                dao = dao,
                opsDao = opsDao,
                currentUserId = currentUserId
            ).getOrThrow()
            markDriveSyncSuccess(context, System.currentTimeMillis())
            exportedAt
        }
    }

    /**
     * Silent background sync used when data changes or app goes to background (`onStop`).
     * Runs ONLY when the user has granted PDPA Cloud Backup consent AND Drive `appDataFolder` consent.
     */
    suspend fun trySilentBackgroundSync(
        context: Context,
        dao: MenuCostDao,
        opsDao: ShopOperationsDao?
    ): Boolean {
        if (!hasCloudBackupConsent(context) || !isDriveConnected(context)) return false
        return when (val auth = authorizeDriveAccess(context)) {
            is DriveAuthOutcome.Authorized -> {
                syncToPersonalDrive(context, auth.accessToken, dao, opsDao).isSuccess
            }
            else -> false
        }
    }

    /**
     * Silent auto-restore when logging into a fresh device if user granted cloud backup & `drive.appdata`.
     */
    suspend fun trySilentRestoreIfAvailable(
        context: Context,
        dao: MenuCostDao,
        opsDao: ShopOperationsDao?,
        currentUserId: String
    ): Result<Long>? {
        if (!hasCloudBackupConsent(context)) return null
        val auth = authorizeDriveAccess(context)
        if (auth !is DriveAuthOutcome.Authorized) return null
        return restoreFromPersonalDrive(
            context = context,
            accessToken = auth.accessToken,
            dao = dao,
            opsDao = opsDao,
            currentUserId = currentUserId
        )
    }

    /**
     * Deletes `shop_manager_backup.json` inside the user's Google Drive `appDataFolder`
     * for PDPA Right to Erasure.
     */
    suspend fun deletePersonalDriveBackup(
        context: Context,
        accessToken: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val fileId = findBackupFileId(accessToken)
            if (fileId != null) {
                val req = Request.Builder()
                    .url("$DRIVE_FILES_URL/$fileId")
                    .header("Authorization", "Bearer $accessToken")
                    .delete()
                    .build()
                httpClient.newCall(req).execute().use { response ->
                    if (!response.isSuccessful && response.code != 404) {
                        throw IllegalStateException("ลบไฟล์ใน Google Drive ไม่สำเร็จ (${response.code})")
                    }
                }
            }
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_DRIVE_CONNECTED, false)
                .putLong(KEY_LAST_DRIVE_SYNC, 0L)
                .apply()
        }
    }

    suspend fun trySilentDeleteDriveBackup(context: Context): Boolean {
        if (!isDriveConnected(context)) return false
        return when (val auth = authorizeDriveAccess(context)) {
            is DriveAuthOutcome.Authorized -> {
                deletePersonalDriveBackup(context, auth.accessToken).isSuccess
            }
            else -> false
        }
    }

    private fun findBackupFileId(accessToken: String): String? {
        val query = URLEncoder.encode(
            "name = '${AppConfig.DRIVE_BACKUP_FILENAME}' and trashed = false",
            "UTF-8"
        )
        val url = "$DRIVE_FILES_URL?spaces=appDataFolder&q=$query&fields=files(id,name,modifiedTime)&orderBy=modifiedTime%20desc&pageSize=1"
        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()

        httpClient.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("ไม่สามารถค้นหาไฟล์ใน Google Drive (${response.code}): ${body.take(160)}")
            }
            val json = JSONObject(body)
            val files = json.optJSONArray("files") ?: return null
            if (files.length() == 0) return null
            return files.getJSONObject(0).optString("id").takeIf { it.isNotBlank() }
        }
    }
}
