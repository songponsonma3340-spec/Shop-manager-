package com.example.data.local

import com.example.data.local.dao.MenuCostDao
import com.example.data.local.dao.ShopOperationsDao
import com.example.data.local.entity.DEFAULT_STORE_ID
import com.example.data.local.entity.IngredientEntity
import com.example.data.local.entity.MenuEntity
import com.example.data.local.entity.PriceHistoryEntity
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.RecipeItemEntity
import com.example.data.local.entity.RecommendedItemEntity
import com.example.data.local.entity.RolePermissionEntity
import com.example.data.local.entity.UserProfileEntity
import com.example.domain.engine.CostCalculationEngine
import com.example.domain.engine.PermissionGuard
import com.example.domain.model.MeasureUnit
import com.example.domain.model.RecipeItemType
import com.example.domain.model.ReferralEngine
import com.example.domain.model.StaffRole
import com.example.domain.model.SyncStatus

object SampleDataSeeder {
    const val LOCAL_GUEST_ID = "00000000-0000-4000-8000-000000000001"

    suspend fun seedDefaultRolePermissionsIfEmpty(
        opsDao: ShopOperationsDao,
        userId: String,
        storeId: String = DEFAULT_STORE_ID
    ) {
        if (opsDao.getAllRolePermissions().isNotEmpty()) return
        val now = System.currentTimeMillis()
        val defaults = StaffRole.entries.map { role ->
            RolePermissionEntity(
                id = "perm_${role.wireValue.lowercase()}",
                userId = userId,
                storeId = storeId.ifBlank { DEFAULT_STORE_ID },
                roleName = role.wireValue,
                permissionsCsv = PermissionGuard.defaultPermissionsFor(role)
                    .joinToString(",") { it.wireValue },
                updatedAt = now,
                syncStatus = SyncStatus.PENDING.name
            )
        }
        opsDao.upsertRolePermissions(defaults)
    }

    suspend fun seedRecommendedItemsIfEmpty(dao: MenuCostDao) {
        if (dao.getRecommendedItemsCount() > 0) return
        val now = System.currentTimeMillis()
        dao.upsertRecommendedItems(
            listOf(
                RecommendedItemEntity(
                    id = "gear_scale_001",
                    title = "เครื่องชั่งดิจิทัลทศนิยม 2 ตำแหน่ง (0.01g - 500g)",
                    category = "อุปกรณ์ชั่งตวง",
                    description = "ชั่งผงมัทฉะ กาแฟ ยีสต์ และเครื่องปรุงสูตรมาตรฐานได้แม่นยำระดับกรัม ลดต้นทุนสูญเปล่า",
                    priceHint = "฿190 - ฿490",
                    affiliateTag = "shopmanager_gear",
                    externalUrl = "https://shopee.co.th/search?keyword=digital+scale+0.01g",
                    sortOrder = 1,
                    isActive = true,
                    updatedAt = now
                ),
                RecommendedItemEntity(
                    id = "gear_printer_002",
                    title = "เครื่องพิมพ์ใบเสร็จความร้อน Bluetooth 58mm",
                    category = "อุปกรณ์ POS",
                    description = "พิมพ์ใบเสร็จ POS และใบสรุปออเดอร์จากมือถือได้ทันที ไม่ต้องเติมหมึก",
                    priceHint = "฿690 - ฿1,490",
                    affiliateTag = "shopmanager_pos",
                    externalUrl = "https://shopee.co.th/search?keyword=thermal+printer+58mm+bluetooth",
                    sortOrder = 2,
                    isActive = true,
                    updatedAt = now
                ),
                RecommendedItemEntity(
                    id = "gear_packaging_003",
                    title = "กล่องชานอ้อย + แก้ว PET เดลิเวอรีราคาส่ง",
                    category = "บรรจุภัณฑ์",
                    description = "ลดต้นทุนบรรจุภัณฑ์ต่อเมนูด้วยแพ็กเหมาโรงงาน สำหรับคำนวณต้นทุนเดลิเวอรี",
                    priceHint = "฿1.8 - ฿4.5 / ชิ้น",
                    affiliateTag = "shopmanager_pack",
                    externalUrl = "https://shopee.co.th/search?keyword=eco+food+packaging+wholesale",
                    sortOrder = 3,
                    isActive = true,
                    updatedAt = now
                ),
                RecommendedItemEntity(
                    id = "gear_thermo_004",
                    title = "เทอร์โมมิเตอร์วัดอุณหภูมิอาหารและนมดิจิทัล",
                    category = "อุปกรณ์ครัว & บาร์",
                    description = "คุมมาตรฐานอุณหภูมิสตีมนม ชงชา และทอดอาหารให้คงที่ทุกเสิร์ฟ",
                    priceHint = "฿150 - ฿390",
                    affiliateTag = "shopmanager_kitchen",
                    externalUrl = "https://shopee.co.th/search?keyword=digital+food+thermometer",
                    sortOrder = 4,
                    isActive = true,
                    updatedAt = now
                ),
                RecommendedItemEntity(
                    id = "gear_jigger_005",
                    title = "ชุดช้อนตวงสแตนเลส + ถ้วยตวงแก้ว 500 ml",
                    category = "อุปกรณ์ชั่งตวง",
                    description = "ตวงของเหลวและซอสสูตรย่อยให้ตรงกับค่าหน่วยช้อนโต๊ะ/ml ในแอปเป๊ะๆ",
                    priceHint = "฿120 - ฿280",
                    affiliateTag = "shopmanager_measure",
                    externalUrl = "https://shopee.co.th/search?keyword=stainless+measuring+spoons+cup",
                    sortOrder = 5,
                    isActive = true,
                    updatedAt = now
                )
            )
        )
    }

    suspend fun seedIfEmpty(dao: MenuCostDao) {
        seedRecommendedItemsIfEmpty(dao)
        if (dao.getActiveProfileOnce() != null) return

        val now = System.currentTimeMillis()
        val guestProfile = UserProfileEntity(
            id = LOCAL_GUEST_ID,
            email = "",
            displayName = "โหมดใช้งานทันที (Guest)",
            isGuest = true,
            planTier = "free",
            referralCode = ReferralEngine.generateReferralCode(LOCAL_GUEST_ID),
            defaultGpPercent = 30.0,
            defaultVatPercent = 7.0,
            defaultOverheadPercent = 10.0,
            targetFoodCostPercent = 35.0,
            updatedAt = now
        )
        dao.upsertProfile(guestProfile)

        // Realistic Ingredients with Yield % & Unit Conversion
        val ingMatcha = makeIngredient(
            id = "ing-matcha",
            userId = LOCAL_GUEST_ID,
            name = "ผงมัทฉะเกรดพิธี (Uji Matcha)",
            category = "ชา & กาแฟ",
            buyPrice = 690.0,
            buyQty = 100.0,
            buyUnit = MeasureUnit.G,
            yieldPercent = 98.0,
            stockBaseQty = 240.0,
            minStockBaseQty = 100.0,
            now = now
        )
        val ingMilk = makeIngredient(
            id = "ing-milk",
            userId = LOCAL_GUEST_ID,
            name = "นมสดพาสเจอร์ไรส์",
            category = "นม & ครีม",
            buyPrice = 98.0,
            buyQty = 2.0,
            buyUnit = MeasureUnit.LITER,
            yieldPercent = 97.0,
            stockBaseQty = 4000.0,
            minStockBaseQty = 1000.0,
            now = now
        )
        val ingSyrup = makeIngredient(
            id = "ing-syrup",
            userId = LOCAL_GUEST_ID,
            name = "น้ำเชื่อมมิตรผล",
            category = "เครื่องปรุง & น้ำเชื่อม",
            buyPrice = 55.0,
            buyQty = 800.0,
            buyUnit = MeasureUnit.ML,
            yieldPercent = 100.0,
            stockBaseQty = 1600.0,
            minStockBaseQty = 400.0,
            now = now
        )
        val ingBeef = makeIngredient(
            id = "ing-beef",
            userId = LOCAL_GUEST_ID,
            name = "เนื้อโคขุนสับ (ตัดแต่ง 80%)",
            category = "เนื้อสัตว์",
            buyPrice = 320.0,
            buyQty = 1.0,
            buyUnit = MeasureUnit.KG,
            yieldPercent = 80.0,
            stockBaseQty = 1600.0,
            minStockBaseQty = 500.0,
            now = now
        )
        val ingRice = makeIngredient(
            id = "ing-rice",
            userId = LOCAL_GUEST_ID,
            name = "ข้าวหอมมะลิหุงสุก",
            category = "ข้าว & แป้ง",
            buyPrice = 45.0,
            buyQty = 1.0,
            buyUnit = MeasureUnit.KG,
            yieldPercent = 100.0,
            stockBaseQty = 5000.0,
            minStockBaseQty = 1000.0,
            now = now
        )
        val ingEgg = makeIngredient(
            id = "ing-egg",
            userId = LOCAL_GUEST_ID,
            name = "ไข่ไก่เบอร์ 1 (แผง 30 ฟอง)",
            category = "ไข่ & ผลิตภัณฑ์",
            buyPrice = 144.0,
            buyQty = 30.0,
            buyUnit = MeasureUnit.EGG,
            yieldPercent = 100.0,
            stockBaseQty = 30.0,
            minStockBaseQty = 10.0,
            now = now
        )
        val ingBasil = makeIngredient(
            id = "ing-basil",
            userId = LOCAL_GUEST_ID,
            name = "ใบกะเพราเด็ด (Yield 65%)",
            category = "ผัก & สมุนไพร",
            buyPrice = 120.0,
            buyQty = 1.0,
            buyUnit = MeasureUnit.KG,
            yieldPercent = 65.0,
            stockBaseQty = 450.0,
            minStockBaseQty = 200.0,
            now = now
        )
        val ingOysterSauce = makeIngredient(
            id = "ing-oyster",
            userId = LOCAL_GUEST_ID,
            name = "ซอสหอยนางรม",
            category = "เครื่องปรุง & น้ำเชื่อม",
            buyPrice = 85.0,
            buyQty = 1.0,
            buyUnit = MeasureUnit.LITER,
            yieldPercent = 98.0,
            stockBaseQty = 1500.0,
            minStockBaseQty = 300.0,
            now = now
        )
        val ingGarlicChili = makeIngredient(
            id = "ing-chili",
            userId = LOCAL_GUEST_ID,
            name = "พริกขี้หนู+กระเทียมปอก (Yield 75%)",
            category = "ผัก & สมุนไพร",
            buyPrice = 150.0,
            buyQty = 1.0,
            buyUnit = MeasureUnit.KG,
            yieldPercent = 75.0,
            stockBaseQty = 600.0,
            minStockBaseQty = 200.0,
            now = now
        )
        val ingCroissant = makeIngredient(
            id = "ing-croissant",
            userId = LOCAL_GUEST_ID,
            name = "แป้งครัวซองต์เนยฝรั่งเศสแช่แข็ง",
            category = "เบเกอรี่",
            buyPrice = 760.0,
            buyQty = 20.0,
            buyUnit = MeasureUnit.PIECE,
            yieldPercent = 100.0,
            stockBaseQty = 20.0,
            minStockBaseQty = 6.0,
            now = now
        )
        val ingAlmondCream = makeIngredient(
            id = "ing-almond",
            userId = LOCAL_GUEST_ID,
            name = "อัลมอนด์ครีม & อัลมอนด์สไลซ์",
            category = "เบเกอรี่",
            buyPrice = 480.0,
            buyQty = 1.0,
            buyUnit = MeasureUnit.KG,
            yieldPercent = 95.0,
            stockBaseQty = 800.0,
            minStockBaseQty = 250.0,
            now = now
        )

        dao.upsertIngredients(
            listOf(
                ingMatcha, ingMilk, ingSyrup, ingBeef, ingRice,
                ingEgg, ingBasil, ingOysterSauce, ingGarlicChili,
                ingCroissant, ingAlmondCream
            )
        )

        // Sub-recipe: ซอสกะเพราสูตรลับ (Yield 500 ml)
        val subBasilSauce = MenuEntity(
            id = "menu-sub-basil",
            userId = LOCAL_GUEST_ID,
            name = "ซอสกะเพราสูตรลับ (Sub-Recipe)",
            category = "สูตรย่อย",
            sellingPrice = 0.0,
            deliveryPrice = 0.0,
            gpPercent = 30.0,
            vatPercent = 7.0,
            overheadPercent = 5.0,
            targetFoodCostPercent = 35.0,
            isSubRecipe = true,
            subRecipeYieldQty = 500.0,
            subRecipeYieldUnit = MeasureUnit.ML.code,
            syncStatus = SyncStatus.PENDING.name,
            updatedAt = now
        )

        // Sample Menu 1: Healthy Margin Beverage
        val menuMatcha = MenuEntity(
            id = "menu-matcha-latte",
            userId = LOCAL_GUEST_ID,
            name = "Iced Uji Matcha Latte",
            category = "เครื่องดื่ม",
            sellingPrice = 115.0,
            deliveryPrice = 169.0,
            gpPercent = 30.0,
            vatPercent = 7.0,
            overheadPercent = 10.0,
            targetFoodCostPercent = 35.0,
            isSubRecipe = false,
            syncStatus = SyncStatus.PENDING.name,
            updatedAt = now - 1000
        )

        // Sample Menu 2: Main Dish using Sub-Recipe + Yield % Ingredients + Packaging
        val menuKaprao = MenuEntity(
            id = "menu-kaprao-beef",
            userId = LOCAL_GUEST_ID,
            name = "ข้าวกะเพราเนื้อโคขุนไข่ดาว",
            category = "อาหารจานหลัก",
            sellingPrice = 129.0,
            deliveryPrice = 189.0,
            gpPercent = 30.0,
            vatPercent = 7.0,
            overheadPercent = 12.0,
            targetFoodCostPercent = 38.0,
            isSubRecipe = false,
            syncStatus = SyncStatus.PENDING.name,
            updatedAt = now - 2000
        )

        // Sample Menu 3: Tight/Risky Bakery Item (shows warning badge immediately!)
        val menuCroissant = MenuEntity(
            id = "menu-almond-croissant",
            userId = LOCAL_GUEST_ID,
            name = "Almond Croissant",
            category = "เบเกอรี่",
            sellingPrice = 95.0,
            deliveryPrice = 115.0,
            gpPercent = 30.0,
            vatPercent = 7.0,
            overheadPercent = 15.0,
            targetFoodCostPercent = 35.0,
            isSubRecipe = false,
            syncStatus = SyncStatus.PENDING.name,
            updatedAt = now - 3000
        )

        dao.upsertMenus(listOf(subBasilSauce, menuMatcha, menuKaprao, menuCroissant))

        val recipeItems = listOf(
            // Sub-recipe items (for 500ml batch)
            RecipeItemEntity(
                id = "ri-sub-1",
                userId = LOCAL_GUEST_ID,
                menuId = subBasilSauce.id,
                itemType = RecipeItemType.INGREDIENT.wireValue,
                referenceId = ingOysterSauce.id,
                useQty = 350.0,
                useUnit = MeasureUnit.ML.code
            ),
            RecipeItemEntity(
                id = "ri-sub-2",
                userId = LOCAL_GUEST_ID,
                menuId = subBasilSauce.id,
                itemType = RecipeItemType.INGREDIENT.wireValue,
                referenceId = ingGarlicChili.id,
                useQty = 180.0,
                useUnit = MeasureUnit.G.code
            ),
            // Matcha Latte items
            RecipeItemEntity(
                id = "ri-m-1",
                userId = LOCAL_GUEST_ID,
                menuId = menuMatcha.id,
                itemType = RecipeItemType.INGREDIENT.wireValue,
                referenceId = ingMatcha.id,
                useQty = 4.0,
                useUnit = MeasureUnit.G.code
            ),
            RecipeItemEntity(
                id = "ri-m-2",
                userId = LOCAL_GUEST_ID,
                menuId = menuMatcha.id,
                itemType = RecipeItemType.INGREDIENT.wireValue,
                referenceId = ingMilk.id,
                useQty = 160.0,
                useUnit = MeasureUnit.ML.code
            ),
            RecipeItemEntity(
                id = "ri-m-3",
                userId = LOCAL_GUEST_ID,
                menuId = menuMatcha.id,
                itemType = RecipeItemType.INGREDIENT.wireValue,
                referenceId = ingSyrup.id,
                useQty = 1.0,
                useUnit = MeasureUnit.TBSP.code
            ),
            RecipeItemEntity(
                id = "ri-m-4",
                userId = LOCAL_GUEST_ID,
                menuId = menuMatcha.id,
                itemType = RecipeItemType.PACKAGING.wireValue,
                customName = "แก้ว PET 16 oz + ฝา + หลอด",
                unitCost = 4.8,
                useQty = 1.0,
                useUnit = MeasureUnit.PIECE.code
            ),
            // Kaprao Beef items
            RecipeItemEntity(
                id = "ri-k-1",
                userId = LOCAL_GUEST_ID,
                menuId = menuKaprao.id,
                itemType = RecipeItemType.INGREDIENT.wireValue,
                referenceId = ingBeef.id,
                useQty = 120.0,
                useUnit = MeasureUnit.G.code
            ),
            RecipeItemEntity(
                id = "ri-k-2",
                userId = LOCAL_GUEST_ID,
                menuId = menuKaprao.id,
                itemType = RecipeItemType.SUB_RECIPE.wireValue,
                referenceId = subBasilSauce.id,
                useQty = 2.0,
                useUnit = MeasureUnit.TBSP.code
            ),
            RecipeItemEntity(
                id = "ri-k-3",
                userId = LOCAL_GUEST_ID,
                menuId = menuKaprao.id,
                itemType = RecipeItemType.INGREDIENT.wireValue,
                referenceId = ingBasil.id,
                useQty = 20.0,
                useUnit = MeasureUnit.G.code
            ),
            RecipeItemEntity(
                id = "ri-k-4",
                userId = LOCAL_GUEST_ID,
                menuId = menuKaprao.id,
                itemType = RecipeItemType.INGREDIENT.wireValue,
                referenceId = ingRice.id,
                useQty = 180.0,
                useUnit = MeasureUnit.G.code
            ),
            RecipeItemEntity(
                id = "ri-k-5",
                userId = LOCAL_GUEST_ID,
                menuId = menuKaprao.id,
                itemType = RecipeItemType.INGREDIENT.wireValue,
                referenceId = ingEgg.id,
                useQty = 1.0,
                useUnit = MeasureUnit.EGG.code
            ),
            RecipeItemEntity(
                id = "ri-k-6",
                userId = LOCAL_GUEST_ID,
                menuId = menuKaprao.id,
                itemType = RecipeItemType.PACKAGING.wireValue,
                customName = "กล่องชานอ้อย 2 ช่อง + ช้อนส้อม",
                unitCost = 6.5,
                useQty = 1.0,
                useUnit = MeasureUnit.PIECE.code
            ),
            // Almond Croissant items (high cost / low margin example)
            RecipeItemEntity(
                id = "ri-c-1",
                userId = LOCAL_GUEST_ID,
                menuId = menuCroissant.id,
                itemType = RecipeItemType.INGREDIENT.wireValue,
                referenceId = ingCroissant.id,
                useQty = 1.0,
                useUnit = MeasureUnit.PIECE.code
            ),
            RecipeItemEntity(
                id = "ri-c-2",
                userId = LOCAL_GUEST_ID,
                menuId = menuCroissant.id,
                itemType = RecipeItemType.INGREDIENT.wireValue,
                referenceId = ingAlmondCream.id,
                useQty = 45.0,
                useUnit = MeasureUnit.G.code
            ),
            RecipeItemEntity(
                id = "ri-c-3",
                userId = LOCAL_GUEST_ID,
                menuId = menuCroissant.id,
                itemType = RecipeItemType.PACKAGING.wireValue,
                customName = "กล่องกระดาษเบเกอรี่ + กระดาษรอง",
                unitCost = 5.5,
                useQty = 1.0,
                useUnit = MeasureUnit.PIECE.code
            )
        )
        dao.upsertRecipeItems(recipeItems)

        dao.insertPriceHistory(
            PriceHistoryEntity(
                id = "ph-sample-1",
                userId = LOCAL_GUEST_ID,
                ingredientId = ingMatcha.id,
                ingredientName = ingMatcha.name,
                oldPrice = 640.0,
                newPrice = 690.0,
                changedAt = now - 86_400_000L
            )
        )

        dao.upsertProducts(
            listOf(
                ProductEntity(
                    id = "prod-matcha-latte",
                    userId = LOCAL_GUEST_ID,
                    sku = "DRK-001",
                    barcode = "8850001001011",
                    name = "Iced Uji Matcha Latte",
                    category = "เครื่องดื่ม",
                    linkedMenuId = menuMatcha.id,
                    sellingPrice = menuMatcha.sellingPrice,
                    costPrice = 0.0,
                    stockUnit = "แก้ว",
                    currentStock = 0.0,
                    minStockThreshold = 0.0,
                    trackStock = false,
                    syncStatus = SyncStatus.PENDING.name,
                    updatedAt = now
                ),
                ProductEntity(
                    id = "prod-water-bottle",
                    userId = LOCAL_GUEST_ID,
                    sku = "RTL-002",
                    barcode = "8850001002025",
                    name = "น้ำแร่ธรรมชาติ 500 ml",
                    category = "เครื่องดื่มบรรจุขวด",
                    linkedMenuId = null,
                    sellingPrice = 20.0,
                    costPrice = 7.5,
                    stockUnit = "ขวด",
                    currentStock = 24.0,
                    minStockThreshold = 10.0,
                    trackStock = true,
                    syncStatus = SyncStatus.PENDING.name,
                    updatedAt = now
                )
            )
        )
    }

    private fun makeIngredient(
        id: String,
        userId: String,
        name: String,
        category: String,
        buyPrice: Double,
        buyQty: Double,
        buyUnit: MeasureUnit,
        yieldPercent: Double,
        stockBaseQty: Double,
        minStockBaseQty: Double,
        now: Long
    ): IngredientEntity {
        val costPerBase = CostCalculationEngine.calculateCostPerBaseUnit(
            buyPrice = buyPrice,
            buyQty = buyQty,
            buyUnit = buyUnit,
            yieldPercent = yieldPercent
        )
        return IngredientEntity(
            id = id,
            userId = userId,
            name = name,
            category = category,
            buyPrice = buyPrice,
            buyQty = buyQty,
            buyUnit = buyUnit.code,
            yieldPercent = yieldPercent,
            costPerBaseUnit = costPerBase,
            stockBaseQty = stockBaseQty,
            minStockBaseQty = minStockBaseQty,
            syncStatus = SyncStatus.PENDING.name,
            updatedAt = now
        )
    }
}
