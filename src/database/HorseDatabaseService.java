package database;
import model.FullSizeHorse;
import model.Horse;
import model.Pony;

import java.sql.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;

public class HorseDatabaseService {

    private final Connection conn;

    public HorseDatabaseService(Connection conn) {
        this.conn = conn;
    }

    public ArrayList<Horse> getAllHorses() throws SQLException {
        // Combines ponies and full-size horses into one list.
        ArrayList<Horse> allHorses = new ArrayList<>();
        allHorses.addAll(getAllPonies());
        allHorses.addAll(getAllFullSizeHorses());

        return allHorses;
    }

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
}
