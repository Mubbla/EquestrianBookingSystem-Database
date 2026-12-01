## Verified Test Cases (Manual Console Testing)

The following scenarios were executed in the console application against the seeded database (`02_test_data.sql`) to verify business rules, constraints, and cancellation flows.

### 1. Valid Bookings (Expected: Saved)

- **Adult student on a full-size horse:**
    - **Student:** Alva Lind (`person_id = 1`, age 18, length 1.68 m)
    - **Horse:** Luna (`minimum_rider_age = 12`, `bookable = TRUE`)
    - **Lesson:** Upcoming lesson (`2026-12-10 09:30`)
    - **Result:** Booking saved and assigned a generated `booking_id`.

- **Young/short student on a small pony:**
    - **Student:** Maja Nilsson (`person_id = 11`, age 8, length 1.28 m)
    - **Horse:** Tindra (`minimum_rider_length = 1.20`, `bookable = TRUE`)
    - **Lesson:** Upcoming lesson (`2026-12-12 10:45`)
    - **Result:** Booking saved and assigned a generated `booking_id`.

### 2. Rejected Bookings (Expected: Blocked by Rules/Constraints)

- **Privately owned horse (`bookable = FALSE`):**
    - **Student:** Alva Lind (`person_id = 1`)
    - **Horse:** Freja or Apollo (`bookable = FALSE`)
    - **Result:** Rejected by the `h.bookable = TRUE` condition in `createBooking`.

- **Rider too young for a full-size horse (`rider_age < minimum_rider_age`):**
    - **Student:** Noah Ek (`person_id = 4`, age 10)
    - **Horse:** Luna (`minimum_rider_age = 12`)
    - **Result:** Rejected by the `FullSizeHorse` age check in `createBooking`.

- **Rider too short for a pony (`rider_length < minimum_rider_length`):**
    - **Student:** Maja Nilsson (`person_id = 11`, length 1.28 m)
    - **Horse:** Blixt (`minimum_rider_length = 1.30`)
    - **Result:** Rejected by the `Pony` length check in `createBooking`.

- **Duplicate active booking for the same student or horse on the same lesson:**
    - **Scenario:** Attempting to book Alva Lind (`person_id = 1`) with another bookable horse on a lesson she is already booked into (or booking another student on an already booked horse for that lesson).
    - **Result:** Blocked by the database `UNIQUE` constraints using `active_flag` (`SQLIntegrityConstraintViolationException`).

- **Lesson at maximum capacity (`capacity`):**
    - **Scenario:** Filling all available spots on a lesson (`capacity = 4`) and attempting to book a 5th student and horse.
    - **Result:** Rejected by the active booking count check (`< l.capacity`) in `createBooking`.

### 3. Cancellation & Navigation Flow

- **Cancelling an active booking:** Selecting an active booking ID from the displayed list updates its status to `CANCELLED`, frees the spot/horse/student for rebooking, and prints confirmation with the cancelled booking's details.
- **Aborting with `0`:** Entering `0` during student search, horse search, list selection, lesson pagination, or cancellation immediately aborts the action and returns to the main menu.
