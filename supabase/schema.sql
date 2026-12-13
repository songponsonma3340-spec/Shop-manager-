-- ============================================================================
-- Recipe & Menu Cost Calculator - Supabase PostgreSQL Schema, Triggers & RLS
-- ============================================================================
-- Run this script in Supabase SQL Editor.
-- Implements Offline-First Two-Way Sync with updated_at + soft delete (is_deleted)
-- and strict Row Level Security (auth.uid() = user_id).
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
-- 2. Table: user_profiles
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.user_profiles (
    id UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    plan_tier TEXT NOT NULL DEFAULT 'free' CHECK (plan_tier IN ('free', 'pro_monthly', 'lifetime')),
    default_gp_percent NUMERIC(5,2) NOT NULL DEFAULT 30.00 CHECK (default_gp_percent >= 0 AND default_gp_percent < 100),
    default_vat_percent NUMERIC(5,2) NOT NULL DEFAULT 7.00 CHECK (default_vat_percent >= 0 AND default_vat_percent <= 100),
    default_overhead_percent NUMERIC(5,2) NOT NULL DEFAULT 10.00 CHECK (default_overhead_percent >= 0 AND default_overhead_percent <= 200),
    target_food_cost_percent NUMERIC(5,2) NOT NULL DEFAULT 35.00 CHECK (target_food_cost_percent > 0 AND target_food_cost_percent <= 100),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT timezone('utc', now())
);

DROP TRIGGER IF EXISTS trg_user_profiles_updated_at ON public.user_profiles;
CREATE TRIGGER trg_user_profiles_updated_at
    BEFORE UPDATE ON public.user_profiles
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

-- Auto-create user_profile when a new user signs up via Supabase Auth
CREATE OR REPLACE FUNCTION public.handle_new_user()
RETURNS TRIGGER AS $$
BEGIN
    INSERT INTO public.user_profiles (id)
    VALUES (NEW.id)
    ON CONFLICT (id) DO NOTHING;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql SECURITY DEFINER;

DROP TRIGGER IF EXISTS on_auth_user_created ON auth.users;
CREATE TRIGGER on_auth_user_created
    AFTER INSERT ON auth.users
    FOR EACH ROW EXECUTE FUNCTION public.handle_new_user();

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
ALTER TABLE public.ingredients ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.menus ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.recipe_items ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.price_history ENABLE ROW LEVEL SECURITY;

-- user_profiles: user can only access own profile (auth.uid() = id)
DROP POLICY IF EXISTS "user_profiles_select_own" ON public.user_profiles;
CREATE POLICY "user_profiles_select_own" ON public.user_profiles
    FOR SELECT USING (auth.uid() = id);

DROP POLICY IF EXISTS "user_profiles_insert_own" ON public.user_profiles;
CREATE POLICY "user_profiles_insert_own" ON public.user_profiles
    FOR INSERT WITH CHECK (auth.uid() = id);

DROP POLICY IF EXISTS "user_profiles_update_own" ON public.user_profiles;
CREATE POLICY "user_profiles_update_own" ON public.user_profiles
    FOR UPDATE USING (auth.uid() = id) WITH CHECK (auth.uid() = id);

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
