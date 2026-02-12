package com.grievancetracker.model;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * JAVA CONCEPT: Plain Old Java Object (POJO)
 *
 * This is the core data model — it represents a single grievance case.
 * In JavaScript terms, this is like defining the shape of an object, but with
 * strict type enforcement. Every field has a declared type, and the compiler
 * will reject any code that tries to put a String where an int belongs.
 *
 * JAVA CONCEPT: Access Modifiers
 *   - private: Only this class can access the field directly
 *   - public: Anyone can access it
 *   - protected: This class + subclasses can access it
 *   - (default/package-private): Only classes in the same package can access it
 *
 * We make fields private and provide public getters/setters. This is
 * "encapsulation" — you control HOW data is accessed and modified.
 */
public class Grievance {

    // A formatter for consistent date display: "Mar 15, 2025"
    // 'static' means it belongs to the CLASS, not to individual instances.
    // There's only one copy shared by all Grievance objects — saves memory.
    private static final DateTimeFormatter DISPLAY_FORMAT =
            DateTimeFormatter.ofPattern("MMM dd, yyyy");

    private String caseNumber;
    private String grievantName;
    private LocalDate incidentDate;
    private String description;
    private GrievanceStatus status;
    private GrievanceDeadlines deadlines;

    /**
     * Constructor — called when you do: new Grievance("2025-001", "John", ...)
     *
     * JAVA CONCEPT: 'this' keyword
     * 'this' refers to the current instance. When a parameter has the same name
     * as a field (like 'caseNumber'), 'this.caseNumber' means the field,
     * and plain 'caseNumber' means the parameter. Same concept as JavaScript.
     */
    public Grievance(String caseNumber, String grievantName, LocalDate incidentDate,
                     String description) {
        this.caseNumber = caseNumber;
        this.grievantName = grievantName;
        this.incidentDate = incidentDate;
        this.description = description;
        this.status = GrievanceStatus.OPEN; // New grievances start as Open
        this.deadlines = new GrievanceDeadlines(incidentDate); // Auto-calculate deadlines
    }

    // No-arg constructor needed for JSON deserialization (Gson) in Phase 3
    public Grievance() {
    }

    // --- Getters and Setters ---

    public String getCaseNumber() {
        return caseNumber;
    }

    public void setCaseNumber(String caseNumber) {
        this.caseNumber = caseNumber;
    }

    public String getGrievantName() {
        return grievantName;
    }

    public void setGrievantName(String grievantName) {
        this.grievantName = grievantName;
    }

    public LocalDate getIncidentDate() {
        return incidentDate;
    }

    public void setIncidentDate(LocalDate incidentDate) {
        this.incidentDate = incidentDate;
        // Recalculate deadlines whenever the incident date changes
        this.deadlines = new GrievanceDeadlines(incidentDate);
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public GrievanceStatus getStatus() {
        return status;
    }

    public void setStatus(GrievanceStatus status) {
        this.status = status;
    }

    public GrievanceDeadlines getDeadlines() {
        return deadlines;
    }

    public void setDeadlines(GrievanceDeadlines deadlines) {
        this.deadlines = deadlines;
    }

    /**
     * Returns a formatted string showing the incident date.
     * Example: "Mar 15, 2025"
     */
    public String getFormattedIncidentDate() {
        return incidentDate.format(DISPLAY_FORMAT);
    }

    /**
     * JAVA CONCEPT: toString() method
     *
     * Every Java class inherits from Object, which has a toString() method.
     * By default it prints something useless like "Grievance@3f2a1b".
     * We override it to produce a human-readable summary.
     *
     * This gets called automatically when you do:
     *   System.out.println(myGrievance);  // calls toString() implicitly
     *
     * '@Override' is an annotation — it tells the compiler "I'm intentionally
     * replacing the parent class's version of this method." If you misspell
     * the method name, the compiler catches it.
     */
    @Override
    public String toString() {
        return String.format("Grievance{case='%s', grievant='%s', date=%s, status=%s}",
                caseNumber, grievantName, incidentDate, status.getDisplayName());
    }
}
