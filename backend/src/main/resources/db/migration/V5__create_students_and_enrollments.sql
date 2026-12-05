CREATE TABLE student (
    student_id text PRIMARY KEY,
    uuid uuid NOT NULL UNIQUE,
    full_name text NOT NULL,
    email text,
    phone text,
    photo_path text,
    checkin_password_hash text,
    updated_at timestamptz NOT NULL DEFAULT now(),
    deleted_at timestamptz
);

CREATE TABLE enrollment (
    student_id text NOT NULL REFERENCES student(student_id),
    subject_id text NOT NULL REFERENCES subject(subject_id),
    enrollment_status text NOT NULL DEFAULT 'Enrolled',
    PRIMARY KEY (subject_id, student_id)
);

CREATE INDEX enrollment_student_subject_idx ON enrollment(student_id, subject_id);
