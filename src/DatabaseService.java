// DatabaseService.java
import java.util.ArrayList;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.sql.Statement;

public class DatabaseService {

    private Connection conn;

    // Constructor receiving connection from Main.
    public DatabaseService(Connection conn) {
        this.conn = conn;
    }

    public ArrayList<Horse> getAllHorses() throws SQLException {
        // Combines ponies and full-size horses into one list.
        ArrayList<Horse> allHorses = new ArrayList<>();
        allHorses.addAll(getAllPonies());
        allHorses.addAll(getAllFullSizeHorses());

        return allHorses;
    }

    // ============================================================
    // HORSE FUNCTIONS
    // ============================================================

    public ArrayList<Pony> getAllPonies() throws SQLException {

        // Creates list to be filled and returned.
        ArrayList<Pony> ponyList = new ArrayList<>();

        // The SQL.
        // LEFT JOIN keeps every pony in the result,
        // even when HorseOwnership has no matching row.
        String sql = """            
           SELECT h.horse_id,
                  h.name,
                  h.age,
                  p.minimum_rider_length,
                  ho.owner_id,
                  person.name AS owner_name
           FROM Horse h
           JOIN Pony p ON h.horse_id = p.horse_id
           -- Keeps horses without an ownership record in the result.
           LEFT JOIN HorseOwnership ho ON h.horse_id = ho.horse_id
           -- Adds owner details when the owner is registered.
           LEFT JOIN Owner owner ON ho.owner_id = owner.person_id
           -- Retrieves the name from the shared Person table.
           LEFT JOIN Person person ON owner.person_id = person.person_id
           ORDER BY h.horse_id
            """;

        // Prepares and executes the SQL query, then closes both resources automatically.
        try (PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {

            Pony currentPony = null;
            int currentHorseId = -1;

            while (rs.next()) {
                int horseId = rs.getInt("horse_id");
                String name = rs.getString("name");
                int age = rs.getInt("age");

                if (rs.wasNull()) {
                    throw new SQLException("A horse is missing its age.");
                }

                double minimumRiderLength =
                        rs.getDouble("minimum_rider_length");

                // Creates the pony only the first time its ID appears.
                if (horseId != currentHorseId) {
                    currentPony = new Pony(name, age, minimumRiderLength);
                    ponyList.add(currentPony);
                    currentHorseId = horseId;
                }
                // A pony may have no owner, in which case owner_id is NULL.
                int ownerId = rs.getInt("owner_id");
                if (!rs.wasNull()) {
                    currentPony.addOwnerId(ownerId);
                }
                // Adds the owner's name to the pony when an owner is present.
                String ownerName = rs.getString("owner_name");
                if (ownerName != null) {
                    currentPony.addOwnerName(ownerName);
                }
            }
        }

        return ponyList;
    }

    public ArrayList<FullSizeHorse> getAllFullSizeHorses() throws SQLException {
        // Creates a list to be filled and returned.
        ArrayList<FullSizeHorse> fullSizeHorseList = new ArrayList<>();

        // The SQL.
        // LEFT JOIN keeps every full-size horse in the result,
        // even when HorseOwnership has no matching row.
        String sql = """
            
                SELECT h.horse_id,
                   h.name,
                   h.age,
                   fh.minimum_rider_age,
                   ho.owner_id,
                   person.name AS owner_name
            FROM Horse h
            JOIN FullSizeHorse fh ON h.horse_id = fh.horse_id
            -- Keeps horses without an ownership record in the result.
            LEFT JOIN HorseOwnership ho ON h.horse_id = ho.horse_id
            -- Adds owner details when the owner is registered.
            LEFT JOIN Owner owner ON ho.owner_id = owner.person_id
            -- Retrieves the name from the shared Person table.
            LEFT JOIN Person person ON owner.person_id = person.person_id
            ORDER BY h.horse_id
            """;

        try (PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {

            FullSizeHorse currentHorse = null;
            int currentHorseId = -1;

            while (rs.next()) {
                int horseId = rs.getInt("horse_id");
                String name = rs.getString("name");
                int age = rs.getInt("age");

                if (rs.wasNull()) {
                    throw new SQLException("A horse is missing its age.");
                }

                int minimumRiderAge = rs.getInt("minimum_rider_age");

                // Creates the horse only the first time its ID appears.
                if (horseId != currentHorseId) {
                    currentHorse = new FullSizeHorse(name, age, minimumRiderAge);
                    fullSizeHorseList.add(currentHorse);
                    currentHorseId = horseId;
                }

                // A horse may have no owner, in which case owner_id is NULL.
                int ownerId = rs.getInt("owner_id");
                if (!rs.wasNull()) {
                    currentHorse.addOwnerId(ownerId);
                }
                // Adds the owner's name to the pony when an owner is present.
                String ownerName = rs.getString("owner_name");
                if (ownerName != null) {
                    currentHorse.addOwnerName(ownerName);
                }
            }
        }

        return fullSizeHorseList;
    }

    // Inserts a new full-size horse into Horse and FullSizeHorse inside a single transaction.
    public int addFullSizeHorse(String name, Integer age, boolean bookable, int minimumRiderAge) throws SQLException {
        String insertHorseSql = """
                INSERT INTO Horse (
                    name,
                    age,
                    bookable
                )
                VALUES (?, ?, ?)
                """;

        String insertFullSizeSql = """
                INSERT INTO FullSizeHorse (
                    horse_id,
                    minimum_rider_age
                )
                VALUES (?, ?)
                """;

        boolean originalAutoCommit = conn.getAutoCommit();
        conn.setAutoCommit(false);

        try {
            int horseId = insertBaseHorse(insertHorseSql, name, age, bookable);

            try (PreparedStatement fshStmt = conn.prepareStatement(insertFullSizeSql)) {
                fshStmt.setInt(1, horseId);
                fshStmt.setInt(2, minimumRiderAge);
                fshStmt.executeUpdate();
            }

            conn.commit();
            return horseId;
        } catch (SQLException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(originalAutoCommit);
        }
    }

    // Inserts a new pony into Horse and Pony inside a single transaction.
    public int addPony(String name, Integer age, boolean bookable, double minimumRiderLength) throws SQLException {
        String insertHorseSql = """
                INSERT INTO Horse (
                    name,
                    age,
                    bookable
                )
                VALUES (?, ?, ?)
                """;

        String insertPonySql = """
                INSERT INTO Pony (
                    horse_id,
                    minimum_rider_length
                )
                VALUES (?, ?)
                """;

        boolean originalAutoCommit = conn.getAutoCommit();
        conn.setAutoCommit(false);

        try {
            int horseId = insertBaseHorse(insertHorseSql, name, age, bookable);

            try (PreparedStatement ponyStmt = conn.prepareStatement(insertPonySql)) {
                ponyStmt.setInt(1, horseId);
                ponyStmt.setDouble(2, minimumRiderLength);
                ponyStmt.executeUpdate();
            }

            conn.commit();
            return horseId;
        } catch (SQLException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(originalAutoCommit);
        }
    }

    // Helper that inserts the shared row in Horse and returns the generated horse_id.
    private int insertBaseHorse(String sql, String name, Integer age, boolean bookable) throws SQLException {
        try (PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setString(1, name);

            if (age != null) {
                pstmt.setInt(2, age);
            } else {
                pstmt.setNull(2, java.sql.Types.INTEGER);
            }

            pstmt.setBoolean(3, bookable);
            pstmt.executeUpdate();

            try (ResultSet keys = pstmt.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
                throw new SQLException("Kunde inte hämta genererat häst-id.");
            }
        }
    }

    // Deletes a horse from the database. Throws SQLIntegrityConstraintViolationException if linked to bookings.
    public boolean deleteHorse(int horseId) throws SQLException {
        String deletePonySql = "DELETE FROM Pony WHERE horse_id = ?";
        String deleteFullSizeSql = "DELETE FROM FullSizeHorse WHERE horse_id = ?";
        String deleteOwnershipSql = "DELETE FROM HorseOwnership WHERE horse_id = ?";
        String deleteHorseSql = "DELETE FROM Horse WHERE horse_id = ?";

        boolean originalAutoCommit = conn.getAutoCommit();
        conn.setAutoCommit(false);

        try {
            try (PreparedStatement stmt = conn.prepareStatement(deletePonySql)) {
                stmt.setInt(1, horseId);
                stmt.executeUpdate();
            }
            try (PreparedStatement stmt = conn.prepareStatement(deleteFullSizeSql)) {
                stmt.setInt(1, horseId);
                stmt.executeUpdate();
            }
            try (PreparedStatement stmt = conn.prepareStatement(deleteOwnershipSql)) {
                stmt.setInt(1, horseId);
                stmt.executeUpdate();
            }

            int rowsAffected;
            try (PreparedStatement stmt = conn.prepareStatement(deleteHorseSql)) {
                stmt.setInt(1, horseId);
                rowsAffected = stmt.executeUpdate();
            }

            conn.commit();
            return rowsAffected > 0;
        } catch (SQLException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(originalAutoCommit);
        }
    }


    // ============================================================
    // BOOKING FUNCTIONS
    // ============================================================

    public int createBooking(int studentId, int horseId, int lessonId)
            throws SQLException {
        // Defines the parameterized SQL statement for inserting a booking.
        String sql = """
                INSERT INTO Booking (student_id, horse_id, lesson_id)
                SELECT s.person_id, h.horse_id, l.lesson_id
                FROM Student s
                JOIN Horse h ON h.horse_id = ?
                JOIN Lesson l ON l.lesson_id = ?
                LEFT JOIN FullSizeHorse fsh ON fsh.horse_id = h.horse_id
                LEFT JOIN Pony p ON p.horse_id = h.horse_id
                WHERE s.person_id = ?
                  AND l.starts_at > NOW()
                  AND h.bookable = TRUE
                  AND (fsh.minimum_rider_age IS NULL OR s.rider_age >= fsh.minimum_rider_age)
                  AND (p.minimum_rider_length IS NULL OR s.rider_length >= p.minimum_rider_length)
                  AND (
                      SELECT COUNT(*)
                      FROM Booking b
                      WHERE b.lesson_id = l.lesson_id
                        AND b.status = 'BOOKED'
                  ) < l.capacity
                """;

        // Binds the method parameters to the placeholders(?) and executes the INSERT.
        try (PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setInt(1, horseId);
            pstmt.setInt(2, lessonId);
            pstmt.setInt(3, studentId);

            // No row inserted
            if (pstmt.executeUpdate() == 0) {
                throw new IllegalStateException(
                        "Bokningen nekades: kontrollera att lektionen inte är fullbokad/passerad, "
                                + "att hästen är bokningsbar och att eleven uppfyller hästens krav.");
            }

            // Reads the auto-generated booking_id of the row that was just inserted.
            try (ResultSet keys = pstmt.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
                // Should not happen after a successful insert.
                throw new SQLException("Bokningen sparades, men inget boknings-id returnerades.");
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

    // Horse methods
    public LinkedHashMap<Integer, String> findHorsesByName(String name)
            throws SQLException {
        LinkedHashMap<Integer, String> horses = new LinkedHashMap<>();

        String sql = """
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
            ORDER BY h.name, h.horse_id
            """;

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, "%" + name + "%");

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    int horseId = rs.getInt("horse_id");
                    String label = rs.getString("name")
                            + " (" + rs.getString("horse_type") + ")";

                    horses.put(horseId, label);
                }
            }
        }

        return horses;
    }

    public LinkedHashMap<Integer, String> findHorsesPaginated(int limit, int offset) throws SQLException {
        String sql = """
                SELECT
                    h.horse_id,
                    h.name,
                    h.age,
                    CASE
                        WHEN p.horse_id IS NOT NULL THEN CONCAT('Ponny, min. längd: ', p.minimum_rider_length, ' m')
                        WHEN fh.horse_id IS NOT NULL THEN CONCAT('Stor häst, min. ålder: ', fh.minimum_rider_age, ' år')
                        ELSE 'Okänd typ'
                    END AS details,
                    CASE WHEN h.bookable THEN 'Bokningsbar' ELSE 'Ej bokningsbar' END AS bookable_status
                FROM Horse h
                LEFT JOIN Pony p ON h.horse_id = p.horse_id
                LEFT JOIN FullSizeHorse fh ON h.horse_id = fh.horse_id
                ORDER BY h.horse_id ASC
                LIMIT ? OFFSET ?
                """;

        LinkedHashMap<Integer, String> horses = new LinkedHashMap<>();

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, limit);
            pstmt.setInt(2, offset);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    int id = rs.getInt("horse_id");
                    String label = String.format("%s (%d år) | %s | %s",
                            rs.getString("name"),
                            rs.getInt("age"),
                            rs.getString("details"),
                            rs.getString("bookable_status"));
                    horses.put(id, label);
                }
            }
        }

        return horses;
    }

    // Fetches current details for a specific horse so existing values can be displayed before updating.
    // Returns: [0]=name, [1]=age, [2]=bookable ("true"/"false"), [3]=type ("FULLSIZE"/"PONY"),
    //          [4]=minimum_rider_age (or ""), [5]=minimum_rider_length (or "")
    public String[] getHorseDetails(int horseId) throws SQLException {
        String sql = """
                SELECT
                    h.name,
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
                """;

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, horseId);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return new String[] {
                            rs.getString("name"),
                            rs.getString("age") != null ? rs.getString("age") : "",
                            String.valueOf(rs.getBoolean("bookable")),
                            rs.getString("horse_type"),
                            rs.getString("minimum_rider_age") != null ? rs.getString("minimum_rider_age") : "",
                            rs.getString("minimum_rider_length") != null ? rs.getString("minimum_rider_length") : ""
                    };
                }
            }
        }
        return null;
    }

    // Updates an existing horse's details and type-specific requirements inside a single transaction.
    public boolean updateHorse(int horseId, String name, Integer age, boolean bookable,
                               String horseType, Integer minimumRiderAge, Double minimumRiderLength) throws SQLException {
        String updateHorseSql = """
                UPDATE Horse
                SET name = ?,
                    age = ?,
                    bookable = ?
                WHERE horse_id = ?
                """;

        String updateFullSizeSql = """
                UPDATE FullSizeHorse
                SET minimum_rider_age = ?
                WHERE horse_id = ?
                """;

        String updatePonySql = """
                UPDATE Pony
                SET minimum_rider_length = ?
                WHERE horse_id = ?
                """;

        boolean originalAutoCommit = conn.getAutoCommit();
        conn.setAutoCommit(false);

        try {
            int rowsAffected;

            // Step 1: Update shared horse information in Horse.
            try (PreparedStatement horseStmt = conn.prepareStatement(updateHorseSql)) {
                horseStmt.setString(1, name);

                if (age != null) {
                    horseStmt.setInt(2, age);
                } else {
                    horseStmt.setNull(2, java.sql.Types.INTEGER);
                }

                horseStmt.setBoolean(3, bookable);
                horseStmt.setInt(4, horseId);
                rowsAffected = horseStmt.executeUpdate();
            }

            // Step 2: Update type-specific fields in FullSizeHorse or Pony.
            if ("FULLSIZE".equals(horseType)) {
                try (PreparedStatement fshStmt = conn.prepareStatement(updateFullSizeSql)) {
                    if (minimumRiderAge != null) {
                        fshStmt.setInt(1, minimumRiderAge);
                    } else {
                        fshStmt.setNull(1, java.sql.Types.INTEGER);
                    }
                    fshStmt.setInt(2, horseId);
                    fshStmt.executeUpdate();
                }
            } else if ("PONY".equals(horseType)) {
                try (PreparedStatement ponyStmt = conn.prepareStatement(updatePonySql)) {
                    if (minimumRiderLength != null) {
                        ponyStmt.setDouble(1, minimumRiderLength);
                    } else {
                        ponyStmt.setNull(1, java.sql.Types.DECIMAL);
                    }
                    ponyStmt.setInt(2, horseId);
                    ponyStmt.executeUpdate();
                }
            }

            conn.commit();
            return rowsAffected > 0;

        } catch (SQLException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(originalAutoCommit);
        }
    }


    // Student methods

    // Validates that the horse is bookable and that the student meets the horse's age or length requirements.
    public void validateStudentAndHorse(int studentId, int horseId) throws SQLException {
        String sql = """
            SELECT 1
            FROM Student s
            JOIN Horse h ON h.horse_id = ?
            LEFT JOIN FullSizeHorse fsh ON fsh.horse_id = h.horse_id
            LEFT JOIN Pony p ON p.horse_id = h.horse_id
            WHERE s.person_id = ?
              AND h.bookable = TRUE
              AND (fsh.minimum_rider_age IS NULL OR s.rider_age >= fsh.minimum_rider_age)
              AND (p.minimum_rider_length IS NULL OR s.rider_length >= p.minimum_rider_length)
            """;

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, horseId);
            pstmt.setInt(2, studentId);

            try (ResultSet rs = pstmt.executeQuery()) {
                // Throws an exception if the horse is not bookable or the student does not meet the requirements.
                if (!rs.next()) {
                    throw new IllegalStateException(
                            "Bokningskraven för ålder eller längd uppfylls inte."
                    );
                }
            }
        }
    }


    // Finds the lesson ID for an exact start date and time.
    /* public Integer findLessonIdByStartTime(String startTime) throws SQLException {

        String sql = """
            SELECT lesson_id
            FROM Lesson
            WHERE starts_at = STR_TO_DATE(?, '%Y-%m-%d %H:%i')
            ORDER BY lesson_id
            """;

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, startTime);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }

                int lessonId = rs.getInt("lesson_id");

                return lessonId;
            }
        }
    }*/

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

    // ============================================================
    // STUDENT FUNCTIONS
    // ============================================================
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

    // Fetches current details for a specific student so existing values can be displayed before updating.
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

    // Updates an existing student's personal details and rider measurements inside a single transaction.
    public boolean updateStudent(int personId, String name, String email, String phone, Double riderLength, Integer riderAge) throws SQLException {
        String updatePersonSql = """
                UPDATE Person
                SET name = ?,
                    email = ?,
                    phone = ?
                WHERE person_id = ?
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
            int rowsAffected;

            // Step 1: Update shared personal information in Person.
            try (PreparedStatement personStmt = conn.prepareStatement(updatePersonSql)) {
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
                rowsAffected = personStmt.executeUpdate();
            }

            // Step 2: Update student-specific fields in Student.
            try (PreparedStatement studentStmt = conn.prepareStatement(updateStudentSql)) {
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
            return rowsAffected > 0;

        } catch (SQLException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(originalAutoCommit);
        }
    }

    // Deletes a student. If the person is also registered as an owner, only the student role is removed;
    // otherwise the person record is deleted (cascading to Student).
    public boolean deleteStudent(int personId) throws SQLException {
        String checkOwnerSql = """
                SELECT 1
                FROM Owner
                WHERE person_id = ?
                """;

        boolean isAlsoOwner = false;
        try (PreparedStatement checkStmt = conn.prepareStatement(checkOwnerSql)) {
            checkStmt.setInt(1, personId);
            try (ResultSet rs = checkStmt.executeQuery()) {
                isAlsoOwner = rs.next();
            }
        }

        String deleteSql = isAlsoOwner
                ? """
                  DELETE FROM Student
                  WHERE person_id = ?
                  """
                : """
                  DELETE FROM Person
                  WHERE person_id = ?
                  """;

        try (PreparedStatement deleteStmt = conn.prepareStatement(deleteSql)) {
            deleteStmt.setInt(1, personId);
            return deleteStmt.executeUpdate() > 0;
        }
    }


} // Class
