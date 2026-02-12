package com.grievancetracker.ui;

import com.grievancetracker.model.Grievance;
import com.grievancetracker.model.GrievanceDeadlines;
import com.grievancetracker.model.GrievanceStatus;
import com.grievancetracker.service.GrievanceService;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Scanner;

/**
 * JAVA CONCEPT: Separation of Concerns — UI Layer
 *
 * This class handles ALL user interaction: displaying menus, reading input,
 * and formatting output. It delegates business logic to GrievanceService.
 *
 * JAVA CONCEPT: Scanner
 *
 * Scanner is Java's built-in class for reading user input from the console.
 * It wraps System.in (the standard input stream) and provides methods like
 * nextLine() (read a full line) and nextInt() (read an integer).
 *
 * Think of it like readline in Node.js or input() in Python.
 */
public class ConsoleUI {

    private static final DateTimeFormatter INPUT_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter DISPLAY_FORMAT =
            DateTimeFormatter.ofPattern("MMM dd, yyyy (EEE)");

    private final Scanner scanner;
    private final GrievanceService service;
    private boolean running;

    // Callback interface for persistence — Phase 3 will implement saving
    private Runnable onDataChanged;

    public ConsoleUI(GrievanceService service) {
        this.scanner = new Scanner(System.in);
        this.service = service;
        this.running = true;
    }

    /**
     * Sets a callback that fires whenever data changes (add, update, delete).
     * Phase 3 uses this to auto-save to file.
     */
    public void setOnDataChanged(Runnable onDataChanged) {
        this.onDataChanged = onDataChanged;
    }

    /**
     * Notifies the persistence layer that data has changed.
     */
    private void notifyDataChanged() {
        if (onDataChanged != null) {
            onDataChanged.run();
        }
    }

    /**
     * Main loop — displays menu and processes user choices until they quit.
     *
     * JAVA CONCEPT: while loop
     * Same as JavaScript — keeps running as long as the condition is true.
     */
    public void start() {
        printWelcomeBanner();

        while (running) {
            printMenu();
            String choice = readLine("Enter your choice: ").trim();

            // JAVA CONCEPT: switch statement
            // Like JavaScript switch, but Java's enhanced switch (Java 14+)
            // uses -> arrows instead of case/break. No fall-through bugs!
            switch (choice) {
                case "1" -> addGrievance();
                case "2" -> viewAllGrievances();
                case "3" -> searchByCaseNumber();
                case "4" -> viewUpcomingDeadlines();
                case "5" -> filterByStatus();
                case "6" -> sortByDeadline();
                case "7" -> updateGrievanceStatus();
                case "8" -> deleteGrievance();
                case "9" -> {
                    running = false;
                    System.out.println(AnsiColors.cyan("\nGoodbye! Stay on top of those deadlines.\n"));
                }
                default -> System.out.println(AnsiColors.red("\nInvalid choice. Please enter 1-9.\n"));
            }
        }
    }

    private void printWelcomeBanner() {
        System.out.println(AnsiColors.BOLD + AnsiColors.CYAN +
                "\n=====================================================");
        System.out.println("    USPS/NALC Grievance Deadline Tracker");
        System.out.println("=====================================================" +
                AnsiColors.RESET);
        System.out.println("Track grievance deadlines per the USPS/NALC contract.\n");
    }

    private void printMenu() {
        System.out.println(AnsiColors.bold("\n--- Main Menu ---"));
        System.out.println("  1. Add New Grievance");
        System.out.println("  2. View All Grievances");
        System.out.println("  3. Search by Case Number");
        System.out.println("  4. View Upcoming Deadlines");
        System.out.println("  5. Filter by Status");
        System.out.println("  6. Sort by Nearest Deadline");
        System.out.println("  7. Update Grievance Status");
        System.out.println("  8. Delete Grievance");
        System.out.println("  9. Exit");
        System.out.println();
    }

    // ========================================================================
    // Menu Actions
    // ========================================================================

    /**
     * Walks the user through adding a new grievance.
     *
     * JAVA CONCEPT: Input Validation
     *
     * User input is a "system boundary" — you MUST validate it because users
     * can type anything. We validate:
     *   - Date format (must be yyyy-MM-dd)
     *   - Empty fields (name and description required)
     *   - Date range (can't be in the future — incident must have happened)
     */
    private void addGrievance() {
        System.out.println(AnsiColors.bold("\n--- Add New Grievance ---"));

        // Auto-generate case number
        String caseNumber = service.generateNextCaseNumber();
        System.out.println("Case Number: " + AnsiColors.cyan(caseNumber) + " (auto-generated)");

        // Get grievant name
        String name = readNonEmptyLine("Grievant Name: ");

        // Get incident date with validation
        LocalDate incidentDate = readDate("Incident Date (yyyy-MM-dd): ");

        // Validate: incident date shouldn't be in the future
        if (incidentDate.isAfter(LocalDate.now())) {
            System.out.println(AnsiColors.yellow(
                    "Warning: Incident date is in the future. Proceeding anyway."));
        }

        // Get description
        String description = readNonEmptyLine("Description: ");

        // Create the grievance and add it
        Grievance grievance = new Grievance(caseNumber, name, incidentDate, description);
        service.addGrievance(grievance);
        notifyDataChanged();

        // Display the created grievance with deadlines
        System.out.println(AnsiColors.green("\nGrievance created successfully!"));
        printGrievanceDetail(grievance);
    }

    private void viewAllGrievances() {
        System.out.println(AnsiColors.bold("\n--- All Grievances ---"));
        List<Grievance> all = service.getAllGrievances();

        if (all.isEmpty()) {
            System.out.println("No grievances on file.");
            return;
        }

        System.out.printf("Total: %d grievance(s)%n%n", all.size());
        for (Grievance g : all) {
            printGrievanceSummary(g);
        }
    }

    private void searchByCaseNumber() {
        System.out.println(AnsiColors.bold("\n--- Search by Case Number ---"));
        String caseNumber = readNonEmptyLine("Case Number: ");

        Grievance found = service.findByCaseNumber(caseNumber);
        if (found == null) {
            System.out.println(AnsiColors.yellow("No grievance found with case number: " + caseNumber));
        } else {
            printGrievanceDetail(found);
        }
    }

    private void viewUpcomingDeadlines() {
        System.out.println(AnsiColors.bold("\n--- Upcoming Deadlines ---"));
        String daysInput = readLine("Show deadlines within how many days? [30]: ").trim();
        int days = 30;
        if (!daysInput.isEmpty()) {
            try {
                days = Integer.parseInt(daysInput);
                if (days <= 0) {
                    System.out.println(AnsiColors.yellow("Invalid number. Using default of 30 days."));
                    days = 30;
                }
            } catch (NumberFormatException e) {
                System.out.println(AnsiColors.yellow("Invalid number. Using default of 30 days."));
            }
        }

        List<Grievance> upcoming = service.getUpcomingDeadlines(days);

        if (upcoming.isEmpty()) {
            System.out.println(AnsiColors.green("No upcoming deadlines in the next " + days + " days."));
            return;
        }

        System.out.printf("%d grievance(s) with deadlines in the next %d days:%n%n", upcoming.size(), days);
        for (Grievance g : upcoming) {
            printGrievanceSummary(g);
        }
    }

    /**
     * JAVA CONCEPT: Enhanced for loop + Enum.values()
     *
     * GrievanceStatus.values() returns an array of all enum constants.
     * The enhanced for loop (for-each) iterates over it without needing an index.
     */
    private void filterByStatus() {
        System.out.println(AnsiColors.bold("\n--- Filter by Status ---"));
        System.out.println("Available statuses:");

        GrievanceStatus[] statuses = GrievanceStatus.values();
        for (int i = 0; i < statuses.length; i++) {
            System.out.printf("  %d. %s%n", i + 1, statuses[i].getDisplayName());
        }

        String input = readLine("Select status (1-" + statuses.length + "): ").trim();
        try {
            int index = Integer.parseInt(input) - 1;
            if (index < 0 || index >= statuses.length) {
                System.out.println(AnsiColors.red("Invalid selection."));
                return;
            }

            GrievanceStatus selected = statuses[index];
            List<Grievance> filtered = service.filterByStatus(selected);

            if (filtered.isEmpty()) {
                System.out.println("No grievances with status: " + selected.getDisplayName());
            } else {
                System.out.printf("%n%d grievance(s) with status '%s':%n%n",
                        filtered.size(), selected.getDisplayName());
                for (Grievance g : filtered) {
                    printGrievanceSummary(g);
                }
            }
        } catch (NumberFormatException e) {
            System.out.println(AnsiColors.red("Invalid input. Enter a number."));
        }
    }

    private void sortByDeadline() {
        System.out.println(AnsiColors.bold("\n--- Grievances Sorted by Nearest Deadline ---"));
        List<Grievance> sorted = service.sortByNearestDeadline();

        if (sorted.isEmpty()) {
            System.out.println("No grievances on file.");
            return;
        }

        for (Grievance g : sorted) {
            printGrievanceSummary(g);
        }
    }

    private void updateGrievanceStatus() {
        System.out.println(AnsiColors.bold("\n--- Update Grievance Status ---"));
        String caseNumber = readNonEmptyLine("Case Number: ");

        Grievance found = service.findByCaseNumber(caseNumber);
        if (found == null) {
            System.out.println(AnsiColors.yellow("No grievance found with case number: " + caseNumber));
            return;
        }

        System.out.println("Current status: " + colorizeStatus(found.getStatus()));
        System.out.println("\nAvailable statuses:");
        GrievanceStatus[] statuses = GrievanceStatus.values();
        for (int i = 0; i < statuses.length; i++) {
            System.out.printf("  %d. %s%n", i + 1, statuses[i].getDisplayName());
        }

        String input = readLine("Select new status (1-" + statuses.length + "): ").trim();
        try {
            int index = Integer.parseInt(input) - 1;
            if (index < 0 || index >= statuses.length) {
                System.out.println(AnsiColors.red("Invalid selection."));
                return;
            }

            GrievanceStatus newStatus = statuses[index];
            service.updateStatus(caseNumber, newStatus);
            notifyDataChanged();
            System.out.println(AnsiColors.green("Status updated to: " + newStatus.getDisplayName()));
        } catch (NumberFormatException e) {
            System.out.println(AnsiColors.red("Invalid input. Enter a number."));
        }
    }

    private void deleteGrievance() {
        System.out.println(AnsiColors.bold("\n--- Delete Grievance ---"));
        String caseNumber = readNonEmptyLine("Case Number: ");

        Grievance found = service.findByCaseNumber(caseNumber);
        if (found == null) {
            System.out.println(AnsiColors.yellow("No grievance found with case number: " + caseNumber));
            return;
        }

        System.out.println("Grievance: " + found.getCaseNumber() + " - " + found.getGrievantName());
        String confirm = readLine("Are you sure you want to delete? (yes/no): ").trim();

        if (confirm.equalsIgnoreCase("yes") || confirm.equalsIgnoreCase("y")) {
            service.removeByCaseNumber(caseNumber);
            notifyDataChanged();
            System.out.println(AnsiColors.green("Grievance deleted."));
        } else {
            System.out.println("Deletion cancelled.");
        }
    }

    // ========================================================================
    // Display Helpers
    // ========================================================================

    /**
     * Prints a one-line summary of a grievance, with overdue flagging.
     */
    private void printGrievanceSummary(Grievance g) {
        GrievanceDeadlines dl = g.getDeadlines();
        LocalDate nextDeadline = dl.getNearestUpcomingDeadline();
        String deadlineStr;

        if (nextDeadline == null) {
            deadlineStr = AnsiColors.green("All deadlines passed");
        } else if (nextDeadline.isBefore(LocalDate.now())) {
            deadlineStr = AnsiColors.red("OVERDUE: " + nextDeadline.format(DISPLAY_FORMAT));
        } else {
            long daysUntil = LocalDate.now().until(nextDeadline).getDays();
            if (daysUntil <= 3) {
                deadlineStr = AnsiColors.red(nextDeadline.format(DISPLAY_FORMAT)
                        + " (" + daysUntil + " days)");
            } else if (daysUntil <= 7) {
                deadlineStr = AnsiColors.yellow(nextDeadline.format(DISPLAY_FORMAT)
                        + " (" + daysUntil + " days)");
            } else {
                deadlineStr = nextDeadline.format(DISPLAY_FORMAT) + " (" + daysUntil + " days)";
            }
        }

        boolean isOverdue = g.getStatus() != GrievanceStatus.CLOSED
                && dl.hasOverdueDeadline()
                && dl.getNearestUpcomingDeadline() == null;

        System.out.printf("  [%s] %s | %s | Status: %s | Next Deadline: %s%s%n",
                AnsiColors.cyan(g.getCaseNumber()),
                g.getGrievantName(),
                g.getIncidentDate().format(DISPLAY_FORMAT),
                colorizeStatus(g.getStatus()),
                deadlineStr,
                isOverdue ? AnsiColors.red(" *** OVERDUE ***") : "");
    }

    /**
     * Prints full details of a single grievance including all deadlines.
     */
    private void printGrievanceDetail(Grievance g) {
        GrievanceDeadlines dl = g.getDeadlines();
        LocalDate today = LocalDate.now();

        System.out.println(AnsiColors.bold("\n  ---- Grievance Details ----"));
        System.out.println("  Case Number:   " + AnsiColors.cyan(g.getCaseNumber()));
        System.out.println("  Grievant:      " + g.getGrievantName());
        System.out.println("  Incident Date: " + g.getIncidentDate().format(DISPLAY_FORMAT));
        System.out.println("  Description:   " + g.getDescription());
        System.out.println("  Status:        " + colorizeStatus(g.getStatus()));
        System.out.println();
        System.out.println(AnsiColors.bold("  Deadlines:"));
        printDeadlineLine("  Informal Step A", dl.getInformalStepA(), today);
        printDeadlineLine("  Formal Step A  ", dl.getFormalStepA(), today);
        printDeadlineLine("  Step B         ", dl.getStepB(), today);
        printDeadlineLine("  Arbitration    ", dl.getArbitration(), today);
        System.out.println("  ----------------------------");
    }

    /**
     * Prints a single deadline line with color coding:
     * - Red if overdue
     * - Yellow if within 7 days
     * - Green if more than 7 days away
     */
    private void printDeadlineLine(String label, LocalDate deadline, LocalDate today) {
        String dateStr = deadline.format(DISPLAY_FORMAT);

        if (deadline.isBefore(today)) {
            System.out.printf("  %s: %s%n", label, AnsiColors.red(dateStr + " [OVERDUE]"));
        } else {
            long daysUntil = today.until(deadline).getDays();
            if (daysUntil <= 7) {
                System.out.printf("  %s: %s%n", label,
                        AnsiColors.yellow(dateStr + " [" + daysUntil + " days]"));
            } else {
                System.out.printf("  %s: %s%n", label,
                        AnsiColors.green(dateStr + " [" + daysUntil + " days]"));
            }
        }
    }

    /**
     * Returns a color-coded status string.
     */
    private String colorizeStatus(GrievanceStatus status) {
        return switch (status) {
            case OPEN -> AnsiColors.green(status.getDisplayName());
            case PENDING -> AnsiColors.yellow(status.getDisplayName());
            case ESCALATED -> AnsiColors.red(status.getDisplayName());
            case CLOSED -> AnsiColors.blue(status.getDisplayName());
        };
    }

    // ========================================================================
    // Input Helpers
    // ========================================================================

    /**
     * Reads a line from the user, showing a prompt.
     */
    private String readLine(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine();
    }

    /**
     * Reads a non-empty line, re-prompting until valid input is given.
     */
    private String readNonEmptyLine(String prompt) {
        while (true) {
            String input = readLine(prompt).trim();
            if (!input.isEmpty()) {
                return input;
            }
            System.out.println(AnsiColors.red("This field cannot be empty. Please try again."));
        }
    }

    /**
     * Reads and validates a date in yyyy-MM-dd format.
     *
     * JAVA CONCEPT: Exception Handling (try/catch)
     *
     * DateTimeParseException is a "checked exception" — Java's way of saying
     * "this operation might fail, and you MUST handle it."
     *
     * try { ... } attempts the risky operation.
     * catch (ExceptionType e) { ... } handles the failure gracefully.
     *
     * In JavaScript, you'd use try/catch the same way, but Java has CHECKED
     * exceptions that the compiler forces you to handle (or declare with 'throws').
     */
    private LocalDate readDate(String prompt) {
        while (true) {
            String input = readLine(prompt).trim();
            try {
                return LocalDate.parse(input, INPUT_FORMAT);
            } catch (DateTimeParseException e) {
                System.out.println(AnsiColors.red(
                        "Invalid date format. Please use yyyy-MM-dd (e.g., 2025-03-15)."));
            }
        }
    }
}
