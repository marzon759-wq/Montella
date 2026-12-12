#!/usr/bin/env bash
# Usage: PGHOST=... PGPORT=... PGUSER=postgres ./run.sh   (needs a throwaway PostgreSQL 15+)
set -euo pipefail
cd "$(dirname "$0")"
psql -v ON_ERROR_STOP=1 -q -c "drop database if exists dramix_test" -c "create database dramix_test" 2>/dev/null
psql -v ON_ERROR_STOP=1 -q -d dramix_test -f supabase_stub.sql -f ../migrations/20261212000001_init.sql -f rls_test.sql
