ALTER TABLE student ADD COLUMN seq bigint NOT NULL DEFAULT 0;

CREATE TABLE student_photo (
    student_id text PRIMARY KEY REFERENCES student(student_id) ON DELETE CASCADE,
    content_type text NOT NULL CHECK (content_type IN ('image/jpeg', 'image/png')),
    image bytea NOT NULL CHECK (octet_length(image) BETWEEN 1 AND 5242880)
);
