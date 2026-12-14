package com.example

import com.example.data.local.entity.UserProfileEntity
import com.example.domain.model.BillingSku
import com.example.domain.model.DefaultPlayBillingGateway
import com.example.domain.model.PlanEntitlementsResolver
import com.example.domain.model.PlanTier
import com.example.domain.model.ReferralEngine
import com.example.domain.model.ShopModule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanEntitlementsAndReferralTest {

    @Test
    fun freePlanHasUnlimitedRecipesAndIngredientsForCoreCostingWithoutAds() {
        val now = 1_000_000L
        val freeProfile = UserProfileEntity(id = "u1", planTier = "free", bonusProUntil = 0L)
        val entitlements = PlanEntitlementsResolver.resolve(freeProfile, now)

        assertEquals(PlanTier.FREE, entitlements.baseTier)
        assertEquals(PlanTier.FREE, entitlements.effectiveTier)
        assertFalse(entitlements.isReferralProBonusActive)

        // Unlimited recipe and ingredient catalog for costing in Free tier
        assertTrue(entitlements.isUnlimitedCatalog)
        assertEquals(Int.MAX_VALUE, entitlements.maxMainMenus)
        assertEquals(Int.MAX_VALUE, entitlements.maxIngredients)
        assertTrue(entitlements.canCreateMainMenu(500))
        assertTrue(entitlements.canCreateIngredient(1000))
        assertNull(entitlements.remainingMenuSlots(10))
        assertNull(entitlements.remainingIngredientSlots(20))

        // Core costing + Yield % + Delivery GP/VAT simulator + Offline storage are 100% Full Access
        assertTrue(entitlements.canCalculateYieldAndCost)
        assertTrue(entitlements.canUsePricingSimulator)
        assertTrue(entitlements.canUseOfflineStorage)

        // Module access checks
        assertTrue(entitlements.isModuleAccessible(ShopModule.DASHBOARD))
        assertTrue(entitlements.isModuleAccessible(ShopModule.MENU_RECIPE))
        assertTrue(entitlements.isModuleAccessible(ShopModule.SETTINGS))

        // Higher-tier modules disabled on Free
        assertFalse(entitlements.canManageInventoryAndProducts)
        assertFalse(entitlements.canViewPriceSpikeHistory)
        assertFalse(entitlements.canExportRecipePdf)
        assertFalse(entitlements.canUseBatchScaler)
        assertFalse(entitlements.canUsePosAndOrders)
        assertFalse(entitlements.canManageCustomers)
        assertFalse(entitlements.canManageHrAndPayroll)
        assertFalse(entitlements.canManageExpensesAndReports)
        assertFalse(entitlements.canManageAdvancedPermissionsAndAudit)
        assertFalse(entitlements.includesFutureUpdates)
    }

    @Test
    fun basicPlanUnlocksInventoryProductsPriceHistoryAndBatchScaler() {
        val now = 1_000_000L
        val basicProfile = UserProfileEntity(id = "u_basic", planTier = "basic")
        val entitlements = PlanEntitlementsResolver.resolve(basicProfile, now)

        assertEquals(PlanTier.BASIC, entitlements.effectiveTier)
        assertTrue(entitlements.isUnlimitedCatalog)

        // Basic tier unlocked modules
        assertTrue(entitlements.canManageInventoryAndProducts)
        assertTrue(entitlements.canViewPriceSpikeHistory)
        assertTrue(entitlements.canExportRecipePdf)
        assertTrue(entitlements.canUseBatchScaler)
        assertTrue(entitlements.isModuleAccessible(ShopModule.INVENTORY))
        assertTrue(entitlements.isModuleAccessible(ShopModule.PRODUCTS))

        // Pro modules still require Pro
        assertFalse(entitlements.canUsePosAndOrders)
        assertFalse(entitlements.canManageCustomers)
        assertFalse(entitlements.canManageHrAndPayroll)
        assertFalse(entitlements.canManageExpensesAndReports)
    }

    @Test
    fun proAndLifetimePlansUnlockAllOperationalModulesAndLifetimePerks() {
        val now = 1_000_000L
        val pro = PlanEntitlementsResolver.resolve(UserProfileEntity(id = "u2", planTier = "pro"), now)
        assertEquals(PlanTier.PRO, pro.effectiveTier)
        assertTrue(pro.isUnlimitedCatalog)
        assertTrue(pro.canManageInventoryAndProducts)
        assertTrue(pro.canExportRecipePdf)
        assertTrue(pro.canUseBatchScaler)
        assertTrue(pro.canUsePosAndOrders)
        assertTrue(pro.canManageCustomers)
        assertTrue(pro.canManageHrAndPayroll)
        assertTrue(pro.canManageExpensesAndReports)
        assertTrue(pro.isModuleAccessible(ShopModule.POS))
        assertTrue(pro.isModuleAccessible(ShopModule.ORDERS))
        assertTrue(pro.isModuleAccessible(ShopModule.CUSTOMERS))
        assertTrue(pro.isModuleAccessible(ShopModule.PAYROLL))
        assertTrue(pro.isModuleAccessible(ShopModule.REPORTS))
        assertFalse(pro.canManageAdvancedPermissionsAndAudit)
        assertFalse(pro.includesFutureUpdates)

        val lifetime = PlanEntitlementsResolver.resolve(UserProfileEntity(id = "u3", planTier = "lifetime"), now)
        assertEquals(PlanTier.LIFETIME, lifetime.effectiveTier)
        assertTrue(lifetime.isUnlimitedCatalog)
        assertTrue(lifetime.canUsePosAndOrders)
        assertTrue(lifetime.canManageAdvancedPermissionsAndAudit)
        assertTrue(lifetime.isModuleAccessible(ShopModule.PERMISSIONS))
        assertTrue(lifetime.isModuleAccessible(ShopModule.AUDIT_LOGS))
        assertTrue(lifetime.includesFutureUpdates)
    }

    @Test
    fun referralBonusUnlocksProTrialForSevenDaysAndExpiresCleanly() {
        val now = 10_000_000L
        val extended = ReferralEngine.computeExtendedBonusUntil(currentBonusUntilMillis = 0L, nowMillis = now)
        assertEquals(now + PlanEntitlementsResolver.REFERRAL_BONUS_MILLIS, extended)

        val activeBonusProfile = UserProfileEntity(
            id = "u4",
            planTier = "free",
            referredBy = "SM-FRIEND",
            bonusProUntil = extended
        )
        val activeEntitlements = PlanEntitlementsResolver.resolve(activeBonusProfile, now + 60_000L)
        assertEquals(PlanTier.FREE, activeEntitlements.baseTier)
        assertEquals(PlanTier.PRO, activeEntitlements.effectiveTier)
        assertTrue(activeEntitlements.isReferralProBonusActive)
        assertTrue(activeEntitlements.canExportRecipePdf)
        assertTrue(activeEntitlements.canUseBatchScaler)
        assertTrue(activeEntitlements.canUsePosAndOrders)

        // After expiry, reverts cleanly to Free entitlements
        val expiredEntitlements = PlanEntitlementsResolver.resolve(activeBonusProfile, extended + 1L)
        assertEquals(PlanTier.FREE, expiredEntitlements.effectiveTier)
        assertFalse(expiredEntitlements.isReferralProBonusActive)
        assertFalse(expiredEntitlements.canUsePosAndOrders)
    }

    @Test
    fun billingSkusAndZeroAdMatrixAreConsistent() {
        val generated = ReferralEngine.generateReferralCode("firebase_user_abc123")
        assertTrue(generated.startsWith("SM-"))
        assertTrue(ReferralEngine.isValidCodeFormat(generated))
        assertFalse(ReferralEngine.isValidCodeFormat("bad"))
        assertEquals("SM-XYZ999", ReferralEngine.normalizeCode("  sm-xyz999  "))

        assertEquals(179, BillingSku.BASIC_MONTHLY.priceThb)
        assertEquals(299, BillingSku.PRO_MONTHLY.priceThb)
        assertEquals(799, BillingSku.LIFETIME_UNLOCK.priceThb)

        val basicSummary = DefaultPlayBillingGateway.buildUpgradeIntentSummary(BillingSku.BASIC_MONTHLY)
        val proSummary = DefaultPlayBillingGateway.buildUpgradeIntentSummary(BillingSku.PRO_MONTHLY)
        val lifetimeSummary = DefaultPlayBillingGateway.buildUpgradeIntentSummary(BillingSku.LIFETIME_UNLOCK)
        assertTrue(basicSummary.contains("plan_basic_monthly"))
        assertTrue(proSummary.contains("plan_pro_monthly"))
        assertTrue(lifetimeSummary.contains("plan_lifetime_onetime"))
        assertEquals(BillingSku.BASIC_MONTHLY, BillingSku.fromProductId("plan_basic_monthly"))
        assertEquals(BillingSku.PRO_MONTHLY, BillingSku.fromProductId("plan_pro_monthly"))
        assertEquals(BillingSku.LIFETIME_UNLOCK, BillingSku.fromProductId("plan_lifetime_onetime"))
        assertNull(BillingSku.fromProductId("unknown_sku"))

        val matrix = PlanEntitlementsResolver.featureComparisonMatrix()
        assertTrue(matrix.any { it.freeFullAccess && it.titleEn.contains("Yield") })
        val adFreeRow = matrix.first { it.freeNoteEn == "No Ads" }
        assertTrue(adFreeRow.freeAccess && adFreeRow.basicAccess && adFreeRow.proAccess && adFreeRow.lifetimeAccess)

        val lifetimeRow = matrix.last()
        assertFalse(lifetimeRow.freeAccess)
        assertFalse(lifetimeRow.basicAccess)
        assertFalse(lifetimeRow.proAccess)
        assertTrue(lifetimeRow.lifetimeAccess)
    }
}
