# Shop Manager — Production Setup Guide

This guide explains how to configure Google Sign-In, Personal Google Drive (`appDataFolder`) backup, Google Play Billing subscriptions/buyout, and release builds before publishing to Google Play.

---

## 1. Secrets & Client ID Configuration (`GOOGLE_WEB_CLIENT_ID`, `ANDROID_CLIENT_ID`)

All client IDs and build-time secrets are read from **AI Studio Secrets** (injected into `BuildConfig` via the Secrets Gradle Plugin from `.env` / `.env.example`) and centralized in `app/src/main/java/com/example/config/AppConfig.kt`.

1. Open the **Secrets panel in AI Studio** (do **not** create or edit `local.properties`).
2. Add or update the following keys:
   - `GOOGLE_WEB_CLIENT_ID` — Web application OAuth 2.0 Client ID (used by `CredentialManager` Google Sign-In and Firebase Auth).
   - `ANDROID_CLIENT_ID` — Android OAuth 2.0 Client ID bound to your package name (`com.aistudio.menucost.kqzrmp`) and SHA-1 fingerprint.
3. Verify `app/google-services.json` is synchronized with your Firebase project so `default_web_client_id` matches your OAuth configuration as a fallback.

---

## 2. Registering Android SHA-1 & Package Name

1. Retrieve your debug/release signing SHA-1 fingerprint:
   ```bash
   ./gradlew signingReport
   ```
   For Google Play App Signing releases, copy the **App signing key certificate SHA-1** from **Google Play Console → Setup → App signing**.
2. In **Google Cloud Console → APIs & Services → Credentials**:
   - Create/verify an **Android OAuth 2.0 Client ID** with:
     - Package name: `com.aistudio.menucost.kqzrmp`
     - SHA-1 certificate fingerprint
   - Create/verify a **Web application OAuth 2.0 Client ID** (set as `GOOGLE_WEB_CLIENT_ID`).
3. Also add the SHA-1 fingerprint in **Firebase Console → Project Settings → Your Apps**.

---

## 3. Enabling Google Drive API (`appDataFolder` Personal Cloud Backup)

Shop Manager uses **Room Database** as the offline-first Single Source of Truth and backs up `shop_manager_backup.json` to each customer's own hidden Google Drive `appDataFolder` (zero central database cost; 100% customer-owned data).

1. In **Google Cloud Console → APIs & Services → Library**, search for **Google Drive API** and click **Enable**.
2. Go to **Google Auth Platform / OAuth consent screen**:
   - Configure app name, support email, and developer contact email.
   - Under **Scopes**, add:
     - `https://www.googleapis.com/auth/drive.appdata`
3. While testing before verification, add your test Google accounts under **Audience → Test users**.
4. Inside the app, go to **ตั้งค่า (Settings) → บัญชีส่วนตัวและการซิงก์** and tap **สำรองขึ้น Drive** or **กู้คืนจาก Drive** to grant `drive.appdata` consent via `AuthorizationClient`.

---

## 4. Google Play Billing Setup (`PlayBillingManager`)

App plan upgrades use **Google Play Billing** exclusively (`com.android.billingclient:billing-ktx`) with **zero ads**.

Create the following products in **Google Play Console → Monetize with Play → Products** matching `AppConfig.PlayBillingProductIds`:

| Plan Tier | Product Type | Exact Product ID | Suggested Price |
| :--- | :--- | :--- | :--- |
| พื้นฐาน (Basic) | Subscription | `plan_basic_monthly` | ฿179 / month (Base plan: monthly) |
| โปร (Pro) | Subscription | `plan_pro_monthly` | ฿299 / month (Base plan: monthly) |
| ตลอดชีพ (Lifetime) | One-time product | `plan_lifetime_onetime` | ฿799 (Non-consumable) |

- Always test purchases using **License Testers** in Play Console (Internal Testing track).
- The Settings screen includes **กู้คืนการซื้อ (Restore Purchases)** backed by `queryPurchasesAsync(SUBS & INAPP)` and automatic purchase acknowledgement.

---

## 5. Payment Separation Policy (Play Policy Compliance)

- **App Subscriptions & Lifetime Unlock**: Handled strictly through **Google Play Billing** (`PlayBillingManager`).
- **POS Retail Checkout (PromptPay EMVCo QR)**: Used strictly inside the POS screen (`PosScreen`) for physical store customers paying for food/retail orders directly to the merchant's configured PromptPay ID. Never use PromptPay or external links to sell app plan tiers.

---

## 6. Building the Release Android App Bundle (`.aab`)

1. Ensure `GOOGLE_WEB_CLIENT_ID` and `ANDROID_CLIENT_ID` are set in Secrets and `versionCode` / `versionName` in `app/build.gradle.kts` are updated.
2. Build the signed release `.aab` via Gradle or AI Studio export menu:
   ```bash
   ./gradlew bundleRelease
   ```
3. Upload the generated `.aab` from `app/build/outputs/bundle/release/app-release.aab` to **Google Play Console → Internal testing** before production rollout.
