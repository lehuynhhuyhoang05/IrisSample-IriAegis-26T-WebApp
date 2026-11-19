CREATE TABLE password_reset_token (
    admin_id text PRIMARY KEY REFERENCES admin_account(admin_id) ON DELETE CASCADE,
    token_hash text NOT NULL,
    issued_at timestamptz NOT NULL,
    expires_at timestamptz NOT NULL
);
