package com.grievancetracker;

import com.grievancetracker.db.DatabaseManager;
import com.grievancetracker.io.GrievanceFileStore;
import com.grievancetracker.model.Grievance;
import com.grievancetracker.service.GrievanceService;
import com.grievancetracker.ui.AnsiColors;
import com.grievancetracker.ui.ConsoleUI;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;

/**
 * JAVA CONCEPT: The main() Method — Entry Point
 *
 * Every Java application starts executing at a main() method.
 * The JVM (Java Virtual Machine) looks for:
 *   public static void main(String[] args)
 *
 * Let's break down each keyword:
 *   - public: Accessible from anywhere (the JVM needs to call it from outside)
 *   - static: Belongs to the class, not an instance (no object needed to call it)
 *   - void: Returns nothing
 *   - String[] args: Command-line arguments (like process.argv in Node.js)
 *
 * This class wires together all the components:
 *   1. DatabaseManager — handles SQLite persistence (Phase 4)
 *   2. GrievanceFileStore — handles JSON file backup (Phase 3)
 *   3. GrievanceService — business logic (Phase 2)
 *   4. ConsoleUI — user interface (Phase 2)
 *
 * The app supports two storage modes:
 *   - Default: SQLite database (Phase 4)
 *   - Fallback: JSON file (Phase 3), if --json flag is passed or DB fails
 */
public class App {

    public static void main(String[] args) {
        // Check for --json flag to use file-based storage
        boolean useJsonStorage = false;
        for (String arg : args) {
            if ("--json".equalsIgnoreCase(arg)) {
                useJsonStorage = true;
            }
        }

        GrievanceService service = new GrievanceService();
        ConsoleUI ui = new ConsoleUI(service);

        if (useJsonStorage) {
            startWithJsonStorage(service, ui);
        } else {
            startWithDatabaseStorage(service, ui);
        }
    }

    /**
     * Starts the app with SQLite database storage (Phase 4 — default mode).
     */
    private static void startWithDatabaseStorage(GrievanceService service, ConsoleUI ui) {
        DatabaseManager db = new DatabaseManager();

        try {
            // Initialize database schema
            db.initializeDatabase();

            // Load existing grievances from the database
            List<Grievance> existing = db.getAllGrievances();
            service.setAllGrievances(existing);

            System.out.println(AnsiColors.green(
                    "Loaded " + existing.size() + " grievance(s) from database."));

            // Set up auto-save: whenever data changes in the UI, persist to DB
            ui.setOnDataChanged(() -> {
                try {
                    db.saveAll(service.getAllGrievances());
                } catch (SQLException e) {
                    System.err.println(AnsiColors.red(
                            "Warning: Failed to save to database: " + e.getMessage()));
                }
            });

            // Start the interactive menu
            ui.start();

            // Final save on exit
            db.saveAll(service.getAllGrievances());
            System.out.println(AnsiColors.green("Data saved to database."));

        } catch (SQLException e) {
            System.err.println(AnsiColors.red(
                    "Database error: " + e.getMessage()));
            System.err.println("Falling back to JSON file storage...\n");
            startWithJsonStorage(service, ui);
        }
    }

    /**
     * Starts the app with JSON file storage (Phase 3 — fallback mode).
     */
    private static void startWithJsonStorage(GrievanceService service, ConsoleUI ui) {
        GrievanceFileStore fileStore = new GrievanceFileStore();

        try {
            // Load existing grievances from JSON file
            List<Grievance> existing = fileStore.load();
            service.setAllGrievances(existing);

            System.out.println(AnsiColors.green(
                    "Loaded " + existing.size() + " grievance(s) from file."));

        } catch (IOException e) {
            System.err.println(AnsiColors.yellow(
                    "Warning: Could not load saved data: " + e.getMessage()));
            System.err.println("Starting with empty grievance list.\n");
        }

        // Set up auto-save: whenever data changes, write to JSON
        ui.setOnDataChanged(() -> {
            try {
                fileStore.save(service.getAllGrievances());
            } catch (IOException e) {
                System.err.println(AnsiColors.red(
                        "Warning: Failed to save: " + e.getMessage()));
            }
        });

        // Start the interactive menu
        ui.start();

        // Final save on exit
        try {
            fileStore.save(service.getAllGrievances());
            System.out.println(AnsiColors.green("Data saved to grievances.json."));
        } catch (IOException e) {
            System.err.println(AnsiColors.red(
                    "Error saving data on exit: " + e.getMessage()));
        }
    }
}
