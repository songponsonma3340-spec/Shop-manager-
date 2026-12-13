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
