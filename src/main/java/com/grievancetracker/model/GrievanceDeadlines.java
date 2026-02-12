package com.grievancetracker.model;

import java.time.LocalDate;

/**
 * JAVA CONCEPT: Immutable Data Class
 *
 * This class holds the calculated deadline dates for a grievance.
 * All fields are 'final' — once set in the constructor, they can never change.
 *
 * WHY immutable? If deadlines could be accidentally modified, a steward might
 * miss a filing window. Making them final prevents bugs.
 *
 * JAVA CONCEPT: LocalDate (java.time package)
 *
 * Java 17 uses the java.time API for dates (introduced in Java 8).
 * - LocalDate = just a date (no time, no timezone): 2025-03-15
 * - LocalDateTime = date + time: 2025-03-15T10:30:00
 * - We use LocalDate because grievance deadlines are calendar dates, not times.
 *
 * The old java.util.Date class is considered legacy — avoid it in new code.
 */
public class GrievanceDeadlines {

    // USPS/NALC contract timeline constants (in days)
    // 'static final' makes these class-level constants — like 'const' in JavaScript
    public static final int INFORMAL_STEP_A_DAYS = 14;
    public static final int FORMAL_STEP_A_DAYS = 7;
    public static final int STEP_B_DAYS = 14;
    public static final int ARBITRATION_DAYS = 14;

    private final LocalDate informalStepA;  // 14 days from incident
    private final LocalDate formalStepA;    // 7 days after Informal Step A
    private final LocalDate stepB;          // 14 days after Formal Step A
    private final LocalDate arbitration;    // 14 days after Step B

    /**
     * Calculates all deadlines from a given incident date.
     *
     * JAVA CONCEPT: Constructor
     * A constructor initializes an object when you call 'new GrievanceDeadlines(...)'.
     * It has the same name as the class and no return type.
     *
     * LocalDate.plusDays() returns a NEW LocalDate — it doesn't modify the original.
     * This is because LocalDate is immutable (a common pattern in Java's date API).
     */
    public GrievanceDeadlines(LocalDate incidentDate) {
        this.informalStepA = incidentDate.plusDays(INFORMAL_STEP_A_DAYS);
        this.formalStepA = this.informalStepA.plusDays(FORMAL_STEP_A_DAYS);
        this.stepB = this.formalStepA.plusDays(STEP_B_DAYS);
        this.arbitration = this.stepB.plusDays(ARBITRATION_DAYS);
    }

    // --- Getters ---
    // In Java, we use getter methods to access private fields.
    // This is called "encapsulation" — one of the 4 pillars of OOP.
    // Unlike JavaScript where you'd just do obj.informalStepA, Java convention
    // is to use obj.getInformalStepA(). This lets you add validation or
    // computed logic later without changing the public API.

    public LocalDate getInformalStepA() {
        return informalStepA;
    }

    public LocalDate getFormalStepA() {
        return formalStepA;
    }

    public LocalDate getStepB() {
        return stepB;
    }

    public LocalDate getArbitration() {
        return arbitration;
    }

    /**
     * Returns the nearest upcoming deadline, or null if all deadlines have passed.
     * Used for sorting grievances by urgency.
     */
    public LocalDate getNearestUpcomingDeadline() {
        LocalDate today = LocalDate.now();
        // Check deadlines in chronological order — return the first one that's in the future
        if (!informalStepA.isBefore(today)) return informalStepA;
        if (!formalStepA.isBefore(today)) return formalStepA;
        if (!stepB.isBefore(today)) return stepB;
        if (!arbitration.isBefore(today)) return arbitration;
        return null; // All deadlines have passed
    }

    /**
     * Checks whether ANY deadline has passed without the grievance being resolved.
     */
    public boolean hasOverdueDeadline() {
        LocalDate today = LocalDate.now();
        return informalStepA.isBefore(today); // If even the first deadline passed
    }
}
