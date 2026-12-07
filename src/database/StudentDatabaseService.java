package database;
import java.sql.*;
import java.util.LinkedHashMap;

public class StudentDatabaseService {

    private final Connection conn;

    public StudentDatabaseService(Connection conn) {
        this.conn = conn;
    }

    // Finds students by a partial name match and maps each student ID
    // to a display label containing the student's name and email.
    public LinkedHashMap<Integer, String> findStudentsByName(String name)
            throws SQLException {

        // Maps each student ID to a display label with the student's name and email.
        LinkedHashMap<Integer, String> students = new LinkedHashMap<>();

        String sql = """
            SELECT s.person_id AS student_id,
                   p.name,
                   p.email
            FROM Student s
            JOIN Person p ON p.person_id = s.person_id
            WHERE p.name LIKE ?
            AND p.is_active = TRUE
            ORDER BY p.name, s.person_id
            """;

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, "%" + name + "%");

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    int studentId = rs.getInt("student_id");
                    String studentName = rs.getString("name");
                    String email = rs.getString("email");

                    String label = email == null
                            ? studentName
                            : studentName + " (" + email + ")";

                    students.put(studentId, label);
                }
            }
        }

        return students;
    }

    // Creates a new person and links them as a student inside a single database transaction.
    public int addStudent(String name, String email, String phone, Double riderLength, Integer riderAge) throws SQLException {
        String insertPersonSql = "INSERT INTO Person (name, email, phone) VALUES (?, ?, ?)";
        String insertStudentSql = "INSERT INTO Student (person_id, rider_length, rider_age) VALUES (?, ?, ?)";

        boolean originalAutoCommit = conn.getAutoCommit();
        conn.setAutoCommit(false);

        try {
            int personId;

            // Step 1: Insert into Person and retrieve the generated person_id.
            try (PreparedStatement personStmt = conn.prepareStatement(insertPersonSql, Statement.RETURN_GENERATED_KEYS)) {
                personStmt.setString(1, name);

                if (email != null && !email.isBlank()) {
                    personStmt.setString(2, email);
                } else {
                    personStmt.setNull(2, java.sql.Types.VARCHAR);
                }

                if (phone != null && !phone.isBlank()) {
                    personStmt.setString(3, phone);
                } else {
                    personStmt.setNull(3, java.sql.Types.VARCHAR);
                }

                personStmt.executeUpdate();

                try (ResultSet keys = personStmt.getGeneratedKeys()) {
                    if (keys.next()) {
                        personId = keys.getInt(1);
                    } else {
                        throw new SQLException("Kunde inte hämta genererat person-id.");
                    }
                }
            }

            // Step 2: Insert into Student using the new person_id.
            try (PreparedStatement studentStmt = conn.prepareStatement(insertStudentSql)) {
                studentStmt.setInt(1, personId);

                if (riderLength != null) {
                    studentStmt.setDouble(2, riderLength);
                } else {
                    studentStmt.setNull(2, java.sql.Types.DECIMAL);
                }

                if (riderAge != null) {
                    studentStmt.setInt(3, riderAge);
                } else {
                    studentStmt.setNull(3, java.sql.Types.INTEGER);
                }

                studentStmt.executeUpdate();
            }

            conn.commit();
            return personId;

        } catch (SQLException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(originalAutoCommit);
        }
    }

    // Fetches current details for a specific student
    // so existing values can be displayed before updating.
    public String[] getStudentDetails(int personId) throws SQLException {
        String sql = """
                SELECT
                    p.name,
                    p.email,
                    p.phone,
                    s.rider_length,
                    s.rider_age
                FROM Person p
                JOIN Student s
                    ON p.person_id = s.person_id
                WHERE p.person_id = ?
                AND p.is_active = TRUE
                """;

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, personId);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return new String[] {
                            rs.getString("name"),
                            rs.getString("email"),
                            rs.getString("phone"),
                            rs.getString("rider_length") != null ? rs.getString("rider_length") : "",
                            rs.getString("rider_age") != null ? rs.getString("rider_age") : ""
                    };
                }
            }
        }
        return null;
    }
    // Updates an active student's personal details and rider measurements inside a single transaction.
    public boolean updateStudent(
            int personId,
            String name,
            String email,
            String phone,
            Double riderLength,
            Integer riderAge) throws SQLException {

        String checkActiveStudentSql = """
            SELECT 1
            FROM Person p
            JOIN Student s ON s.person_id = p.person_id
            WHERE p.person_id = ?
              AND p.is_active = TRUE
            FOR UPDATE
            """;

        String updatePersonSql = """
            UPDATE Person
            SET name = ?,
                email = ?,
                phone = ?
            WHERE person_id = ?
              AND is_active = TRUE
            """;

        String updateStudentSql = """
            UPDATE Student
            SET rider_length = ?,
                rider_age = ?
            WHERE person_id = ?
            """;

        boolean originalAutoCommit = conn.getAutoCommit();
        conn.setAutoCommit(false);

        try {
            // Check that the selected person is active and has a student role.
            try (PreparedStatement checkStmt =
                         conn.prepareStatement(checkActiveStudentSql)) {
                checkStmt.setInt(1, personId);

                try (ResultSet rs = checkStmt.executeQuery()) {
                    if (!rs.next()) {
                        conn.rollback();
                        return false;
                    }
                }
            }

            // Update shared personal information in Person.
            try (PreparedStatement personStmt =
                         conn.prepareStatement(updatePersonSql)) {
                personStmt.setString(1, name);

                if (email != null && !email.isBlank()) {
                    personStmt.setString(2, email);
                } else {
                    personStmt.setNull(2, java.sql.Types.VARCHAR);
                }

                if (phone != null && !phone.isBlank()) {
                    personStmt.setString(3, phone);
                } else {
                    personStmt.setNull(3, java.sql.Types.VARCHAR);
                }

                personStmt.setInt(4, personId);
                personStmt.executeUpdate();
            }

            // Update student-specific fields in Student.
            try (PreparedStatement studentStmt =
                         conn.prepareStatement(updateStudentSql)) {
                if (riderLength != null) {
                    studentStmt.setDouble(1, riderLength);
                } else {
                    studentStmt.setNull(1, java.sql.Types.DECIMAL);
                }

                if (riderAge != null) {
                    studentStmt.setInt(2, riderAge);
                } else {
                    studentStmt.setNull(2, java.sql.Types.INTEGER);
                }

                studentStmt.setInt(3, personId);
                studentStmt.executeUpdate();
            }

            conn.commit();
            return true;

        } catch (SQLException e) {
            conn.rollback();
            throw e;

        } finally {
            conn.setAutoCommit(originalAutoCommit);
        }
    }

    // Deactivates a person without deleting the record.
    public boolean deactivateStudent(int personId) throws SQLException {
        String sql = """
            UPDATE Person
            SET is_active = FALSE
            WHERE person_id = ?
              AND is_active = TRUE
            """;

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, personId);
            return stmt.executeUpdate() > 0;
        }
    }

}