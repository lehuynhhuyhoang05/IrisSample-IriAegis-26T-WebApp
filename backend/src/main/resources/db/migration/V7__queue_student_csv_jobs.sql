ALTER TABLE student ADD COLUMN class_name text;

CREATE TABLE student_csv_job (
    id uuid PRIMARY KEY,
    admin_id text NOT NULL REFERENCES admin_account(admin_id) ON DELETE CASCADE,
    default_subject text,
    payload bytea,
    created_at timestamptz NOT NULL DEFAULT now(),
    ended_at timestamptz,
    result_json text,
    error text,
    CHECK ((ended_at IS NULL) = (payload IS NOT NULL))
);

CREATE INDEX student_csv_job_pending_idx ON student_csv_job(created_at, id) WHERE ended_at IS NULL;
