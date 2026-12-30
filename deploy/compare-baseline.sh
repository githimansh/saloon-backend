#!/usr/bin/env bash
set -euo pipefail
umask 077
ref=${1:?Specify fresh V2 reference database}
copy=${2:?Specify legacy copy database}
[[ $ref != "$copy" && $ref =~ ^[a-zA-Z_][a-zA-Z0-9_]*$ && $copy =~ ^[a-zA-Z_][a-zA-Z0-9_]*$ ]] || exit 2
export PGOPTIONS='-c default_transaction_read_only=on'
tmp=$(mktemp -d)
trap 'rm -f -- "$tmp/ref" "$tmp/copy"; rmdir "$tmp"' EXIT
query() { psql -w -X -v ON_ERROR_STOP=1 -At -d "$1" -c "$2"; }
[[ $(query "$ref" "SELECT string_agg(version, ',' ORDER BY installed_rank) FROM public.flyway_schema_history WHERE success AND type='SQL'") == 1,2 ]] || { echo 'Expected a fresh V2 reference' >&2; exit 1; }
[[ $(query "$copy" "SELECT to_regclass('public.flyway_schema_history') IS NULL") == t ]] || { echo 'History already exists' >&2; exit 1; }
schema() {
  pg_dump -w --schema-only --schema=public --no-owner --no-privileges --exclude-table=public.flyway_schema_history "$1" |
    sed -E '/^\\(un)?restrict /d'
}
schema "$ref" > "$tmp/ref"
schema "$copy" > "$tmp/copy"
cmp -s "$tmp/ref" "$tmp/copy" || { echo 'Schema drift. Stop and investigate privately.' >&2; exit 1; }
echo 'Public schema matches V2. Review owners, grants and data separately. No baseline was applied.'
