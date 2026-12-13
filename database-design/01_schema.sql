DROP DATABASE IF EXISTS EquestrianBookingSystem; 
CREATE DATABASE EquestrianBookingSystem; 

USE EquestrianBookingSystem;


-- Stores information shared by all people in the system.
CREATE TABLE Person (
                        person_id INT NOT NULL AUTO_INCREMENT,
                        name VARCHAR(100) NOT NULL,
                        email VARCHAR(255) UNIQUE,
                        phone VARCHAR(30) NULL,
                        is_active BOOLEAN NOT NULL DEFAULT TRUE,

                        PRIMARY KEY (person_id)
) ENGINE=InnoDB;

-- Stores details specific to people who are horse owners.
-- contact_details_shareable indicates whether the owner's contact details may be shared
-- directly with a student interested in the privately owned horse.
CREATE TABLE Owner (
    person_id INT NOT NULL,
    contact_details_shareable BOOLEAN NOT NULL DEFAULT FALSE,
    
    PRIMARY KEY (person_id),
    
    FOREIGN KEY (person_id)
        REFERENCES Person(person_id)
        ON DELETE CASCADE
) ENGINE=InnoDB;

-- Stores details specific to students.
-- rider_length and rider_age are used to check whether a student
-- meets the booking requirements for a specific horse.
CREATE TABLE Student (
    person_id INT NOT NULL,
    rider_length DECIMAL(3,2),
    rider_age INT,
    
    PRIMARY KEY (person_id),
    
    FOREIGN KEY (person_id)
        REFERENCES Person(person_id)
        ON DELETE CASCADE
) ENGINE=InnoDB;

-- Stores horses. bookable indicates whether a horse can
-- be booked directly through the system.
CREATE TABLE Horse (
                       horse_id INT NOT NULL AUTO_INCREMENT,
                       name VARCHAR(50) NOT NULL,
                       age INT NULL,
                       bookable BOOLEAN NOT NULL,
                       is_active BOOLEAN NOT NULL DEFAULT TRUE,

                       PRIMARY KEY (horse_id)
) ENGINE=InnoDB;

-- Stores booking requirements specific to full-size horses.
CREATE TABLE FullSizeHorse (
    horse_id INT NOT NULL,
    minimum_rider_age INT NOT NULL,
    
    PRIMARY KEY (horse_id),
    
    FOREIGN KEY (horse_id)
        REFERENCES Horse(horse_id)
        ON DELETE CASCADE
) ENGINE=InnoDB;

-- Stores booking requirements specific to ponies.
CREATE TABLE Pony (
    horse_id INT NOT NULL,
    minimum_rider_length DECIMAL(3,2) NOT NULL,
    
    PRIMARY KEY (horse_id),
    
    FOREIGN KEY (horse_id)
        REFERENCES Horse(horse_id)
        ON DELETE CASCADE
) ENGINE=InnoDB;

-- Stores lesson times and capacity.
CREATE TABLE Lesson (
    lesson_id INT NOT NULL AUTO_INCREMENT,
    starts_at DATETIME NOT NULL,
    ends_at DATETIME NOT NULL,
    capacity INT NOT NULL,
    
    PRIMARY KEY (lesson_id),
    
    CONSTRAINT uq_lesson_starts_at UNIQUE (starts_at),
    
    CONSTRAINT chk_lesson_times
        CHECK (ends_at > starts_at),
        
    CONSTRAINT chk_lesson_capacity
        CHECK (capacity > 0)
) ENGINE=InnoDB;

-- Links horses to their owners.
-- Each row represents one ownership relationship.
CREATE TABLE HorseOwnership (
    horse_id INT NOT NULL,
    owner_id INT NOT NULL,
    
    PRIMARY KEY (horse_id, owner_id),
    
    FOREIGN KEY (horse_id)
        REFERENCES Horse(horse_id)
        ON DELETE CASCADE,
        
    FOREIGN KEY (owner_id)
        REFERENCES Owner(person_id)
        ON DELETE CASCADE
) ENGINE=InnoDB;


-- Stores bookings linking one student, one horse, and one lesson.
-- Stores bookings linking one student, one horse, and one lesson.
CREATE TABLE Booking (
    booking_id INT NOT NULL AUTO_INCREMENT,
    student_id INT NOT NULL,
    horse_id INT NOT NULL,
    lesson_id INT NOT NULL,
    booked_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NULL DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
    status VARCHAR(20) NOT NULL DEFAULT 'BOOKED',

    -- Flags active bookings (1 for BOOKED, NULL otherwise) for unique checks.
    -- Uses TINYINT (1 byte) instead of INT (4 bytes) to save storage
    -- and keep indexes compact, since it only stores 1 or NULL.
    active_flag TINYINT GENERATED ALWAYS AS (
        IF(status = 'BOOKED', 1, NULL)
    ) STORED,

    PRIMARY KEY (booking_id),

    -- Prevents duplicate active bookings per student or horse on a lesson.
    -- Cancelled/completed rows are ignored because UNIQUE allows multiple NULLs.
    CONSTRAINT uq_active_student_lesson
        UNIQUE (student_id, lesson_id, active_flag),

    CONSTRAINT uq_active_horse_lesson
        UNIQUE (horse_id, lesson_id, active_flag),

    CONSTRAINT fk_booking_student
        FOREIGN KEY (student_id)
        REFERENCES Student(person_id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_booking_horse
        FOREIGN KEY (horse_id)
        REFERENCES Horse(horse_id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_booking_lesson
        FOREIGN KEY (lesson_id)
        REFERENCES Lesson(lesson_id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_booking_status
        CHECK (status IN ('BOOKED', 'CANCELLED', 'COMPLETED'))
) ENGINE=InnoDB;

-- View showing active upcoming bookings.
CREATE OR REPLACE VIEW v_UpcomingBookings AS
SELECT b.booking_id, l.starts_at, b.student_id, b.horse_id
FROM Booking b
         JOIN Lesson l ON b.lesson_id = l.lesson_id
WHERE b.status = 'BOOKED'
  AND l.starts_at > NOW();

CREATE OR REPLACE VIEW v_ActiveHorses AS
SELECT
    h.horse_id,
    h.name,
    h.age,
    h.bookable,
    p.minimum_rider_length,
    fh.minimum_rider_age,
    CASE
        WHEN p.horse_id IS NOT NULL THEN 'PONY'
        WHEN fh.horse_id IS NOT NULL THEN 'FULLSIZE'
        ELSE 'UNKNOWN'
        END AS horse_type
FROM Horse h
         LEFT JOIN Pony p ON h.horse_id = p.horse_id
         LEFT JOIN FullSizeHorse fh ON h.horse_id = fh.horse_id
WHERE h.is_active = TRUE;

SHOW TABLES;