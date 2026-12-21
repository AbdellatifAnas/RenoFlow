CREATE TABLE public.customers (

    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    company_id UUID NOT NULL,

    name VARCHAR(150) NOT NULL,

    email VARCHAR(254),

    phone VARCHAR(50),

    created_at TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    updated_at TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_customers_company
        FOREIGN KEY (company_id)
        REFERENCES public.companies(id)
        ON DELETE RESTRICT,

    CONSTRAINT customers_name_not_blank
        CHECK (btrim(name) <> ''),

    CONSTRAINT customers_contact_required
        CHECK (
            NULLIF(btrim(email), '') IS NOT NULL
            OR
            NULLIF(btrim(phone), '') IS NOT NULL
        ),

    CONSTRAINT customers_company_id_id_unique
        UNIQUE (company_id, id)

);

CREATE INDEX idx_customers_company_id
    ON public.customers(company_id);