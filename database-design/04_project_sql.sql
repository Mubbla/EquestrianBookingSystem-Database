-- SQL statements used by the Java application.
-- This file is a reference document, not a script to execute all at once.
-- Question marks (?) are parameters supplied by Java PreparedStatement objects.
-- Statements that form one operation are run inside a Java transaction where noted.

-- ============================================================
-- HORSE DATABASE SERVICE
-- ============================================================

-- Inserts the shared horse row when registering a full-size horse or pony.
-- The database default sets is_active to TRUE.
INSERT INTO Horse (name, age, bookable)
VALUES (?, ?, ?);

-- Inserts the booking requirements for a newly registered full-size horse.
INSERT INTO FullSizeHorse (horse_id, minimum_rider_age)
VALUES (?, ?);

-- Inserts the booking requirements for a newly registered pony.
INSERT INTO Pony (horse_id, minimum_rider_length)
VALUES (?, ?);

-- Deactivates an active horse while preserving its type, ownership, and bookings.
UPDATE Horse
SET is_active = FALSE
WHERE horse_id = ?
  AND is_active = TRUE;

-- Finds active horses whose names contain the supplied search text.
-- Includes the horse type in the display result.
SELECT h.horse_id,
       h.name,
       CASE
           WHEN p.horse_id IS NOT NULL THEN 'Ponny'
           WHEN fh.horse_id IS NOT NULL THEN 'Stor häst'
           ELSE 'Okänd typ'
           END AS horse_type
FROM Horse h
         LEFT JOIN Pony p ON h.horse_id = p.horse_id
         LEFT JOIN FullSizeHorse fh ON h.horse_id = fh.horse_id
WHERE h.name LIKE ?
  AND h.is_active = TRUE
ORDER BY h.name, h.horse_id;

-- Lists active horses with their type-specific booking requirements.
-- LIMIT and OFFSET are supplied for pagination.
SELECT h.horse_id,
       h.name,
       h.age,
       CASE
           WHEN p.horse_id IS NOT NULL
               THEN CONCAT('Ponny, min. längd: ', p.minimum_rider_length, ' m')
           WHEN fh.horse_id IS NOT NULL
               THEN CONCAT('Stor häst, min. ålder: ', fh.minimum_rider_age, ' år')
           ELSE 'Okänd typ'
           END AS details,
       CASE WHEN h.bookable THEN 'Bokningsbar' ELSE 'Ej bokningsbar' END AS bookable_status
FROM Horse h
         LEFT JOIN Pony p ON h.horse_id = p.horse_id
         LEFT JOIN FullSizeHorse fh ON h.horse_id = fh.horse_id
WHERE h.is_active = TRUE
ORDER BY h.horse_id ASC
    LIMIT ? OFFSET ?;

-- Fetches the details of one active horse before it is updated.
SELECT h.name,
       h.age,
       h.bookable,
       fh.minimum_rider_age,
       p.minimum_rider_length,
       CASE
           WHEN fh.horse_id IS NOT NULL THEN 'FULLSIZE'
           WHEN p.horse_id IS NOT NULL THEN 'PONY'
           ELSE ''
           END AS horse_type
FROM Horse h
         LEFT JOIN FullSizeHorse fh ON h.horse_id = fh.horse_id
         LEFT JOIN Pony p ON h.horse_id = p.horse_id
WHERE h.horse_id = ?
  AND h.is_active = TRUE;

-- Locks an active horse row before updating it inside a transaction.
SELECT 1
FROM Horse
WHERE horse_id = ?
  AND is_active = TRUE
    FOR UPDATE;

-- Updates shared information for an active horse.
UPDATE Horse
SET name = ?,
    age = ?,
    bookable = ?
WHERE horse_id = ?
  AND is_active = TRUE;

-- Updates the minimum rider age for a full-size horse.
UPDATE FullSizeHorse
SET minimum_rider_age = ?
WHERE horse_id = ?;

-- Updates the minimum rider length for a pony.
UPDATE Pony
SET minimum_rider_length = ?
WHERE horse_id = ?;


-- ============================================================
-- STUDENT DATABASE SERVICE
-- ============================================================

-- Finds active students whose names contain the supplied search text.
SELECT s.person_id AS student_id,
       p.name,
       p.email
FROM Student s
         JOIN Person p ON p.person_id = s.person_id
WHERE p.name LIKE ?
  AND p.is_active = TRUE
ORDER BY p.name, s.person_id;

-- Creates the shared person record for a new student.
INSERT INTO Person (name, email, phone)
VALUES (?, ?, ?);

-- Creates the student role using the generated person_id.
INSERT INTO Student (person_id, rider_length, rider_age)
VALUES (?, ?, ?);

-- Fetches details for one active student before an update.
SELECT p.name,
       p.email,
       p.phone,
       s.rider_length,
       s.rider_age
FROM Person p
         JOIN Student s ON p.person_id = s.person_id
WHERE p.person_id = ?
  AND p.is_active = TRUE;

-- Locks an active person who has a student role before updating.
SELECT 1
FROM Person p
         JOIN Student s ON s.person_id = p.person_id
WHERE p.person_id = ?
  AND p.is_active = TRUE
    FOR UPDATE;

-- Updates shared personal information for an active student.
UPDATE Person
SET name = ?,
    email = ?,
    phone = ?
WHERE person_id = ?
  AND is_active = TRUE;

-- Updates student-specific rider measurements.
UPDATE Student
SET rider_length = ?,
    rider_age = ?
WHERE person_id = ?;

-- Deactivates a person registered as a student.
-- The shared Person flag also makes any owner role inactive.
UPDATE Person
SET is_active = FALSE
WHERE person_id = ?
  AND is_active = TRUE;


-- ============================================================
-- BOOKING DATABASE SERVICE
-- ============================================================

-- Creates a booking only when the student and horse are active,
-- the horse is bookable, rider requirements are met, the lesson is in the future,
-- and the lesson has capacity remaining.
INSERT INTO Booking (student_id, horse_id, lesson_id)
SELECT s.person_id, h.horse_id, l.lesson_id
FROM Student s
         JOIN Person sp ON sp.person_id = s.person_id
         JOIN Horse h ON h.horse_id = ?
         JOIN Lesson l ON l.lesson_id = ?
         LEFT JOIN FullSizeHorse fsh ON fsh.horse_id = h.horse_id
         LEFT JOIN Pony p ON p.horse_id = h.horse_id
WHERE s.person_id = ?
  AND sp.is_active = TRUE
  AND h.is_active = TRUE
  AND l.starts_at > NOW()
  AND h.bookable = TRUE
  AND (fsh.minimum_rider_age IS NULL OR s.rider_age >= fsh.minimum_rider_age)
  AND (p.minimum_rider_length IS NULL OR s.rider_length >= p.minimum_rider_length)
  AND (
          SELECT COUNT(*)
          FROM Booking b
          WHERE b.lesson_id = l.lesson_id
            AND b.status = 'BOOKED'
      ) < l.capacity;

-- Lists future active bookings for cancellation.
-- Inactive people and horses remain visible so existing bookings can be managed.
SELECT b.booking_id,
       p.name AS student_name,
       h.name AS horse_name,
       DATE_FORMAT(l.starts_at, '%Y-%m-%d %H:%i') AS start_str
FROM Booking b
         JOIN Person p ON b.student_id = p.person_id
         JOIN Horse h ON b.horse_id = h.horse_id
         JOIN Lesson l ON b.lesson_id = l.lesson_id
WHERE b.status = 'BOOKED'
  AND l.starts_at > NOW()
ORDER BY l.starts_at ASC, b.booking_id ASC;

-- Cancels a booking without deleting its history.
UPDATE Booking
SET status = 'CANCELLED'
WHERE booking_id = ?
  AND status = 'BOOKED';

-- Checks that an active student may book an active, bookable horse
-- and meets the horse's rider requirements.
SELECT 1
FROM Student s
         JOIN Person sp ON sp.person_id = s.person_id
         JOIN Horse h ON h.horse_id = ?
         LEFT JOIN FullSizeHorse fsh ON fsh.horse_id = h.horse_id
         LEFT JOIN Pony p ON p.horse_id = h.horse_id
WHERE s.person_id = ?
  AND sp.is_active = TRUE
  AND h.is_active = TRUE
  AND h.bookable = TRUE
  AND (fsh.minimum_rider_age IS NULL OR s.rider_age >= fsh.minimum_rider_age)
  AND (p.minimum_rider_length IS NULL OR s.rider_length >= p.minimum_rider_length);

-- Lists future lessons with remaining capacity.
SELECT l.lesson_id,
       DATE_FORMAT(l.starts_at, '%Y-%m-%d %H:%i') AS start_str,
       DATE_FORMAT(l.ends_at, '%H:%i') AS end_str,
       (l.capacity - COUNT(b.booking_id)) AS spots_left,
       l.capacity
FROM Lesson l
         LEFT JOIN Booking b
                   ON l.lesson_id = b.lesson_id
                       AND b.status = 'BOOKED'
WHERE l.starts_at > NOW()
GROUP BY l.lesson_id, l.starts_at, l.ends_at, l.capacity
ORDER BY l.starts_at ASC
    LIMIT ? OFFSET ?;
