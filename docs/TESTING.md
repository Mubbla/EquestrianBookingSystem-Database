## Verified Test Cases (Manual Console Testing)

The following scenarios were executed in the console application against the seeded database (`02_test_data.sql`) to verify business rules, database constraints, and cancellation flows.

### 1. Valid Bookings (Expected: Saved)

- **Adult student on a full-size horse:**
  - **Student:** Alva Lind (`person_id = 1`, age 18, length 1.68 m)
  - **Horse:** Luna (`horse_id = 1`, `minimum_rider_age = 12`, `bookable = TRUE`)
  - **Lesson:** Upcoming lesson (`lesson_id = 4`, `2026-12-12 10:45`)
  - **Result:** Booking saved and assigned a generated `booking_id`.

- **Young/short student on a small pony:**
  - **Student:** Maja Nilsson (`person_id = 11`, age 8, length 1.28 m)
  - **Horse:** Tindra (`horse_id = 8`, `minimum_rider_length = 1.20`, `bookable = TRUE`)
  - **Lesson:** Upcoming lesson (`lesson_id = 4`, `2026-12-12 10:45`)
  - **Result:** Booking saved and assigned a generated `booking_id`.

### 2. Rejected Bookings (Expected: Blocked by Rules/Constraints)

- **Privately owned horse (`bookable = FALSE`):**
  - **Student:** Alva Lind (`person_id = 1`)
  - **Horse:** Houdini (`horse_id = 3`) or Apollo (`horse_id = 9`), both with `bookable = FALSE`
  - **Result:** Rejected during `validateStudentAndHorse` / `createBooking` because `h.bookable = TRUE` is not met; the console prompts the user to choose another horse.

- **Rider too young for a full-size horse (`rider_age < minimum_rider_age`):**
  - **Student:** Noah Ek (`person_id = 4`, age 10)
  - **Horse:** Luna (`horse_id = 1`, `minimum_rider_age = 12`)
  - **Result:** Rejected by the `FullSizeHorse` age check; the console displays an error message and prompts the user to select another horse.

- **Rider too short for a pony (`rider_length < minimum_rider_length`):**
  - **Student:** Maja Nilsson (`person_id = 11`, length 1.28 m)
  - **Horse:** Blixten (`horse_id = 2`, `minimum_rider_length = 1.30`)
  - **Result:** Rejected by the `Pony` length check; the console displays an error message and prompts the user to select another horse.

- **Duplicate active booking for the same student or horse on the same lesson:**
  - **Scenario:** Attempting to book Alva Lind (`person_id = 1`) with another bookable horse on a lesson she is already booked into (`lesson_id = 4`), or booking another student onto Luna (`horse_id = 1`) for that same lesson.
  - **Result:** Blocked by the database `UNIQUE` constraints using `active_flag` (`uq_active_student_lesson` / `uq_active_horse_lesson`), caught as `SQLIntegrityConstraintViolationException`.

- **Lesson at maximum capacity (`capacity`):**
  - **Scenario:** Filling all 4 available spots on `lesson_id = 4` (`capacity = 4`) and attempting to book a 5th eligible student and horse.
  - **Result:** Rejected by the active booking count check (`COUNT(*) < l.capacity`) in `createBooking`.

### 3. Cancellation & Navigation Flow

- **Cancelling an active booking:** Selecting an active booking ID from the displayed list updates its `status` to `CANCELLED` (setting `active_flag` to `NULL`), frees the lesson spot, student, and horse for rebooking, and prints confirmation with the cancelled booking's details.
- **Aborting with `0`:** Entering `0` during student search, horse search, ID list selection, lesson pagination, or cancellation confirmation immediately aborts the action and returns to the main menu.
