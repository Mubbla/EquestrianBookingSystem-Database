// BookingConsoleHandler.java
package console;
import database.BookingDatabaseService;
import database.HorseDatabaseService;
import model.Horse;

import java.sql.SQLException;
import java.util.LinkedHashMap;

public class BookingConsoleHandler {

    private BookingDatabaseService bookingDatabaseService;
    private InputValidator validator;
    private StudentConsoleHandler studentHandler;
    private HorseConsoleHandler horseHandler;
    private ConsolePrinter printer;

    public BookingConsoleHandler(
            BookingDatabaseService bookingDatabaseService,
            InputValidator validator,
            StudentConsoleHandler studentHandler,
            HorseConsoleHandler horseHandler,
            ConsolePrinter printer) {

        this.bookingDatabaseService = bookingDatabaseService;
        this.validator = validator;
        this.studentHandler = studentHandler;
        this.horseHandler = horseHandler;
        this.printer = printer;
    }

    public void bookLesson() {
        printer.printHeader("Boka lektion"); // Visas en gång när man går in i bokningsläget

        while (true) {
            Integer studentId;
            Integer horseId;
            Integer lessonId;

            try {
                studentId = studentHandler.promptStudentId();
                if (studentId == null) return; // Cancel booking if user enters 0

                // Loop horse selection until a compatible horse is chosen or the user cancels
                while (true) {
                    horseId = horseHandler.promptHorseId();
                    if (horseId == null) {
                        break;
                    }

                    try {
                        bookingDatabaseService.validateStudentAndHorse(studentId, horseId);
                        break; // Student and horse are compatible; proceed to lesson selection
                    } catch (IllegalStateException e) {
                        printer.printError(e.getMessage() + " Välj en annan häst.");
                    }
                }

                if (horseId == null) continue; // Go back to promptStudentId() instead of promptLessonId()

                lessonId = promptLessonId();
                if (lessonId == null) return;  // Cancel booking if user enters 0

            } catch (SQLException e) {
                printer.printError("Sökningen misslyckades: " + e.getMessage());
                return;
            }

            try {
                int bookingId = bookingDatabaseService.createBooking(studentId, horseId, lessonId);
                System.out.println("Bokningen sparades! Boknings-id: " + bookingId);
            } catch (IllegalStateException e) {
                printer.printError(e.getMessage());
            } catch (java.sql.SQLIntegrityConstraintViolationException e) {
                printer.printError("Eleven eller hästen är redan bokad på den lektionen.");
            } catch (SQLException e) {
                printer.printError("Bokningen kunde inte sparas: " + e.getMessage());
            }
        }
    }


    public void cancelBooking() {
        printer.printHeader("Avboka lektion");

        while (true) {
            try {
                // Fetch all upcoming active bookings from the database.
                LinkedHashMap<Integer, String> activeBookings = bookingDatabaseService.findActiveBookings();

                if (activeBookings.isEmpty()) {
                    printer.printError("Det finns inga aktiva bokningar att avboka.");
                    return;
                }

                System.out.println("\nAktiva bokningar:");
                // Display active bookings so the user does not have to remember booking IDs.
                activeBookings.forEach((id, label) ->
                        System.out.println("[" + id + "] " + label));

                System.out.println("Välj bokningens id (0 för att avbryta):");
                String input = validator.readLine();

                if (input.isEmpty()) continue; // Ignore accidental empty Enter presses
                if (input.equals("0")) return; // Return to main menu if user enters 0

                int bookingId;
                try {
                    bookingId = Integer.parseInt(input);
                } catch (NumberFormatException e) {
                    printer.printError("Välj ett giltigt boknings-id från listan.");
                    continue;
                }

                // Ensure the chosen ID belongs to the displayed list of active bookings.
                if (!activeBookings.containsKey(bookingId)) {
                    printer.printError("Välj ett boknings-id från listan.");
                    continue;
                }

                // Mark the booking as CANCELLED in the database.
                if (bookingDatabaseService.cancelBooking(bookingId)) {
                    System.out.println("Avbokningen lyckades: " + activeBookings.get(bookingId));
                } else {
                    printer.printError("Ingen aktiv bokning hittades med det id:t.");
                }

            } catch (SQLException e) {
                printer. printError("Bokningen kunde inte avbokas: " + e.getMessage());
                return;
            }
        }
    }

    /*public void listAllBookingRequirements() {
        printer.printHeader("Bokningskrav");
        try {
            for (Horse horse : horseDatabaseService.getAllHorses()) {
                printer.printBookingRequirement(horse);
            }
        } catch (SQLException e) {
            printer.printError("Kunde inte hämta bokningskrav: " + e.getMessage());
        }
    }*/

    public Integer promptLessonId() throws SQLException {
        int pageSize = 10;
        int page = 0;

        while (true) {  // Outer loop (fetches new page from database)
            int offset = page * pageSize;
            LinkedHashMap<Integer, String> fetched =
                    bookingDatabaseService.findUpcomingLessons(pageSize + 1, offset);

            if (fetched.isEmpty()) {
                printer.printError("Det finns inga kommande lektioner att boka.");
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
                String input = validator.readLine();

                if (input.equals("0")) {
                    return null; // Avslutar hela metoden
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
                        break; // Bryter INRE loopen -> går upp till YTTRE loopen och laddar föregående sida
                    }
                    printer.printError("Du är redan på första sidan.");
                    continue; // Stannar i INRE loopen
                }

                try {
                    int selectedId = Integer.parseInt(input);
                    if (lessons.containsKey(selectedId)) {
                        return selectedId; // Hittad! Avslutar hela metoden och returnerar ID:t
                    }
                } catch (NumberFormatException e) {
                }

                printer.printError("Välj ett giltigt id från listan.");
            } // Inner loop ends

        }// Outer loop ends.
    }

}


