package com.example.data.local

import com.example.data.local.dao.MenuCostDao
import com.example.data.local.entity.IngredientEntity
import com.example.data.local.entity.MenuEntity
import com.example.data.local.entity.PriceHistoryEntity
import com.example.data.local.entity.RecipeItemEntity
import com.example.data.local.entity.UserProfileEntity
import com.example.domain.engine.CostCalculationEngine
import com.example.domain.model.MeasureUnit
import com.example.domain.model.RecipeItemType
import com.example.domain.model.SyncStatus

object SampleDataSeeder {
    const val LOCAL_GUEST_ID = "00000000-0000-4000-8000-000000000001"

    suspend fun seedIfEmpty(dao: MenuCostDao) {
        if (dao.getActiveProfileOnce() != null) return

        val now = System.currentTimeMillis()
        val guestProfile = UserProfileEntity(
            id = LOCAL_GUEST_ID,
            email = "",
            displayName = "โหมดใช้งานทันที (Guest)",
            isGuest = true,
            planTier = "free",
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
            syncStatus = SyncStatus.PENDING.name,
            updatedAt = now
        )
    }
}
