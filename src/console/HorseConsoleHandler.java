package console;// HorseConsoleHandler.java
import database.HorseDatabaseService;

import java.sql.SQLException;
import java.util.LinkedHashMap;

public class HorseConsoleHandler {

    private HorseDatabaseService databaseService;
    private InputValidator validator;
    private ConsolePrinter printer;

    public HorseConsoleHandler(HorseDatabaseService databaseService,
    InputValidator validator, ConsolePrinter printer) {
        this.databaseService = databaseService;
        this.validator = validator;
        this.printer = printer;
    }

    public void listAllHorses() {
        printer.printHeader("Alla hästar");
        int pageSize = 10;  // Limit
        int page = 0;

        try {
            while (true) { // Outer loop (fetches new page from database)
                int offset = page * pageSize;
                LinkedHashMap<Integer, String> fetched =
                        databaseService.findHorsesPaginated(pageSize + 1, offset);

                if (fetched.isEmpty()) {
                    printer.printError("Det finns inga hästar registrerade.");
                    return;
                }

                boolean hasNextPage = fetched.size() > pageSize;

                LinkedHashMap<Integer, String> horses = new LinkedHashMap<>();
                for (var entry : fetched.entrySet()) {
                    if (horses.size() == pageSize) break;
                    horses.put(entry.getKey(), entry.getValue());
                }

                System.out.println("\nAlla hästar (sida " + (page + 1) + "):");
                horses.forEach((id, label) ->
                        System.out.println("[" + id + "] " + label));

                while (true) { // Inner loop reads users input for current page
                    String navHint = (hasNextPage ? "N = nästa sida, " : "")
                            + (page > 0 ? "F = föregående, " : "")
                            + "0 = avbryt";
                    System.out.print("Navigera (" + navHint + "): ");
                    String input = validator.readLine();

                    if (input.equals("0")) {
                        return; // Ends method
                    }
                    if (input.equalsIgnoreCase("n")) {
                        if (hasNextPage) {
                            page++;
                            break; // Breaks inner loop. Returns to outer loop and loads next page
                        }
                        printer.printError("Du är redan på sista sidan.");
                        continue; // Remains in inner loop.
                    }
                    if (input.equalsIgnoreCase("f")) {
                        if (page > 0) {
                            page--;
                            break; // Breaks inner loop. Returns to outer loop and loads previous page.
                        }
                        printer.printError("Du är redan på första sidan.");
                        continue; // Stays in inner loop
                    }

                    printer.printError("Välj ett giltigt alternativ.");
                } // Inner loop ends
            } // Outer loop ends.

        } catch (SQLException e) {
            printer.printError("Kunde inte hämta hästar: " + e.getMessage());
        }
    }

    public void addHorseFromUserInput() {
        printer.printHeader("Lägg till häst");

        while (true) {
            String horseName = validator.enterNameOrCancel("Ange hästens namn");
            if (horseName == null) return; // Return to main menu if user enters 0

            int age = Integer.parseInt(validator.enterAndValidateInput("Ålder:", "horseAge"));
            boolean bookable = validator.askYesNo("Kan hästen bokas på ridskolelektioner?");

            printer.printHorseTypeMenu();
            int typeChoice = validator.enterHorseTypeChoice();

            try {
                int horseId;
                if (typeChoice == 1) {
                    int minRiderAge = Integer.parseInt(
                            validator.enterAndValidateInput("Lägsta tillåtna ryttarålder:", "riderAge"));
                    horseId = databaseService.addFullSizeHorse(horseName, age, bookable, minRiderAge);
                } else {
                    double minRiderLength = validator.enterRequiredLength("Minsta ryttarlängd i meter (t.ex. 1.35):");
                    horseId = databaseService.addPony(horseName, age, bookable, minRiderLength);
                }

                System.out.println("Hästen har registrerats i databasen! Häst-id: " + horseId);

            } catch (SQLException e) {
                printer.printError("Hästen kunde inte sparas: " + e.getMessage());
            }
        }
    }

    public void deleteHorse() {
        printer.printHeader("Avregistrera häst");

        while (true) {
            try {
                Integer horseId = promptHorseId();
                if (horseId == null) return; // Return to the main menu if the user enters 0.

                System.out.print("Tryck Enter för att avregistrera hästen (0 för att avbryta): ");
                String confirm = validator.readLine().trim();

                if (confirm.equals("0")) {
                    System.out.println("Avregistrering avbruten.");
                    return;
                }

                if (!confirm.isEmpty()) {
                    printer.printError("Tryck Enter för att bekräfta eller 0 för att avbryta.");
                    continue;
                }

                if (databaseService.deactivateHorse(horseId)) {
                    System.out.println("Hästen har avregistrerats.");
                } else {
                    printer.printError("Hästen hittades inte eller är redan avregistrerad.");
                }

            } catch (SQLException e) {
                printer.printError("Ett databasfel uppstod: " + e.getMessage());
                return;
            }
        }
    }

    public void updateHorseFromUserInput() {
        printer.printHeader("Uppdatera häst");

        while (true) {
            try {
                Integer horseId = promptHorseId();
                if (horseId == null) return; // Return to main menu if user enters 0

                String[] current = databaseService.getHorseDetails(horseId);
                if (current == null) {
                    printer.printError("Kunde inte hämta hästens uppgifter.");
                    continue;
                }

                // current[0]=name, [1]=age, [2]=bookable, [3]=horse_type, [4]=min_rider_age, [5]=min_rider_length
                System.out.println("\nTryck Enter för att behålla nuvarande värde:");

                String name = validator.enterUpdatedName("Namn", current[0]);
                Integer age = validator.enterUpdatedHorseAge("Ålder", current[1]);
                boolean bookable = validator.enterUpdatedBookable("Bokningsbar på ridskolelektioner", Boolean.parseBoolean(current[2]));

                String horseType = current[3];
                Integer minRiderAge = null;
                Double minRiderLength = null;

                if ("FULLSIZE".equals(horseType)) {
                    minRiderAge = validator.enterUpdatedMinRiderAge("Lägsta tillåtna ryttarålder", current[4]);
                } else if ("PONY".equals(horseType)) {
                    minRiderLength = validator.enterUpdatedLength("Minsta ryttarlängd i meter", current[5]);
                }

                if (databaseService.updateHorse(horseId, name, age, bookable, horseType, minRiderAge, minRiderLength)) {
                    System.out.println("Hästens uppgifter har uppdaterats!");
                } else {
                    printer.printError("Ingen ändring kunde sparas.");
                }

            } catch (SQLException e) {
                printer.printError("Kunde inte uppdatera hästen: " + e.getMessage());
                return;
            }
        }
    }

    public Integer promptHorseId() throws SQLException {
        while (true) {
            String horseName = validator.enterNameOrCancel("Ange hästens namn");
            if (horseName == null) return null; // Return to the main menu if the user enters 0.

            LinkedHashMap<Integer, String> horses =
                    databaseService.findHorsesByName(horseName);

            if (horses.isEmpty()) {
                printer.printError("Ingen häst hittades med namnet \"" + horseName + "\".");
                continue;
            }

            Integer selectedId =
                    validator.selectOptionId(horses, "Välj hästens id");

            if (selectedId == null) return null; // 0 cancels the current workflow.

            return selectedId;
        }
    }

}
