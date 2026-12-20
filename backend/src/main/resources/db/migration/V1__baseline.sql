-- V1: baseline objects shared by every module.

-- Case-insensitive text (emails, usernames, tag names).
CREATE EXTENSION IF NOT EXISTS citext;

-- Keeps updated_at correct even for writes that bypass JPA auditing (manual SQL, bulk updates).
CREATE OR REPLACE FUNCTION set_updated_at() RETURNS trigger AS $$
BEGIN
    NEW.updated_at = now();
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;
