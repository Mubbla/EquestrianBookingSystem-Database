import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;

public class Main {

    public static void main(String[] args) {

        // Open database connection
        try (Connection connection = DatabaseConnection.getConnection()) {
            DatabaseService databaseService = new DatabaseService(connection);
            ConsoleUI consoleUI = new ConsoleUI(databaseService);
            consoleUI.start();
        } catch (SQLException e) {
            System.out.println("Databasanslutningen misslyckades: " + e.getMessage());
        }

    }
}