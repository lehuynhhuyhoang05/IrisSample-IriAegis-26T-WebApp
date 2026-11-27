CREATE TABLE email_recipient (
    email_id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    uuid uuid NOT NULL UNIQUE,
    subject_id text NOT NULL REFERENCES subject(subject_id),
    email_address text NOT NULL,
    recipient_name text,
    added_date date NOT NULL DEFAULT (now() AT TIME ZONE 'Asia/Ho_Chi_Minh')::date,
    is_selected boolean NOT NULL DEFAULT true,
    updated_at timestamptz NOT NULL DEFAULT now(),
    deleted_at timestamptz
);

CREATE UNIQUE INDEX email_recipient_active_subject_email_key
    ON email_recipient (subject_id, lower(email_address))
    WHERE deleted_at IS NULL;

CREATE INDEX email_recipient_subject_idx
    ON email_recipient (subject_id)
    WHERE deleted_at IS NULL;

CREATE TABLE report_email_job (
    id uuid PRIMARY KEY,
    admin_id text NOT NULL REFERENCES admin_account(admin_id) ON DELETE CASCADE,
    subject_id text NOT NULL REFERENCES subject(subject_id),
    date_from date,
    date_to date,
    recipients_json text NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now(),
    ended_at timestamptz,
    result_json text,
    error text,
    CHECK (date_from IS NULL OR date_to IS NULL OR date_from <= date_to)
);

CREATE INDEX report_email_job_pending_idx
    ON report_email_job (created_at, id)
    WHERE ended_at IS NULL;
