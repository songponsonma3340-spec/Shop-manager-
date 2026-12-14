package com.example

import com.example.config.AppConfig
import com.example.config.LegalConfig
import com.example.domain.model.AppLanguage
import com.example.domain.model.LegalDocumentContent
import com.example.domain.model.PdpaConsentState
import com.example.domain.model.PdpaConstants
import com.example.domain.model.PrivacyDisclosureType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PdpaComplianceTest {

    @Test
    fun defaultConsentStateIsOptInAndStrictNecessaryOnly() {
        val state = PdpaConsentState()
        assertFalse(state.hasConsented)
        assertTrue(state.strictlyNecessary)
        assertFalse(state.cloudBackupConsent)
        assertFalse(state.diagnosticsConsent)
        assertEquals(PdpaConstants.CURRENT_POLICY_VERSION, state.policyVersion)
    }

    @Test
    fun allProminentDisclosuresContainPurposeStorageAndSharingDetails() {
        PrivacyDisclosureType.entries.forEach { type ->
            assertTrue(type.title(AppLanguage.TH).isNotBlank())
            assertTrue(type.title(AppLanguage.EN).isNotBlank())
            assertTrue(type.purpose(AppLanguage.TH).isNotBlank())
            assertTrue(type.purpose(AppLanguage.EN).isNotBlank())
            assertTrue(type.storage(AppLanguage.TH).isNotBlank())
            assertTrue(type.storage(AppLanguage.EN).isNotBlank())
            assertTrue(type.sharing(AppLanguage.TH).isNotBlank())
            assertTrue(type.sharing(AppLanguage.EN).isNotBlank())
        }
        assertTrue(PrivacyDisclosureType.GOOGLE_DRIVE_APPDATA.storageTh.contains("appDataFolder"))
        assertTrue(PrivacyDisclosureType.PROMPTPAY_ID.storageTh.contains("เครื่อง"))
    }

    @Test
    fun legalDocumentsCoverPdpaControllerThirdPartiesAndErasureInBothLanguages() {
        assertEquals("ChefCost Pro", PdpaConstants.APP_NAME)
        assertEquals("ChefCost Pro", LegalConfig.APP_BRAND_NAME)

        val privacyTh = LegalDocumentContent.privacyPolicySections(AppLanguage.TH)
        val privacyEn = LegalDocumentContent.privacyPolicySections(AppLanguage.EN)
        assertTrue(privacyTh.size >= 5)
        assertTrue(privacyEn.size >= 5)

        val joinedTh = privacyTh.joinToString("\n") { "${it.first}\n${it.second}" }
        assertTrue(joinedTh.contains("ChefCost Pro"))
        assertTrue(joinedTh.contains(PdpaConstants.DATA_CONTROLLER_EMAIL))
        assertTrue(joinedTh.contains("รูปโปรไฟล์"))
        assertTrue(joinedTh.contains("ไม่เก็บหมายเลขบัตรเครดิต"))
        assertTrue(joinedTh.contains("Google Play Billing"))
        assertTrue(joinedTh.contains("appDataFolder"))
        assertTrue(joinedTh.contains("PromptPay QR"))
        assertTrue(joinedTh.contains("Right to Erasure"))
        assertTrue(joinedTh.contains("Right to Data Portability"))

        val joinedEn = privacyEn.joinToString("\n") { "${it.first}\n${it.second}" }
        assertTrue(joinedEn.contains("profile photo"))
        assertTrue(joinedEn.contains("credit card numbers"))
        assertTrue(joinedEn.contains("PromptPay QR"))

        val termsTh = LegalDocumentContent.termsSections(AppLanguage.TH)
        val termsEn = LegalDocumentContent.termsSections(AppLanguage.EN)
        assertTrue(termsTh.size >= 5)
        assertTrue(termsEn.size >= 5)
    }

    @Test
    fun centralizedLegalUrlsUseSingleSourceOfTruthAndHttpsRoutes() {
        assertTrue(LegalConfig.PRIVACY_POLICY_URL.startsWith("https://"))
        assertTrue(LegalConfig.TERMS_URL.startsWith("https://"))
        assertTrue(LegalConfig.PRIVACY_POLICY_URL.endsWith("/privacy-policy"))
        assertTrue(LegalConfig.TERMS_URL.endsWith("/terms"))
        assertEquals(LegalConfig.PRIVACY_POLICY_URL, AppConfig.PRIVACY_POLICY_URL)
        assertEquals(LegalConfig.TERMS_URL, AppConfig.TERMS_URL)
    }
}
