ALTER TABLE student_face_embedding
    ADD COLUMN face_locked boolean NOT NULL DEFAULT false;

CREATE TABLE class_session (
    id uuid PRIMARY KEY,
    subject_id text NOT NULL REFERENCES subject(subject_id) ON DELETE CASCADE,
    session_date date NOT NULL,
    opened_by text NOT NULL REFERENCES admin_account(admin_id),
    opened_at timestamptz NOT NULL DEFAULT now(),
    late_after_at timestamptz NOT NULL,
    closed_at timestamptz,
    qr_secret text NOT NULL,
    status text NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'CLOSED'))
);

CREATE UNIQUE INDEX class_session_one_open_per_subject
    ON class_session (subject_id)
    WHERE status = 'OPEN';

CREATE INDEX class_session_subject_date_idx
    ON class_session (subject_id, session_date DESC);

ALTER TABLE checkin_history
    DROP CONSTRAINT IF EXISTS checkin_history_verification_method_check;

ALTER TABLE checkin_history
    ADD CONSTRAINT checkin_history_verification_method_check
        CHECK (verification_method IN ('MANUAL', 'FACE_LIVENESS', 'KIOSK_FACE', 'QR_FACE')),
    ADD COLUMN attendance_status text NOT NULL DEFAULT 'ON_TIME'
        CHECK (attendance_status IN ('ON_TIME', 'LATE')),
    ADD COLUMN class_session_id uuid REFERENCES class_session(id) ON DELETE SET NULL;

CREATE TABLE student_auth_session (
    id uuid PRIMARY KEY,
    student_id text NOT NULL REFERENCES student(student_id) ON DELETE CASCADE,
    expires_at timestamptz NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX student_auth_session_student_idx
    ON student_auth_session (student_id);
