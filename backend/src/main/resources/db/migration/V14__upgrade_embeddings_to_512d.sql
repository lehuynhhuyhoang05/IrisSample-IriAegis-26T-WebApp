DO $$
DECLARE c_name text;
BEGIN
    SELECT conname INTO c_name
    FROM pg_constraint
    WHERE conrelid = 'student_face_embedding'::regclass AND contype = 'c';
    IF c_name IS NOT NULL THEN
        EXECUTE format('ALTER TABLE student_face_embedding DROP CONSTRAINT %I', c_name);
    END IF;
END $$;

ALTER TABLE student_face_embedding
    ADD CONSTRAINT student_face_embedding_dim_check CHECK (cardinality(embedding) IN (192, 512)),
    ADD COLUMN IF NOT EXISTS quality_score real,
    ADD COLUMN IF NOT EXISTS quality_meta jsonb;

DO $$
DECLARE c_name text;
BEGIN
    SELECT conname INTO c_name
    FROM pg_constraint
    WHERE conrelid = 'checkin_history'::regclass AND contype = 'c'
      AND pg_get_constraintdef(oid) LIKE '%probe_embedding%';
    IF c_name IS NOT NULL THEN
        EXECUTE format('ALTER TABLE checkin_history DROP CONSTRAINT %I', c_name);
    END IF;
END $$;

ALTER TABLE checkin_history
    ADD CONSTRAINT checkin_history_probe_dim_check CHECK (probe_embedding IS NULL OR cardinality(probe_embedding) IN (192, 512)),
    ADD COLUMN IF NOT EXISTS face_confidence real;
