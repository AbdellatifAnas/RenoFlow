CREATE TABLE public.renovation_tasks (

    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    company_id UUID NOT NULL,

    project_id UUID NOT NULL,

    description VARCHAR(200) NOT NULL,

    position INTEGER NOT NULL,

    status VARCHAR(30) NOT NULL DEFAULT 'REQUESTED',

    created_at TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    updated_at TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_tasks_project
        FOREIGN KEY (company_id, project_id)
        REFERENCES public.projects(company_id, id)
        ON DELETE RESTRICT,

    CONSTRAINT tasks_description_not_blank
        CHECK (btrim(description) <> ''),

    CONSTRAINT tasks_position_positive
        CHECK (position > 0),

    CONSTRAINT tasks_valid_status
        CHECK (
            status IN (
                'REQUESTED',
                'APPROVED',
                'IN_PROGRESS',
                'COMPLETED',
                'CANCELLED'
            )
        ),

    CONSTRAINT tasks_project_position_unique
        UNIQUE (project_id, position)
        DEFERRABLE INITIALLY IMMEDIATE,

    CONSTRAINT tasks_company_id_id_unique
        UNIQUE (company_id, id)

);

CREATE INDEX idx_tasks_company_project
    ON public.renovation_tasks(company_id, project_id);