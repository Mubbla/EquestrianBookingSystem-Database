package console;// ConsoleUI.java
import database.*;

import java.util.Scanner;
import java.sql.SQLException;

public class ConsoleUI {

    private ConsolePrinter printer;
    private InputValidator validator;
    private HorseConsoleHandler horseHandler;
    private StudentConsoleHandler studentHandler;
    private BookingConsoleHandler bookingHandler;

    public ConsoleUI(HorseDatabaseService horseDatabaseService,
                     StudentDatabaseService studentDatabaseService,
                     BookingDatabaseService bookingDatabaseService) {
        Scanner scanner = new Scanner(System.in);
        this.printer = new ConsolePrinter();
        this.validator = new InputValidator(scanner, printer);
        this.horseHandler = new HorseConsoleHandler(horseDatabaseService, validator, printer);
        this.studentHandler = new StudentConsoleHandler(studentDatabaseService, validator, printer);
        this.bookingHandler = new BookingConsoleHandler(bookingDatabaseService, validator, studentHandler, horseHandler, printer);
    }

    public void start() throws SQLException {
        while (true) {
            printer.printMainMenu();
            int menuChoice = Integer.parseInt(validator.enterAndValidateInput("Välj alternativ:", "menu"));

            switch (menuChoice) {
                case 1:
                    horseHandler.listAllHorses();
                    break;

                case 2:
                    horseHandler.addHorseFromUserInput();
                    break;

                case 3:
                    horseHandler.updateHorseFromUserInput();
                    break;

                case 4:
                    horseHandler.deleteHorse();
                    break;

                case 5:
                    studentHandler.addStudentFromUserInput();
                    break;

                case 6:
                    studentHandler.updateStudentFromUserInput();
                    break;

                case 7:
                    studentHandler.deleteStudentFromUserInput();
                    break;

                case 8:
                    bookingHandler.bookLesson();
                    break;

                case 9:
                    bookingHandler.cancelBooking();
                    break;

                case 0:
                    System.out.println("Programmet avslutas.");
                    return;

                default:
                    printer.printError("Felaktigt värde!");
            }
        }
    }
}