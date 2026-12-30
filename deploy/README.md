# Salon ERP release and rollback

Run only during a separately authorized release. The commands target a fresh Ubuntu 24.04 server and assume the repository artifacts have been staged in a readable directory on that host. Do not copy .env files, QA data, uploads, test reports, local logs or source archives into the release. Use a trusted API hostname in place of api.example.com. The frontend may keep its assigned Vercel hostname.

## Build off the server

Use JDK 25, Maven 3.9 and Node 22.19 or a compatible patched Node 22. In the build shell set TEST_DB_URL to a new disposable PostgreSQL database, DB_USERNAME and DB_PASSWORD to its test role, DB_URL to the same disposable URL, SPRING_PROFILES_ACTIVE=prod and JWT_SECRET to a random test-only value. Leave admin variables unset. Fail the release if integration tests are skipped.

```bash
java -version
mvn -version
mvn -Pcoverage clean verify
# Build the frontend in its separate repository.
sha256sum target/salon-1.0.jar
```

Archive the checksum, immutable JAR, LICENSE-Noto.txt, src/main/resources/db and deploy directory per release. Record the previous frontend deployment ID, JAR, DB name, schema revision and environment version. Keep production secrets out of builds.

## Host and database

Use a stable address, DNS for the API, HTTPS ingress and restricted maintenance access. Do not expose 5432 or 8080. Check the [Ubuntu 24.04 Java 25 package](https://packages.ubuntu.com/noble/openjdk-25-jre-headless) in the enabled repositories. Verify that /usr/bin/java selects 25. Use PostgreSQL 18. On Ubuntu 24.04 enable the official PostgreSQL Apt repository if needed. Check installed versions before proceeding. Use a dedicated empty database and separate login roles with no superuser, role creation, database creation or membership privileges.

```bash
sudo apt update
sudo apt install openjdk-25-jre-headless fontconfig fonts-dejavu-core postgresql-common nginx certbot
sudo /usr/share/postgresql-common/pgdg/apt.postgresql.org.sh
sudo apt install postgresql-18 postgresql-client-18
/usr/bin/java -version
sudo -u postgres psql -X -Atc 'show server_version'
sudo useradd --system --user-group --home-dir /opt/salon --shell /usr/sbin/nologin salon
sudo install -d -m 755 /opt/salon /opt/salon/releases /opt/salon/callbacks /var/www/acme
sudo install -d -m 700 /etc/salon
sudo install -d -o postgres -g postgres -m 700 /var/backups/salon
sudo -u postgres createuser --login --pwprompt salon_migrator
sudo -u postgres createuser --login --pwprompt salon_app
sudo -u postgres createdb salon_db
sudo -u postgres psql -X -d salon_db < deploy/grants.sql
sudo install -m 644 deploy/callbacks/afterMigrate.sql /opt/salon/callbacks/
```

Use the PostgreSQL 18 cluster port consistently. Configure the runtime and migration passwords separately in backend.env. Keep SPRING_FLYWAY_LOCATIONS as shown in the template. The migration role owns new objects in public. The callback runs under this role after migration, including restarts, before application traffic. It grants application DML and sequence usage without DDL or access to flyway_schema_history. Keep the callback root-owned and update its explicit table grants for each future schema change. The runtime role must never own tables. The backend process needs both credentials, so protect the service environment.

On a fresh installation simply start the service below. Flyway applies V1 and V2. Verify two successful SQL rows as the migration owner, then test a restart. For a non-empty database stop and use [the verified adoption procedure](../database/README.md) on an isolated restored copy before cutover. No automatic baseline is enabled.

Keep PostgreSQL on loopback with password authentication for salon_app. Suggested initial dedicated-host settings are shared_buffers=128MB, work_mem=2MB, maintenance_work_mem=32MB and max_connections=25. Review existing connections before changing anything. Apply in the cluster config and restart during maintenance. Pool size 4, 40 Tomcat threads, 384 MiB maximum heap and 192 MiB metaspace leave room for PostgreSQL, native buffers, Nginx and Linux. These are starting budgets. Check cgroup memory, swap, database waits and disk in staging.

## Application service

```bash
release=$(date -u +%Y%m%dT%H%M%SZ)
sudo install -m 644 target/salon-1.0.jar "/opt/salon/releases/$release.jar"
sudo install -m 644 LICENSE-Noto.txt /opt/salon/
sudo ln -sfn "/opt/salon/releases/$release.jar" /opt/salon/current.jar
sudo install -m 600 deploy/backend.env.example /etc/salon/backend.env
sudoedit /etc/salon/backend.env
sudo install -m 644 deploy/salon.service deploy/salon-backup.service deploy/salon-backup.timer /etc/systemd/system/
sudo install -m 755 deploy/backup.sh deploy/restore.sh /opt/salon/
sudo systemd-analyze verify /etc/systemd/system/salon*.service /etc/systemd/system/salon-backup.timer
sudo systemctl daemon-reload
sudo systemctl enable --now salon.service
sudo systemctl is-active salon.service
curl -s -o /dev/null -w '%{http_code}\n' http://127.0.0.1:8080/api/v1/salon/settings
```

Install the environment template only on first setup. Before starting, fill the runtime password, a securely generated JWT secret of at least 32 random bytes encoded as hex, exact Vercel HTTPS origin without path or trailing slash, and a bootstrap mobile and password for the first admin. Keep credentials in a secret manager. Remove bootstrap variables after creation and restart salon.service. Expect 401 above without a token. For subsequent releases restart after switching the symlink.

## TLS and frontend

With port 80 available for initial certificate validation, use standalone issuance on a fresh host. Do not stop a shared proxy. For an existing host use the existing ACME webroot.

```bash
sudo systemctl stop nginx
sudo certbot certonly --standalone -d api.example.com
sudo install -m 644 deploy/salon.nginx.conf /etc/nginx/sites-available/salon
sudoedit /etc/nginx/sites-available/salon
sudo ln -sfn /etc/nginx/sites-available/salon /etc/nginx/sites-enabled/salon
sudo nginx -t
sudo systemctl enable --now nginx
sudo certbot reconfigure --cert-name api.example.com --authenticator webroot --webroot-path /var/www/acme --deploy-hook 'systemctl reload nginx'
sudo certbot renew --dry-run
curl -i -X OPTIONS https://api.example.com/api/v1/auth/login -H 'Origin: https://YOUR-PROJECT.vercel.app' -H 'Access-Control-Request-Method: POST' -H 'Access-Control-Request-Headers: content-type'
```

Replace all example names before execution. Confirm the exact allowed origin and rejection of an unrelated one. Verify the installed Certbot supports reconfigure and confirm its renewal timer. In [Vercel Vite settings](https://vercel.com/docs/frameworks/frontend/vite), select the saloon-frontend repository root, Node 22, npm ci, npm run build and dist. Set VITE_API_BASE_URL=https://api.example.com/api/v1 before building. Never put JWT_SECRET or database settings in VITE variables. Use the assigned project origin in CORS_ALLOWED_ORIGINS. Validate login, /invoices refresh, report downloads, uploads, cross-role access, simulated billing, logout and physical receipts on a staging tenant before promoting.

## Backup, monitoring and rollback

```bash
sudo systemctl start salon-backup.service
sudo systemctl enable --now salon-backup.timer
sudo systemctl list-timers salon-backup.timer
sudo -u postgres /opt/salon/restore.sh /var/backups/salon/REPLACE.dump salon_restore_drill
sudo -u postgres psql -X -d salon_restore_drill < deploy/grants.sql
```

Use a new drill name each time. Rehearse startup against the restored database with the matching migration files and root-owned callback. Verify the schema history, migration owner and application grants after restore. Never point a pre-Flyway release at an empty database. Backups omit cluster roles. Provision them first. The timer backs up salon_db at 02:15 UTC. Update the unit if the active database name changes. Configure encrypted off-host copies, retention and alerts for stale backups, capacity, memory pressure, HTTP failures and certificate expiry before launch. The scripts do not purge files. Measure restore time and reconcile invoice, payment, stock and tenant counts before accepting a restore.

For rollback pause writes, take a fresh backup and preserve audit logs. Restore the previous Vercel deployment. Stop salon.service, point current.jar at the previous immutable JAR with sudo ln -sfn /opt/salon/releases/PREVIOUS.jar /opt/salon/current.jar and restore compatible configuration. Keep the active database if compatible. Otherwise restore into a fresh database, reconcile post-backup transactions, apply grants and change DB_URL only after approval. Restart salon.service, verify 401, login, report totals, backup target and tenant isolation, then resume writes. Never overwrite the only copy of a database.
