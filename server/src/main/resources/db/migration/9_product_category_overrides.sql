CREATE TABLE IF NOT EXISTS public.product_category_overrides (
    product_id  text PRIMARY KEY,
    category_id text NOT NULL REFERENCES public.categories(id) ON DELETE CASCADE,
    updated_by  text NOT NULL,
    updated_at  timestamp NOT NULL DEFAULT now()
);
