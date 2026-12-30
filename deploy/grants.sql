\set ON_ERROR_STOP on
-- Run once per target database as administrator, before starting the service.
BEGIN;
REVOKE CREATE ON SCHEMA public FROM PUBLIC;
REVOKE ALL ON SCHEMA public FROM salon_app;
GRANT USAGE ON SCHEMA public TO salon_app;
GRANT USAGE, CREATE ON SCHEMA public TO salon_migrator;
COMMIT;
