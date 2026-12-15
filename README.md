# Equestrian Booking System

## Overview

A Java console application for a riding school (*Ridsällskapet Bettet*), backed by a MySQL 8.4 relational database. The database persists data between application runs and manages people (students and horse owners), horses, lessons, and bookings.

The system allows staff/users to list, register, update, and deactivate horses and students; browse upcoming lessons with remaining capacity; create bookings with automated rider-eligibility validation; and cancel active bookings while preserving historical records.

## Technology Stack

- **Java 17** or later
- **Maven** (dependency management)
- **MySQL 8.4** (running via Docker Compose)
- **MySQL Connector/J** (JDBC driver declared in `pom.xml`)
- **DBeaver** (optional, for inspecting the database and running SQL scripts)

## 1. Start the Database

Create a local `.env` file in the project root (ignored by Git via `.gitignore`) and define the four environment variables required by `compose.yaml`:

```dotenv
MYSQL_ROOT_PASSWORD=choose-a-local-root-password
MYSQL_DATABASE=EquestrianBookingSystem
MYSQL_USER=horseapp
MYSQL_PASSWORD=choose-a-local-app-password
```

Start the MySQL container in detached mode from the project root:

```shell
docker compose up -d
docker compose ps
```

Wait until the `mysql` service reports `(healthy)`. The container exposes MySQL port `3306` on local port `3320` (`127.0.0.1:3320`).

## 2. Create Schema and Seed Test Data

Connect to the MySQL instance in DBeaver (or via the MySQL CLI) using host `127.0.0.1`, port `3320`, and the `MYSQL_USER` / `MYSQL_PASSWORD` credentials from `.env`. Execute the scripts in order:

1. **`database-design/01_schema.sql`** — Drops and recreates `EquestrianBookingSystem` with all tables, constraints, indexes, and views (`v_ActiveHorses`, `v_UpcomingBookings`).
2. **`database-design/02_test_data.sql`** — Populates the database with realistic synthetic test data (people, students, owners, school/private horses, lessons, and historical/active bookings).

> **Warning:** `01_schema.sql` begins with `DROP DATABASE IF EXISTS EquestrianBookingSystem;`. Re-running it resets the database and erases any changes made through the application.

Additional reference files in `database-design/`:
- **`database-design/03_queries.sql`** — Standalone demonstration queries covering CRUD, `LIKE` search, sorting/pagination, multi-table `JOIN`s, `GROUP BY` aggregation reports, and `SELECT` queries using the `v_ActiveHorses` and `v_UpcomingBookings` views.
- **`database-design/04_project_sql.sql`** — Reference documentation of all parameterized SQL queries executed by the Java JDBC services.

## 3. Run the Java Application

1. Open/import the project as a Maven project in IntelliJ IDEA.
2. Open the Run Configuration for `app.Main` and configure the following environment variables (matching your `.env` values):

```text
DB_URL=jdbc:mysql://127.0.0.1:3320/EquestrianBookingSystem
DB_USER=horseapp
DB_PASSWORD=<the MYSQL_PASSWORD value>
```

3. Run `app.Main`. `DatabaseConnection` reads these variables via `System.getenv(...)` and will throw a clear error if any variable is missing.

## Stop and Restart

Stop the container without losing database data (persisted in the named Docker volume `mysql_data`):

```shell
docker compose stop
```

Restart the database later with:

```shell
docker compose up -d
```

## Backup and Restore

The named Docker volume `mysql_data` keeps the database files when the container is stopped. It is not a separate backup. Create a SQL dump from PowerShell in the project root while the MySQL service is healthy. These commands create the dump inside the container and then copy it to the project folder:

```powershell
docker compose exec -T mysql sh -c 'exec mysqldump -uroot -p"$MYSQL_ROOT_PASSWORD" --single-transaction --routines --events --triggers --databases "$MYSQL_DATABASE" > /tmp/equestrian-backup.sql'
docker compose cp mysql:/tmp/equestrian-backup.sql .\equestrian-backup.sql
```

To restore the dump, first make sure the target is a disposable or intentionally selected database: importing replaces database objects and data. Start the MySQL service, copy the dump into the container, and import it as the database administrator:

```powershell
docker compose cp .\equestrian-backup.sql mysql:/tmp/equestrian-backup.sql
docker compose exec -T mysql sh -c 'exec mysql -uroot -p"$MYSQL_ROOT_PASSWORD" < /tmp/equestrian-backup.sql'
```

Verify the restored database by checking that the expected tables and views exist and that representative row counts and application queries return expected results. The dump does not back up MySQL accounts or grants. On a fresh Compose installation, the configured `.env` values initialize `MYSQL_USER`; any separately created accounts and grants must be recreated separately.

`docs/reflection.pdf` covers how views behave after a restore and the verification status of this procedure.

## Documentation

Additional documentation and design artifacts are located in the `docs/` directory:

- **`docs/database-diagram.png`** — EER diagram illustrating entities, ISA hierarchies, cardinalities, and keys.
- **`docs/TESTING.md`** — Verified manual console test cases covering valid bookings, rule rejections, constraints, and cancellations.
- **`docs/reflection.pdf`** — Reflection covering normalization (3NF), referential integrity and business rules (ensuring all foreign keys point to valid existing records), transactions, indexing and query plan, views, SQL security and access, backup and restore status, and future improvements.

## Project Structure

```text
database-design/
  01_schema.sql            DDL script for database, tables, keys, constraints, and views
  02_test_data.sql         Synthetic test data for initial setup
  03_queries.sql           Demonstration queries (CRUD, search, reports, views)
  04_project_sql.sql       Reference of parameterized queries used in Java
docs/
  database-diagram.png     EER diagram
  TESTING.md               Verified manual test cases
  reflection.pdf           Reflection (PDF deliverable)
src/
  app/                     Application entry point (Main.java)
  console/                 Console UI, menu handlers, input validation, and formatting
  database/                JDBC connection and transactional database services
  model/                   Domain classes (Horse, Pony, FullSizeHorse, PrivateHorse, Person)
compose.yaml               Docker Compose configuration for MySQL 8.4
pom.xml                    Maven build and MySQL Connector/J dependency
```
