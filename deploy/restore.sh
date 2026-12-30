#!/usr/bin/env bash
set -euo pipefail
umask 077
archive=${1:?Specify a trusted custom-format dump}
target=${2:?Specify a NEW database named salon_restore_...}
owner=${3:-salon_migrator}
[[ -f $archive && $target =~ ^salon_restore_[a-z0-9_]{1,48}$ && $owner =~ ^[a-z_][a-z0-9_]{0,62}$ ]] || exit 2
pg_restore -l "$archive" >/dev/null
# Fail closed if the database already exists. Never clean or drop a database.
createdb -w -O "$owner" -T template0 "$target"
pg_restore -w --single-transaction --no-owner --no-privileges --role="$owner" -d "$target" "$archive"
psql -w -X -v ON_ERROR_STOP=1 -d "$target" -c 'SELECT count(*) AS invoices, sum(total) AS billed, sum(paid) AS paid FROM invoices'
printf 'Restored %s. Reapply runtime grants and reconcile before use.\n' "$target"
