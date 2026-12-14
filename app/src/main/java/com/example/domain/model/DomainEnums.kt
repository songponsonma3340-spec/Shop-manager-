package com.example.domain.model

enum class UnitDimension {
    MASS,
    VOLUME,
    COUNT
}

enum class MeasureUnit(
    val code: String,
    val labelTh: String,
    val dimension: UnitDimension,
    val toBaseFactor: Double,
    val baseCode: String
) {
    KG("kg", "กิโลกรัม (kg)", UnitDimension.MASS, 1000.0, "g"),
    G("g", "กรัม (g)", UnitDimension.MASS, 1.0, "g"),
    LITER("L", "ลิตร (L)", UnitDimension.VOLUME, 1000.0, "ml"),
    ML("ml", "มิลลิลิตร (ml)", UnitDimension.VOLUME, 1.0, "ml"),
    TBSP("ช้อนโต๊ะ", "ช้อนโต๊ะ (15 ml/g)", UnitDimension.VOLUME, 15.0, "ml"),
    TSP("ช้อนชา", "ช้อนชา (5 ml/g)", UnitDimension.VOLUME, 5.0, "ml"),
    PIECE("ชิ้น", "ชิ้น", UnitDimension.COUNT, 1.0, "ชิ้น"),
    EGG("ฟอง", "ฟอง", UnitDimension.COUNT, 1.0, "ฟอง");

    companion object {
        fun fromCode(code: String): MeasureUnit {
            return entries.firstOrNull {
                it.code.equals(code.trim(), ignoreCase = true)
            } ?: when (code.trim().lowercase()) {
                "tbsp" -> TBSP
                "tsp" -> TSP
                "l" -> LITER
                "pcs", "pc", "piece" -> PIECE
                "egg" -> EGG
                else -> G
            }
        }

        /**
         * Returns compatible usage units given a purchase/yield unit.
         * Allows kitchen spoons (ช้อนโต๊ะ, ช้อนชา) for both mass and volume ingredients.
         */
        fun compatibleUnitsFor(buyUnit: MeasureUnit): List<MeasureUnit> {
            return when (buyUnit.dimension) {
                UnitDimension.MASS -> listOf(G, KG, TBSP, TSP)
                UnitDimension.VOLUME -> listOf(ML, LITER, TBSP, TSP)
                UnitDimension.COUNT -> listOf(buyUnit, PIECE, EGG).distinct()
            }
        }
    }
}

enum class SyncStatus(val labelTh: String) {
    SYNCED("ซิงก์แล้ว"),
    PENDING("รอซิงก์"),
    CONFLICT("พบความขัดแย้ง")
}

enum class RecipeItemType(val wireValue: String, val labelTh: String) {
    INGREDIENT("ingredient", "วัตถุดิบ"),
    SUB_RECIPE("sub_recipe", "สูตรย่อย"),
    PACKAGING("packaging", "บรรจุภัณฑ์");

    companion object {
        fun fromWire(value: String): RecipeItemType {
            return entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: INGREDIENT
        }
    }
}

enum class ProfitHealth(val labelTh: String) {
    HEALTHY("กำไรดี"),
    TIGHT("กำไรตึง"),
    LOSS("เสี่ยงขาดทุน")
}

enum class StockTargetType(val wireValue: String) {
    INGREDIENT("ingredient"),
    PRODUCT("product");

    companion object {
        fun fromWire(value: String): StockTargetType =
            entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: INGREDIENT
    }
}

enum class StockMovementType(
    val wireValue: String,
    val labelTh: String,
    val labelEn: String
) {
    STOCK_IN("stock_in", "รับสินค้าเข้า", "Stock In"),
    STOCK_OUT("stock_out", "เบิก/ตัดสต็อก", "Stock Out"),
    ADJUSTMENT("adjustment", "ปรับยอดสต็อก", "Adjustment"),
    RECIPE_DEDUCTION("recipe_deduction", "ตัดสต็อกตามสูตร", "Recipe Deduction");

    fun label(language: AppLanguage): String =
        if (language == AppLanguage.TH) labelTh else labelEn

    companion object {
        fun fromWire(value: String): StockMovementType =
            entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: ADJUSTMENT
    }
}

enum class OrderChannel(val wireValue: String, val labelTh: String, val labelEn: String) {
    DINE_IN("dine_in", "หน้าร้าน", "Dine-in"),
    TAKEAWAY("takeaway", "กลับบ้าน", "Takeaway"),
    DELIVERY("delivery", "เดลิเวอรี", "Delivery");

    fun label(language: AppLanguage): String = if (language == AppLanguage.TH) labelTh else labelEn

    companion object {
        fun fromWire(value: String): OrderChannel =
            entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: DINE_IN
    }
}

enum class OrderStatus(val wireValue: String, val labelTh: String, val labelEn: String) {
    COMPLETED("completed", "สำเร็จ", "Completed"),
    VOIDED("voided", "ยกเลิกบิล", "Voided"),
    REFUNDED("refunded", "คืนเงิน", "Refunded");

    fun label(language: AppLanguage): String = if (language == AppLanguage.TH) labelTh else labelEn

    companion object {
        fun fromWire(value: String): OrderStatus =
            entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: COMPLETED
    }
}

enum class PaymentMethod(val wireValue: String, val labelTh: String, val labelEn: String) {
    CASH("cash", "เงินสด", "Cash"),
    PROMPTPAY_QR("promptpay_qr", "PromptPay QR", "PromptPay QR"),
    TRANSFER("transfer", "โอนเงิน", "Transfer");

    fun label(language: AppLanguage): String = if (language == AppLanguage.TH) labelTh else labelEn

    companion object {
        fun fromWire(value: String): PaymentMethod =
            entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: CASH
    }
}

enum class StaffRole(val wireValue: String, val labelTh: String, val labelEn: String) {
    OWNER("OWNER", "เจ้าของร้าน", "Owner"),
    MANAGER("MANAGER", "ผู้จัดการ", "Manager"),
    CASHIER("CASHIER", "แคชเชียร์", "Cashier"),
    CHEF("CHEF", "เชฟ/ครัว", "Chef");

    fun label(language: AppLanguage): String = if (language == AppLanguage.TH) labelTh else labelEn

    companion object {
        fun fromWire(value: String): StaffRole =
            entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: OWNER
    }
}

enum class LeaveType(val wireValue: String, val labelTh: String, val labelEn: String) {
    SICK("sick", "ลาป่วย", "Sick Leave"),
    PERSONAL("personal", "ลากิจ", "Personal Leave"),
    ANNUAL("annual", "ลาพักร้อน", "Annual Leave");

    fun label(language: AppLanguage): String = if (language == AppLanguage.TH) labelTh else labelEn

    companion object {
        fun fromWire(value: String): LeaveType =
            entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: PERSONAL
    }
}

enum class LeaveStatus(val wireValue: String, val labelTh: String, val labelEn: String) {
    PENDING("pending", "รออนุมัติ", "Pending"),
    APPROVED("approved", "อนุมัติแล้ว", "Approved"),
    REJECTED("rejected", "ไม่อนุมัติ", "Rejected");

    fun label(language: AppLanguage): String = if (language == AppLanguage.TH) labelTh else labelEn

    companion object {
        fun fromWire(value: String): LeaveStatus =
            entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: PENDING
    }
}

enum class PayrollStatus(val wireValue: String, val labelTh: String, val labelEn: String) {
    DRAFT("draft", "ร่างคำนวณ", "Draft"),
    APPROVED("approved", "อนุมัติจ่าย", "Approved"),
    PAID("paid", "จ่ายแล้ว", "Paid");

    fun label(language: AppLanguage): String = if (language == AppLanguage.TH) labelTh else labelEn

    companion object {
        fun fromWire(value: String): PayrollStatus =
            entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: DRAFT
    }
}

enum class ExpenseCategory(val wireValue: String, val labelTh: String, val labelEn: String) {
    SUPPLIER("supplier", "ซื้อวัตถุดิบ/สินค้า", "Supplier"),
    RENT("rent", "ค่าเช่าร้าน", "Rent"),
    UTILITIES("utilities", "ค่าน้ำ-ค่าไฟ-เน็ต", "Utilities"),
    SALARY("salary", "ค่าจ้างพนักงาน", "Payroll"),
    MARKETING("marketing", "การตลาด/โฆษณา", "Marketing"),
    OTHER("other", "ค่าใช้จ่ายอื่นๆ", "Other");

    fun label(language: AppLanguage): String = if (language == AppLanguage.TH) labelTh else labelEn

    companion object {
        fun fromWire(value: String): ExpenseCategory =
            entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: OTHER
    }
}

enum class AppPermission(val wireValue: String, val labelTh: String, val labelEn: String) {
    POS_CHECKOUT("pos_checkout", "ขายหน้าร้าน POS", "POS Checkout"),
    VOID_REFUND("void_refund", "ยกเลิกบิล/คืนเงิน", "Void / Refund Orders"),
    MANAGE_INVENTORY("manage_inventory", "จัดการสินค้าและสต็อก", "Products & Stock"),
    MANAGE_RECIPES("manage_recipes", "แก้ไขสูตรอาหารและราคา", "Recipes & Costing"),
    MANAGE_HR_LEAVE("manage_hr_leave", "อนุมัติวันลาและกะงาน", "Approve Leave & Attendance"),
    APPROVE_PAYROLL("approve_payroll", "อนุมัติเงินเดือน", "Approve Payroll"),
    MANAGE_EXPENSES("manage_expenses", "จัดการรายจ่าย", "Manage Expenses"),
    VIEW_REPORTS("view_reports", "ดูรายงานการเงิน/ส่งออก", "Reports & Export"),
    MANAGE_PERMISSIONS("manage_permissions", "จัดการสิทธิ์และดู Audit Log", "Permissions & Audit Logs");

    fun label(language: AppLanguage): String = if (language == AppLanguage.TH) labelTh else labelEn
}
