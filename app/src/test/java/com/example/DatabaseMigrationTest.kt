package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.entity.DEFAULT_STORE_ID
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.RecommendedItemEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DatabaseMigrationTest {

    @Test
    fun migration1To2PreservesExistingRowsAndCreatesProductsAndMovementsTables() {
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val dbName = "migration_test_${System.nanoTime()}.db"
            context.deleteDatabase(dbName)

            // Seed genuine SQLite v1 schema and data
            val helper = FrameworkSQLiteOpenHelperFactory().create(
                SupportSQLiteOpenHelper.Configuration.builder(context)
                    .name(dbName)
                    .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            db.execSQL(
                                "CREATE TABLE user_profiles (id TEXT NOT NULL PRIMARY KEY, email TEXT NOT NULL, displayName TEXT NOT NULL, isGuest INTEGER NOT NULL, planTier TEXT NOT NULL, defaultGpPercent REAL NOT NULL, defaultVatPercent REAL NOT NULL, defaultOverheadPercent REAL NOT NULL, targetFoodCostPercent REAL NOT NULL, updatedAt INTEGER NOT NULL)"
                            )
                            db.execSQL(
                                "CREATE TABLE ingredients (id TEXT NOT NULL PRIMARY KEY, userId TEXT NOT NULL, name TEXT NOT NULL, category TEXT NOT NULL, buyPrice REAL NOT NULL, buyQty REAL NOT NULL, buyUnit TEXT NOT NULL, yieldPercent REAL NOT NULL, costPerBaseUnit REAL NOT NULL, syncStatus TEXT NOT NULL, updatedAt INTEGER NOT NULL, isDeleted INTEGER NOT NULL)"
                            )
                            db.execSQL(
                                "CREATE TABLE menus (id TEXT NOT NULL PRIMARY KEY, userId TEXT NOT NULL, name TEXT NOT NULL, category TEXT NOT NULL, sellingPrice REAL NOT NULL, deliveryPrice REAL NOT NULL, gpPercent REAL NOT NULL, vatPercent REAL NOT NULL, overheadPercent REAL NOT NULL, targetFoodCostPercent REAL NOT NULL, isSubRecipe INTEGER NOT NULL, subRecipeYieldQty REAL NOT NULL, subRecipeYieldUnit TEXT NOT NULL, syncStatus TEXT NOT NULL, updatedAt INTEGER NOT NULL, isDeleted INTEGER NOT NULL)"
                            )
                            db.execSQL(
                                "CREATE TABLE recipe_items (id TEXT NOT NULL PRIMARY KEY, userId TEXT NOT NULL, menuId TEXT NOT NULL, itemType TEXT NOT NULL, referenceId TEXT, customName TEXT NOT NULL, unitCost REAL NOT NULL, useQty REAL NOT NULL, useUnit TEXT NOT NULL, syncStatus TEXT NOT NULL, updatedAt INTEGER NOT NULL, isDeleted INTEGER NOT NULL)"
                            )
                            db.execSQL(
                                "CREATE TABLE price_history (id TEXT NOT NULL PRIMARY KEY, userId TEXT NOT NULL, ingredientId TEXT NOT NULL, ingredientName TEXT NOT NULL, oldPrice REAL NOT NULL, newPrice REAL NOT NULL, changedAt INTEGER NOT NULL)"
                            )
                            db.execSQL(
                                "INSERT INTO ingredients VALUES ('ing_v1', 'u1', 'Espresso Beans', 'Coffee', 550.0, 1.0, 'kg', 100.0, 0.55, 'SYNCED', 1000, 0)"
                            )
                        }

                        override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                    })
                    .build()
            )
            helper.writableDatabase.close()

            // Open with Room v4 via MIGRATION_1_2 + MIGRATION_2_3 + MIGRATION_3_4
            val migratedDb = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
                .addMigrations(AppDatabase.MIGRATION_1_2, AppDatabase.MIGRATION_2_3, AppDatabase.MIGRATION_3_4)
                .allowMainThreadQueries()
                .build()

            val dao = migratedDb.menuCostDao()
            val preservedIng = dao.getIngredientById("ing_v1")
            assertNotNull(preservedIng)
            assertEquals("Espresso Beans", preservedIng?.name)
            assertEquals(DEFAULT_STORE_ID, preservedIng?.storeId)
            assertEquals(0.0, preservedIng?.stockBaseQty ?: -1.0, 0.001)

            dao.upsertProduct(
                ProductEntity(
                    id = "prod_test",
                    userId = "u1",
                    sku = "SKU-01",
                    barcode = "885999",
                    name = "Americano",
                    category = "Coffee",
                    sellingPrice = 75.0,
                    costPrice = 18.0,
                    currentStock = 12.0,
                    minStockThreshold = 5.0
                )
            )
            val products = dao.observeProducts().first()
            assertEquals(1, products.size)
            assertEquals("SKU-01", products.first().sku)

            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun migration2To3PreservesExistingRowsAndCreatesPhase3To6Tables() {
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val dbName = "migration_v2_v3_${System.nanoTime()}.db"
            context.deleteDatabase(dbName)

            val helper = FrameworkSQLiteOpenHelperFactory().create(
                SupportSQLiteOpenHelper.Configuration.builder(context)
                    .name(dbName)
                    .callback(object : SupportSQLiteOpenHelper.Callback(2) {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            db.execSQL(
                                "CREATE TABLE user_profiles (id TEXT NOT NULL PRIMARY KEY, email TEXT NOT NULL, displayName TEXT NOT NULL, isGuest INTEGER NOT NULL, planTier TEXT NOT NULL, storeId TEXT NOT NULL DEFAULT 'default_store', defaultGpPercent REAL NOT NULL, defaultVatPercent REAL NOT NULL, defaultOverheadPercent REAL NOT NULL, targetFoodCostPercent REAL NOT NULL, updatedAt INTEGER NOT NULL)"
                            )
                            db.execSQL(
                                "CREATE TABLE ingredients (id TEXT NOT NULL PRIMARY KEY, userId TEXT NOT NULL, storeId TEXT NOT NULL DEFAULT 'default_store', name TEXT NOT NULL, category TEXT NOT NULL, buyPrice REAL NOT NULL, buyQty REAL NOT NULL, buyUnit TEXT NOT NULL, yieldPercent REAL NOT NULL, costPerBaseUnit REAL NOT NULL, stockBaseQty REAL NOT NULL DEFAULT 0.0, minStockBaseQty REAL NOT NULL DEFAULT 0.0, syncStatus TEXT NOT NULL, updatedAt INTEGER NOT NULL, isDeleted INTEGER NOT NULL)"
                            )
                            db.execSQL(
                                "CREATE TABLE menus (id TEXT NOT NULL PRIMARY KEY, userId TEXT NOT NULL, storeId TEXT NOT NULL DEFAULT 'default_store', name TEXT NOT NULL, category TEXT NOT NULL, sellingPrice REAL NOT NULL, deliveryPrice REAL NOT NULL, gpPercent REAL NOT NULL, vatPercent REAL NOT NULL, overheadPercent REAL NOT NULL, targetFoodCostPercent REAL NOT NULL, isSubRecipe INTEGER NOT NULL, subRecipeYieldQty REAL NOT NULL, subRecipeYieldUnit TEXT NOT NULL, syncStatus TEXT NOT NULL, updatedAt INTEGER NOT NULL, isDeleted INTEGER NOT NULL)"
                            )
                            db.execSQL(
                                "CREATE TABLE recipe_items (id TEXT NOT NULL PRIMARY KEY, userId TEXT NOT NULL, storeId TEXT NOT NULL DEFAULT 'default_store', menuId TEXT NOT NULL, itemType TEXT NOT NULL, referenceId TEXT, customName TEXT NOT NULL, unitCost REAL NOT NULL, useQty REAL NOT NULL, useUnit TEXT NOT NULL, syncStatus TEXT NOT NULL, updatedAt INTEGER NOT NULL, isDeleted INTEGER NOT NULL)"
                            )
                            db.execSQL(
                                "CREATE TABLE price_history (id TEXT NOT NULL PRIMARY KEY, userId TEXT NOT NULL, storeId TEXT NOT NULL DEFAULT 'default_store', ingredientId TEXT NOT NULL, ingredientName TEXT NOT NULL, oldPrice REAL NOT NULL, newPrice REAL NOT NULL, changedAt INTEGER NOT NULL)"
                            )
                            db.execSQL(
                                "CREATE TABLE products (id TEXT NOT NULL PRIMARY KEY, userId TEXT NOT NULL, storeId TEXT NOT NULL DEFAULT 'default_store', sku TEXT NOT NULL DEFAULT '', barcode TEXT NOT NULL DEFAULT '', name TEXT NOT NULL, category TEXT NOT NULL, linkedMenuId TEXT, sellingPrice REAL NOT NULL, costPrice REAL NOT NULL, stockUnit TEXT NOT NULL DEFAULT 'ชิ้น', currentStock REAL NOT NULL DEFAULT 0.0, minStockThreshold REAL NOT NULL DEFAULT 0.0, trackStock INTEGER NOT NULL DEFAULT 1, syncStatus TEXT NOT NULL, updatedAt INTEGER NOT NULL, isDeleted INTEGER NOT NULL DEFAULT 0)"
                            )
                            db.execSQL(
                                "CREATE TABLE stock_movements (id TEXT NOT NULL PRIMARY KEY, userId TEXT NOT NULL, storeId TEXT NOT NULL DEFAULT 'default_store', targetType TEXT NOT NULL, targetId TEXT NOT NULL, targetName TEXT NOT NULL, movementType TEXT NOT NULL, quantityDeltaBase REAL NOT NULL, balanceAfterBase REAL NOT NULL, unitCode TEXT NOT NULL, unitCostAtTime REAL NOT NULL DEFAULT 0.0, note TEXT NOT NULL DEFAULT '', referenceMenuId TEXT, syncStatus TEXT NOT NULL, createdAt INTEGER NOT NULL)"
                            )
                            db.execSQL(
                                "INSERT INTO user_profiles VALUES ('u1', 'shop@test.com', 'Owner', 0, 'free', 'default_store', 30.0, 7.0, 10.0, 35.0, 1000)"
                            )
                            db.execSQL(
                                "INSERT INTO products VALUES ('p1', 'u1', 'default_store', 'SKU-1', '8851', 'Iced Latte', 'Drink', NULL, 75.0, 20.0, 'แก้ว', 30.0, 5.0, 1, 'SYNCED', 1000, 0)"
                            )
                        }

                        override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                    })
                    .build()
            )
            helper.writableDatabase.close()

            val migratedDb = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
                .addMigrations(AppDatabase.MIGRATION_1_2, AppDatabase.MIGRATION_2_3, AppDatabase.MIGRATION_3_4)
                .allowMainThreadQueries()
                .build()

            val dao = migratedDb.menuCostDao()
            val opsDao = migratedDb.shopOperationsDao()

            val profile = dao.getActiveProfileOnce()
            assertNotNull(profile)
            assertEquals("u1", profile?.id)
            assertEquals(DEFAULT_STORE_ID, profile?.storeId)
            assertEquals("OWNER", profile?.activeRole)

            val products = dao.observeProducts().first()
            assertEquals(1, products.size)
            assertEquals("Iced Latte", products.first().name)

            // Verify Phase 3-6 tables exist and are queryable
            assertEquals(0, opsDao.observeOrders().first().size)
            assertEquals(0, opsDao.observeCustomers().first().size)
            assertEquals(0, opsDao.observeEmployees().first().size)
            assertEquals(0, opsDao.observeExpenses().first().size)
            assertEquals(0, opsDao.observeAuditLogs().first().size)

            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun migration3To4PreservesExistingRowsAndAddsEntitlementsAndReferralColumns() {
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val dbName = "migration_v3_v4_${System.nanoTime()}.db"
            context.deleteDatabase(dbName)

            val helper = FrameworkSQLiteOpenHelperFactory().create(
                SupportSQLiteOpenHelper.Configuration.builder(context)
                    .name(dbName)
                    .callback(object : SupportSQLiteOpenHelper.Callback(3) {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            db.execSQL(
                                "CREATE TABLE user_profiles (id TEXT NOT NULL PRIMARY KEY, email TEXT NOT NULL, displayName TEXT NOT NULL, isGuest INTEGER NOT NULL, planTier TEXT NOT NULL, storeId TEXT NOT NULL DEFAULT 'default_store', storeName TEXT NOT NULL DEFAULT 'Shop Manager', promptPayId TEXT NOT NULL DEFAULT '', activeRole TEXT NOT NULL DEFAULT 'OWNER', defaultGpPercent REAL NOT NULL, defaultVatPercent REAL NOT NULL, defaultOverheadPercent REAL NOT NULL, targetFoodCostPercent REAL NOT NULL, updatedAt INTEGER NOT NULL)"
                            )
                            db.execSQL(
                                "CREATE TABLE ingredients (id TEXT NOT NULL PRIMARY KEY, userId TEXT NOT NULL, storeId TEXT NOT NULL DEFAULT 'default_store', name TEXT NOT NULL, category TEXT NOT NULL, buyPrice REAL NOT NULL, buyQty REAL NOT NULL, buyUnit TEXT NOT NULL, yieldPercent REAL NOT NULL, costPerBaseUnit REAL NOT NULL, stockBaseQty REAL NOT NULL DEFAULT 0.0, minStockBaseQty REAL NOT NULL DEFAULT 0.0, syncStatus TEXT NOT NULL, updatedAt INTEGER NOT NULL, isDeleted INTEGER NOT NULL)"
                            )
                            db.execSQL(
                                "CREATE TABLE menus (id TEXT NOT NULL PRIMARY KEY, userId TEXT NOT NULL, storeId TEXT NOT NULL DEFAULT 'default_store', name TEXT NOT NULL, category TEXT NOT NULL, sellingPrice REAL NOT NULL, deliveryPrice REAL NOT NULL, gpPercent REAL NOT NULL, vatPercent REAL NOT NULL, overheadPercent REAL NOT NULL, targetFoodCostPercent REAL NOT NULL, isSubRecipe INTEGER NOT NULL, subRecipeYieldQty REAL NOT NULL, subRecipeYieldUnit TEXT NOT NULL, syncStatus TEXT NOT NULL, updatedAt INTEGER NOT NULL, isDeleted INTEGER NOT NULL)"
                            )
                            db.execSQL(
                                "CREATE TABLE recipe_items (id TEXT NOT NULL PRIMARY KEY, userId TEXT NOT NULL, storeId TEXT NOT NULL DEFAULT 'default_store', menuId TEXT NOT NULL, itemType TEXT NOT NULL, referenceId TEXT, customName TEXT NOT NULL, unitCost REAL NOT NULL, useQty REAL NOT NULL, useUnit TEXT NOT NULL, syncStatus TEXT NOT NULL, updatedAt INTEGER NOT NULL, isDeleted INTEGER NOT NULL)"
                            )
                            db.execSQL(
                                "CREATE TABLE price_history (id TEXT NOT NULL PRIMARY KEY, userId TEXT NOT NULL, storeId TEXT NOT NULL DEFAULT 'default_store', ingredientId TEXT NOT NULL, ingredientName TEXT NOT NULL, oldPrice REAL NOT NULL, newPrice REAL NOT NULL, changedAt INTEGER NOT NULL)"
                            )
                            db.execSQL(
                                "CREATE TABLE products (id TEXT NOT NULL PRIMARY KEY, userId TEXT NOT NULL, storeId TEXT NOT NULL DEFAULT 'default_store', sku TEXT NOT NULL, barcode TEXT NOT NULL, name TEXT NOT NULL, category TEXT NOT NULL, linkedMenuId TEXT, sellingPrice REAL NOT NULL, costPrice REAL NOT NULL, stockUnit TEXT NOT NULL, currentStock REAL NOT NULL, minStockThreshold REAL NOT NULL, trackStock INTEGER NOT NULL, syncStatus TEXT NOT NULL, updatedAt INTEGER NOT NULL, isDeleted INTEGER NOT NULL)"
                            )
                            db.execSQL(
                                "CREATE TABLE stock_movements (id TEXT NOT NULL PRIMARY KEY, userId TEXT NOT NULL, storeId TEXT NOT NULL DEFAULT 'default_store', targetType TEXT NOT NULL, targetId TEXT NOT NULL, targetName TEXT NOT NULL, movementType TEXT NOT NULL, quantityDeltaBase REAL NOT NULL, balanceAfterBase REAL NOT NULL, unitCode TEXT NOT NULL, unitCostAtTime REAL NOT NULL, note TEXT NOT NULL, referenceMenuId TEXT, syncStatus TEXT NOT NULL, createdAt INTEGER NOT NULL)"
                            )
                            db.execSQL("CREATE TABLE orders (id TEXT NOT NULL PRIMARY KEY, userId TEXT NOT NULL, storeId TEXT NOT NULL, orderNumber TEXT NOT NULL, idempotencyKey TEXT NOT NULL, channel TEXT NOT NULL, status TEXT NOT NULL, paymentMethod TEXT NOT NULL, customerId TEXT, customerName TEXT NOT NULL, cashierEmployeeId TEXT, cashierName TEXT NOT NULL, subtotalAmount REAL NOT NULL, discountAmount REAL NOT NULL, totalAmount REAL NOT NULL, costAmount REAL NOT NULL, cashTendered REAL NOT NULL, changeAmount REAL NOT NULL, slipReference TEXT NOT NULL, note TEXT NOT NULL, voidReason TEXT NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL, syncStatus TEXT NOT NULL, isDeleted INTEGER NOT NULL)")
                            db.execSQL("CREATE TABLE order_items (id TEXT NOT NULL PRIMARY KEY, userId TEXT NOT NULL, storeId TEXT NOT NULL, orderId TEXT NOT NULL, productId TEXT NOT NULL, productName TEXT NOT NULL, linkedMenuId TEXT, quantity REAL NOT NULL, unitPrice REAL NOT NULL, unitCost REAL NOT NULL, lineTotal REAL NOT NULL, lineCost REAL NOT NULL, createdAt INTEGER NOT NULL, syncStatus TEXT NOT NULL, isDeleted INTEGER NOT NULL)")
                            db.execSQL("CREATE TABLE customers (id TEXT NOT NULL PRIMARY KEY, userId TEXT NOT NULL, storeId TEXT NOT NULL, name TEXT NOT NULL, phone TEXT NOT NULL, email TEXT NOT NULL, loyaltyPoints INTEGER NOT NULL, totalSpent REAL NOT NULL, visitCount INTEGER NOT NULL, note TEXT NOT NULL, updatedAt INTEGER NOT NULL, syncStatus TEXT NOT NULL, isDeleted INTEGER NOT NULL)")
                            db.execSQL("CREATE TABLE employees (id TEXT NOT NULL PRIMARY KEY, userId TEXT NOT NULL, storeId TEXT NOT NULL, name TEXT NOT NULL, phone TEXT NOT NULL, role TEXT NOT NULL, monthlySalary REAL NOT NULL, hourlyRate REAL NOT NULL, commissionPercent REAL NOT NULL, active INTEGER NOT NULL, updatedAt INTEGER NOT NULL, syncStatus TEXT NOT NULL, isDeleted INTEGER NOT NULL)")
                            db.execSQL("CREATE TABLE attendance_records (id TEXT NOT NULL PRIMARY KEY, userId TEXT NOT NULL, storeId TEXT NOT NULL, employeeId TEXT NOT NULL, employeeName TEXT NOT NULL, shiftLabel TEXT NOT NULL, clockInAt INTEGER NOT NULL, clockOutAt INTEGER, regularHours REAL NOT NULL, overtimeHours REAL NOT NULL, status TEXT NOT NULL, note TEXT NOT NULL, updatedAt INTEGER NOT NULL, syncStatus TEXT NOT NULL, isDeleted INTEGER NOT NULL)")
                            db.execSQL("CREATE TABLE leave_requests (id TEXT NOT NULL PRIMARY KEY, userId TEXT NOT NULL, storeId TEXT NOT NULL, employeeId TEXT NOT NULL, employeeName TEXT NOT NULL, leaveType TEXT NOT NULL, startDateLabel TEXT NOT NULL, endDateLabel TEXT NOT NULL, daysCount REAL NOT NULL, reason TEXT NOT NULL, status TEXT NOT NULL, reviewedBy TEXT NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL, syncStatus TEXT NOT NULL, isDeleted INTEGER NOT NULL)")
                            db.execSQL("CREATE TABLE payroll_records (id TEXT NOT NULL PRIMARY KEY, userId TEXT NOT NULL, storeId TEXT NOT NULL, employeeId TEXT NOT NULL, employeeName TEXT NOT NULL, periodLabel TEXT NOT NULL, basePay REAL NOT NULL, overtimePay REAL NOT NULL, commissionPay REAL NOT NULL, bonusPay REAL NOT NULL, deductionAmount REAL NOT NULL, netPay REAL NOT NULL, status TEXT NOT NULL, approvedBy TEXT NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL, syncStatus TEXT NOT NULL, isDeleted INTEGER NOT NULL)")
                            db.execSQL("CREATE TABLE expenses (id TEXT NOT NULL PRIMARY KEY, userId TEXT NOT NULL, storeId TEXT NOT NULL, title TEXT NOT NULL, category TEXT NOT NULL, amount REAL NOT NULL, vendor TEXT NOT NULL, receiptNote TEXT NOT NULL, spentAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL, syncStatus TEXT NOT NULL, isDeleted INTEGER NOT NULL)")
                            db.execSQL("CREATE TABLE audit_logs (id TEXT NOT NULL PRIMARY KEY, userId TEXT NOT NULL, storeId TEXT NOT NULL, actorUid TEXT NOT NULL, actorName TEXT NOT NULL, actorRole TEXT NOT NULL, actionType TEXT NOT NULL, targetType TEXT NOT NULL, targetId TEXT NOT NULL, summary TEXT NOT NULL, details TEXT NOT NULL, createdAt INTEGER NOT NULL, syncStatus TEXT NOT NULL)")
                            db.execSQL("CREATE TABLE role_permissions (id TEXT NOT NULL PRIMARY KEY, userId TEXT NOT NULL, storeId TEXT NOT NULL, roleName TEXT NOT NULL, permissionsCsv TEXT NOT NULL, updatedAt INTEGER NOT NULL, syncStatus TEXT NOT NULL)")

                            db.execSQL(
                                "INSERT INTO user_profiles VALUES ('u_v3', 'owner@shop.th', 'Chef Som', 0, 'free', 'default_store', 'Som Cafe', '0812345678', 'OWNER', 30.0, 7.0, 10.0, 35.0, 2000)"
                            )
                        }

                        override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                    })
                    .build()
            )
            helper.writableDatabase.close()

            val migratedDb = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
                .addMigrations(AppDatabase.MIGRATION_1_2, AppDatabase.MIGRATION_2_3, AppDatabase.MIGRATION_3_4)
                .allowMainThreadQueries()
                .build()

            val dao = migratedDb.menuCostDao()
            val profile = dao.getActiveProfileOnce()
            assertNotNull(profile)
            assertEquals("u_v3", profile?.id)
            assertEquals("Som Cafe", profile?.storeName)
            assertEquals("", profile?.referralCode)
            assertEquals("", profile?.referredBy)
            assertEquals(0, profile?.referralCount)
            assertEquals(0L, profile?.bonusProUntil)
            assertEquals("", profile?.storeAddress)
            assertEquals("", profile?.storePhone)

            dao.upsertRecommendedItems(
                listOf(
                    RecommendedItemEntity(
                        id = "rec_scale",
                        title = "Precision Scale 0.01g",
                        category = "Kitchen",
                        description = "Accurate micro-dosing scale",
                        priceHint = "฿390",
                        affiliateTag = "shopmanager_scale",
                        externalUrl = "https://example.com/scale",
                        sortOrder = 1,
                        isActive = true,
                        updatedAt = 2000L
                    )
                )
            )
            val recs = dao.observeRecommendedItems().first()
            assertEquals(1, recs.size)
            assertEquals("shopmanager_scale", recs.first().affiliateTag)

            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }
}
