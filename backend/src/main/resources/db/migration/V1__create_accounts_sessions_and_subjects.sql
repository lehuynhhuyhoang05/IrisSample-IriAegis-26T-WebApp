CREATE TABLE admin_account (
    admin_id text PRIMARY KEY,
    uuid uuid NOT NULL UNIQUE,
    email text NOT NULL,
    full_name text NOT NULL,
    admin_code text,
    password_hash text NOT NULL,
    role text NOT NULL CHECK (role IN ('ADMIN', 'SUPER_ADMIN')),
    is_first_login integer NOT NULL DEFAULT 0 CHECK (is_first_login IN (0, 1))
);

CREATE UNIQUE INDEX admin_account_email_key ON admin_account (lower(email));
CREATE UNIQUE INDEX admin_account_code_key ON admin_account (lower(admin_code));

CREATE TABLE auth_session (
    id uuid PRIMARY KEY,
    admin_id text NOT NULL REFERENCES admin_account(admin_id) ON DELETE CASCADE,
    expires_at timestamptz NOT NULL
);

CREATE INDEX auth_session_admin_expiry_idx ON auth_session(admin_id, expires_at);

CREATE TABLE subject (
    subject_id text PRIMARY KEY,
    subject_name text NOT NULL,
    time_slot text,
    created_by text REFERENCES admin_account(admin_id),
    instructor_id text REFERENCES admin_account(admin_id),
    subject_status text NOT NULL DEFAULT 'ASSIGNED',
    semester_start_date date,
    semester_end_date date,
    updated_at timestamptz NOT NULL DEFAULT now(),
    CHECK (semester_end_date IS NULL OR semester_start_date IS NULL OR semester_start_date <= semester_end_date)
);

CREATE INDEX subject_instructor_id_idx ON subject(instructor_id);
