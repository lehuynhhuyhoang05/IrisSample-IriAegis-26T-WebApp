CREATE EXTENSION IF NOT EXISTS vector;

ALTER TABLE student_face_embedding
    ADD COLUMN IF NOT EXISTS embedding_vec vector(512);

-- Backfill existing 512-D ArcFace templates from legacy real[] storage.
UPDATE student_face_embedding
SET embedding_vec = ('[' || array_to_string(embedding, ',') || ']')::vector(512)
WHERE embedding_vec IS NULL
  AND array_length(embedding, 1) = 512;

-- Partial HNSW index over 512-D L2-normalized vectors using cosine distance (<=>).
CREATE INDEX IF NOT EXISTS idx_student_face_embedding_hnsw
    ON student_face_embedding
    USING hnsw (embedding_vec vector_cosine_ops)
    WITH (m = 16, ef_construction = 64)
    WHERE embedding_vec IS NOT NULL;
