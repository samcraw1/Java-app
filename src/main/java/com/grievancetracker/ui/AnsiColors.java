package com.grievancetracker.ui;

/**
 * JAVA CONCEPT: Utility Class with Constants
 *
 * ANSI escape codes are special character sequences that terminals interpret
 * as formatting commands (colors, bold, underline, etc.).
 *
 * When you print "\u001B[31m" before text, the terminal renders it in red.
 * "\u001B[0m" resets formatting back to default.
 *
 * WHY a utility class? Instead of scattering "\u001B[31m" throughout our code
 * (hard to read, easy to mistype), we define named constants here.
 *
 * The 'private' constructor prevents anyone from doing 'new AnsiColors()' —
 * this class is only meant to hold constants, not be instantiated.
 */
public final class AnsiColors {

    private AnsiColors() {
        // Prevent instantiation
    }

    // Reset
    public static final String RESET = "\u001B[0m";

    // Regular colors
    public static final String RED = "\u001B[31m";
    public static final String GREEN = "\u001B[32m";
    public static final String YELLOW = "\u001B[33m";
    public static final String BLUE = "\u001B[34m";
    public static final String CYAN = "\u001B[36m";
    public static final String WHITE = "\u001B[37m";

    // Bold
    public static final String BOLD = "\u001B[1m";

    // Convenience methods for colored text
    public static String red(String text) {
        return RED + text + RESET;
    }

    public static String green(String text) {
        return GREEN + text + RESET;
    }

    public static String yellow(String text) {
        return YELLOW + text + RESET;
    }

    public static String blue(String text) {
        return BLUE + text + RESET;
    }

    public static String cyan(String text) {
        return CYAN + text + RESET;
    }

    public static String bold(String text) {
        return BOLD + text + RESET;
    }
}
