# Database

Our app runs on **MariaDB** (the same database the UVA CS server and XAMPP use).
Everyone builds an identical local copy from the three scripts in this folder.

| File | What it does |
|---|---|
| `schema.sql` | **Drops and recreates** the `tripdb` database: 13 tables + `Expense_audit`, keys, cascading foreign keys, CHECK constraints, triggers, `create_trip` procedure |
| `seed.sql` | Sample data from Milestone 2 (60 users, 32 trips, 183 places, 286 expenses, ...) |
| `security.sql` | Database-level security: `User_public` view, roles (`trip_app_role`, `trip_report_role`), and the `tripapp` / `tripreport` accounts |
| `reset.sh` / `reset.bat` | Runs all three in order (Mac / Windows) |

> ⚠️ Running `schema.sql` (or a reset script) **wipes `tripdb`** and rebuilds it. Use it whenever your test data gets messy.

## One-time setup (XAMPP)

1. Install **XAMPP** from https://www.apachefriends.org (default options).
2. Open XAMPP and **start MySQL** (and Apache, if you want phpMyAdmin).
   - Mac: open the *manager-osx* app → *Manage Servers* tab.
   - Windows: XAMPP Control Panel → *Start* next to MySQL.

**Already have MariaDB from Homebrew?** Skip XAMPP: run `brew services start mariadb`,
then use `sudo bash database/reset.sh` below (Homebrew's MariaDB lets your Mac admin
account act as `root` through `sudo`). Use DBeaver or TablePlus instead of phpMyAdmin.

## Build the database

**Option A – terminal (fastest)**, from the repo root:
```bash
bash database/reset.sh        # Mac
database\reset.bat            # Windows
```

**Option B – phpMyAdmin** (`http://localhost/phpmyadmin`):
Click the **Import** tab (at the top level, not inside a database) and import, **in this order**:
1. `schema.sql`
2. `seed.sql`
3. `security.sql`

### Check it worked
In phpMyAdmin you should see a `tripdb` database with 14 tables and a `User_public` view,
and `SELECT COUNT(*) FROM Trip;` should return **32**.

## Accounts

**Database accounts** (used by programs, not people):

| Account | Password | Used by | Can do |
|---|---|---|---|
| `root` | *(blank in XAMPP)* | running these scripts | everything |
| `tripapp` | `tripapp_dev_pw` | the Spring Boot backend | read/write trip data only — no DROP/ALTER, catalog read-only, can't touch audit log |
| `tripreport` | `tripreport_dev_pw` | read-only inspection | read trips/plans/spending, no access to accounts |

These are **local development passwords only**.

**App login accounts** (sample users): every sample user's password is **`Password123!`**.

| Use for | Email | Notes |
|---|---|---|
| Trip owner | `ava.hill19@virginia.edu` | owns trip 3 *Rome & Florence Food Tour*, member of trip 29 |
| Trip member | `priya.shah19@gmail.com` | member of trip 3 |
| Upcoming trip owner | `ella.nelson61@gmail.com` | owns trip 25 *Thanksgiving in NYC* (Nov 25–29, 2026) |

## Rules the database enforces

| Rule | How |
|---|---|
| Valid values (dates in order, ratings 0–5, roles, categories, amounts > 0, email format, ...) | CHECK constraints |
| Exactly one owner per trip | unique key on a generated column in `Joins` |
| City stops fall within the trip's dates | triggers on `Itinerary` (insert + update) |
| Trip dates can't shrink past existing stops/expenses | trigger on `Trip` (update) |
| Expense dates fall within the trip's dates | triggers on `Expense` (insert + update) |
| Only trip members get a share of an expense | triggers on `Shares` (insert + update) |
| Every expense edit/delete is logged | audit triggers → `Expense_audit` |
| Deleting a trip/stop/expense cleans up its children | `ON DELETE CASCADE` foreign keys |

Errors raised by triggers use SQLSTATE `45000` with a readable message
(e.g. *"Expense date must be within the trip dates."*) — the backend shows these to the user.

## Changing the database

**Never change the structure only in phpMyAdmin.** Edit the `.sql` files, test with a reset,
and commit them — otherwise nobody else gets the change and it won't be in the final report.
