ALTER TABLE admin_account ADD COLUMN phone text;
CREATE UNIQUE INDEX admin_account_id_lower_key ON admin_account (lower(admin_id));
