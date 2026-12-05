ALTER TABLE checkin_history
    ADD COLUMN probe_embedding real[]
        CHECK (probe_embedding IS NULL OR cardinality(probe_embedding) = 192);
