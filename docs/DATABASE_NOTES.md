# Database Notes

## Overview

Relational MySQL 8.4 (`InnoDB`) database for a riding-school booking application (*Ridsällskapet Bettet*). Manages people (students and owners), horses (ponies and full-size horses), scheduled lessons, and bookings.

See `docs/` for the EER diagram and `database-design/` for schema, test data, and SQL queries.

## Schema Structure

- **`Person` -> `Student` / `Owner`:** Shared personal info and `is_active` live in `Person`. Role-specific attributes (`rider_length`, `rider_age`, `contact_details_shareable`) are separated into 1:0..1 subtype tables so a person can hold both roles.
- **`Horse` -> `Pony` / `FullSizeHorse`:** Shared horse fields (`bookable`, `is_active`) live in `Horse`, while rider requirements (`minimum_rider_length` vs. `minimum_rider_age`) are split by horse type.
- **`HorseOwnership`:** Junction table (`(horse_id, owner_id)`) handling Many-to-Many co-ownership for private horses. School horses simply have no rows here.
- **`Lesson` & `Booking`:** Links one student, one horse, and one lesson with status tracking (`BOOKED`, `CANCELLED`, `COMPLETED`).

## Key Business Rules

- **No Double Bookings (with History Kept):** `Booking` uses a generated column `active_flag` (`1` when `status = 'BOOKED'`, otherwise `NULL`) inside `UNIQUE` indexes on `(student_id, lesson_id, active_flag)` and `(horse_id, lesson_id, active_flag)`. This prevents double-booking active lessons while allowing unlimited `CANCELLED`/`COMPLETED` rows.
- **Soft Deletion:** Deactivating a student or horse sets `is_active = FALSE` instead of deleting rows, preserving past bookings (`ON DELETE RESTRICT` on `Booking` foreign keys).
- **Atomic Booking Checks:** `BookingDatabaseService.createBooking()` uses a conditional `INSERT ... SELECT` to verify active status, `bookable = TRUE`, rider age/height requirements, future lesson time, and remaining lesson capacity in one step.

## Database Views

- **`ActiveHorses`:** Joins active horses (`is_active = TRUE`) with their `Pony` and `FullSizeHorse` subtype requirements. Used by `HorseDatabaseService` when listing horses in the console application and in `03_queries.sql`.
- **`UpcomingBookings`:** Encapsulates active future bookings (`status = 'BOOKED'` and `starts_at > NOW()`), demonstrated with `SELECT` queries in `03_queries.sql`.

## Future Improvements

The current booking rules prevent the same horse from being booked more than once for the same lesson. A future improvement would be to prevent a horse from being assigned to different lessons whose times overlap.
