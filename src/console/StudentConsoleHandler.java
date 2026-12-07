package console;// StudentConsoleHandler.java
import database.StudentDatabaseService;

import java.sql.SQLException;
import java.util.LinkedHashMap;

public class StudentConsoleHandler {

    private StudentDatabaseService databaseService;
    private InputValidator validator;
    private ConsolePrinter printer;

    public StudentConsoleHandler(StudentDatabaseService databaseService, InputValidator validator, ConsolePrinter printer) {
        this.databaseService = databaseService;
        this.validator = validator;
        this.printer = printer;
    }

    public void addStudentFromUserInput() {
        printer.printHeader("Lägg till elev");

        while (true) {
            String name = validator.enterNameOrCancel("Ange elevens namn");
            if (name == null) return; // Return to main menu if user enters 0

            String email = validator.enterOptionalText("Ange e-post (valfritt, Enter för att hoppa över):");
            String phone = validator.enterOptionalText("Ange telefonnummer (valfritt, Enter för att hoppa över):");
            Double riderLength = validator.enterOptionalLength("Ange ryttarens längd i meter, t.ex. 1.65 (Enter för att hoppa över):");
            Integer riderAge = validator.enterOptionalAge("Ange ryttarens ålder (Enter för att hoppa över):");

            try {
                int studentId = databaseService.addStudent(name, email, phone, riderLength, riderAge);
                System.out.println("Eleven sparades! Elev-id: " + studentId);
            } catch (java.sql.SQLIntegrityConstraintViolationException e) {
                printer.printError("E-postadressen används redan av en annan person.");
            } catch (SQLException e) {
                printer.printError("Eleven kunde inte sparas: " + e.getMessage());
            }
        }
    }

    public void updateStudentFromUserInput() {
        printer.printHeader("Uppdatera elev");

        while (true) {
            try {
                Integer studentId = promptStudentId();
                if (studentId == null) return; // Return to main menu if user enters 0

                String[] current = databaseService.getStudentDetails(studentId);
                if (current == null) {
                    printer.printError("Kunde inte hämta elevens uppgifter.");
                    continue;
                }

                // current[0]=name, [1]=email, [2]=phone, [3]=rider_length, [4]=rider_age
                System.out.println("\nTryck Enter för att behålla nuvarande värde:");

                String name = validator.enterUpdatedName("Namn", current[0]);
                String email = validator.enterUpdatedText("E-post", current[1]);
                String phone = validator.enterUpdatedText("Telefon", current[2]);
                Double riderLength = validator.enterUpdatedLength("Ryttarens längd i meter", current[3]);
                Integer riderAge = validator.enterUpdatedAge("Ryttarens ålder", current[4]);

                if (databaseService.updateStudent(studentId, name, email, phone, riderLength, riderAge)) {
                    System.out.println("Elevens uppgifter har uppdaterats!");
                } else {
                    printer.printError("Ingen ändring kunde sparas.");
                }

            } catch (java.sql.SQLIntegrityConstraintViolationException e) {
                printer.printError("E-postadressen används redan av en annan person.");
            } catch (SQLException e) {
                printer.printError("Kunde inte uppdatera eleven: " + e.getMessage());
                return;
            }
        }
    }

    public void deleteStudentFromUserInput() {

        printer.printHeader("Avregistrera elev");

        while (true) {
            try {
                Integer studentId = promptStudentId();
                if (studentId == null) return; // Return to main menu if user enters 0

                String[] current = databaseService.getStudentDetails(studentId);
                if (current == null) {
                    printer.printError("Kunde inte hämta elevens uppgifter.");
                    continue;
                }

                System.out.print("Tryck Enter för att ta bort " + current[0] + " (0 för att avbryta): ");
                String confirm = validator.readLine();
                if (confirm.equals("0")) {
                    System.out.println("Borttagning avbruten.");
                    continue;
                }

                if (databaseService.deactivateStudent(studentId)) {
                    System.out.println("Personen " + current[0] + " har avregistrerats.");
                } else {
                    printer.printError("Kunde inte ta bort eleven.");
                }

            } catch (java.sql.SQLIntegrityConstraintViolationException e) {
                printer.printError("Eleven kan inte tas bort eftersom det finns bokningar kopplade till eleven.");
            } catch (SQLException e) {
                printer.printError("Ett databasfel uppstod: " + e.getMessage());
                return;
            }
        }
    }

    public Integer promptStudentId() throws SQLException {
        while (true) {
            String studentName = validator.enterNameOrCancel("Ange elevens namn");
            if (studentName == null) return null; // Return to the main menu if the user enters 0.

            LinkedHashMap<Integer, String> students =
                    databaseService.findStudentsByName(studentName);

            if (students.isEmpty()) {
                printer.printError("Ingen elev hittades med namnet \"" + studentName + "\".");
                continue;
            }

            Integer selectedId =
                    validator.selectOptionId(students, "Välj elevens id:");

            if (selectedId == null) return null; // 0 cancels the current workflow.

            return selectedId;
        }
    }

}
