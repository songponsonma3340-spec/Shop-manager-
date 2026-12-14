-- ============================================================================
-- Recipe & Menu Cost Calculator & Shop Manager - Supabase PostgreSQL Schema & RLS
-- ============================================================================
-- Includes:
-- 1. Plan Entitlements (free, pro_monthly, lifetime + referral Pro trial bonus)
-- 2. Referral Code & Invite System (referral_code, referred_by, referral_count)
-- 3. Recommended Gear & Suppliers (no ads / affiliate-tagged helpful tools)
-- 4. Offline-First Two-Way Sync with updated_at, soft delete, and strict RLS
-- ============================================================================

CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- ----------------------------------------------------------------------------
-- 1. Trigger Function: Automatically update `updated_at` timestamp on UPDATE
-- ----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION public.set_updated_at()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = timezone('utc', now());
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- ----------------------------------------------------------------------------
-- 2. Table: user_profiles (with Plan Entitlements & Referral metadata)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.user_profiles (
    id UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    plan_tier TEXT NOT NULL DEFAULT 'free' CHECK (plan_tier IN ('free', 'pro_monthly', 'lifetime')),
    referral_code TEXT UNIQUE,
    referred_by TEXT NULL,
    referral_count INTEGER NOT NULL DEFAULT 0 CHECK (referral_count >= 0),
    bonus_pro_until TIMESTAMPTZ NULL,
    default_gp_percent NUMERIC(5,2) NOT NULL DEFAULT 30.00 CHECK (default_gp_percent >= 0 AND default_gp_percent < 100),
    default_vat_percent NUMERIC(5,2) NOT NULL DEFAULT 7.00 CHECK (default_vat_percent >= 0 AND default_vat_percent <= 100),
    default_overhead_percent NUMERIC(5,2) NOT NULL DEFAULT 10.00 CHECK (default_overhead_percent >= 0 AND default_overhead_percent <= 200),
    target_food_cost_percent NUMERIC(5,2) NOT NULL DEFAULT 35.00 CHECK (target_food_cost_percent > 0 AND target_food_cost_percent <= 100),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT timezone('utc', now())
);

-- Idempotent column upgrades for pre-existing deployments
ALTER TABLE public.user_profiles
    ADD COLUMN IF NOT EXISTS referral_code TEXT UNIQUE,
    ADD COLUMN IF NOT EXISTS referred_by TEXT NULL,
    ADD COLUMN IF NOT EXISTS referral_count INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS bonus_pro_until TIMESTAMPTZ NULL;

DROP TRIGGER IF EXISTS trg_user_profiles_updated_at ON public.user_profiles;
CREATE TRIGGER trg_user_profiles_updated_at
    BEFORE UPDATE ON public.user_profiles
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

-- Auto-create user_profile + deterministic unique referral_code on signup
CREATE OR REPLACE FUNCTION public.handle_new_user()
RETURNS TRIGGER AS $$
DECLARE
    v_code TEXT;
BEGIN
    v_code := 'SM-' || UPPER(SUBSTRING(REPLACE(NEW.id::TEXT, '-', '') FROM 1 FOR 6));
    INSERT INTO public.user_profiles (id, referral_code)
    VALUES (NEW.id, v_code)
    ON CONFLICT (id) DO NOTHING;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql SECURITY DEFINER;

DROP TRIGGER IF EXISTS on_auth_user_created ON auth.users;
CREATE TRIGGER on_auth_user_created
    AFTER INSERT ON auth.users
    FOR EACH ROW EXECUTE FUNCTION public.handle_new_user();

-- ----------------------------------------------------------------------------
-- 2B. Table: referrals (Auditable invite ledger) & RPC to redeem referral code
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.referrals (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    referrer_user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    referee_user_id UUID NOT NULL UNIQUE REFERENCES auth.users(id) ON DELETE CASCADE,
    referral_code TEXT NOT NULL,
    bonus_days_granted INTEGER NOT NULL DEFAULT 7 CHECK (bonus_days_granted > 0),
    created_at TIMESTAMPTZ NOT NULL DEFAULT timezone('utc', now())
);

CREATE INDEX IF NOT EXISTS idx_referrals_referrer
    ON public.referrals (referrer_user_id, created_at DESC);

CREATE OR REPLACE FUNCTION public.apply_referral_code(p_code TEXT)
RETURNS JSONB AS $$
DECLARE
    v_uid UUID := auth.uid();
    v_clean_code TEXT := UPPER(TRIM(COALESCE(p_code, '')));
    v_referrer_id UUID;
    v_bonus_until TIMESTAMPTZ;
    v_already_referred TEXT;
BEGIN
    IF v_uid IS NULL THEN
        RETURN jsonb_build_object('ok', false, 'error', 'UNAUTHENTICATED');
    END IF;
    IF v_clean_code = '' THEN
        RETURN jsonb_build_object('ok', false, 'error', 'INVALID_CODE');
    END IF;

    SELECT referred_by INTO v_already_referred
    FROM public.user_profiles
    WHERE id = v_uid;

    IF v_already_referred IS NOT NULL AND v_already_referred <> '' THEN
        RETURN jsonb_build_object('ok', false, 'error', 'ALREADY_REFERRED');
    END IF;

    SELECT id INTO v_referrer_id
    FROM public.user_profiles
    WHERE UPPER(referral_code) = v_clean_code
      AND id <> v_uid
    LIMIT 1;

    IF v_referrer_id IS NULL THEN
        RETURN jsonb_build_object('ok', false, 'error', 'CODE_NOT_FOUND');
    END IF;

    v_bonus_until := timezone('utc', now()) + INTERVAL '7 days';

    INSERT INTO public.referrals (referrer_user_id, referee_user_id, referral_code, bonus_days_granted)
    VALUES (v_referrer_id, v_uid, v_clean_code, 7)
    ON CONFLICT (referee_user_id) DO NOTHING;

    UPDATE public.user_profiles
    SET referred_by = v_clean_code,
        bonus_pro_until = GREATEST(COALESCE(bonus_pro_until, timezone('utc', now())), v_bonus_until)
    WHERE id = v_uid;

    UPDATE public.user_profiles
    SET referral_count = referral_count + 1,
        bonus_pro_until = GREATEST(COALESCE(bonus_pro_until, timezone('utc', now())), v_bonus_until)
    WHERE id = v_referrer_id;

    RETURN jsonb_build_object('ok', true, 'bonus_pro_until', v_bonus_until);
END;
$$ LANGUAGE plpgsql SECURITY DEFINER SET search_path = public;

-- ----------------------------------------------------------------------------
-- 2C. Table: recommended_items (Curated Kitchen Gear & Suppliers - NO ADS)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.recommended_items (
    id TEXT PRIMARY KEY,
    title TEXT NOT NULL,
    category TEXT NOT NULL,
    description TEXT NOT NULL,
    price_hint TEXT NOT NULL DEFAULT '',
    affiliate_tag TEXT NOT NULL DEFAULT '',
    url TEXT NOT NULL,
    sort_order INTEGER NOT NULL DEFAULT 0,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT timezone('utc', now())
);

-- Seed non-intrusive recommended shop & kitchen gear (idempotent)
INSERT INTO public.recommended_items (id, title, category, description, price_hint, affiliate_tag, url, sort_order, is_active)
VALUES
    ('gear_scale_001', 'เครื่องชั่งดิจิทัลทศนิยม 2 ตำแหน่ง (0.01g - 500g)', 'อุปกรณ์ชั่งตวง', 'ชั่งผงมัทฉะ กาแฟ ยีสต์ และเครื่องปรุงสูตรมาตรฐานได้แม่นยำระดับกรัม', '฿190 - ฿490', 'shopmanager_gear', 'https://shopee.co.th/search?keyword=digital+scale+0.01g', 1, TRUE),
    ('gear_printer_002', 'เครื่องพิมพ์ใบเสร็จความร้อน Bluetooth 58mm', 'อุปกรณ์ POS', 'พิมพ์ใบเสร็จ POS และใบสรุปออเดอร์จากมือถือได้ทันทีไม่ต้องใช้หมึก', '฿690 - ฿1,490', 'shopmanager_pos', 'https://shopee.co.th/search?keyword=thermal+printer+58mm+bluetooth', 2, TRUE),
    ('gear_packaging_003', 'กล่องอาหารชานอ้อย + แก้ว PET เดลิเวอรีราคาส่ง', 'บรรจุภัณฑ์', 'ลดต้นทุนบรรจุภัณฑ์ต่อเมนูด้วยแพ็กเหมาโรงงานสำหรับร้านเดลิเวอรี', '฿1.8 - ฿4.5 / ชิ้น', 'shopmanager_pack', 'https://shopee.co.th/search?keyword=eco+food+packaging+wholesale', 3, TRUE),
    ('gear_thermo_004', 'เทอร์โมมิเตอร์วัดอุณหภูมิอาหารและนมดิจิทัล', 'อุปกรณ์ครัว & บาร์', 'ควบคุมมาตรฐานอุณหภูมิสตีมนม ชงชา และทอดอาหารให้คงที่ทุกเสิร์ฟ', '฿150 - ฿390', 'shopmanager_kitchen', 'https://shopee.co.th/search?keyword=digital+food+thermometer', 4, TRUE)
ON CONFLICT (id) DO NOTHING;

-- ----------------------------------------------------------------------------
-- 3. Table: ingredients
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.ingredients (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    name TEXT NOT NULL,
    category TEXT NOT NULL DEFAULT 'วัตถุดิบทั่วไป',
    buy_price NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (buy_price >= 0),
    buy_qty NUMERIC(12,3) NOT NULL DEFAULT 1 CHECK (buy_qty > 0),
    buy_unit TEXT NOT NULL DEFAULT 'g',
    yield_percent NUMERIC(5,2) NOT NULL DEFAULT 100.00 CHECK (yield_percent > 0 AND yield_percent <= 100),
    cost_per_base_unit NUMERIC(14,6) NOT NULL DEFAULT 0 CHECK (cost_per_base_unit >= 0),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT timezone('utc', now()),
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE INDEX IF NOT EXISTS idx_ingredients_user_updated
    ON public.ingredients (user_id, updated_at DESC);

DROP TRIGGER IF EXISTS trg_ingredients_updated_at ON public.ingredients;
CREATE TRIGGER trg_ingredients_updated_at
    BEFORE UPDATE ON public.ingredients
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

-- ----------------------------------------------------------------------------
-- 4. Table: menus (supports both Main Menus and Sub-Recipes)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.menus (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    name TEXT NOT NULL,
    category TEXT NOT NULL DEFAULT 'เมนูหลัก',
    selling_price NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (selling_price >= 0),
    delivery_price NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (delivery_price >= 0),
    gp_percent NUMERIC(5,2) NOT NULL DEFAULT 30.00 CHECK (gp_percent >= 0 AND gp_percent < 100),
    vat_percent NUMERIC(5,2) NOT NULL DEFAULT 7.00 CHECK (vat_percent >= 0 AND vat_percent <= 100),
    overhead_percent NUMERIC(5,2) NOT NULL DEFAULT 10.00 CHECK (overhead_percent >= 0 AND overhead_percent <= 200),
    target_food_cost_percent NUMERIC(5,2) NOT NULL DEFAULT 35.00 CHECK (target_food_cost_percent > 0 AND target_food_cost_percent <= 100),
    is_sub_recipe BOOLEAN NOT NULL DEFAULT FALSE,
    sub_recipe_yield_qty NUMERIC(12,3) NOT NULL DEFAULT 1 CHECK (sub_recipe_yield_qty > 0),
    sub_recipe_yield_unit TEXT NOT NULL DEFAULT 'g',
    updated_at TIMESTAMPTZ NOT NULL DEFAULT timezone('utc', now()),
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE INDEX IF NOT EXISTS idx_menus_user_updated
    ON public.menus (user_id, updated_at DESC);

DROP TRIGGER IF EXISTS trg_menus_updated_at ON public.menus;
CREATE TRIGGER trg_menus_updated_at
    BEFORE UPDATE ON public.menus
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

-- ----------------------------------------------------------------------------
-- 5. Table: recipe_items
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.recipe_items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    menu_id UUID NOT NULL REFERENCES public.menus(id) ON DELETE CASCADE,
    item_type TEXT NOT NULL CHECK (item_type IN ('ingredient', 'sub_recipe', 'packaging')),
    reference_id UUID NULL,
    custom_name TEXT NOT NULL DEFAULT '',
    unit_cost NUMERIC(12,4) NOT NULL DEFAULT 0 CHECK (unit_cost >= 0),
    use_qty NUMERIC(12,3) NOT NULL DEFAULT 1 CHECK (use_qty >= 0),
    use_unit TEXT NOT NULL DEFAULT 'g',
    updated_at TIMESTAMPTZ NOT NULL DEFAULT timezone('utc', now()),
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE INDEX IF NOT EXISTS idx_recipe_items_menu
    ON public.recipe_items (user_id, menu_id);
CREATE INDEX IF NOT EXISTS idx_recipe_items_updated
    ON public.recipe_items (user_id, updated_at DESC);

DROP TRIGGER IF EXISTS trg_recipe_items_updated_at ON public.recipe_items;
CREATE TRIGGER trg_recipe_items_updated_at
    BEFORE UPDATE ON public.recipe_items
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

-- ----------------------------------------------------------------------------
-- 6. Table: price_history
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.price_history (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    ingredient_id UUID NOT NULL REFERENCES public.ingredients(id) ON DELETE CASCADE,
    old_price NUMERIC(12,2) NOT NULL,
    new_price NUMERIC(12,2) NOT NULL,
    changed_at TIMESTAMPTZ NOT NULL DEFAULT timezone('utc', now())
);

CREATE INDEX IF NOT EXISTS idx_price_history_user_ingredient
    ON public.price_history (user_id, ingredient_id, changed_at DESC);

-- Auto-record price_history whenever ingredient buy_price changes on cloud update
CREATE OR REPLACE FUNCTION public.log_ingredient_price_change()
RETURNS TRIGGER AS $$
BEGIN
    IF NEW.buy_price IS DISTINCT FROM OLD.buy_price THEN
        INSERT INTO public.price_history (user_id, ingredient_id, old_price, new_price, changed_at)
        VALUES (NEW.user_id, NEW.id, OLD.buy_price, NEW.buy_price, timezone('utc', now()));
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_ingredients_price_history ON public.ingredients;
CREATE TRIGGER trg_ingredients_price_history
    AFTER UPDATE OF buy_price ON public.ingredients
    FOR EACH ROW EXECUTE FUNCTION public.log_ingredient_price_change();

-- ============================================================================
-- 7. Row Level Security (RLS) Policies
-- ============================================================================
ALTER TABLE public.user_profiles ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.referrals ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.recommended_items ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.ingredients ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.menus ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.recipe_items ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.price_history ENABLE ROW LEVEL SECURITY;

-- user_profiles: user can only read/update own profile; protect plan_tier & referral_count from client spoofing
DROP POLICY IF EXISTS "user_profiles_select_own" ON public.user_profiles;
CREATE POLICY "user_profiles_select_own" ON public.user_profiles
    FOR SELECT USING (auth.uid() = id);

DROP POLICY IF EXISTS "user_profiles_insert_own" ON public.user_profiles;
CREATE POLICY "user_profiles_insert_own" ON public.user_profiles
    FOR INSERT WITH CHECK (auth.uid() = id AND plan_tier = 'free' AND referral_count = 0);

DROP POLICY IF EXISTS "user_profiles_update_own" ON public.user_profiles;
CREATE POLICY "user_profiles_update_own" ON public.user_profiles
    FOR UPDATE USING (auth.uid() = id)
    WITH CHECK (
        auth.uid() = id
        AND plan_tier = (SELECT p.plan_tier FROM public.user_profiles p WHERE p.id = auth.uid())
        AND referral_count = (SELECT p.referral_count FROM public.user_profiles p WHERE p.id = auth.uid())
    );

-- referrals: referrer or referee can read their own invite records; writes via apply_referral_code RPC only
DROP POLICY IF EXISTS "referrals_select_own" ON public.referrals;
CREATE POLICY "referrals_select_own" ON public.referrals
    FOR SELECT USING (auth.uid() = referrer_user_id OR auth.uid() = referee_user_id);

-- recommended_items: read-only catalog for active authenticated users
DROP POLICY IF EXISTS "recommended_items_read_active" ON public.recommended_items;
CREATE POLICY "recommended_items_read_active" ON public.recommended_items
    FOR SELECT USING (is_active = TRUE);

-- ingredients: strict owner access (auth.uid() = user_id)
DROP POLICY IF EXISTS "ingredients_all_own" ON public.ingredients;
CREATE POLICY "ingredients_all_own" ON public.ingredients
    FOR ALL USING (auth.uid() = user_id) WITH CHECK (auth.uid() = user_id);

-- menus: strict owner access (auth.uid() = user_id)
DROP POLICY IF EXISTS "menus_all_own" ON public.menus;
CREATE POLICY "menus_all_own" ON public.menus
    FOR ALL USING (auth.uid() = user_id) WITH CHECK (auth.uid() = user_id);

-- recipe_items: strict owner access (auth.uid() = user_id)
DROP POLICY IF EXISTS "recipe_items_all_own" ON public.recipe_items;
CREATE POLICY "recipe_items_all_own" ON public.recipe_items
    FOR ALL USING (auth.uid() = user_id) WITH CHECK (auth.uid() = user_id);

-- price_history: strict owner access (auth.uid() = user_id)
DROP POLICY IF EXISTS "price_history_all_own" ON public.price_history;
CREATE POLICY "price_history_all_own" ON public.price_history
    FOR ALL USING (auth.uid() = user_id) WITH CHECK (auth.uid() = user_id);
