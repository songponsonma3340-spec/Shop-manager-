package com.example.domain.model

enum class PrivacyDisclosureType(
    val titleTh: String,
    val titleEn: String,
    val purposeTh: String,
    val purposeEn: String,
    val storageTh: String,
    val storageEn: String,
    val sharingTh: String,
    val sharingEn: String
) {
    GOOGLE_DRIVE_APPDATA(
        titleTh = "การเข้าถึง Google Drive ส่วนตัว (appDataFolder)",
        titleEn = "Personal Google Drive Access (appDataFolder)",
        purposeTh = "ใช้สำหรับอัปโหลดไฟล์สำรองข้อมูลร้านค้า (shop_manager_backup.json) และกู้คืนข้อมูลข้ามเครื่องเมื่อคุณสั่งการหรือเปิดใช้งานการซิงก์อัตโนมัติ",
        purposeEn = "Used solely to back up and restore your store database (shop_manager_backup.json) across devices.",
        storageTh = "แอปเข้าถึงเฉพาะโฟลเดอร์ลับที่ซ่อนไว้สำหรับแอปนี้เท่านั้น (appDataFolder) ไม่สามารถมองเห็น อ่าน หรือแก้ไขไฟล์ส่วนตัวอื่นใน Google Drive ของคุณได้",
        storageEn = "Access is strictly scoped to this app's hidden appDataFolder. The app cannot view, read, or alter any other files in your Drive.",
        sharingTh = "ข้อมูลไม่ถูกส่งผ่านเซิร์ฟเวอร์กลางของผู้พัฒนา และไม่มีการแชร์ให้บุคคลที่สาม คุณเป็นเจ้าของไฟล์ข้อมูล 100%",
        sharingEn = "No developer-hosted central server receives your data and nothing is shared with third parties."
    ),
    CAMERA_BARCODE(
        titleTh = "การขอใช้กล้อง (Camera / Photo Capture)",
        titleEn = "Camera Permission Disclosure",
        purposeTh = "ใช้สำหรับสแกนบาร์โค้ดสินค้าหรือถ่ายภาพวัตถุดิบ/เมนูเพื่อประกอบการจัดการคลังภายในร้านเท่านั้น",
        purposeEn = "Used solely for scanning product barcodes or capturing ingredient/menu photos inside your store catalog.",
        storageTh = "ภาพและรหัสบาร์โค้ดถูกบันทึกไว้ในพื้นที่จัดเก็บภายในเครื่องของคุณเท่านั้น ไม่มีการอัปโหลดภาพไปยังเซิร์ฟเวอร์ภายนอก",
        storageEn = "Captured photos and scanned barcodes remain stored locally on your device without external server uploads.",
        sharingTh = "ไม่มีการแชร์ภาพหรือข้อมูลกล้องให้บุคคลที่สาม หรือใช้เพื่อการโฆษณา",
        sharingEn = "Never shared with third parties or used for advertising."
    ),
    STORAGE_EXPORT(
        titleTh = "การบันทึกและส่งออกไฟล์เอกสาร (Storage / Share)",
        titleEn = "Document Export & File Access",
        purposeTh = "ใช้เพื่อสร้างไฟล์ใบสรุปสูตรอาหาร (PDF), ใบเสร็จ POS, รายงานการเงิน (PDF/CSV) หรือไฟล์สำรองข้อมูล (JSON) ตามที่ผู้ใช้กดสั่ง",
        purposeEn = "Used only when you request to save or share recipe PDFs, POS receipts, financial reports (PDF/CSV), or JSON backups.",
        storageTh = "ดำเนินการผ่านตัวเลือกไฟล์ระบบ Android (Storage Access Framework / Share Sheet) เฉพาะไฟล์ที่กำลังส่งออก แอปไม่สามารถอ่านไฟล์ส่วนตัวอื่นในเครื่องได้",
        storageEn = "Uses Android's system file picker and share sheet solely for the exported document without scanning other device files.",
        sharingTh = "ไฟล์จะถูกส่งไปยังตำแหน่งหรือแอปที่คุณเลือกด้วยตนเองเท่านั้น ไม่มีการเก็บสำเนาบนเซิร์ฟเวอร์ภายนอก",
        sharingEn = "Files are delivered only to the destination or app you explicitly choose."
    ),
    PROMPTPAY_ID(
        titleTh = "ข้อมูล PromptPay (เบอร์โทร / เลขผู้เสียภาษี)",
        titleEn = "PromptPay ID / Tax ID Privacy",
        purposeTh = "ใช้สำหรับสร้างรหัส QR Code มาตรฐาน EMVCo PromptPay บนหน้าจอขายหน้าร้าน POS เพื่อให้ลูกค้าสแกนชำระค่าสินค้าเข้าบัญชีร้านค้าของคุณโดยตรง",
        purposeEn = "Used strictly to generate standard EMVCo PromptPay QR codes on the POS checkout screen so customers pay your store directly.",
        storageTh = "ข้อมูลถูกเก็บไว้ในฐานข้อมูลเครื่อง (Room Local Database) และไฟล์สำรองส่วนตัวของคุณเท่านั้น ไม่มีการส่งข้อมูลทางการเงินไปยังเซิร์ฟเวอร์กลาง",
        storageEn = "Stored strictly in your local on-device database and your personal backup only, never sent to any central developer server.",
        sharingTh = "แสดงเฉพาะภายในหน้าขายหน้าร้านของร้านค้าคุณ ไม่มีบุคคลที่สามเข้าถึงได้",
        sharingEn = "Displayed only inside your store POS checkout with zero third-party data sharing."
    );

    fun title(lang: AppLanguage): String = if (lang == AppLanguage.TH) titleTh else titleEn
    fun purpose(lang: AppLanguage): String = if (lang == AppLanguage.TH) purposeTh else purposeEn
    fun storage(lang: AppLanguage): String = if (lang == AppLanguage.TH) storageTh else storageEn
    fun sharing(lang: AppLanguage): String = if (lang == AppLanguage.TH) sharingTh else sharingEn
}

data class PdpaConsentState(
    val hasConsented: Boolean = false,
    val policyVersion: String = PdpaConstants.CURRENT_POLICY_VERSION,
    val strictlyNecessary: Boolean = true,
    val cloudBackupConsent: Boolean = false,
    val diagnosticsConsent: Boolean = false,
    val actionType: String = "pending",
    val consentedAt: Long = 0L
)

enum class LegalDocumentType {
    PRIVACY_POLICY,
    TERMS_OF_SERVICE
}

object PdpaConstants {
    const val APP_NAME = "ChefCost Pro"
    const val CURRENT_POLICY_VERSION = "2026.1"
    const val EFFECTIVE_DATE_TH = "14 ธันวาคม 2569 (พ.ศ. 2569)"
    const val EFFECTIVE_DATE_EN = "December 14, 2026"
    const val DATA_CONTROLLER_NAME_TH = "ผู้พัฒนาแอปพลิเคชัน ChefCost Pro (ผู้ควบคุมข้อมูลส่วนบุคคล)"
    const val DATA_CONTROLLER_NAME_EN = "ChefCost Pro Application Developer (Data Controller)"
    const val DATA_CONTROLLER_EMAIL = "songponsonma.3340@gmail.com"
}

object LegalDocumentContent {

    fun privacyPolicySections(lang: AppLanguage): List<Pair<String, String>> = if (lang == AppLanguage.TH) {
        listOf(
            "1. ชื่อแอปพลิเคชันและผู้ควบคุมข้อมูลส่วนบุคคล (Data Controller)" to
                "แอปพลิเคชัน: ${PdpaConstants.APP_NAME}\nผู้ควบคุมข้อมูลส่วนบุคคล: ${PdpaConstants.DATA_CONTROLLER_NAME_TH}\nอีเมลติดต่อสำหรับใช้สิทธิ์ PDPA: ${PdpaConstants.DATA_CONTROLLER_EMAIL}\nเวอร์ชันนโยบาย: ${PdpaConstants.CURRENT_POLICY_VERSION} (มีผลบังคับใช้: ${PdpaConstants.EFFECTIVE_DATE_TH})\nออกแบบตาม พ.ร.บ. คุ้มครองข้อมูลส่วนบุคคล พ.ศ. 2562 (PDPA) และแบบฟอร์ม Data Safety ของ Google Play โดยไม่มีโฆษณา (No Ads)",
            "2. ข้อมูลที่แอปเก็บรวบรวมและเข้าถึง" to
                "• ข้อมูลบัญชี Google (Google Sign-In): ชื่อ อีเมล รูปโปรไฟล์ และรหัสผู้ใช้ (UID) เพื่อยืนยันตัวตนในการเข้าใช้งานและซิงก์ข้อมูลสำรอง\n" +
                "• ข้อมูลสูตรอาหาร ต้นทุน สต็อก และยอดขายหน้าร้าน POS: จัดเก็บในเครื่อง (Local Storage / Room SQLite) เป็นหลัก และสำรองขึ้นพื้นที่ส่วนตัวของผู้ใช้บน Google Drive (appDataFolder) เมื่อผู้ใช้เปิดใช้งานการซิงก์ (แอปไม่สามารถเข้าถึงไฟล์ส่วนตัวอื่นใน Google Drive ของผู้ใช้ได้)\n" +
                "• ข้อมูลการชำระเงินและแพ็กเกจสมาชิก: จัดการผ่าน Google Play Billing (แอปไม่เก็บหมายเลขบัตรเครดิตหรือรหัสผ่านธนาคารของผู้ใช้) ส่วนข้อมูลเบอร์โทรศัพท์หรือเลขประจำตัวผู้เสียภาษีสำหรับ PromptPay QR หน้าร้าน ใช้สร้าง QR Code ภายในเครื่องเท่านั้น\n" +
                "• บันทึกความยินยอม (Consent Log): หมวดหมู่ความยินยอม วัน-เวลา และเวอร์ชันนโยบาย",
            "3. วัตถุประสงค์และระยะเวลาการจัดเก็บข้อมูล" to
                "• วัตถุประสงค์: ใช้เพื่อให้บริการคำนวณต้นทุนอาหาร แปลงหน่วย ตัดสต็อก ขายหน้าร้าน POS ตรวจสอบสิทธิ์แพ็กเกจ และสำรองข้อมูลของร้านค้าขึ้น Google Drive appDataFolder ส่วนตัวเมื่อผู้ใช้ยินยอม\n" +
                "• ระยะเวลาการจัดเก็บ: ข้อมูลจะถูกเก็บไว้บนอุปกรณ์และพื้นที่ Google Drive ส่วนตัวของผู้ใช้ตราบเท่าที่ผู้ใช้ยังใช้งานแอป หรือจนกว่าผู้ใช้จะสั่งลบข้อมูลทั้งหมด",
            "4. บริการของบุคคลที่สาม (Third-Party Services)" to
                "• Google Sign-In / Firebase Authentication: ใช้ยืนยันตัวตนบัญชี Google ของผู้ใช้\n" +
                "• Google Drive API (ขอบเขต https://www.googleapis.com/auth/drive.appdata): ใช้บันทึกและกู้คืนไฟล์สำรองในโฟลเดอร์ลับของแอปเท่านั้น ไม่สามารถอ่านไฟล์อื่นของผู้ใช้ได้\n" +
                "• Google Play Billing: ใช้ประมวลผลแพ็กเกจสมาชิก (plan_basic_monthly, plan_pro_monthly) และซื้อขาด (plan_lifetime_onetime) ตามมาตรฐาน Google Play\n" +
                "• ไม่มีการส่งข้อมูลไปยังเครือข่ายโฆษณาหรือนายหน้าข้อมูลใดๆ",
            "5. สิทธิ์ของเจ้าของข้อมูลส่วนบุคคลตามกฎหมาย PDPA" to
                "ผู้ใช้สามารถดำเนินการได้ทันทีในหน้า ตั้งค่า > ความเป็นส่วนตัวและกฎหมาย (PDPA & Legal) หรือติดต่อ ${PdpaConstants.DATA_CONTROLLER_EMAIL}:\n" +
                "• สิทธิ์ในการเข้าถึงและโอนย้ายข้อมูล (Right to Data Portability): ส่งออกข้อมูลทั้งหมดของร้านค้าเป็นไฟล์ JSON หรือ CSV\n" +
                "• สิทธิ์แก้ไขหรือถอนความยินยอม (Withdraw Consent): เปิด/ปิดหรือถอนความยินยอมคลาวด์ส่วนตัวและการวิเคราะห์ได้ตลอดเวลา\n" +
                "• สิทธิ์ในการลบข้อมูลทั้งหมด (Right to Erasure): ลบฐานข้อมูลในเครื่อง ไฟล์สำรองอัตโนมัติ และไฟล์สำรองใน Google Drive (appDataFolder) พร้อมออกจากระบบทันที"
        )
    } else {
        listOf(
            "1. Application & Data Controller" to
                "Application: ${PdpaConstants.APP_NAME}\nData Controller: ${PdpaConstants.DATA_CONTROLLER_NAME_EN}\nPDPA Contact Email: ${PdpaConstants.DATA_CONTROLLER_EMAIL}\nPolicy Version: ${PdpaConstants.CURRENT_POLICY_VERSION} (Effective: ${PdpaConstants.EFFECTIVE_DATE_EN})\nCompliant with Thailand's PDPA B.E. 2562 and Google Play Data Safety requirements. Strictly Ad-Free.",
            "2. Data Collected & Accessed" to
                "• Google Account Info (Google Sign-In): Name, email, profile photo, and UID for identity verification and backup synchronization.\n" +
                "• Recipes, Costing, Inventory & POS Sales: Stored primarily on-device (Local Storage / Room SQLite) and backed up to your private Google Drive appDataFolder when cloud sync is enabled (the app cannot access any other files in your Google Drive).\n" +
                "• Payments & Subscriptions: Processed via Google Play Billing (the app never collects or stores credit card numbers or banking passwords). Phone numbers or Tax IDs configured for POS PromptPay QR are stored strictly on-device to generate local QR codes.\n" +
                "• Consent Records: Granular consent choices, timestamp, and policy version.",
            "3. Purpose & Retention Period" to
                "• Purpose: Provide recipe costing, inventory management, POS checkout, subscription verification, and optional personal cloud backup.\n" +
                "• Retention: Data remains on your device and personal Google Drive appDataFolder for as long as you use the app or until you trigger full deletion.",
            "4. Third-Party Services" to
                "• Google Sign-In / Firebase Authentication: User authentication.\n" +
                "• Google Drive API (drive.appdata scope only): Stores and restores app backups inside your private hidden appDataFolder only.\n" +
                "• Google Play Billing: Processes plan_basic_monthly, plan_pro_monthly, and plan_lifetime_onetime purchases.\n" +
                "• Zero advertising SDKs and zero third-party data sharing.",
            "5. Your PDPA Rights" to
                "Available directly in Settings > Privacy Center (PDPA & Legal) or via ${PdpaConstants.DATA_CONTROLLER_EMAIL}:\n" +
                "• Right to Access & Data Portability: Export all store data as JSON or CSV.\n" +
                "• Right to Withdraw Consent: Adjust or revoke optional cloud backup and diagnostics consent anytime.\n" +
                "• Right to Erasure: Permanently delete all local database records, local auto-backups, and your Google Drive appDataFolder backup, and sign out."
        )
    }

    fun termsSections(lang: AppLanguage): List<Pair<String, String>> = if (lang == AppLanguage.TH) {
        listOf(
            "1. ขอบเขตการให้บริการ" to
                "${PdpaConstants.APP_NAME} เป็นซอฟต์แวร์คำนวณต้นทุนสูตรอาหาร บริหารสต็อก ขายหน้าร้าน POS และจัดการร้านค้าแบบทำงานในเครื่องเป็นหลัก (Local-First) โดยไม่มีโฆษณา",
            "2. ความเป็นเจ้าของข้อมูลและการสำรองข้อมูล" to
                "ข้อมูลธุรกิจทั้งหมดที่บันทึกในแอปเป็นกรรมสิทธิ์ของผู้ใช้ 100% การซิงก์ผ่าน Google Drive จะจัดเก็บเฉพาะในโฟลเดอร์ลับ (appDataFolder) ของบัญชีผู้ใช้เอง",
            "3. การสมัครสมาชิกและการชำระเงินผ่าน Google Play" to
                "แพ็กเกจสมาชิก (Basic, Pro) และซื้อขาด (Lifetime) ดำเนินการผ่าน Google Play Billing เท่านั้น การต่ออายุและการยกเลิกเป็นไปตามนโยบาย Google Play และสามารถกด 'กู้คืนการซื้อ' ได้ตลอดเวลา",
            "4. การรับชำระเงินหน้าร้านด้วย PromptPay QR" to
                "รหัส PromptPay QR ในหน้า POS ใช้สำหรับรับชำระค่าสินค้าหน้าร้านเท่านั้น ร้านค้าเป็นผู้รับผิดชอบในการตรวจสอบความถูกต้องของบัญชีผู้รับเงินและสลิปโอนเงิน",
            "5. ความถูกต้องทางบัญชีและติดต่อผู้พัฒนา" to
                "ตัวเลขต้นทุน กำไร GP% ภาษี และเงินเดือนเป็นการคำนวณช่วยบริหารร้านเบื้องต้น ติดต่อสอบถามหรือใช้สิทธิ์ PDPA ได้ที่ ${PdpaConstants.DATA_CONTROLLER_EMAIL}"
        )
    } else {
        listOf(
            "1. Service Scope" to
                "${PdpaConstants.APP_NAME} provides ad-free, local-first recipe costing, inventory tracking, POS checkout, and store management tools.",
            "2. Data Ownership & Backups" to
                "You retain 100% ownership of your business records. Optional Google Drive backups are stored exclusively in your private Drive appDataFolder.",
            "3. Subscriptions & Google Play Billing" to
                "Plan upgrades (Basic, Pro, Lifetime) are processed solely via Google Play Billing with Restore Purchases support.",
            "4. In-Store PromptPay QR Checkout" to
                "PromptPay QR generation in POS is strictly for retail store payments. Merchants are responsible for verifying configured IDs and transfer slips.",
            "5. Accounting Estimates & Contact" to
                "Operational figures are management aids; verify tax and labor filings independently. Contact: ${PdpaConstants.DATA_CONTROLLER_EMAIL}"
        )
    }
}
