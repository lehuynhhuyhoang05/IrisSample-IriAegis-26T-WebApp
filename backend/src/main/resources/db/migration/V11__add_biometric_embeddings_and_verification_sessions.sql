CREATE TABLE student_face_embedding (
    student_id text PRIMARY KEY REFERENCES student(student_id) ON DELETE CASCADE,
    model_version text NOT NULL,
    embedding real[] NOT NULL CHECK (cardinality(embedding) = 192),
    updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE attendance_verification_session (
    id uuid PRIMARY KEY,
    student_id text NOT NULL REFERENCES student(student_id),
    subject_id text NOT NULL REFERENCES subject(subject_id),
    checkin_date date NOT NULL,
    issued_by text NOT NULL REFERENCES admin_account(admin_id),
    expires_at timestamptz NOT NULL,
    consumed_at timestamptz,
    outcome text
);

CREATE INDEX attendance_verification_session_active_idx
    ON attendance_verification_session (issued_by, expires_at)
    WHERE consumed_at IS NULL;

ALTER TABLE checkin_history
    ADD COLUMN verification_method text NOT NULL DEFAULT 'MANUAL'
        CHECK (verification_method IN ('MANUAL', 'FACE_LIVENESS')),
    ADD COLUMN liveness_score real,
    ADD COLUMN face_similarity real,
    ADD COLUMN model_version text,
    ADD COLUMN verification_session_id uuid REFERENCES attendance_verification_session(id);
