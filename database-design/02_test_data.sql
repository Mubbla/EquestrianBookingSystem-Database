USE EquestrianBookingSystem;

-- People 3 is both a student and an owner.
INSERT INTO Person (person_id, name, email, phone, is_active) VALUES
(1,  'Alva Lind',      'alva@example.test',          '070-1111111', TRUE),
(2,  'Erik Berg',      'erik@example.test',          '070-2222222', TRUE),
(3,  'Sara Holm',      'sara@example.test',          '070-3333333', TRUE),
(4,  'Noah Ek',        'noah@example.test',          '070-4444444', TRUE),
(5,  'Ingrid Dahl',    'ingrid@example.test',        '070-5555555', TRUE),
(6,  'Alva Lind',      'alva.lind2@example.test',    '070-6666661', TRUE), -- Identiskt namn med id 1
(7,  'Alva Nyström',   'alva.nystrom@example.test',  '070-6666662', TRUE), -- Samma förnamn som id 1 och 6
(8,  'Erik Berg',      'erik.berg2@example.test',    '070-6666663', TRUE), -- Identiskt namn med id 2
(9,  'Erik Svensson',  'erik.svensson@example.test', '070-6666664', TRUE), -- Samma förnamn som id 2 och 8
(10, 'Sara Lindqvist', 'sara.l@example.test',        '070-6666665', TRUE), -- Samma förnamn som id 3
(11, 'Maja Nilsson',   'maja.n@example.test',        '070-6666666', TRUE),
(12, 'Maja Karlsson',  'maja.k@example.test',        '070-6666667', TRUE), -- Samma förnamn som id 11
(13, 'Leo Björk',      'leo.bjork@example.test',     '070-6666668', TRUE),
(14, 'Ella Forsberg',  'ella.f@example.test',        '070-6666669', TRUE),
(15, 'Oscar Lund',     'oscar.lund@example.test',    '070-6666670', TRUE), -- Endast hästägare (ej elev)
(16, 'Freja Åström',   'freja.a@example.test',       '070-6666671', TRUE); -- Både elev och hästägare

INSERT INTO Owner (person_id, contact_details_shareable) VALUES
(3,  FALSE),
(5,  TRUE),
(15, TRUE),
(16, FALSE);


INSERT INTO Student (person_id, rider_length, rider_age) VALUES
(1,  1.68, 18), -- Vuxen/lång (klarar alla krav)
(2,  1.52, 14),
(3,  1.60, 16),
(4,  1.40, 10), -- Ung (under 12 år -> kan ej rida Luna som kräver 12 år)
(6,  1.65, 22), -- Alva Lind #2
(7,  1.58, 15), -- Alva Nyström
(8,  1.82, 34), -- Erik Berg #2
(9,  1.45, 11), -- Erik Svensson (11 år)
(10, 1.71, 27), -- Sara Lindqvist
(11, 1.28,  8), -- Maja Nilsson (kort: 1.28m -> under Blixts krav på 1.30m!)
(12, 1.62, 19), -- Maja Karlsson
(13, 1.75, 16), -- Leo Björk
(14, 1.35,  9), -- Ella Forsberg
(16, 1.69, 29); -- Freja Åström (även ägare)


INSERT INTO Horse (horse_id, name, age, bookable, is_active) VALUES
(1,  'Luna',        12, TRUE,  TRUE),
(2,  'Blixten',      9, TRUE,  TRUE),
(3,  'Houdini',     14, FALSE, TRUE),
(4,  'Maggan',      11, FALSE, TRUE),
(5,  'Storm',        8, TRUE,  TRUE),  -- Stor ridskolehäst
(6,  'Bella',       15, TRUE,  TRUE),  -- Stor ridskolehäst (snäll, lägre åldersgräns)
(7,  'Prinsen',      7, TRUE,  TRUE),  -- Ridskoleponny
(8,  'Tindra',      13, TRUE,  TRUE),  -- Liten ridskoleponny (lägre längdkrav)
(9,  'Apollo',      10, FALSE, TRUE),  -- Privathäst (ägs av Oscar Lund, id 15)
(10, 'Sten',         6, FALSE, TRUE),  -- Privathäst (delägs av Freja Åström, id 16 och Sara Holm, id 3)
(11, 'Limpan',       1, TRUE,  TRUE),
(12, 'Diabolo',      5, TRUE,  TRUE),
(13, 'Irene Panik', 11, TRUE,  TRUE),
(14, 'Kicka',       12, TRUE,  TRUE);


INSERT INTO FullSizeHorse (horse_id, minimum_rider_age) VALUES
(1,  12), -- Luna
(3,  16), -- Freja (privat)
(5,  15), -- Storm (lite yngre/piggare -> kräver 15 år)
(6,  10), -- Bella (trygg -> kräver 10 år)
(9,  18); -- Apollo (privat)

INSERT INTO Pony (horse_id, minimum_rider_length) VALUES
(2,  1.30), -- Blixt
(4,  1.40), -- Max (privat)
(7,  1.35), -- Prinsen
(8,  1.20), -- Tindra (passar även korta elever som Maja 1.28m!)
(10, 1.32); -- Stella (privat)

INSERT INTO Lesson (lesson_id, starts_at, ends_at, capacity) VALUES

(1,  '2026-12-01 17:00', '2026-12-01 18:00', 6),
(2,  '2026-12-05 18:15', '2026-12-05 19:15', 6),
(3,  '2026-12-10 09:30', '2026-12-10 10:30', 4),
(4,  '2026-12-12 10:45', '2026-12-12 11:45', 4),
(5,  '2026-12-12 10:00', '2026-12-22 11:00', 6),
(6,  '2026-12-18 17:00', '2026-12-21 18:00', 6),
(7,  '2026-12-22 17:30', '2026-12-22 18:30', 8),
(8,  '2026-12-27 10:00', '2026-12-27 11:30', 4),
(9,  '2026-12-28 17:00', '2026-12-28 18:00', 6),
(10, '2026-12-29 18:00', '2026-12-29 19:00', 6),
(11, '2026-12-30 10:00', '2026-12-30 11:00', 4),

(12, '2027-01-02 10:00', '2027-01-02 11:00', 4),
(13, '2027-01-03 10:30', '2027-01-03 11:30', 6),
(14, '2027-01-04 17:00', '2027-01-04 18:00', 6),
(15, '2027-01-05 18:00', '2027-01-05 19:00', 8),
(16, '2027-01-07 17:30', '2027-01-07 18:30', 6),
(17, '2027-01-09 09:30', '2027-01-09 10:30', 4),
(18, '2027-01-09 10:45', '2027-01-09 12:15', 4),
(19, '2027-01-11 17:00', '2027-01-11 18:00', 6),
(20, '2027-01-12 18:00', '2027-01-12 19:00', 8),
(21, '2027-01-14 17:00', '2027-01-14 18:00', 6),
(22, '2027-01-16 10:00', '2027-01-16 11:00', 4),
(23, '2027-01-18 17:30', '2027-01-18 18:30', 6),
(24, '2027-01-19 18:00', '2027-01-19 19:00', 6),
(25, '2027-01-21 17:00', '2027-01-21 18:00', 8),
(26, '2027-01-23 10:00', '2027-01-23 11:30', 4),
(27, '2027-01-25 17:00', '2027-01-25 18:00', 6),
(28, '2027-01-26 18:00', '2027-01-26 19:00', 6),
(29, '2027-01-28 17:30', '2027-01-28 18:30', 8),
(30, '2027-01-30 10:00', '2027-01-30 11:00', 4);

-- The school horses have no personal owner rows.
INSERT INTO HorseOwnership (horse_id, owner_id) VALUES
(3,  3),  -- Freja ägs av Sara Holm
(3,  5),  -- Freja delägs av Ingrid Dahl
(4,  5),  -- Max ägs av Ingrid Dahl
(9,  15), -- Apollo ägs av Oscar Lund
(10, 16), -- Stella ägs av Freja Åström
(10, 3);  -- Stella delägs av Sara Holm

INSERT INTO Booking (student_id, horse_id, lesson_id, booked_at, status) VALUES
(1, 1, 1, '2026-11-30 12:00', 'COMPLETED'),
(2, 2, 1, '2026-11-29 12:15', 'COMPLETED'),
(3, 1, 2, '2026-12-21 10:00', 'BOOKED'),
(4, 2, 2, '2026-12-22 10:15', 'BOOKED'),
(1, 1, 3, '2026-12-24 11:00', 'CANCELLED');


