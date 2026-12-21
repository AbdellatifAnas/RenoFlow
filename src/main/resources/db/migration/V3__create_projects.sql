CREATE TABLE public.projects (

    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    company_id UUID NOT NULL,

    customer_id UUID NOT NULL,

    project_type VARCHAR(500) NOT NULL,

    budget VARCHAR(500),

    location VARCHAR(500),

    timeline VARCHAR(500),

    materials VARCHAR(500),

    status VARCHAR(30) NOT NULL DEFAULT 'NEW',

    created_at TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    updated_at TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_projects_company
        FOREIGN KEY (company_id)
        REFERENCES public.companies(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_projects_customer
        FOREIGN KEY (company_id, customer_id)
        REFERENCES public.customers(company_id, id)
        ON DELETE RESTRICT,

    CONSTRAINT projects_type_not_blank
        CHECK (btrim(project_type) <> ''),

    CONSTRAINT projects_valid_status
        CHECK (
            status IN (
                'NEW',
                'CONTACTED',
                'QUALIFIED',
                'QUOTED',
                'ACCEPTED',
                'IN_PROGRESS',
                'COMPLETED',
                'CANCELLED'
            )
        ),

    CONSTRAINT projects_company_id_id_unique
        UNIQUE (company_id, id)

);

CREATE INDEX idx_projects_company_customer
    ON public.projects(company_id, customer_id);

CREATE INDEX idx_projects_company_status
    ON public.projects(company_id, status);

CREATE INDEX idx_projects_company_created_at
    ON public.projects(company_id, created_at DESC);