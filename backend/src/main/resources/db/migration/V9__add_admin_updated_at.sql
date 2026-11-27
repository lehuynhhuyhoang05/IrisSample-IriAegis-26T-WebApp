ALTER TABLE admin_account ADD COLUMN updated_at timestamptz NOT NULL DEFAULT now();
