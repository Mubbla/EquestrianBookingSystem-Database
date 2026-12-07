package console;

import java.util.LinkedHashMap;
import java.util.Scanner;

public class InputValidator {

    private Scanner scanner;
    private ConsolePrinter printer;

    public InputValidator(Scanner scanner, ConsolePrinter printer) {
        this.scanner = scanner;
        this.printer = printer;
    }

    public String readLine() {
        return scanner.nextLine().trim();
    }

    public String enterAndValidateInput(String prompt, String type) {
        while (true) {
            System.out.print(prompt + " ");
            String input = scanner.nextLine().trim();

            if (type.equals("menu")) {
                try {
                    int value = Integer.parseInt(input);
                    if (value < 0 || value > 9) {
                        printer.printError("Försök med en siffra från menyn!");
                        continue;
                    }
                    return input; // valid input
                } catch (NumberFormatException e) {
                    printer.printError("Försök med en siffra från menyn!");
                    continue;
                }
            }

            if (type.equals("name")) {
                if (input.matches("[A-Za-zÅÄÖåäö ]+") && !input.trim().isEmpty()) {
                    return input;
                }
                printer.printError("Skriv in ett giltigt namn (endast bokstäver och mellanslag).");
                continue;
            }

            if (type.equals("horseAge")) {
                try {
                    int age = Integer.parseInt(input);
                    if (age < 0 || age > 40) {
                        printer.printError("Hästens ålder måste vara mellan 0 och 40 år.");
                        continue;
                    }
                    return input;
                } catch (NumberFormatException e) {
                    printer.printError("Ange ett giltigt heltal för ålder (0–40).");
                    continue;
                }
            }

            if (type.equals("riderAge")) {
                try {
                    int age = Integer.parseInt(input);
                    if (age < 4 || age > 110) {
                        printer.printError("Ryttarens ålder måste vara mellan 4 och 110 år.");
                        continue;
                    }
                    return input;
                } catch (NumberFormatException e) {
                    printer.printError("Ange ett giltigt heltal för ålder (4–110).");
                    continue;
                }
            }

            if (type.equals("horsetype")) {
                try {
                    int intValue = Integer.parseInt(input);
                    if (intValue >= 1 && intValue <= 3) {
                        return input;
                    }
                    printer.printError("Försök med ett nummer på listan.");
                    continue;
                } catch (NumberFormatException e) {
                    printer.printError("Försök med ett nummer i listan!");
                    continue;
                }
            }

            if (type.equals("length")) {
                try {
                    double value = Double.parseDouble(input);
                    if (value <= 0) {
                        printer.printError("Orimlig längd.");
                        continue;
                    }
                    return input;
                } catch (NumberFormatException e) {
                    printer.printError("Längd måste vara ett decimaltal.");
                    continue;
                }
            }
        }
    }

    public String enterNameOrCancel(String prompt) {
        while (true) {
            System.out.print(prompt + " (0 för att avbryta): ");
            String input = scanner.nextLine().trim();

            if (input.isEmpty()) {
                continue;
            }

            // At the first prompt, use 0 to cancel.
            if (input.equals("0")) {
                return null;
            }

            if (input.matches("[A-Za-zÅÄÖåäö ]+")) {
                return input;
            }

            printer.printError(
                    "Skriv in ett giltigt namn, B eller 0 för att avbryta."
            );
        }
    }

    public Integer selectOptionId(
            LinkedHashMap<Integer, String> options,
            String prompt) {

        if (options.size() == 1) {
            int id = options.keySet().iterator().next();
            System.out.println("Valt: " + options.get(id));
            return id;
        }

        options.forEach((id, label) ->
                System.out.println("[" + id + "] " + label));

        while (true) {
            System.out.print(prompt + " (0 för att avbryta): ");
            String input = scanner.nextLine().trim();

            if (input.equals("0")) {
                return null;
            }

            try {
                int selectedId = Integer.parseInt(input);
                if (options.containsKey(selectedId)) {
                    return selectedId;
                }
            } catch (NumberFormatException ignored) {
                // Show the validation message below.
            }

            printer.printError("Välj ett id från listan, 0 för att avbryta.");
        }
    }

    // Reads optional text input; returns null if left blank.
    public String enterOptionalText(String prompt) {
        System.out.print(prompt + " ");
        String input = scanner.nextLine().trim();
        return input.isEmpty() ? null : input;
    }

    // Reads optional rider length in meters; returns null if left blank.
    public Double enterOptionalLength(String prompt) {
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
                printer.printError("Orimlig längd. Ange i meter (t.ex. 1.65).");
            } catch (NumberFormatException e) {
                printer.printError("Längd måste vara ett decimaltal.");
            }
        }
    }

    // Reads optional rider age; returns null if left blank.
    public Integer enterOptionalAge(String prompt) {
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
                printer.printError("Ålder måste vara mellan 0 och 120.");
            } catch (NumberFormatException e) {
                printer.printError("Ålder måste vara ett giltigt heltal.");
            }
        }
    }
    // Keeps current name if input is blank; otherwise validates the new name.
    public String enterUpdatedName(String label, String currentValue) {
        while (true) {
            System.out.print(label + " [" + currentValue + "]: ");
            String input = scanner.nextLine().trim();

            if (input.isEmpty()) {
                return currentValue;
            }
            if (input.matches("[A-Za-zÅÄÖåäö ]+")) {
                return input;
            }
            printer.printError("Skriv in ett giltigt namn (endast bokstäver och mellanslag).");
        }
    }

    // Keeps current optional text if input is blank; returns null if "-" is entered to clear it.
    public String enterUpdatedText(String label, String currentValue) {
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
    public Double enterUpdatedLength(String label, String currentValue) {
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
                printer.printError("Orimlig längd. Ange i meter (t.ex. 1.65).");
            } catch (NumberFormatException e) {
                printer.printError("Längd måste vara ett decimaltal.");
            }
        }
    }

    // Keeps current rider age if input is blank; otherwise validates the new integer value.
    public Integer enterUpdatedAge(String label, String currentValue) {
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
                printer.printError("Ålder måste vara mellan 0 och 120.");
            } catch (NumberFormatException e) {
                printer.printError("Ålder måste vara ett giltigt heltal.");
            }
        }
    }

    // Validates horse type selection (1 = Full-size horse, 2 = Pony).
    public int enterHorseTypeChoice() {
        while (true) {
            System.out.print("Välj typ (1 eller 2): ");
            String input = scanner.nextLine().trim();

            if (input.equals("1") || input.equals("2")) {
                return Integer.parseInt(input);
            }
            printer.printError("Välj 1 (Stor häst) eller 2 (Ponny).");
        }
    }

    // Reads required rider length in meters (accepts both comma and dot).
    public double enterRequiredLength(String prompt) {
        while (true) {
            System.out.print(prompt + " ");
            String input = scanner.nextLine().trim().replace(',', '.');

            try {
                double value = Double.parseDouble(input);
                if (value > 0 && value < 3.0) {
                    return value;
                }
                printer.printError("Orimlig längd. Ange i meter (t.ex. 1.35).");
            } catch (NumberFormatException e) {
                printer.printError("Längd måste vara ett decimaltal.");
            }
        }
    }

    // Keeps current horse age if input is blank; otherwise validates the new integer value (0-40).
    public Integer enterUpdatedHorseAge(String label, String currentValue) {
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
                printer.printError("Hästens ålder måste vara mellan 0 och 40 år.");
            } catch (NumberFormatException e) {
                printer.printError("Ange ett giltigt heltal för ålder (0–40).");
            }
        }
    }

    // Keeps current minimum rider age if input is blank; otherwise validates the new integer value (4-110).
    public Integer enterUpdatedMinRiderAge(String label, String currentValue) {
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
                printer.printError("Ryttarens ålder måste vara mellan 4 och 110 år.");
            } catch (NumberFormatException e) {
                printer.printError("Ange ett giltigt heltal för ålder (4–110).");
            }
        }
    }

    // Keeps current bookable status if input is blank; otherwise accepts "ja" or "nej".
    public boolean enterUpdatedBookable(String label, boolean currentValue) {
        String display = currentValue ? "ja" : "nej";
        while (true) {
            System.out.print(label + " [" + display + "] (ja/nej): ");
            String input = scanner.nextLine().trim().toLowerCase();

            if (input.isEmpty()) {
                return currentValue;
            }
            if (input.equals("ja")) return true;
            if (input.equals("nej")) return false;

            printer.printError("Skriv 'ja' eller 'nej', eller tryck Enter för att behålla nuvarande värde.");
        }
    }

    public boolean askYesNo(String question) {
        while (true) {
            System.out.print(question + " (ja/nej): ");
            String input = scanner.nextLine().trim().toLowerCase();

            if (input.equals("ja")) return true;
            if (input.equals("nej")) return false;

            System.out.println("Skriv 'ja' eller 'nej'.");
        }
    }
}
