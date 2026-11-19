CREATE TABLE checkin_history (
    checkin_id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    uuid uuid NOT NULL UNIQUE,
    student_id text NOT NULL REFERENCES student(student_id),
    student_name text NOT NULL,
    subject_id text NOT NULL REFERENCES subject(subject_id),
    checkin_date date NOT NULL,
    checkin_time time(0) NOT NULL,
    recorded_by text NOT NULL REFERENCES admin_account(admin_id),
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    deleted_at timestamptz
);

CREATE UNIQUE INDEX checkin_history_active_day_key ON checkin_history(subject_id, checkin_date, student_id)
    WHERE deleted_at IS NULL;
