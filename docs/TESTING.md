## Manual Console Testing Guide

After importing `01_schema.sql` and `02_test_data.sql` and starting `app.Main`, you can verify the database constraints and business rules using the test cases below.

### 1. Valid Bookings (Expected: Saved)

* **Adult student on a full-size horse**
  * **Steps:** Select `[8] Boka lektion` -> enter `Alva` -> select `[1] Alva Lind` -> enter `Luna` -> select an upcoming lesson (e.g., `[4] 2026-12-12 10:45`).
  * **Expected Result:** Booking succeeds (`Alva Lind`, age 18, meets Luna's `minimum_rider_age = 12`) and prints a generated `booking_id`.

* **Young/short student on a small pony**
  * **Steps:** Select `[8] Boka lektion` -> enter `Maja` -> select `[11] Maja Nilsson` -> enter `Tindra` -> select an upcoming lesson (e.g., `[4] 2026-12-12 10:45`).
  * **Expected Result:** Booking succeeds (`Maja Nilsson`, length 1.28 m, meets Tindra's `minimum_rider_length = 1.20`) and prints a generated `booking_id`.

### 2. Rejected Bookings (Expected: Blocked by Rules/Constraints)

* **Privately owned horse (`bookable = FALSE`)**
  * **Steps:** Select `[8] Boka lektion` -> select `[1] Alva Lind` -> enter `Houdini` (or `Apollo`).
  * **Expected Result:** Immediately rejected by `validateStudentAndHorse` because `bookable = FALSE`. The console prints an error and asks for another horse.

* **Rider too young for a full-size horse (`rider_age < minimum_rider_age`)**
  * **Steps:** Select `[8] Boka lektion` -> enter `Noah` (`[4] Noah Ek`, age 10) -> enter `Luna` (`minimum_rider_age = 12`).
  * **Expected Result:** Rejected by the age requirement check; prompts for another horse.

* **Rider too short for a pony (`rider_length < minimum_rider_length`)**
  * **Steps:** Select `[8] Boka lektion` -> enter `Maja` (`[11] Maja Nilsson`, length 1.28 m) -> enter `Blixten` (`minimum_rider_length = 1.30`).
  * **Expected Result:** Rejected by the length requirement check; prompts for another horse.

* **Duplicate active booking on the same lesson (`active_flag` UNIQUE constraint)**
  * **Steps:** After booking `[1] Alva Lind` on lesson `[4]`, try booking `[1] Alva Lind` again on lesson `[4]` with another eligible horse (e.g., `Bella`).
  * **Expected Result:** Blocked by the database `UNIQUE` constraint (`uq_active_student_lesson`) and caught as `SQLIntegrityConstraintViolationException` (*"Eleven eller hästen är redan bokad på den lektionen."*).

* **Lesson at maximum capacity (`capacity`)**
  * **Steps:** Book 4 different eligible students and horses onto lesson `[4]` (`capacity = 4`), then attempt a 5th booking on the same lesson.
  * **Expected Result:** Rejected by the `COUNT(*) < l.capacity` check in `createBooking()`.

### 3. Cancellation & Navigation Flow

* **Cancel an active booking and re-book**
  * **Steps:** Select `[9] Avboka lektion` -> enter the `booking_id` of an active booking from the displayed list.
  * **Expected Result:** Updates `Booking.status` to `CANCELLED` (setting `active_flag` to `NULL`), freeing the student, horse, and lesson spot so the same student/horse can be booked on that lesson again while keeping the cancelled row as history.

* **Abort workflow with `0`**
  * **Steps:** Enter `0` at any prompt (name search, ID selection, lesson pagination, or cancellation confirmation).
  * **Expected Result:** Immediately cancels the current operation and returns to the main menu without modifying the database.
