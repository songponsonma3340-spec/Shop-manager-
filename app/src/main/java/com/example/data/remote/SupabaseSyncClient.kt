package com.example.data.remote

import com.example.BuildConfig
import com.example.data.local.entity.IngredientEntity
import com.example.data.local.entity.MenuEntity
import com.example.data.local.entity.PriceHistoryEntity
import com.example.data.local.entity.RecipeItemEntity
import com.example.data.local.entity.UserProfileEntity
import com.example.domain.model.SyncStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class SupabaseAuthResult(
    val userId: String,
    val email: String,
    val accessToken: String
)

class SupabaseSyncClient {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    val isConfigured: Boolean
        get() = BuildConfig.SUPABASE_URL.isNotBlank() && BuildConfig.SUPABASE_ANON_KEY.isNotBlank()

    suspend fun signInWithEmail(email: String, password: String): Result<SupabaseAuthResult> =
        withContext(Dispatchers.IO) {
            runCatching {
                val baseUrl = BuildConfig.SUPABASE_URL.trimEnd('/')
                val payload = JSONObject()
                    .put("email", email.trim())
                    .put("password", password)
                    .toString()

                val req = Request.Builder()
                    .url("$baseUrl/auth/v1/token?grant_type=password")
                    .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
                    .addHeader("Content-Type", "application/json")
                    .post(payload.toRequestBody(jsonMedia))
                    .build()

                httpClient.newCall(req).execute().use { res ->
                    val body = res.body?.string().orEmpty()
                    if (!res.isSuccessful) {
                        val msg = runCatching { JSONObject(body).optString("error_description") }.getOrNull()
                        throw IllegalStateException(msg?.ifBlank { null } ?: "Sign-in failed (${res.code})")
                    }
                    val json = JSONObject(body)
                    val userObj = json.getJSONObject("user")
                    SupabaseAuthResult(
                        userId = userObj.getString("id"),
                        email = userObj.optString("email", email),
                        accessToken = json.getString("access_token")
                    )
                }
            }
        }

    suspend fun signUpWithEmail(email: String, password: String): Result<SupabaseAuthResult> =
        withContext(Dispatchers.IO) {
            runCatching {
                val baseUrl = BuildConfig.SUPABASE_URL.trimEnd('/')
                val payload = JSONObject()
                    .put("email", email.trim())
                    .put("password", password)
                    .toString()

                val req = Request.Builder()
                    .url("$baseUrl/auth/v1/signup")
                    .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
                    .addHeader("Content-Type", "application/json")
                    .post(payload.toRequestBody(jsonMedia))
                    .build()

                httpClient.newCall(req).execute().use { res ->
                    val body = res.body?.string().orEmpty()
                    if (!res.isSuccessful) {
                        val msg = runCatching { JSONObject(body).optString("msg") }.getOrNull()
                        throw IllegalStateException(msg?.ifBlank { null } ?: "Sign-up failed (${res.code})")
                    }
                    val json = JSONObject(body)
                    val userObj = json.optJSONObject("user") ?: json
                    SupabaseAuthResult(
                        userId = userObj.getString("id"),
                        email = userObj.optString("email", email),
                        accessToken = json.optString("access_token", "")
                    )
                }
            }
        }

    suspend fun upsertProfile(token: String, profile: UserProfileEntity): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = JSONObject()
                    .put("id", profile.id)
                    .put("plan_tier", profile.planTier)
                    .put("default_gp_percent", profile.defaultGpPercent)
                    .put("default_vat_percent", profile.defaultVatPercent)
                    .put("default_overhead_percent", profile.defaultOverheadPercent)
                    .put("target_food_cost_percent", profile.targetFoodCostPercent)
                    .put("updated_at", toIsoUtc(profile.updatedAt))
                postUpsert(token, "user_profiles", payload.toString())
            }
        }

    suspend fun pushIngredients(token: String, items: List<IngredientEntity>): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (items.isEmpty()) return@runCatching
                val arr = JSONArray()
                items.forEach { ing ->
                    arr.put(
                        JSONObject()
                            .put("id", ing.id)
                            .put("user_id", ing.userId)
                            .put("name", ing.name)
                            .put("category", ing.category)
                            .put("buy_price", ing.buyPrice)
                            .put("buy_qty", ing.buyQty)
                            .put("buy_unit", ing.buyUnit)
                            .put("yield_percent", ing.yieldPercent)
                            .put("cost_per_base_unit", ing.costPerBaseUnit)
                            .put("updated_at", toIsoUtc(ing.updatedAt))
                            .put("is_deleted", ing.isDeleted)
                    )
                }
                postUpsert(token, "ingredients", arr.toString())
            }
        }

    suspend fun pushMenus(token: String, menus: List<MenuEntity>): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (menus.isEmpty()) return@runCatching
                val arr = JSONArray()
                menus.forEach { m ->
                    arr.put(
                        JSONObject()
                            .put("id", m.id)
                            .put("user_id", m.userId)
                            .put("name", m.name)
                            .put("category", m.category)
                            .put("selling_price", m.sellingPrice)
                            .put("delivery_price", m.deliveryPrice)
                            .put("gp_percent", m.gpPercent)
                            .put("vat_percent", m.vatPercent)
                            .put("overhead_percent", m.overheadPercent)
                            .put("target_food_cost_percent", m.targetFoodCostPercent)
                            .put("is_sub_recipe", m.isSubRecipe)
                            .put("sub_recipe_yield_qty", m.subRecipeYieldQty)
                            .put("sub_recipe_yield_unit", m.subRecipeYieldUnit)
                            .put("updated_at", toIsoUtc(m.updatedAt))
                            .put("is_deleted", m.isDeleted)
                    )
                }
                postUpsert(token, "menus", arr.toString())
            }
        }

    suspend fun pushRecipeItems(token: String, items: List<RecipeItemEntity>): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (items.isEmpty()) return@runCatching
                val arr = JSONArray()
                items.forEach { ri ->
                    arr.put(
                        JSONObject()
                            .put("id", ri.id)
                            .put("user_id", ri.userId)
                            .put("menu_id", ri.menuId)
                            .put("item_type", ri.itemType)
                            .put("reference_id", ri.referenceId ?: JSONObject.NULL)
                            .put("custom_name", ri.customName)
                            .put("unit_cost", ri.unitCost)
                            .put("use_qty", ri.useQty)
                            .put("use_unit", ri.useUnit)
                            .put("updated_at", toIsoUtc(ri.updatedAt))
                            .put("is_deleted", ri.isDeleted)
                    )
                }
                postUpsert(token, "recipe_items", arr.toString())
            }
        }

    suspend fun pullIngredients(token: String): Result<List<IngredientEntity>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val arr = getTable(token, "ingredients")
                List(arr.length()) { idx ->
                    val o = arr.getJSONObject(idx)
                    IngredientEntity(
                        id = o.getString("id"),
                        userId = o.getString("user_id"),
                        name = o.getString("name"),
                        category = o.optString("category", "วัตถุดิบทั่วไป"),
                        buyPrice = o.getDouble("buy_price"),
                        buyQty = o.getDouble("buy_qty"),
                        buyUnit = o.getString("buy_unit"),
                        yieldPercent = o.getDouble("yield_percent"),
                        costPerBaseUnit = o.getDouble("cost_per_base_unit"),
                        syncStatus = SyncStatus.SYNCED.name,
                        updatedAt = parseIsoUtc(o.getString("updated_at")),
                        isDeleted = o.optBoolean("is_deleted", false)
                    )
                }
            }
        }

    suspend fun pullMenus(token: String): Result<List<MenuEntity>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val arr = getTable(token, "menus")
                List(arr.length()) { idx ->
                    val o = arr.getJSONObject(idx)
                    MenuEntity(
                        id = o.getString("id"),
                        userId = o.getString("user_id"),
                        name = o.getString("name"),
                        category = o.optString("category", "เมนูหลัก"),
                        sellingPrice = o.getDouble("selling_price"),
                        deliveryPrice = o.getDouble("delivery_price"),
                        gpPercent = o.getDouble("gp_percent"),
                        vatPercent = o.optDouble("vat_percent", 7.0),
                        overheadPercent = o.getDouble("overhead_percent"),
                        targetFoodCostPercent = o.optDouble("target_food_cost_percent", 35.0),
                        isSubRecipe = o.optBoolean("is_sub_recipe", false),
                        subRecipeYieldQty = o.optDouble("sub_recipe_yield_qty", 1.0),
                        subRecipeYieldUnit = o.optString("sub_recipe_yield_unit", "g"),
                        syncStatus = SyncStatus.SYNCED.name,
                        updatedAt = parseIsoUtc(o.getString("updated_at")),
                        isDeleted = o.optBoolean("is_deleted", false)
                    )
                }
            }
        }

    suspend fun pullRecipeItems(token: String): Result<List<RecipeItemEntity>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val arr = getTable(token, "recipe_items")
                List(arr.length()) { idx ->
                    val o = arr.getJSONObject(idx)
                    RecipeItemEntity(
                        id = o.getString("id"),
                        userId = o.getString("user_id"),
                        menuId = o.getString("menu_id"),
                        itemType = o.getString("item_type"),
                        referenceId = if (o.isNull("reference_id")) null else o.optString("reference_id"),
                        customName = o.optString("custom_name", ""),
                        unitCost = o.optDouble("unit_cost", 0.0),
                        useQty = o.getDouble("use_qty"),
                        useUnit = o.getString("use_unit"),
                        syncStatus = SyncStatus.SYNCED.name,
                        updatedAt = parseIsoUtc(o.getString("updated_at")),
                        isDeleted = o.optBoolean("is_deleted", false)
                    )
                }
            }
        }

    private fun postUpsert(token: String, table: String, jsonBody: String) {
        val baseUrl = BuildConfig.SUPABASE_URL.trimEnd('/')
        val req = Request.Builder()
            .url("$baseUrl/rest/v1/$table")
            .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Content-Type", "application/json")
            .addHeader("Prefer", "resolution=merge-duplicates")
            .post(jsonBody.toRequestBody(jsonMedia))
            .build()

        httpClient.newCall(req).execute().use { res ->
            if (!res.isSuccessful) {
                throw IllegalStateException("Sync $table failed: ${res.code} ${res.body?.string()}")
            }
        }
    }

    private fun getTable(token: String, table: String): JSONArray {
        val baseUrl = BuildConfig.SUPABASE_URL.trimEnd('/')
        val req = Request.Builder()
            .url("$baseUrl/rest/v1/$table?select=*")
            .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
            .addHeader("Authorization", "Bearer $token")
            .get()
            .build()

        httpClient.newCall(req).execute().use { res ->
            val body = res.body?.string().orEmpty()
            if (!res.isSuccessful) {
                throw IllegalStateException("Fetch $table failed: ${res.code} $body")
            }
            return JSONArray(body)
        }
    }

    private fun toIsoUtc(millis: Long): String {
        return java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }.format(java.util.Date(millis))
    }

    private fun parseIsoUtc(iso: String): Long {
        return runCatching {
            val clean = iso.substringBefore('+').substringBefore('Z')
            val sdf = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", java.util.Locale.US).apply {
                timeZone = java.util.TimeZone.getTimeZone("UTC")
            }
            sdf.parse(clean)?.time ?: System.currentTimeMillis()
        }.getOrDefault(System.currentTimeMillis())
    }
}
