// ConsoleUI.java
import java.util.Scanner;
import java.sql.SQLException;
import java.util.LinkedHashMap;

public class ConsoleUI {

    private DatabaseService databaseService;
    private Scanner scanner;

    public ConsoleUI(DatabaseService databaseService) {
        this.databaseService = databaseService;
        this.scanner = new Scanner(System.in);
    }

    // ============================================================
    // START
    // ============================================================

    public void start() throws SQLException {
        while (true) {
            printMainMenu();
            int menuChoice = Integer.parseInt(enterAndValidateInput("Välj alternativ:", "menu"));

            switch (menuChoice) {
                case 1:
                    listAllHorses();
                    break;

                case 2:
                    listAllBookingRequirements();
                    break;

                case 3:
                    addHorseFromUserInput();
                    break;

                case 4:
                    deleteHorse();
                    break;

                case 5:
                    bookLesson();
                    break;

                case 6:
                    cancelBooking();
                    break;

                case 7:
                    addStudentFromUserInput();
                    break;

                case 8:
                    updateStudentFromUserInput();
                    break;

                case 9:
                    deleteStudentFromUserInput();
                    break;

                case 10:
                    updateHorseFromUserInput();
                    break;

                case 0:
                    System.out.println("Programmet avslutas.");
                    return;

                default:
                    printError("Felaktigt värde!");
            }
        }
    }

    // ============================================================
    // VALIDATION
    // ============================================================

    public String enterAndValidateInput(String prompt, String type) {
        while (true) {
            System.out.print(prompt + " ");
            String input = scanner.nextLine().trim();

            if (type.equals("menu")) {
                try {
                    int value = Integer.parseInt(input);
                    if (value < 0 || value > 10) {
                        printError("Försök med en siffra från menyn!");
                        continue;
                    }
                    return input; // valid input
                } catch (NumberFormatException e) {
                    printError("Försök med en siffra från menyn!");
                    continue;
                }
            }

            if (type.equals("name")) {
                if (input.matches("[A-Za-zÅÄÖåäö ]+") && !input.trim().isEmpty()) {
                    return input;
                }
                printError("Skriv in ett giltigt namn (endast bokstäver och mellanslag).");
                continue;
            }

            if (type.equals("horseAge")) {
                try {
                    int age = Integer.parseInt(input);
                    if (age < 0 || age > 40) {
                        printError("Hästens ålder måste vara mellan 0 och 40 år.");
                        continue;
                    }
                    return input;
                } catch (NumberFormatException e) {
                    printError("Ange ett giltigt heltal för ålder (0–40).");
                    continue;
                }
            }

            if (type.equals("riderAge")) {
                try {
                    int age = Integer.parseInt(input);
                    if (age < 4 || age > 110) {
                        printError("Ryttarens ålder måste vara mellan 4 och 110 år.");
                        continue;
                    }
                    return input;
                } catch (NumberFormatException e) {
                    printError("Ange ett giltigt heltal för ålder (4–110).");
                    continue;
                }
            }

            if (type.equals("horsetype")) {
                try {
                    int intValue = Integer.parseInt(input);
                    if (intValue >= 1 && intValue <= 3) {
                        return input;
                    }
                    printError("Försök med ett nummer på listan.");
                    continue;
                } catch (NumberFormatException e) {
                    printError("Försök med ett nummer i listan!");
                    continue;
                }
            }

            if (type.equals("length")) {
                try {
                    double value = Double.parseDouble(input);
                    if (value <= 0) {
                        printError("Orimlig längd.");
                        continue;
                    }
                    return input;
                } catch (NumberFormatException e) {
                    printError("Längd måste vara ett decimaltal.");
                    continue;
                }
            }
        }
    }

    private String enterNameOrCancel(String prompt) {
        while (true) {
            System.out.print(prompt + " (0 för att avbryta): ");
            String input = scanner.nextLine().trim();

            if (input.isEmpty()) {
                continue; // Ignore empty input
            }

            if (input.equals("0")) {
                return null; // Signalera avbrott
            }

            if (input.matches("[A-Za-zÅÄÖåäö ]+")) {
                return input;
            }

            printError("Skriv in ett giltigt namn (endast bokstäver och mellanslag) eller 0 för att avbryta.");
        }
    }

    // Reads optional text input; returns null if left blank.
    private String enterOptionalText(String prompt) {
        System.out.print(prompt + " ");
        String input = scanner.nextLine().trim();
        return input.isEmpty() ? null : input;
    }

    // Reads optional rider length in meters; returns null if left blank.
    private Double enterOptionalLength(String prompt) {
        while (true) {
            System.out.print(prompt + " ");
            String input = scanner.nextLine().trim().replace(',', '.');

            if (input.isEmpty()) {
                return null;
            }

            try {
                double value = Double.parseDouble(input);
                if (value > 0 && value < 3.0) {
                    return value;
                }
                printError("Orimlig längd. Ange i meter (t.ex. 1.65).");
            } catch (NumberFormatException e) {
                printError("Längd måste vara ett decimaltal.");
            }
        }
    }

    // Reads optional rider age; returns null if left blank.
    private Integer enterOptionalAge(String prompt) {
        while (true) {
            System.out.print(prompt + " ");
            String input = scanner.nextLine().trim();

            if (input.isEmpty()) {
                return null;
            }

            try {
                int age = Integer.parseInt(input);
                if (age >= 0 && age <= 120) {
                    return age;
                }
                printError("Ålder måste vara mellan 0 och 120.");
            } catch (NumberFormatException e) {
                printError("Ålder måste vara ett giltigt heltal.");
            }
        }
    }
    // Keeps current name if input is blank; otherwise validates the new name.
    private String enterUpdatedName(String label, String currentValue) {
        while (true) {
            System.out.print(label + " [" + currentValue + "]: ");
            String input = scanner.nextLine().trim();

            if (input.isEmpty()) {
                return currentValue;
            }
            if (input.matches("[A-Za-zÅÄÖåäö ]+")) {
                return input;
            }
            printError("Skriv in ett giltigt namn (endast bokstäver och mellanslag).");
        }
    }

    // Keeps current optional text if input is blank; returns null if "-" is entered to clear it.
    private String enterUpdatedText(String label, String currentValue) {
        String display = (currentValue == null || currentValue.isEmpty()) ? "saknas" : currentValue;
        System.out.print(label + " [" + display + "] (skriv '-' för att rensa): ");
        String input = scanner.nextLine().trim();

        if (input.isEmpty()) {
            return (currentValue == null || currentValue.isEmpty()) ? null : currentValue;
        }
        if (input.equals("-")) {
            return null;
        }
        return input;
    }

    // Keeps current rider length if input is blank; otherwise validates the new decimal value.
    private Double enterUpdatedLength(String label, String currentValue) {
        String display = currentValue.isEmpty() ? "saknas" : currentValue + " m";
        while (true) {
            System.out.print(label + " [" + display + "]: ");
            String input = scanner.nextLine().trim().replace(',', '.');

            if (input.isEmpty()) {
                return currentValue.isEmpty() ? null : Double.parseDouble(currentValue);
            }
            try {
                double value = Double.parseDouble(input);
                if (value > 0 && value < 3.0) {
                    return value;
                }
                printError("Orimlig längd. Ange i meter (t.ex. 1.65).");
            } catch (NumberFormatException e) {
                printError("Längd måste vara ett decimaltal.");
            }
        }
    }

    // Keeps current rider age if input is blank; otherwise validates the new integer value.
    private Integer enterUpdatedAge(String label, String currentValue) {
        String display = currentValue.isEmpty() ? "saknas" : currentValue + " år";
        while (true) {
            System.out.print(label + " [" + display + "]: ");
            String input = scanner.nextLine().trim();

            if (input.isEmpty()) {
                return currentValue.isEmpty() ? null : Integer.parseInt(currentValue);
            }
            try {
                int age = Integer.parseInt(input);
                if (age >= 0 && age <= 120) {
                    return age;
                }
                printError("Ålder måste vara mellan 0 och 120.");
            } catch (NumberFormatException e) {
                printError("Ålder måste vara ett giltigt heltal.");
            }
        }
    }

    // Validates horse type selection (1 = Full-size horse, 2 = Pony).
    private int enterHorseTypeChoice() {
        while (true) {
            System.out.print("Välj typ (1 eller 2): ");
            String input = scanner.nextLine().trim();

            if (input.equals("1") || input.equals("2")) {
                return Integer.parseInt(input);
            }
            printError("Välj 1 (Stor häst) eller 2 (Ponny).");
        }
    }

    // Reads required rider length in meters (accepts both comma and dot).
    private double enterRequiredLength(String prompt) {
        while (true) {
            System.out.print(prompt + " ");
            String input = scanner.nextLine().trim().replace(',', '.');

            try {
                double value = Double.parseDouble(input);
                if (value > 0 && value < 3.0) {
                    return value;
                }
                printError("Orimlig längd. Ange i meter (t.ex. 1.35).");
            } catch (NumberFormatException e) {
                printError("Längd måste vara ett decimaltal.");
            }
        }
    }

    // Keeps current horse age if input is blank; otherwise validates the new integer value (0-40).
    private Integer enterUpdatedHorseAge(String label, String currentValue) {
        String display = currentValue.isEmpty() ? "saknas" : currentValue + " år";
        while (true) {
            System.out.print(label + " [" + display + "]: ");
            String input = scanner.nextLine().trim();

            if (input.isEmpty()) {
                return currentValue.isEmpty() ? null : Integer.parseInt(currentValue);
            }
            try {
                int age = Integer.parseInt(input);
                if (age >= 0 && age <= 40) {
                    return age;
                }
                printError("Hästens ålder måste vara mellan 0 och 40 år.");
            } catch (NumberFormatException e) {
                printError("Ange ett giltigt heltal för ålder (0–40).");
            }
        }
    }

    // Keeps current minimum rider age if input is blank; otherwise validates the new integer value (4-110).
    private Integer enterUpdatedMinRiderAge(String label, String currentValue) {
        String display = currentValue.isEmpty() ? "saknas" : currentValue + " år";
        while (true) {
            System.out.print(label + " [" + display + "]: ");
            String input = scanner.nextLine().trim();

            if (input.isEmpty()) {
                return currentValue.isEmpty() ? null : Integer.parseInt(currentValue);
            }
            try {
                int age = Integer.parseInt(input);
                if (age >= 4 && age <= 110) {
                    return age;
                }
                printError("Ryttarens ålder måste vara mellan 4 och 110 år.");
            } catch (NumberFormatException e) {
                printError("Ange ett giltigt heltal för ålder (4–110).");
            }
        }
    }

    // Keeps current bookable status if input is blank; otherwise accepts "ja" or "nej".
    private boolean enterUpdatedBookable(String label, boolean currentValue) {
        String display = currentValue ? "ja" : "nej";
        while (true) {
            System.out.print(label + " [" + display + "] (ja/nej): ");
            String input = scanner.nextLine().trim().toLowerCase();

            if (input.isEmpty()) {
                return currentValue;
            }
            if (input.equals("ja")) return true;
            if (input.equals("nej")) return false;

            printError("Skriv 'ja' eller 'nej', eller tryck Enter för att behålla nuvarande värde.");
        }
    }


    // ============================================================
    // PRINTING
    // ============================================================

    private void printMainMenu() {
        System.out.println("\n=== RIDSÄLLSKAPET BETTETS BOKNINGSSYSTEM ===");
        System.out.println("[1] Lista alla");
        System.out.println("[2] Lista alla bokningskrav");
        System.out.println("[3] Lägg till");
        System.out.println("[4] Ta bort");
        System.out.println("[5] Boka");
        System.out.println("[6] Avboka");
        System.out.println("[7] Lägg till elev");
        System.out.println("[8] Uppdatera elev");
        System.out.println("[9] Ta bort elev");
        System.out.println("[10] Uppdatera häst");
        System.out.println("[0] Avsluta programmet");
    }

    private void printHeader(String title) {
        System.out.println("\n== " + title + " ==");
    }

    private void printHorseTypeMenu() {
        System.out.println("1. Stor häst");
        System.out.println("2. Ponny");
    }


    private void printHorseDetails(Horse horse) {
        System.out.println(horse.getDetails());
    }

    private void printBookingRequirement(Horse horse) {
        System.out.println(horse.getBookingRequirement());
    }

    // ============================================================
    // ERROR PRINTING
    // ============================================================

    private void printError(String message) {
        System.out.println("Fel: " + message);
    }

    private void printHorseNotFound(String name) {
        printError("Det finns ingen häst med namnet " + name + " i systemet!");
    }

    // ============================================================
    // YES/NO
    // ============================================================

    private boolean askYesNo(String question) {
        while (true) {
            System.out.print(question + " (ja/nej): ");
            String input = scanner.nextLine().trim().toLowerCase();

            if (input.equals("ja")) return true;
            if (input.equals("nej")) return false;

            System.out.println("Skriv 'ja' eller 'nej'.");
        }
    }

    // ============================================================
    // HORSE MANAGEMENT
    // ============================================================


    public void listAllHorses() {
        printHeader("Alla hästar");
        int pageSize = 10;
        int page = 0;

        try {
            while (true) { // Outer loop (fetches new page from database)
                int offset = page * pageSize;
                LinkedHashMap<Integer, String> fetched =
                        databaseService.findHorsesPaginated(pageSize + 1, offset);

                if (fetched.isEmpty()) {
                    printError("Det finns inga hästar registrerade.");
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
                    String input = scanner.nextLine().trim();

                    if (input.equals("0")) {
                        return; // Ends method
                    }
                    if (input.equalsIgnoreCase("n")) {
                        if (hasNextPage) {
                            page++;
                            break; // Breaks inner loop. Returns to outer loop and loads next page
                        }
                        printError("Du är redan på sista sidan.");
                        continue; // Remains in inner loop.
                    }
                    if (input.equalsIgnoreCase("f")) {
                        if (page > 0) {
                            page--;
                            break; // Breaks inner loop. Returns to outer loop and loads previous page.
                        }
                        printError("Du är redan på första sidan.");
                        continue; // Stays in inner loop
                    }

                    printError("Välj ett giltigt alternativ.");
                } // Inner loop ends
            } // Outer loop ends.

        } catch (SQLException e) {
            printError("Kunde inte hämta hästar: " + e.getMessage());
        }
    }

    public void addHorseFromUserInput() {
        printHeader("Lägg till häst");

        while (true) {
            String horseName = enterNameOrCancel("Ange hästens namn");
            if (horseName == null) return; // Return to main menu if user enters 0

            int age = Integer.parseInt(enterAndValidateInput("Ålder:", "horseAge"));
            boolean bookable = askYesNo("Kan hästen bokas på ridskolelektioner?");

            printHorseTypeMenu();
            int typeChoice = enterHorseTypeChoice();

            try {
                int horseId;
                if (typeChoice == 1) {
                    int minRiderAge = Integer.parseInt(
                            enterAndValidateInput("Lägsta tillåtna ryttarålder:", "riderAge"));
                    horseId = databaseService.addFullSizeHorse(horseName, age, bookable, minRiderAge);
                } else {
                    double minRiderLength = enterRequiredLength("Minsta ryttarlängd i meter (t.ex. 1.35):");
                    horseId = databaseService.addPony(horseName, age, bookable, minRiderLength);
                }

                System.out.println("Hästen har registrerats i databasen! Häst-id: " + horseId);

            } catch (SQLException e) {
                printError("Hästen kunde inte sparas: " + e.getMessage());
            }
        }
    }

    public void deleteHorse() {
        printHeader("Ta bort häst");

        while (true) {
            try {
                Integer horseId = promptHorseId();
                if (horseId == null) return; // Return to main menu if input is 0

                System.out.print("Tryck Enter för att ta bort hästen (0 för att avbryta): ");
                String confirm = scanner.nextLine().trim();
                if (confirm.equals("0")) {
                    System.out.println("Borttagning avbruten.");
                    continue;
                }

                if (databaseService.deleteHorse(horseId)) {
                    System.out.println("Hästen har tagits bort!");
                } else {
                    printError("Kunde inte ta bort hästen.");
                }

            } catch (java.sql.SQLIntegrityConstraintViolationException e) {
                printError("Hästen kan inte tas bort eftersom det finns bokningar kopplade till hästen.");
            } catch (SQLException e) {
                printError("Ett databasfel uppstod: " + e.getMessage());
                return;
            }
        }
    }

    public void updateHorseFromUserInput() {
        printHeader("Uppdatera häst");

        while (true) {
            try {
                Integer horseId = promptHorseId();
                if (horseId == null) return; // Return to main menu if user enters 0

                String[] current = databaseService.getHorseDetails(horseId);
                if (current == null) {
                    printError("Kunde inte hämta hästens uppgifter.");
                    continue;
                }

                // current[0]=name, [1]=age, [2]=bookable, [3]=horse_type, [4]=min_rider_age, [5]=min_rider_length
                System.out.println("\nTryck Enter för att behålla nuvarande värde:");

                String name = enterUpdatedName("Namn", current[0]);
                Integer age = enterUpdatedHorseAge("Ålder", current[1]);
                boolean bookable = enterUpdatedBookable("Bokningsbar på ridskolelektioner", Boolean.parseBoolean(current[2]));

                String horseType = current[3];
                Integer minRiderAge = null;
                Double minRiderLength = null;

                if ("FULLSIZE".equals(horseType)) {
                    minRiderAge = enterUpdatedMinRiderAge("Lägsta tillåtna ryttarålder", current[4]);
                } else if ("PONY".equals(horseType)) {
                    minRiderLength = enterUpdatedLength("Minsta ryttarlängd i meter", current[5]);
                }

                if (databaseService.updateHorse(horseId, name, age, bookable, horseType, minRiderAge, minRiderLength)) {
                    System.out.println("Hästens uppgifter har uppdaterats!");
                } else {
                    printError("Ingen ändring kunde sparas.");
                }

            } catch (SQLException e) {
                printError("Kunde inte uppdatera hästen: " + e.getMessage());
                return;
            }
        }
    }

    // ============================================================
    // STUDENT MANAGEMENT
    // ============================================================

    public void addStudentFromUserInput() {
        printHeader("Lägg till elev");

        while (true) {
            String name = enterNameOrCancel("Ange elevens namn");
            if (name == null) return; // Return to main menu if user enters 0

            String email = enterOptionalText("Ange e-post (valfritt, Enter för att hoppa över):");
            String phone = enterOptionalText("Ange telefonnummer (valfritt, Enter för att hoppa över):");
            Double riderLength = enterOptionalLength("Ange ryttarens längd i meter, t.ex. 1.65 (Enter för att hoppa över):");
            Integer riderAge = enterOptionalAge("Ange ryttarens ålder (Enter för att hoppa över):");

            try {
                int studentId = databaseService.addStudent(name, email, phone, riderLength, riderAge);
                System.out.println("Eleven sparades! Elev-id: " + studentId);
            } catch (java.sql.SQLIntegrityConstraintViolationException e) {
                printError("E-postadressen används redan av en annan person.");
            } catch (SQLException e) {
                printError("Eleven kunde inte sparas: " + e.getMessage());
            }
        }
    }

    public void updateStudentFromUserInput() {
        printHeader("Uppdatera elev");

        while (true) {
            try {
                Integer studentId = promptStudentId();
                if (studentId == null) return; // Return to main menu if user enters 0

                String[] current = databaseService.getStudentDetails(studentId);
                if (current == null) {
                    printError("Kunde inte hämta elevens uppgifter.");
                    continue;
                }

                // current[0]=name, [1]=email, [2]=phone, [3]=rider_length, [4]=rider_age
                System.out.println("\nTryck Enter för att behålla nuvarande värde:");

                String name = enterUpdatedName("Namn", current[0]);
                String email = enterUpdatedText("E-post", current[1]);
                String phone = enterUpdatedText("Telefon", current[2]);
                Double riderLength = enterUpdatedLength("Ryttarens längd i meter", current[3]);
                Integer riderAge = enterUpdatedAge("Ryttarens ålder", current[4]);

                if (databaseService.updateStudent(studentId, name, email, phone, riderLength, riderAge)) {
                    System.out.println("Elevens uppgifter har uppdaterats!");
                } else {
                    printError("Ingen ändring kunde sparas.");
                }

            } catch (java.sql.SQLIntegrityConstraintViolationException e) {
                printError("E-postadressen används redan av en annan person.");
            } catch (SQLException e) {
                printError("Kunde inte uppdatera eleven: " + e.getMessage());
                return;
            }
        }
    }

    public void deleteStudentFromUserInput() {
        printHeader("Ta bort elev");

        while (true) {
            try {
                Integer studentId = promptStudentId();
                if (studentId == null) return; // Return to main menu if user enters 0

                String[] current = databaseService.getStudentDetails(studentId);
                if (current == null) {
                    printError("Kunde inte hämta elevens uppgifter.");
                    continue;
                }

                System.out.print("Tryck Enter för att ta bort " + current[0] + " (0 för att avbryta): ");
                String confirm = scanner.nextLine().trim();
                if (confirm.equals("0")) {
                    System.out.println("Borttagning avbruten.");
                    continue;
                }

                if (databaseService.deleteStudent(studentId)) {
                    System.out.println("Eleven " + current[0] + " har tagits bort!");
                } else {
                    printError("Kunde inte ta bort eleven.");
                }

            } catch (java.sql.SQLIntegrityConstraintViolationException e) {
                printError("Eleven kan inte tas bort eftersom det finns bokningar kopplade till eleven.");
            } catch (SQLException e) {
                printError("Ett databasfel uppstod: " + e.getMessage());
                return;
            }
        }
    }

    // ============================================================
    // BOOKINGS
    // ============================================================
    public void bookLesson() {
        printHeader("Boka lektion"); // Visas en gång när man går in i bokningsläget

        while (true) {
            Integer studentId;
            Integer horseId;
            Integer lessonId;

            try {
                studentId = promptStudentId();
                if (studentId == null) return; // Cancel booking if user enters 0

                // Loop horse selection until a compatible horse is chosen or the user cancels
                while (true) {
                    horseId = promptHorseId();
                    if (horseId == null) {
                        break;
                    }

                    try {
                        databaseService.validateStudentAndHorse(studentId, horseId);
                        break; // Student and horse are compatible; proceed to lesson selection
                    } catch (IllegalStateException e) {
                        printError(e.getMessage() + " Välj en annan häst.");
                    }
                }

                if (horseId == null) continue; // Go back to promptStudentId() instead of promptLessonId()

                lessonId = promptLessonId();
                if (lessonId == null) return;  // Cancel booking if user enters 0

            } catch (SQLException e) {
                printError("Sökningen misslyckades: " + e.getMessage());
                return;
            }

            try {
                int bookingId = databaseService.createBooking(studentId, horseId, lessonId);
                System.out.println("Bokningen sparades! Boknings-id: " + bookingId);
            } catch (IllegalStateException e) {
                printError(e.getMessage());
            } catch (java.sql.SQLIntegrityConstraintViolationException e) {
                printError("Eleven eller hästen är redan bokad på den lektionen.");
            } catch (SQLException e) {
                printError("Bokningen kunde inte sparas: " + e.getMessage());
            }
        }
    }


    public void cancelBooking() {
        printHeader("Avboka lektion");

        while (true) {
            try {
                // Fetch all upcoming active bookings from the database.
                LinkedHashMap<Integer, String> activeBookings = databaseService.findActiveBookings();

                if (activeBookings.isEmpty()) {
                    printError("Det finns inga aktiva bokningar att avboka.");
                    return;
                }

                System.out.println("\nAktiva bokningar:");
                // Display active bookings so the user does not have to remember booking IDs.
                activeBookings.forEach((id, label) ->
                        System.out.println("[" + id + "] " + label));

                System.out.println("Välj bokningens id (0 för att avbryta):");
                String input = scanner.nextLine().trim();

                if (input.isEmpty()) continue; // Ignore accidental empty Enter presses
                if (input.equals("0")) return; // Return to main menu if user enters 0

                int bookingId;
                try {
                    bookingId = Integer.parseInt(input);
                } catch (NumberFormatException e) {
                    printError("Välj ett giltigt boknings-id från listan.");
                    continue;
                }

                // Ensure the chosen ID belongs to the displayed list of active bookings.
                if (!activeBookings.containsKey(bookingId)) {
                    printError("Välj ett boknings-id från listan.");
                    continue;
                }

                // Mark the booking as CANCELLED in the database.
                if (databaseService.cancelBooking(bookingId)) {
                    System.out.println("Avbokningen lyckades: " + activeBookings.get(bookingId));
                } else {
                    printError("Ingen aktiv bokning hittades med det id:t.");
                }

            } catch (SQLException e) {
                printError("Bokningen kunde inte avbokas: " + e.getMessage());
                return;
            }
        }
    }

    public void listAllBookingRequirements() {
        printHeader("Bokningskrav");
        try {
            for (Horse horse : databaseService.getAllHorses()) {
                printBookingRequirement(horse);
            }
        } catch (SQLException e) {
            printError("Kunde inte hämta bokningskrav: " + e.getMessage());
        }
    }

    private Integer promptStudentId() throws SQLException {
        while (true) {
            String studentName = enterNameOrCancel("Ange elevens namn");
            if (studentName == null) return null;

            LinkedHashMap<Integer, String> students =
                    databaseService.findStudentsByName(studentName);

            if (students.isEmpty()) {
                printError("Ingen elev hittades med namnet \"" + studentName + "\".");
                continue; // Ask for student name again.
            }

            return selectOptionId(students, "Välj elevens id:");
        }
    }

    private Integer promptHorseId() throws SQLException {
        while (true) {
            String horseName = enterNameOrCancel("Ange hästens namn");
            if (horseName == null) return null;

            LinkedHashMap<Integer, String> horses =
                    databaseService.findHorsesByName(horseName);

            if (horses.isEmpty()) {
                printError("Ingen häst hittades med namnet \"" + horseName + "\".");
                continue; // Ask for horse name again.
            }

            return selectOptionId(horses, "Välj hästens id");
        }
    }

    private Integer promptLessonId() throws SQLException {
        int pageSize = 10;
        int page = 0;

        while (true) {  // Outer loop (fetches new page from database)
            int offset = page * pageSize;
            LinkedHashMap<Integer, String> fetched =
                    databaseService.findUpcomingLessons(pageSize + 1, offset);

            if (fetched.isEmpty()) {
                    printError("Det finns inga kommande lektioner att boka.");
                    return null;
            }

                boolean hasNextPage = fetched.size() > pageSize;

                LinkedHashMap<Integer, String> lessons = new LinkedHashMap<>();
                for (var entry : fetched.entrySet()) {
                    if (lessons.size() == pageSize) break;
                    lessons.put(entry.getKey(), entry.getValue());
                }

                System.out.println("\nKommande lektioner (sida " + (page + 1) + "):");
                lessons.forEach((id, label) ->
                        System.out.println("[" + id + "] " + label));

                while (true) { // Inner loop reads users input for current page)
                    String navHint = (hasNextPage ? "N = nästa sida, " : "")
                            + (page > 0 ? "F = föregående, " : "")
                            + "0 = avbryt";
                    System.out.print("Välj lektionens id (" + navHint + "): ");
                    String input = scanner.nextLine().trim();

                    if (input.equals("0")) {
                        return null; // Avslutar hela metoden
                    }
                    if (input.equalsIgnoreCase("n")) {
                        if (hasNextPage) {
                            page++;
                            break; // Breaks inner loop. Returns to outer loop and loads next page
                        }
                        printError("Du är redan på sista sidan.");
                        continue; // Remains in inner loop.
                    }
                    if (input.equalsIgnoreCase("f")) {
                        if (page > 0) {
                            page--;
                            break; // Bryter INRE loopen -> går upp till YTTRE loopen och laddar föregående sida
                        }
                        printError("Du är redan på första sidan.");
                        continue; // Stannar i INRE loopen
                    }

                    try {
                        int selectedId = Integer.parseInt(input);
                        if (lessons.containsKey(selectedId)) {
                            return selectedId; // Hittad! Avslutar hela metoden och returnerar ID:t
                        }
                    } catch (NumberFormatException e) {
                    }

                    printError("Välj ett giltigt id från listan.");
                } // Inner loop ends

            }// Outer loop ends.
    }

   private Integer selectOptionId(LinkedHashMap<Integer, String> options, String prompt) {
        if (options.size() == 1) {
            int id = options.keySet().iterator().next();
            System.out.println("Valt: " + options.get(id));
            return id;
        }

        options.forEach((id, label) ->
                System.out.println("[" + id + "] " + label));

        while (true) {
            System.out.println(prompt + " (0 för att avbryta): ");
            String input = scanner.nextLine().trim();
            if (input.equals("0")) {
                return null;
            }
            try{
                int selectedId = Integer.parseInt(input);
                if (options.containsKey(selectedId)) {
                    return selectedId;
                }
        } catch (NumberFormatException e) { }

        printError("Välj ett id från listan. (0 för att avbryta)");
        }
    }
}
