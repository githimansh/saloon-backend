# PostgreSQL schema lifecycle

## Fresh database

Provision a dedicated empty public schema on PostgreSQL 18. Use a schema creator for local development or the split roles in [the deployment guide](../deploy/README.md). Start the backend. Spring Boot runs Flyway before Hibernate validates the mapped expense and payment entities. JDBC handles the other application tables. Hibernate validation alone cannot check every JDBC constraint.

- V1__initial_schema.sql creates the 13 application tables, keys, checks, sequences and defaults.
- V2__create_indexes.sql adds the 21 application indexes. Primary and unique constraints create the remaining indexes.
- Neither file seeds data. The separate bootstrap administrator requires explicit environment variables. Never enable SQL startup scripts in addition to Flyway.
- After release, leave V1 and V2 unchanged. Add the next version for each schema change, update the deployment grants callback as needed and rehearse upgrades and restore on an isolated copy. Keep clean disabled and out-of-order migration off.

## Adoption of a database without Flyway history

Never run baseline on the live original as part of discovery. Use the same PostgreSQL 18 client for both comparisons. Obtain explicit authorization before switching any existing installation.

1. Check server identity and database name privately. Pause writers for a consistent final snapshot. Run deploy/backup.sh, protect an off-host copy and restore to a new database with deploy/restore.sh. Keep the original intact.
2. Inspect the copy with read-only psql. Check for pending constraints, additional schemas, extensions, ownership, data validity, sequence values, orphaned references and any existing Flyway history. If history exists, use validation and normal migrations instead of baselining.
3. Create a fresh empty reference database using the release containing only V1 and V2. Start the application with bootstrap variables absent. Use deploy/compare-baseline.sh with the reference first and the legacy copy second. The script compares public schema definitions, excluding history, ownership and ACLs. Separately verify ownership and permissions. Stop on any discrepancy. The reference must be at version 2 even if newer releases exist.
4. A full match including indexes permits an explicit baseline at 2 on the restored database only. Set FLYWAY_URL to the restored JDBC URL, FLYWAY_USER to its migration owner and FLYWAY_PASSWORD privately in a short-lived shell. Check the database name again. Do not rely on Spring's DB_URL for this command.

```sh
export FLYWAY_BASELINE_VERSION=2
mvn -B org.flywaydb:flyway-maven-plugin:11.20.3:baseline
unset FLYWAY_BASELINE_VERSION FLYWAY_PASSWORD FLYWAY_URL FLYWAY_USER
```

5. Set DB_URL to the restored database, provision grants, and start the verified backend. Confirm the BASELINE row at version 2, then check data and sequence continuity across restarts. Compare row counts per tenant, invoice net/GST/paid/due, payment totals, stock and audit history. A baseline records the chosen starting point, it cannot validate objects predating it. Require a verified snapshot and approved cutover before redirecting traffic.

```sql
BEGIN READ ONLY;
SELECT current_database(), current_setting('server_version');
SELECT to_regclass('public.flyway_schema_history');
SELECT conrelid::regclass, conname FROM pg_constraint
WHERE connamespace = 'public'::regnamespace AND NOT convalidated;
SELECT count(*) FROM pg_indexes WHERE schemaname='public';
COMMIT;
```

## Older installations

The legacy schema.sql, indexes.sql and upgrade.sql are frozen psql inputs outside db/migration. Only the legacy upgrade path uses their idempotent DDL and psql includes. Do not use them to initialize a new deployment. On a compatible pre-Flyway restored copy only, review upgrade.sql and run it with psql -X -v ON_ERROR_STOP=1 -d COPY -f src/main/resources/db/upgrade.sql as the migration owner. Its checks may be NOT VALID. Investigate each row before validation. Never invent missing actors or payment directions. Resolve schema differences with reviewed changes on the copy, then repeat the comparison. Never use automatic baseline, clean or repair to bypass mismatches.

## Failed migration and rollback

Keep traffic stopped. Inspect the failed version, application log and history. Verify PostgreSQL transactional rollback and preserve an incident backup. Restore a known matching release artifact for checksum drift. Correct unreleased failed SQL only after verifying no deployment applied it. For an applied change use a forward migration or restore a snapshot into a separate database. Reconcile later transactions before switching. See [operations](../deploy/README.md).
