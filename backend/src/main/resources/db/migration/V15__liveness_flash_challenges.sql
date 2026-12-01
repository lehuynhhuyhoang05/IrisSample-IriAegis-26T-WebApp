CREATE TABLE IF NOT EXISTS liveness_flash_challenge (
    challenge_id uuid PRIMARY KEY,
    flash_order text NOT NULL CHECK (flash_order IN ('RB', 'BR')),
    issued_ip text,
    expires_at timestamptz NOT NULL,
    consumed_at timestamptz,
    created_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_liveness_flash_challenge_expires
    ON liveness_flash_challenge (expires_at);
