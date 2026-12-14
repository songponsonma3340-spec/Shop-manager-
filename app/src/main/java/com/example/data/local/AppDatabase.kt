package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.dao.MenuCostDao
import com.example.data.local.dao.ShopOperationsDao
import com.example.data.local.entity.AttendanceRecordEntity
import com.example.data.local.entity.AuditLogEntity
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.EmployeeEntity
import com.example.data.local.entity.ExpenseEntity
import com.example.data.local.entity.IngredientEntity
import com.example.data.local.entity.LeaveRequestEntity
import com.example.data.local.entity.MenuEntity
import com.example.data.local.entity.OrderEntity
import com.example.data.local.entity.OrderItemEntity
import com.example.data.local.entity.PayrollRecordEntity
import com.example.data.local.entity.PdpaConsentEntity
import com.example.data.local.entity.PriceHistoryEntity
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.RecipeItemEntity
import com.example.data.local.entity.RecommendedItemEntity
import com.example.data.local.entity.RolePermissionEntity
import com.example.data.local.entity.StockMovementEntity
import com.example.data.local.entity.UserProfileEntity

@Database(
    entities = [
        UserProfileEntity::class,
        IngredientEntity::class,
        MenuEntity::class,
        RecipeItemEntity::class,
        PriceHistoryEntity::class,
        ProductEntity::class,
        StockMovementEntity::class,
        OrderEntity::class,
        OrderItemEntity::class,
        CustomerEntity::class,
        EmployeeEntity::class,
        AttendanceRecordEntity::class,
        LeaveRequestEntity::class,
        PayrollRecordEntity::class,
        ExpenseEntity::class,
        AuditLogEntity::class,
        RolePermissionEntity::class,
        RecommendedItemEntity::class,
        PdpaConsentEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun menuCostDao(): MenuCostDao
    abstract fun shopOperationsDao(): ShopOperationsDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_profiles ADD COLUMN storeId TEXT NOT NULL DEFAULT 'default_store'")
                db.execSQL("ALTER TABLE ingredients ADD COLUMN storeId TEXT NOT NULL DEFAULT 'default_store'")
                db.execSQL("ALTER TABLE ingredients ADD COLUMN stockBaseQty REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE ingredients ADD COLUMN minStockBaseQty REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE menus ADD COLUMN storeId TEXT NOT NULL DEFAULT 'default_store'")
                db.execSQL("ALTER TABLE recipe_items ADD COLUMN storeId TEXT NOT NULL DEFAULT 'default_store'")
                db.execSQL("ALTER TABLE price_history ADD COLUMN storeId TEXT NOT NULL DEFAULT 'default_store'")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `products` (
                        `id` TEXT NOT NULL,
                        `userId` TEXT NOT NULL,
                        `storeId` TEXT NOT NULL DEFAULT 'default_store',
                        `sku` TEXT NOT NULL,
                        `barcode` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `linkedMenuId` TEXT,
                        `sellingPrice` REAL NOT NULL,
                        `costPrice` REAL NOT NULL,
                        `stockUnit` TEXT NOT NULL,
                        `currentStock` REAL NOT NULL,
                        `minStockThreshold` REAL NOT NULL,
                        `trackStock` INTEGER NOT NULL,
                        `syncStatus` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `isDeleted` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `stock_movements` (
                        `id` TEXT NOT NULL,
                        `userId` TEXT NOT NULL,
                        `storeId` TEXT NOT NULL DEFAULT 'default_store',
                        `targetType` TEXT NOT NULL,
                        `targetId` TEXT NOT NULL,
                        `targetName` TEXT NOT NULL,
                        `movementType` TEXT NOT NULL,
                        `quantityDeltaBase` REAL NOT NULL,
                        `balanceAfterBase` REAL NOT NULL,
                        `unitCode` TEXT NOT NULL,
                        `unitCostAtTime` REAL NOT NULL,
                        `note` TEXT NOT NULL,
                        `referenceMenuId` TEXT,
                        `syncStatus` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_profiles ADD COLUMN storeName TEXT NOT NULL DEFAULT 'Shop Manager'")
                db.execSQL("ALTER TABLE user_profiles ADD COLUMN promptPayId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE user_profiles ADD COLUMN activeRole TEXT NOT NULL DEFAULT 'OWNER'")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `orders` (
                        `id` TEXT NOT NULL,
                        `userId` TEXT NOT NULL,
                        `storeId` TEXT NOT NULL DEFAULT 'default_store',
                        `orderNumber` TEXT NOT NULL,
                        `idempotencyKey` TEXT NOT NULL,
                        `channel` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `paymentMethod` TEXT NOT NULL,
                        `customerId` TEXT,
                        `customerName` TEXT NOT NULL,
                        `cashierEmployeeId` TEXT,
                        `cashierName` TEXT NOT NULL,
                        `subtotalAmount` REAL NOT NULL,
                        `discountAmount` REAL NOT NULL,
                        `totalAmount` REAL NOT NULL,
                        `costAmount` REAL NOT NULL,
                        `cashTendered` REAL NOT NULL,
                        `changeAmount` REAL NOT NULL,
                        `slipReference` TEXT NOT NULL,
                        `note` TEXT NOT NULL,
                        `voidReason` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `syncStatus` TEXT NOT NULL,
                        `isDeleted` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `order_items` (
                        `id` TEXT NOT NULL,
                        `userId` TEXT NOT NULL,
                        `storeId` TEXT NOT NULL DEFAULT 'default_store',
                        `orderId` TEXT NOT NULL,
                        `productId` TEXT NOT NULL,
                        `productName` TEXT NOT NULL,
                        `linkedMenuId` TEXT,
                        `quantity` REAL NOT NULL,
                        `unitPrice` REAL NOT NULL,
                        `unitCost` REAL NOT NULL,
                        `lineTotal` REAL NOT NULL,
                        `lineCost` REAL NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `syncStatus` TEXT NOT NULL,
                        `isDeleted` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `customers` (
                        `id` TEXT NOT NULL,
                        `userId` TEXT NOT NULL,
                        `storeId` TEXT NOT NULL DEFAULT 'default_store',
                        `name` TEXT NOT NULL,
                        `phone` TEXT NOT NULL,
                        `email` TEXT NOT NULL,
                        `loyaltyPoints` INTEGER NOT NULL,
                        `totalSpent` REAL NOT NULL,
                        `visitCount` INTEGER NOT NULL,
                        `note` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `syncStatus` TEXT NOT NULL,
                        `isDeleted` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `employees` (
                        `id` TEXT NOT NULL,
                        `userId` TEXT NOT NULL,
                        `storeId` TEXT NOT NULL DEFAULT 'default_store',
                        `name` TEXT NOT NULL,
                        `phone` TEXT NOT NULL,
                        `role` TEXT NOT NULL,
                        `monthlySalary` REAL NOT NULL,
                        `hourlyRate` REAL NOT NULL,
                        `commissionPercent` REAL NOT NULL,
                        `active` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `syncStatus` TEXT NOT NULL,
                        `isDeleted` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `attendance_records` (
                        `id` TEXT NOT NULL,
                        `userId` TEXT NOT NULL,
                        `storeId` TEXT NOT NULL DEFAULT 'default_store',
                        `employeeId` TEXT NOT NULL,
                        `employeeName` TEXT NOT NULL,
                        `shiftLabel` TEXT NOT NULL,
                        `clockInAt` INTEGER NOT NULL,
                        `clockOutAt` INTEGER,
                        `regularHours` REAL NOT NULL,
                        `overtimeHours` REAL NOT NULL,
                        `status` TEXT NOT NULL,
                        `note` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `syncStatus` TEXT NOT NULL,
                        `isDeleted` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `leave_requests` (
                        `id` TEXT NOT NULL,
                        `userId` TEXT NOT NULL,
                        `storeId` TEXT NOT NULL DEFAULT 'default_store',
                        `employeeId` TEXT NOT NULL,
                        `employeeName` TEXT NOT NULL,
                        `leaveType` TEXT NOT NULL,
                        `startDateLabel` TEXT NOT NULL,
                        `endDateLabel` TEXT NOT NULL,
                        `daysCount` REAL NOT NULL,
                        `reason` String NOT NULL,
                        `status` TEXT NOT NULL,
                        `reviewedBy` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `syncStatus` TEXT NOT NULL,
                        `isDeleted` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent().replace("String NOT NULL", "TEXT NOT NULL")
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `payroll_records` (
                        `id` TEXT NOT NULL,
                        `userId` TEXT NOT NULL,
                        `storeId` TEXT NOT NULL DEFAULT 'default_store',
                        `employeeId` TEXT NOT NULL,
                        `employeeName` TEXT NOT NULL,
                        `periodLabel` TEXT NOT NULL,
                        `basePay` REAL NOT NULL,
                        `overtimePay` REAL NOT NULL,
                        `commissionPay` REAL NOT NULL,
                        `bonusPay` REAL NOT NULL,
                        `deductionAmount` REAL NOT NULL,
                        `netPay` REAL NOT NULL,
                        `status` TEXT NOT NULL,
                        `approvedBy` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `syncStatus` TEXT NOT NULL,
                        `isDeleted` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `expenses` (
                        `id` TEXT NOT NULL,
                        `userId` TEXT NOT NULL,
                        `storeId` TEXT NOT NULL DEFAULT 'default_store',
                        `title` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `amount` REAL NOT NULL,
                        `vendor` TEXT NOT NULL,
                        `receiptNote` TEXT NOT NULL,
                        `spentAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `syncStatus` TEXT NOT NULL,
                        `isDeleted` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `audit_logs` (
                        `id` TEXT NOT NULL,
                        `userId` TEXT NOT NULL,
                        `storeId` TEXT NOT NULL DEFAULT 'default_store',
                        `actorUid` TEXT NOT NULL,
                        `actorName` TEXT NOT NULL,
                        `actorRole` TEXT NOT NULL,
                        `actionType` TEXT NOT NULL,
                        `targetType` TEXT NOT NULL,
                        `targetId` TEXT NOT NULL,
                        `summary` TEXT NOT NULL,
                        `details` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `syncStatus` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `role_permissions` (
                        `id` TEXT NOT NULL,
                        `userId` TEXT NOT NULL,
                        `storeId` TEXT NOT NULL DEFAULT 'default_store',
                        `roleName` TEXT NOT NULL,
                        `permissionsCsv` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `syncStatus` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4: Migration = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_profiles ADD COLUMN referralCode TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE user_profiles ADD COLUMN referredBy TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE user_profiles ADD COLUMN referralCount INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_profiles ADD COLUMN bonusProUntil INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_profiles ADD COLUMN storeAddress TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE user_profiles ADD COLUMN storePhone TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `recommended_items` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `priceHint` TEXT NOT NULL,
                        `affiliateTag` TEXT NOT NULL,
                        `externalUrl` TEXT NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        `isActive` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_4_5: Migration = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `pdpa_consents` (
                        `id` TEXT NOT NULL,
                        `userId` TEXT NOT NULL,
                        `policyVersion` TEXT NOT NULL,
                        `strictlyNecessary` INTEGER NOT NULL,
                        `cloudBackupConsent` INTEGER NOT NULL,
                        `diagnosticsConsent` INTEGER NOT NULL,
                        `actionType` TEXT NOT NULL,
                        `consentedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "menucost_offline_first.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
