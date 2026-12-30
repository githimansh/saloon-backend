#!/usr/bin/env bash
set -euo pipefail
umask 077
db=${1:?Specify source database}
dir=${2:?Specify backup directory}
[[ $db =~ ^[a-z][a-z0-9_]{0,62}$ && -d $dir ]] || exit 2
tmp=$(mktemp "$dir/$db-$(date -u +%Y%m%dT%H%M%SZ)-XXXXXX")
trap 'rm -f -- "$tmp"' EXIT
pg_dump -w -Fc -f "$tmp" "$db"
pg_restore -l "$tmp" >/dev/null
mv -- "$tmp" "$tmp.dump"
printf '%s\n' "$tmp.dump"
