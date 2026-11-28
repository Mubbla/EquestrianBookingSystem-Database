import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;

public class Main {

    public static void main(String[] args) {

        try (Connection connection = DatabaseConnection.getConnection()) {
            DatabaseService databaseService = new DatabaseService(connection);
            ArrayList<Horse> horses = databaseService.getAllHorses();

            for (Horse horse : horses) {
                System.out.println(horse.getName());
            }
        } catch (SQLException e) {
            System.out.println("Databasfelet: " + e.getMessage());
        }

        ConsoleUI ui = new ConsoleUI();
        ui.start();
    }

}