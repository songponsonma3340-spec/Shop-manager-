package com.example.config

import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Centralized public URLs for Privacy Policy and Terms of Service.
 *
 * Update [PRIVACY_POLICY_URL] and [TERMS_URL] in this single file once you host
 * `public/privacy-policy.html` and `public/terms.html` on GitHub Pages, Vercel, or your domain,
 * and paste [PRIVACY_POLICY_URL] into Google Play Console -> App content -> Privacy policy.
 */
object LegalConfig {
    const val APP_BRAND_NAME = "ChefCost Pro"

    const val PRIVACY_POLICY_URL =
        "https://ais-pre-zyt3tu7pa3tyaaiaf7tops-1067555157030.asia-southeast1.run.app/privacy-policy"

    const val TERMS_URL =
        "https://ais-pre-zyt3tu7pa3tyaaiaf7tops-1067555157030.asia-southeast1.run.app/terms"

    fun openExternalUrl(context: Context, url: String): Result<Unit> = runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
