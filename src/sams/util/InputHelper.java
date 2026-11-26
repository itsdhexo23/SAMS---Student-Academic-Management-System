package sams.util;

import java.util.Scanner;

/**
 * Safely reads and validates terminal input using Scanner.
 */
public class InputHelper {
    private final Scanner scanner;

    public InputHelper(Scanner scanner) {
        this.scanner = scanner;
    }

    public String readNonEmptyString(String prompt) {
        while (true) {
            System.out.print(prompt);
            if (!scanner.hasNextLine()) {
                throw new IllegalStateException("Input stream closed.");
            }
            String input = scanner.nextLine().trim();
            if (!input.isEmpty()) {
                return input;
            }
            System.out.println("Error: Input cannot be empty. Please try again.");
        }
    }

    public int readInt(String prompt) {
        while (true) {
            String raw = readNonEmptyString(prompt);
            try {
                return Integer.parseInt(raw);
            } catch (NumberFormatException e) {
                System.out.println("Error: Please enter a valid whole number.");
            }
        }
    }

    public int readPositiveInt(String prompt) {
        while (true) {
            int value = readInt(prompt);
            if (value > 0) {
                return value;
            }
            System.out.println("Error: Number must be greater than zero.");
        }
    }

    public double readDouble(String prompt) {
        while (true) {
            String raw = readNonEmptyString(prompt);
            try {
                return Double.parseDouble(raw);
            } catch (NumberFormatException e) {
                System.out.println("Error: Please enter a valid numeric value.");
            }
        }
    }

    public double readPositiveDouble(String prompt) {
        while (true) {
            double value = readDouble(prompt);
            if (value > 0) {
                return value;
            }
            System.out.println("Error: Value must be greater than zero.");
        }
    }

    public boolean readAttendanceStatus(String prompt) {
        while (true) {
            String raw = readNonEmptyString(prompt).toLowerCase();
            if (raw.equals("p") || raw.equals("present") || raw.equals("y") || raw.equals("yes")) {
                return true;
            }
            if (raw.equals("a") || raw.equals("absent") || raw.equals("n") || raw.equals("no")) {
                return false;
            }
            System.out.println("Error: Enter 'P' for Present or 'A' for Absent.");
        }
    }
}
