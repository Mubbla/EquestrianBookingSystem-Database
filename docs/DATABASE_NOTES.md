# Database Notes

## Overview

Relational MySQL 8.4 (`InnoDB`) database for a riding-school booking 
application (*Ridsällskapet Bettet*). Manages people (students and owners),
horses (ponies and full-size horses), scheduled lessons, and bookings.

See `docs/` for the EER diagram and `database-design/` for schema, 
test data, and SQL queries.

## Schema Structure

- **`Person` -> `Student` / `Owner`:** 
 - Shared personal info and `is_active` live in `Person`. 
 - Role-specific attributes (`rider_length`, `rider_age`, `contact_details_shareable`)
 - are separated into 1:0..1 subtype tables so a person can hold both roles.

- **`Horse` -> `Pony` / `FullSizeHorse`:** 
 - Shared horse fields (`bookable`, `is_active`) live in `Horse`, 
 - while rider requirements (`minimum_rider_length` vs. `minimum_rider_age`)
 - are split by horse type.

- **`HorseOwnership`:** 
 - Junction table (`(horse_id, owner_id)`) handling Many-to-Many
 - co-ownership for private horses. School horses simply have no rows here.

- **`Lesson` & `Booking`:** 
 - Links one student, one horse, and one lesson with status
 - tracking (`BOOKED`, `CANCELLED`, `COMPLETED`).

## Index and Query Plan

The application looks up a horse by `horse_id` when fetching its details. 
The `Horse.horse_id` primary key has an index that supports this lookup.

The application uses this lookup pattern:

```sql
SELECT horse_id, name
FROM Horse
WHERE horse_id = ?;
```

For the local plan check, the placeholder was replaced with the test value `1`:

```sql
EXPLAIN ANALYZE
SELECT horse_id, name
FROM Horse
WHERE horse_id = 1;
```

Relevant plan output:

```text
Rows fetched before execution (cost=0..0 rows=1)
(actual time=0.0868..0.0868 rows=1 loops=1)
```

The plan shows that MySQL retrieved one matching row in one loop using the
unique `horse_id` lookup. The measured time is from one local run and can vary.

## Key Business Rules

- **No Double Bookings (with History Kept):** `Booking` uses a generated
 - column `active_flag` (`1` when `status = 'BOOKED'`, otherwise `NULL`)
 - inside `UNIQUE` indexes on `(student_id, lesson_id, active_flag)` and
 - `(horse_id, lesson_id, active_flag)`. This prevents double-booking active
 - lessons while allowing unlimited `CANCELLED`/`COMPLETED` rows.

- **Soft Deletion:** Deactivating a student or horse sets `is_active = FALSE` 
 - instead of deleting rows, preserving past bookings (`ON DELETE RESTRICT` on
 - `Booking` foreign keys).
 - 
- **Atomic Booking Checks:** `BookingDatabaseService.createBooking()` uses a
 - conditional `INSERT ... SELECT` to verify active status, `bookable = TRUE`, 
 - rider age/height requirements, future lesson time, and remaining lesson 
 - capacity in one step.

## Database Views

- **`v_ActiveHorses`:** Joins active horses (`is_active = TRUE`) with
 - their `Pony` and `FullSizeHorse` subtype requirements. Used by
 - `HorseDatabaseService` when listing horses in the console application
 - and in `03_queries.sql`.

- **`UpcomingBookings`:** Encapsulates active future bookings
 - (`status = 'BOOKED'` and `starts_at > NOW()`), demonstrated with 
 - `SELECT` queries in `03_queries.sql`.

## Access Plan

The Java application connects with the `horseapp` account. Its
credentials are supplied through environment variables. The root
password is reserved for database setup and maintenance.

The application uses `SELECT` to read data, `INSERT` to create
records, and `UPDATE` to modify or deactivate them. People and
horses are deactivated by setting `is_active` to `FALSE`, so their
records are preserved.

The application uses the `v_ActiveHorses` view when listing horses.
The `v_UpcomingBookings` view is available for queries but is not
currently used by the Java application.

The project does not define a separate report-reader account or a
dedicated view-definer account.

For this local Compose setup, `MYSQL_USER` is initialized by the
MySQL image for the configured database. The project does not define
a separate, restricted set of `GRANT` statements, so this setup
should not be described as a verified least-privilege
configuration. A production deployment should separate schema
administration from the runtime account and grant the runtime
account only the table and view permissions required by the
application. Review the actual grants on the target server before
claiming least privilege.

The views in `database-design/01_schema.sql` do not declare
`SQL SECURITY INVOKER`. MySQL therefore uses its default `DEFINER`
security behavior. The account that creates the views must exist on
a restored server and retain the permissions the views need. No
separate view owner is configured by this project.

## Backup and Restore

The named Docker volume `mysql_data` preserves database files when
the container stops, but it is not a separate backup. The README
documents a `mysqldump` export and import procedure. The dump
contains the database schema and data, including view definitions;
it does not serve as a backup of MySQL accounts and grants. In a
fresh Compose installation, the account is initialized from the
local `.env` file.

A restore replaces database objects and data in its target
database. Perform a restore test only in a disposable database or
separate test instance, then verify tables, views, and
representative application queries.

## Backup and Restore

The named Docker volume `mysql_data` preserves database files when the
container stops, but it is not a separate backup. The README documents
a `mysqldump` export and import procedure. The dump contains the database 
schema and data, including view definitions; it does not serve as a backup
of MySQL accounts and grants. In a fresh Compose installation, the account
is initialized from the local `.env` file.

A restore replaces database objects and data in its target database. 
Perform a restore test only in a disposable database or separate test
instance, then verify tables, views, and representative application queries.
The restore procedure has not yet been verified as part of this project;
do not report it as a tested recovery until that test has been completed.

## Future Improvements

The current booking rules prevent the same horse from being booked more
than once for the same lesson. A future improvement would be to prevent
a horse from being assigned to different lessons whose times overlap.
