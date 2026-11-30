import java.util.ArrayList;
import java.util.Scanner;
import java.sql.SQLException;
import java.util.LinkedHashMap;

public class ConsoleUI {

    private ArrayList<Horse> horses;
    private BookingHandler bookingHandler;
    private DatabaseService databaseService;
    private Scanner scanner;

    public ConsoleUI(DatabaseService databaseService) {
        this.databaseService = databaseService;
        this.bookingHandler = new BookingHandler();
        this.scanner = new Scanner(System.in);
    }

    // ============================================================
    // START
    // ============================================================

    public void start() throws SQLException {
        horses = databaseService.getAllHorses();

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
        String errorMessage;
        while (true) {
            System.out.print(prompt + " ");
            String input = scanner.nextLine().trim();

            if (type.equals("menu")) {
                try {
                    int value = Integer.parseInt(input);
                    if (value < 0 || value > 6) {
                        printError("Försök med en siffra från menyn!");
                        continue;
                    }
                    return input; //valid input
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

            if (type.equals("age")) {
                try {
                    int age = Integer.parseInt(input);
                    if (age < 0) {
                        printError("Ålder kan inte vara negativ.");
                        continue;
                    }
                    return input;
                } catch (NumberFormatException e) {
                    printError("Åldern är orimligt hög. Ange ett giltigt heltal.");
                    continue;
                }
            }

            try {
                if (type.equals("horsetype")) {
                    int intValue = Integer.parseInt(input);
                    if (intValue >= 1 && intValue <= 3) {
                        return input;
                    }
                    printError("Försök med ett nummer på listan.");
                }
            }
            catch (NumberFormatException e) {
                printError("Försök med ett nummer i listan!");
            }

            try {
                double value = Double.parseDouble(input);
                if (type.equals("length")) {
                    if (value <= 0) {
                        printError("Orimlig längd.");
                        continue;
                    }
                    return input;
                }
            } catch (NumberFormatException e) {
                printError("Längd måste vara ett decimaltal.");
            }
        }
    }

    private int enterPositiveId(String prompt) {
        while (true) {
            System.out.print(prompt + " ");
            String input = scanner.nextLine().trim();

            try {
                int id = Integer.parseInt(input);
                if (id > 0) {
                    return id;
                }
            } catch (NumberFormatException e) {
                // The input is not a valid integer.
            }

            printError("Ange ett heltals-id större än 0.");
        }
    }

    // ============================================================
    // PRINTING
    // ============================================================

    private void printMainMenu() {
        System.out.println("\n=== ADMINISTRERA HÄSTAR ===");
        System.out.println("[1] Lista alla");
        System.out.println("[2] Lista alla bokningskrav");
        System.out.println("[3] Lägg till");
        System.out.println("[4] Ta bort");
        System.out.println("[5] Boka");
        System.out.println("[6] Avboka");
        System.out.println("[0] Avsluta programmet");
    }

    private void printHeader(String title) {
        System.out.println("\n== " + title + " ==");
    }

    private void printHorseTypeMenu() {
        //printHeader("Hästtyp");
        System.out.println("1. Stor häst");
        System.out.println("2. Ponny");
        System.out.println("3. Privat häst");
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

    private void printWrongHorseType(Horse horse) {
        printError(horse.getName() + " är en " + horse.getType() + ". Gör om ditt val!");
    }

    private void printHorseAlreadyBooked(Horse horse) {
        printError(horse.getName() + " är redan bokad!");
    }

    private void printBookingFailed(Horse horse) {
        printError("Bokningen misslyckades.");
        System.out.println(horse.getBookingRequirement());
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

    private boolean askAbort() {
        return askYesNo("Vill du avbryta?");
    }

    // ============================================================
    // HORSE MANAGEMENT
    // ============================================================

    public void listAllHorses() {
        printHeader("Alla hästar");
        for (Horse horse : horses) {
            printHorseDetails(horse);
        }
    }

    public void listAllBookingRequirements() {
        printHeader("Bokningskrav");
        for (Horse horse : horses) {
            printBookingRequirement(horse);
        }
    }

    public void addHorseFromUserInput() {

        while (true) {
            printHeader("Hästinfo");
            String horseName = enterAndValidateInput("Namn:", "name");

            int age = Integer.parseInt(enterAndValidateInput("Ålder:", "age"));
            printHorseTypeMenu();

            int typeChoice = Integer.parseInt(enterAndValidateInput("Välj typ:", "horsetype"));

            Horse horse = null;

            switch (typeChoice) {
                case 1:
                    printHeader("Ryttarinfo");
                    int ageLimitInt = Integer.parseInt(
                            enterAndValidateInput("Lägsta tillåtna ålder:", "age"));
                    horse = new FullSizeHorse(horseName, age, ageLimitInt);
                    break;

                case 2:
                    printHeader("Ryttarinfo");
                    double minRiderLength = Double.parseDouble(
                            enterAndValidateInput("Minsta längd (meter):", "length"));
                    horse = new Pony(horseName, age, minRiderLength);
                    break;

                case 3:
                    printHeader("Ägarinfo");
                    String ownerName = enterAndValidateInput("Ägarens namn:", "name");
                    boolean contactable = askYesNo("Kan ägaren kontaktas?");
                    Person owner = new Person(ownerName, contactable);
                    horse = new PrivateHorse(horseName, age, owner);
                    break;
            }

            if (horse != null) {
                horses.add(horse);
                System.out.println("Hästen har registrerats!");
            } else {
                printError("Registreringen misslyckades.");
            }

            if (askAbort()) return;
        }
    }

    public void deleteHorse() {

        while (true) {
            printHeader("Ta bort häst");
            String horseName = enterAndValidateInput("Namn:", "name");
            Horse found = findHorse(horseName);

            if (found != null) {
                horses.remove(found);
                System.out.println(found.getName() + " har tagits bort.");
            } else {
                printHorseNotFound(horseName);
            }

            if (askAbort()) return;
        }
    }

    // ============================================================
    // BOOKINGS
    // ============================================================
    public void bookLesson() {
        while (true) {
            printHeader("Boka lektion");

            int studentId;
            int horseId;
            int lessonId;

            try {
                String studentName =
                        enterAndValidateInput("Ange elevens namn:", "name");

                LinkedHashMap<Integer, String> students =
                        databaseService.findStudentsByName(studentName);

                if (students.isEmpty()) {
                    printError("Ingen elev hittades med namnet \"" + studentName + "\".");
                    if (askAbort()) return;
                    continue;
                }

                studentId = selectOptionId(students, "Välj elevens id:");

                String horseName =
                        enterAndValidateInput("Ange hästens namn:", "name");

                LinkedHashMap<Integer, String> horses =
                        databaseService.findHorsesByName(horseName);

                if (horses.isEmpty()) {
                    printError("Ingen häst hittades med namnet \"" + horseName + "\".");
                    if (askAbort()) return;
                    continue;
                }

                horseId = selectOptionId(horses, "Välj hästens id:");

                System.out.print("Ange lektionens starttid (yyyy-MM-dd HH:mm): ");
                String startTime = scanner.nextLine().trim();

                Integer foundLessonId =
                        databaseService.findLessonIdByStartTime(startTime);

                if (foundLessonId == null) {
                    printError("Ingen lektion hittades vid " + startTime + ".");
                    if (askAbort()) return;
                    continue;
                }

                lessonId = foundLessonId;

            } catch (SQLException e) {
                printError("Sökningen misslyckades: " + e.getMessage());
                if (askAbort()) return;
                continue;
            }

            try {
                int bookingId = databaseService.createBooking(studentId, horseId, lessonId);
                System.out.println("Bokningen sparades! Boknings-id: " + bookingId);
            } catch (IllegalStateException e) {
                printError("Lektionen har redan varit och kan inte bokas.");
            } catch (java.sql.SQLIntegrityConstraintViolationException e) {
                printError("Eleven eller hästen är redan bokad på den lektionen.");
            } catch (SQLException e) {
                printError("Bokningen kunde inte sparas: " + e.getMessage());
            }

            if (askAbort()) return;
        }
    }

    public void cancelBooking() {
        while (true) {
            printHeader("Avboka lektion");
            System.out.print("Ange bokningens id: ");
            String input = scanner.nextLine().trim();

            int bookingId;
            try {
                bookingId = Integer.parseInt(input);
                if (bookingId <= 0) {
                    printError("Boknings-id måste vara större än 0.");
                    continue;
                }
            } catch (NumberFormatException e) {
                printError("Ange ett giltigt heltals-id.");
                continue;
            }

            try {
                boolean cancelled = databaseService.cancelBooking(bookingId);

                if (cancelled) {
                    System.out.println("Avbokningen lyckades!");
                } else {
                    printError("Ingen aktiv bokning hittades med det id:t.");
                }
            } catch (SQLException e) {
                printError("Bokningen kunde inte avbokas: " + e.getMessage());
            }

            if (askAbort()) return;
        }
    }

    private int selectStudentId(LinkedHashMap<Integer, String> students) {
        students.forEach((id, label) ->
                System.out.println("[" + id + "] " + label));

        if (students.size() == 1) {
            return students.keySet().iterator().next();
        }

        while (true) {
            System.out.print("Välj elevens id: ");
            String input = scanner.nextLine().trim();

            try {
                int selectedId = Integer.parseInt(input);
                if (students.containsKey(selectedId)) {
                    return selectedId;
                }
            } catch (NumberFormatException e) {
                // The input is not a valid student ID.
            }

            printError("Välj ett id från listan.");
        }
    }

    // Behöver jag denna till något
    private int selectOptionId(LinkedHashMap<Integer, String> options, String prompt) {
        if (options.size() == 1) {
            int id = options.keySet().iterator().next();
            System.out.println("Valt: " + options.get(id));
            return id;
        }

        options.forEach((id, label) ->
                System.out.println("[" + id + "] " + label));

        while (true) {
            int selectedId = enterPositiveId(prompt);

            if (options.containsKey(selectedId)) {
                return selectedId;
            }

            printError("Välj ett id från listan.");
        }
    }

    // ============================================================
    // FIND HORSE
    // ============================================================

    public Horse findHorse(String name) {
        for (Horse horse : horses) {
            if (horse.getName().equalsIgnoreCase(name)) return horse;
        }
        return null;
    }
}
