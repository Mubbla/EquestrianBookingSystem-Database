import java.util.ArrayList;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;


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

    // ============================================================
    // BOOKING FUNCTIONS
    // ============================================================

    public void createBooking(int studentId, int horseId, int lessonId)
            throws SQLException {
        // Defines the parameterized SQL statement for inserting a booking.
        String sql = """
            INSERT INTO Booking (student_id, horse_id, lesson_id)
            VALUES (?, ?, ?)
            """;

        // Binds the method parameters to the placeholders(?) and executes the INSERT.
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, studentId);
            pstmt.setInt(2, horseId);
            pstmt.setInt(3, lessonId);
            pstmt.executeUpdate();
        }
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

} // Class
