package com.grievancetracker.service;

import com.grievancetracker.model.Grievance;
import com.grievancetracker.model.GrievanceDeadlines;
import com.grievancetracker.model.GrievanceStatus;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * JAVA CONCEPT: Service Layer (Separation of Concerns)
 *
 * This class handles all the BUSINESS LOGIC for grievances — adding, searching,
 * filtering, sorting. It does NOT handle user input or display output.
 *
 * WHY separate this from the UI?
 *   1. Testability — You can test logic without simulating user input.
 *   2. Reusability — The same service works whether the UI is CLI, web, or mobile.
 *   3. Maintainability — Changes to display don't break logic, and vice versa.
 *
 * This is the same pattern as separating "business logic" from "routes" in Express.js.
 *
 * JAVA CONCEPT: ArrayList<Grievance>
 *
 * ArrayList is Java's dynamic array — like JavaScript's Array.
 * The <Grievance> part is a "generic type parameter" — it tells the compiler
 * "this list ONLY holds Grievance objects." If you try to add a String, compile error.
 *
 * In JavaScript: const grievances = []  (can hold anything)
 * In Java:       List<Grievance> grievances = new ArrayList<>()  (type-safe)
 */
public class GrievanceService {

    // 'List' is the interface, 'ArrayList' is the implementation.
    // Programming to interfaces is a best practice — you could swap ArrayList
    // for LinkedList later without changing any other code.
    private final List<Grievance> grievances;

    public GrievanceService() {
        this.grievances = new ArrayList<>();
    }

    /**
     * Initialize with an existing list (used when loading from file/DB).
     */
    public GrievanceService(List<Grievance> existingGrievances) {
        this.grievances = new ArrayList<>(existingGrievances);
    }

    /**
     * Adds a new grievance to the list.
     */
    public void addGrievance(Grievance grievance) {
        grievances.add(grievance);
    }

    /**
     * Returns all grievances. We return a new ArrayList (defensive copy) so
     * external code can't modify our internal list directly.
     */
    public List<Grievance> getAllGrievances() {
        return new ArrayList<>(grievances);
    }

    /**
     * Replaces the entire grievance list (used when loading from file/DB).
     */
    public void setAllGrievances(List<Grievance> newGrievances) {
        grievances.clear();
        grievances.addAll(newGrievances);
    }

    /**
     * Search by case number (exact match, case-insensitive).
     *
     * JAVA CONCEPT: Streams and Lambda Expressions
     *
     * .stream() converts the list into a "stream" — a pipeline for processing data.
     * .filter() keeps only elements that match a condition (like Array.filter() in JS).
     * .findFirst() returns the first match wrapped in an Optional.
     * .orElse(null) unwraps the Optional, returning null if nothing matched.
     *
     * The arrow -> is a lambda (anonymous function). In JavaScript you'd write:
     *   grievances.filter(g => g.caseNumber === caseNumber)
     * In Java it's:
     *   grievances.stream().filter(g -> g.getCaseNumber().equalsIgnoreCase(caseNumber))
     */
    public Grievance findByCaseNumber(String caseNumber) {
        return grievances.stream()
                .filter(g -> g.getCaseNumber().equalsIgnoreCase(caseNumber))
                .findFirst()
                .orElse(null);
    }

    /**
     * Filter grievances by status.
     *
     * .collect(Collectors.toList()) converts the stream back into a List.
     * This is like Array.filter() in JavaScript — it returns a new array.
     */
    public List<Grievance> filterByStatus(GrievanceStatus status) {
        return grievances.stream()
                .filter(g -> g.getStatus() == status)
                .collect(Collectors.toList());
    }

    /**
     * Sort grievances by nearest upcoming deadline (most urgent first).
     *
     * JAVA CONCEPT: Comparator
     *
     * A Comparator defines how to compare two objects for sorting.
     * Comparator.comparing() takes a function that extracts the sort key.
     * Comparator.nullsLast() pushes null values to the end (grievances
     * with no upcoming deadline go last).
     */
    public List<Grievance> sortByNearestDeadline() {
        return grievances.stream()
                .sorted(Comparator.comparing(
                        (Grievance g) -> g.getDeadlines().getNearestUpcomingDeadline(),
                        Comparator.nullsLast(Comparator.naturalOrder())
                ))
                .collect(Collectors.toList());
    }

    /**
     * Returns grievances with upcoming deadlines in the next N days.
     */
    public List<Grievance> getUpcomingDeadlines(int withinDays) {
        LocalDate today = LocalDate.now();
        LocalDate cutoff = today.plusDays(withinDays);

        return grievances.stream()
                .filter(g -> {
                    LocalDate next = g.getDeadlines().getNearestUpcomingDeadline();
                    return next != null && !next.isAfter(cutoff);
                })
                .sorted(Comparator.comparing(
                        (Grievance g) -> g.getDeadlines().getNearestUpcomingDeadline(),
                        Comparator.nullsLast(Comparator.naturalOrder())
                ))
                .collect(Collectors.toList());
    }

    /**
     * Returns grievances that have at least one overdue deadline.
     */
    public List<Grievance> getOverdueGrievances() {
        return grievances.stream()
                .filter(g -> g.getStatus() != GrievanceStatus.CLOSED)
                .filter(g -> g.getDeadlines().hasOverdueDeadline())
                .collect(Collectors.toList());
    }

    /**
     * Removes a grievance by case number.
     * Returns true if a grievance was found and removed, false otherwise.
     *
     * removeIf() is a List method that removes elements matching a condition.
     */
    public boolean removeByCaseNumber(String caseNumber) {
        return grievances.removeIf(g -> g.getCaseNumber().equalsIgnoreCase(caseNumber));
    }

    /**
     * Updates an existing grievance's status.
     */
    public boolean updateStatus(String caseNumber, GrievanceStatus newStatus) {
        Grievance g = findByCaseNumber(caseNumber);
        if (g != null) {
            g.setStatus(newStatus);
            return true;
        }
        return false;
    }

    /**
     * Returns the total count of grievances.
     */
    public int getCount() {
        return grievances.size();
    }

    /**
     * Generates the next case number based on the current year and count.
     * Format: "2025-001", "2025-002", etc.
     */
    public String generateNextCaseNumber() {
        int year = LocalDate.now().getYear();
        String prefix = year + "-";

        // Find the highest existing case number for this year
        int maxNum = grievances.stream()
                .map(Grievance::getCaseNumber)
                .filter(cn -> cn.startsWith(prefix))
                .map(cn -> cn.substring(prefix.length()))
                .mapToInt(numStr -> {
                    try {
                        return Integer.parseInt(numStr);
                    } catch (NumberFormatException e) {
                        return 0;
                    }
                })
                .max()
                .orElse(0);

        return String.format("%s%03d", prefix, maxNum + 1);
    }
}
