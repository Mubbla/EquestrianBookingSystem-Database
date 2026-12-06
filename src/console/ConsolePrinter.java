package console;

import model.Horse;

// ConsolePrinter.java
public class ConsolePrinter {

    public void printMainMenu() {
        System.out.println("\n=== RIDSÄLLSKAPET BETTETS BOKNINGSSYSTEM ===");
        System.out.println("[1] Lista alla hästar");
        System.out.println("[2] Registrera häst");
        System.out.println("[3] Uppdatera häst");
        System.out.println("[4] Avregistrera häst");
        System.out.println("[5] Registrera elev");
        System.out.println("[6] Uppdatera elev");
        System.out.println("[7] Avregistrera elev");
        System.out.println("[8] Boka lektion");
        System.out.println("[9] Avboka lektion");
        System.out.println("[0] Avsluta programmet");
    }

    public void printHeader(String title) {
        System.out.println("\n== " + title + " ==");
    }

    public void printHorseTypeMenu() {
        System.out.println("1. Stor häst");
        System.out.println("2. Ponny");
    }

    public void printHorseDetails(Horse horse) {
        System.out.println(horse.getDetails());
    }

    public void printBookingRequirement(Horse horse) {
        System.out.println(horse.getBookingRequirement());
    }

    public void printError(String message) {
        System.out.println("Fel: " + message);
    }

    public void printHorseNotFound(String name) {
        printError("Det finns ingen häst med namnet " + name + " i systemet!");
    }
}
