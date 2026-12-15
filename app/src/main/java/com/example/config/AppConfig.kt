package com.example.config

import android.content.Context
import com.example.BuildConfig

object AppConfig {
    const val GOOGLE_WEB_CLIENT_ID_ENV: String = BuildConfig.GOOGLE_WEB_CLIENT_ID
    const val ANDROID_CLIENT_ID_ENV: String = BuildConfig.ANDROID_CLIENT_ID

    const val DRIVE_APP_DATA_SCOPE: String = "https://www.googleapis.com/auth/drive.appdata"
    const val DRIVE_BACKUP_FILENAME: String = "shop_manager_backup.json"
    const val LOCAL_AUTO_BACKUP_FILENAME: String = "auto_backup_latest.json"

    fun resolveGoogleWebClientId(context: Context): String {
        val fromEnv = GOOGLE_WEB_CLIENT_ID_ENV.trim()
        if (fromEnv.isNotBlank() && !fromEnv.startsWith("YOUR_GOOGLE_WEB_CLIENT_ID")) {
            return fromEnv
        }
        val resId = context.resources.getIdentifier(
            "default_web_client_id",
            "string",
            context.packageName
        )
        if (resId != 0) {
            return runCatching { context.getString(resId) }.getOrDefault("")
        }
        return ""
    }

    fun hasCustomClientIdsConfigured(): Boolean {
        val webOk = GOOGLE_WEB_CLIENT_ID_ENV.isNotBlank() &&
            !GOOGLE_WEB_CLIENT_ID_ENV.startsWith("YOUR_GOOGLE_WEB_CLIENT_ID")
        val androidOk = ANDROID_CLIENT_ID_ENV.isNotBlank() &&
            !ANDROID_CLIENT_ID_ENV.startsWith("YOUR_ANDROID_CLIENT_ID")
        return webOk && androidOk
    }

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
