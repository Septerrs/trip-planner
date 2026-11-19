#!/bin/bash
# Rebuilds the tripdb database from scratch (Mac/Linux).
# Usage (from the repo root or this folder):   bash database/reset.sh
# If your MariaDB root account has a password:  DB_ROOT_PASSWORD=yourpw bash database/reset.sh
set -e
cd "$(dirname "$0")"

# Use XAMPP's client if it exists, otherwise `mariadb` (Homebrew) or `mysql` on the PATH
if [ -x /Applications/XAMPP/xamppfiles/bin/mysql ]; then
  MYSQL=/Applications/XAMPP/xamppfiles/bin/mysql
elif command -v mariadb >/dev/null 2>&1; then
  MYSQL=mariadb
else
  MYSQL=mysql
fi

AUTH=(-u root)
if [ -n "$DB_ROOT_PASSWORD" ]; then AUTH+=(-p"$DB_ROOT_PASSWORD"); fi

for f in schema.sql seed.sql security.sql; do
  echo "Running $f ..."
  "$MYSQL" "${AUTH[@]}" < "$f"
done
echo "Done: tripdb rebuilt with sample data and security setup."
