package app;

import console.ConsoleUI;
import database.*;

import java.sql.Connection;
import java.sql.SQLException;

public class Main {

    public static void main(String[] args) {

        // Open database connection
        try (Connection connection = DatabaseConnection.getConnection()) {
            HorseDatabaseService horseDatabaseService =
                    new HorseDatabaseService(connection);
            StudentDatabaseService studentDatabaseService =
                    new StudentDatabaseService(connection);
            BookingDatabaseService bookingDatabaseService =
                    new BookingDatabaseService(connection);

            ConsoleUI consoleUI = new ConsoleUI(
                    horseDatabaseService,
                    studentDatabaseService,
                    bookingDatabaseService
            );
            consoleUI.start();
        } // Database connection closes automatically here.
        catch (SQLException e) {
            System.out.println("Databasanslutningen misslyckades: " + e.getMessage());
        }

    }
}