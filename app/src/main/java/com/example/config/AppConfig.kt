package com.example.config

import android.content.Context
import com.example.BuildConfig
import com.example.R

/**
 * Centralized production configuration for Google Identity, Personal Google Drive appDataFolder,
 * and Google Play Console Billing Product IDs.
 *
 * All OAuth Client IDs can be supplied cleanly via AI Studio Secrets / `.env` (injected into
 * [BuildConfig]) or via Firebase `google-services.json` (`R.string.default_web_client_id`).
 */
object AppConfig {
    /**
     * Web Application OAuth 2.0 Client ID from Google Cloud Console.
     * Used by Credential Manager (`GetSignInWithGoogleOption` / `GetGoogleIdOption`) and
     * offline authorization flows.
     */
    const val GOOGLE_WEB_CLIENT_ID_ENV: String = BuildConfig.GOOGLE_WEB_CLIENT_ID

    /**
     * Android OAuth 2.0 Client ID (bound to Package Name + SHA-1 Fingerprint) from Google Cloud Console.
     */
    const val ANDROID_CLIENT_ID_ENV: String = BuildConfig.ANDROID_CLIENT_ID

    /**
     * Hidden app-private personal Google Drive storage scope.
     * The app can ONLY read/write its own backup files inside the user's hidden `appDataFolder`.
     */
    const val DRIVE_APP_DATA_SCOPE: String = "https://www.googleapis.com/auth/drive.appdata"

    /**
     * Backup filename stored in the user's personal Google Drive `appDataFolder`.
     */
    const val DRIVE_BACKUP_FILENAME: String = "shop_manager_backup.json"

    /**
     * Local auto-backup filename kept on internal storage for offline-first durability.
     */
    const val LOCAL_AUTO_BACKUP_FILENAME: String = "auto_backup_latest.json"

    /**
     * Resolves the active Google Web Client ID:
     * 1) Explicit `GOOGLE_WEB_CLIENT_ID` from Secrets / `.env` (if not a placeholder)
     * 2) Auto-generated `R.string.default_web_client_id` from `google-services.json`
     */
    fun resolveGoogleWebClientId(context: Context): String {
        val fromEnv = GOOGLE_WEB_CLIENT_ID_ENV.trim()
        if (fromEnv.isNotBlank() && !fromEnv.startsWith("YOUR_GOOGLE_WEB_CLIENT_ID")) {
            return fromEnv
        }
        return runCatching { context.getString(R.string.default_web_client_id) }.getOrDefault("")
    }

    fun hasCustomClientIdsConfigured(): Boolean {
        val webOk = GOOGLE_WEB_CLIENT_ID_ENV.isNotBlank() &&
            !GOOGLE_WEB_CLIENT_ID_ENV.startsWith("YOUR_GOOGLE_WEB_CLIENT_ID")
        val androidOk = ANDROID_CLIENT_ID_ENV.isNotBlank() &&
            !ANDROID_CLIENT_ID_ENV.startsWith("YOUR_ANDROID_CLIENT_ID")
        return webOk && androidOk
    }

    /**
     * Exact Product IDs registered in Google Play Console:
     * - Subscriptions: `plan_basic_monthly`, `plan_pro_monthly`
     * - One-time In-App Product: `plan_lifetime_onetime`
     */
    object PlayBillingProductIds {
        const val PLAN_BASIC_MONTHLY = "plan_basic_monthly"
        const val PLAN_PRO_MONTHLY = "plan_pro_monthly"
        const val PLAN_LIFETIME_ONETIME = "plan_lifetime_onetime"

        val SUBSCRIPTION_IDS: List<String> = listOf(PLAN_BASIC_MONTHLY, PLAN_PRO_MONTHLY)
        val ONE_TIME_IDS: List<String> = listOf(PLAN_LIFETIME_ONETIME)
    }

    const val PRIVACY_POLICY_URL: String = LegalConfig.PRIVACY_POLICY_URL
    const val TERMS_URL: String = LegalConfig.TERMS_URL
}
