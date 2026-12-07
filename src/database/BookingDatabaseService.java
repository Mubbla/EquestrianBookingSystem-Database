package database;

import java.sql.*;
import java.util.LinkedHashMap;

public class BookingDatabaseService {
    private final Connection conn;

    public BookingDatabaseService(Connection conn) {
        this.conn = conn;
    }

    public int createBooking(int studentId, int horseId, int lessonId)
            throws SQLException {
        // Defines the parameterized SQL statement for inserting a booking.
        String sql = """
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
              AND (
                  fsh.minimum_rider_age IS NULL
                  OR s.rider_age >= fsh.minimum_rider_age
              )
              AND (
                  p.minimum_rider_length IS NULL
                  OR s.rider_length >= p.minimum_rider_length
              )
              AND (
                  SELECT COUNT(*)
                  FROM Booking b
                  WHERE b.lesson_id = l.lesson_id
                    AND b.status = 'BOOKED'
              ) < l.capacity
            """;

        // Binds the method parameters to the placeholders (?) and executes the INSERT.
        try (PreparedStatement pstmt =
                     conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setInt(1, horseId);
            pstmt.setInt(2, lessonId);
            pstmt.setInt(3, studentId);

            // No row is inserted if the student, horse, or lesson fails the conditions.
            if (pstmt.executeUpdate() == 0) {
                throw new IllegalStateException(
                        "Bokningen nekades: kontrollera att eleven och hästen är aktiva, "
                                + "att lektionen inte är fullbokad eller passerad, "
                                + "att hästen är bokningsbar och att eleven uppfyller hästens krav."
                );
            }

            // Reads the auto-generated booking_id of the row that was just inserted.
            try (ResultSet keys = pstmt.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }

                // Should not happen after a successful insert.
                throw new SQLException(
                        "Bokningen sparades, men inget boknings-id returnerades."
                );
            }
        }
    }

    public LinkedHashMap<Integer, String> findActiveBookings() throws SQLException {
        String sql = """
                SELECT
                    b.booking_id,
                    p.name AS student_name,
                    h.name AS horse_name,
                    DATE_FORMAT(l.starts_at, '%Y-%m-%d %H:%i') AS start_str
                FROM Booking b
                JOIN Person p ON b.student_id = p.person_id
                JOIN Horse h ON b.horse_id = h.horse_id
                JOIN Lesson l ON b.lesson_id = l.lesson_id
                WHERE b.status = 'BOOKED'
                  AND l.starts_at > NOW()
                ORDER BY l.starts_at ASC, b.booking_id ASC
                """;

        LinkedHashMap<Integer, String> bookings = new LinkedHashMap<>();

        try (PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {

            while (rs.next()) {
                int id = rs.getInt("booking_id");
                String label = String.format("%s | Elev: %s | Häst: %s",
                        rs.getString("start_str"),
                        rs.getString("student_name"),
                        rs.getString("horse_name"));
                bookings.put(id, label);
            }
        }

        return bookings;
    }

    public boolean cancelBooking(int bookingId) throws SQLException {

        // Defines the parameterized SQL statement for inserting a booking.
        String sql = """
            UPDATE Booking
            SET status = 'CANCELLED'
            WHERE booking_id = ?
              AND status = 'BOOKED'
            """;
        // Binds the method parameters to the placeholder(?) and executes the UPDATE.
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, bookingId);
            return pstmt.executeUpdate() == 1;
        }
    }

    // Validates that the student and horse are active and that the student meets the horse's booking requirements.
    public void validateStudentAndHorse(int studentId, int horseId) throws SQLException {
        String sql = """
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
              AND (
                  fsh.minimum_rider_age IS NULL
                  OR s.rider_age >= fsh.minimum_rider_age
              )
              AND (
                  p.minimum_rider_length IS NULL
                  OR s.rider_length >= p.minimum_rider_length
              )
            """;

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, horseId);
            pstmt.setInt(2, studentId);

            try (ResultSet rs = pstmt.executeQuery()) {
                // Throws an exception if the student or horse is inactive,
                // the horse is not bookable, or the student does not meet the requirements.
                if (!rs.next()) {
                    throw new IllegalStateException(
                            "Bokningen nekades: kontrollera att eleven och hästen är aktiva, "
                                    + "att hästen är bokningsbar och att eleven uppfyller hästens krav."
                    );
                }
            }
        }
    }

    public LinkedHashMap<Integer, String> findUpcomingLessons(int limit, int offset) throws SQLException {
        String sql = """
                SELECT
                    l.lesson_id,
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
                LIMIT ? OFFSET ?
                """;

        LinkedHashMap<Integer, String> lessons = new LinkedHashMap<>();

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, limit);
            pstmt.setInt(2, offset);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    int id = rs.getInt("lesson_id");
                    String label = String.format("%s - %s (%d/%d platser lediga)",
                            rs.getString("start_str"),
                            rs.getString("end_str"),
                            rs.getInt("spots_left"),
                            rs.getInt("capacity"));
                    lessons.put(id, label);
                }
            }
        }

        return lessons;
    }
}