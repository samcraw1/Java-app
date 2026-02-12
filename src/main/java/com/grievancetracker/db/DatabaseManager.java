package com.grievancetracker.db;

import com.grievancetracker.model.Grievance;
import com.grievancetracker.model.GrievanceDeadlines;
import com.grievancetracker.model.GrievanceStatus;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * JAVA CONCEPT: JDBC (Java Database Connectivity)
 *
 * JDBC is Java's standard API for connecting to databases. It works with ANY
 * relational database (SQLite, PostgreSQL, MySQL, Oracle) — you just swap the
 * driver JAR and connection string.
 *
 * Key JDBC classes:
 *   - Connection: Represents a session with the database.
 *   - Statement / PreparedStatement: Sends SQL to the database.
 *   - ResultSet: Holds the rows returned by a SELECT query.
 *
 * WHY SQLite?
 *   - No server to install — it's a single file (grievances.db).
 *   - Perfect for learning SQL + JDBC without setup complexity.
 *   - USPS interviews may ask about JDBC — this gives you hands-on experience.
 *
 * JAVA CONCEPT: Prepared Statements
 *
 * NEVER build SQL by concatenating strings:
 *   "SELECT * FROM users WHERE name = '" + userName + "'"  // DANGEROUS!
 *
 * This is vulnerable to SQL injection — a user could type:
 *   ' OR '1'='1
 * ...and see everyone's data.
 *
 * PreparedStatement uses ? placeholders and handles escaping for you:
 *   "SELECT * FROM users WHERE name = ?"  // SAFE
 *   stmt.setString(1, userName);
 */
public class DatabaseManager {

    private static final String DEFAULT_DB_URL = "jdbc:sqlite:grievances.db";
    private final String dbUrl;

    public DatabaseManager() {
        this(DEFAULT_DB_URL);
    }

    public DatabaseManager(String dbUrl) {
        this.dbUrl = dbUrl;
    }

    /**
     * Gets a connection to the SQLite database.
     *
     * JAVA CONCEPT: DriverManager
     * DriverManager.getConnection() is the factory method that creates
     * database connections. The URL format tells it which driver to use:
     *   "jdbc:sqlite:filename.db" -> use SQLite driver
     *   "jdbc:postgresql://host/db" -> use PostgreSQL driver
     */
    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(dbUrl);
    }

    /**
     * Creates the grievances table if it doesn't exist.
     * Call this once at startup.
     *
     * JAVA CONCEPT: DDL (Data Definition Language)
     * CREATE TABLE is a DDL statement — it defines the structure of your data.
     * IF NOT EXISTS prevents errors on subsequent runs.
     *
     * SQL Data Types:
     *   - TEXT: Variable-length string (like VARCHAR in other databases)
     *   - INTEGER: Whole number
     *   - PRIMARY KEY: Unique identifier for each row
     */
    public void initializeDatabase() throws SQLException {
        String createTableSQL = """
                CREATE TABLE IF NOT EXISTS grievances (
                    case_number TEXT PRIMARY KEY,
                    grievant_name TEXT NOT NULL,
                    incident_date TEXT NOT NULL,
                    description TEXT NOT NULL,
                    status TEXT NOT NULL DEFAULT 'OPEN'
                )
                """;

        // JAVA CONCEPT: try-with-resources with multiple resources
        // You can declare multiple resources separated by semicolons.
        // Both are auto-closed when the block exits.
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(createTableSQL);
        }
    }

    // ========================================================================
    // CRUD Operations
    // ========================================================================

    /**
     * CREATE — Inserts a new grievance into the database.
     *
     * JAVA CONCEPT: PreparedStatement
     *
     * The ? placeholders are numbered starting at 1 (not 0!).
     * setString(1, value) sets the first ?, setString(2, value) the second, etc.
     *
     * executeUpdate() is for INSERT, UPDATE, DELETE (data-modifying statements).
     * executeQuery() is for SELECT (data-reading statements).
     */
    public void insertGrievance(Grievance grievance) throws SQLException {
        String sql = "INSERT INTO grievances (case_number, grievant_name, incident_date, description, status) "
                   + "VALUES (?, ?, ?, ?, ?)";

        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, grievance.getCaseNumber());
            pstmt.setString(2, grievance.getGrievantName());
            pstmt.setString(3, grievance.getIncidentDate().toString()); // "2025-03-15"
            pstmt.setString(4, grievance.getDescription());
            pstmt.setString(5, grievance.getStatus().name()); // "OPEN"

            pstmt.executeUpdate();
        }
    }

    /**
     * READ — Retrieves all grievances from the database.
     *
     * JAVA CONCEPT: ResultSet
     *
     * A ResultSet is like a cursor that moves through query results row by row.
     * rs.next() advances to the next row and returns false when there are no more rows.
     * rs.getString("column_name") reads a column value from the current row.
     *
     * IMPORTANT: ResultSet column access is 1-indexed, not 0-indexed.
     */
    public List<Grievance> getAllGrievances() throws SQLException {
        String sql = "SELECT case_number, grievant_name, incident_date, description, status "
                   + "FROM grievances ORDER BY incident_date DESC";

        List<Grievance> grievances = new ArrayList<>();

        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            // JAVA CONCEPT: ResultSet iteration pattern
            // This while loop is the standard way to process query results.
            while (rs.next()) {
                Grievance g = mapRowToGrievance(rs);
                grievances.add(g);
            }
        }

        return grievances;
    }

    /**
     * READ — Find a single grievance by case number.
     *
     * Returns null if not found (a common pattern in Java — in modern code
     * you might return Optional<Grievance> instead, but null is simpler for learning).
     */
    public Grievance findByCaseNumber(String caseNumber) throws SQLException {
        String sql = "SELECT case_number, grievant_name, incident_date, description, status "
                   + "FROM grievances WHERE case_number = ?";

        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, caseNumber);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return mapRowToGrievance(rs);
                }
                return null;
            }
        }
    }

    /**
     * UPDATE — Modifies an existing grievance's status.
     *
     * executeUpdate() returns the number of rows affected.
     * If it returns 0, the case number wasn't found.
     */
    public boolean updateStatus(String caseNumber, GrievanceStatus newStatus) throws SQLException {
        String sql = "UPDATE grievances SET status = ? WHERE case_number = ?";

        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, newStatus.name());
            pstmt.setString(2, caseNumber);

            int rowsAffected = pstmt.executeUpdate();
            return rowsAffected > 0;
        }
    }

    /**
     * UPDATE — Modifies all fields of an existing grievance.
     */
    public boolean updateGrievance(Grievance grievance) throws SQLException {
        String sql = "UPDATE grievances SET grievant_name = ?, incident_date = ?, "
                   + "description = ?, status = ? WHERE case_number = ?";

        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, grievance.getGrievantName());
            pstmt.setString(2, grievance.getIncidentDate().toString());
            pstmt.setString(3, grievance.getDescription());
            pstmt.setString(4, grievance.getStatus().name());
            pstmt.setString(5, grievance.getCaseNumber());

            int rowsAffected = pstmt.executeUpdate();
            return rowsAffected > 0;
        }
    }

    /**
     * DELETE — Removes a grievance by case number.
     *
     * DELETE is straightforward — just specify which row(s) to remove.
     * The WHERE clause is critical — DELETE without WHERE deletes ALL rows!
     */
    public boolean deleteGrievance(String caseNumber) throws SQLException {
        String sql = "DELETE FROM grievances WHERE case_number = ?";

        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, caseNumber);

            int rowsAffected = pstmt.executeUpdate();
            return rowsAffected > 0;
        }
    }

    /**
     * Saves all grievances (used for bulk operations like importing from JSON).
     * Uses a transaction for atomicity — either ALL inserts succeed or NONE do.
     *
     * JAVA CONCEPT: Database Transactions
     *
     * By default, each SQL statement auto-commits (saves immediately).
     * A transaction groups multiple statements so they succeed or fail as a unit.
     *
     *   conn.setAutoCommit(false);  // Start transaction
     *   // ... do multiple operations ...
     *   conn.commit();              // Save all changes
     *   // or
     *   conn.rollback();            // Undo all changes if something failed
     *
     * WHY? If you're inserting 100 grievances and #50 fails, you don't want
     * a half-populated database. Transactions give you all-or-nothing.
     */
    public void saveAll(List<Grievance> grievances) throws SQLException {
        String deleteSql = "DELETE FROM grievances";
        String insertSql = "INSERT INTO grievances (case_number, grievant_name, incident_date, description, status) "
                         + "VALUES (?, ?, ?, ?, ?)";

        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false); // Start transaction

            try (Statement deleteStmt = conn.createStatement()) {
                deleteStmt.execute(deleteSql);
            }

            try (PreparedStatement pstmt = conn.prepareStatement(insertSql)) {
                for (Grievance g : grievances) {
                    pstmt.setString(1, g.getCaseNumber());
                    pstmt.setString(2, g.getGrievantName());
                    pstmt.setString(3, g.getIncidentDate().toString());
                    pstmt.setString(4, g.getDescription());
                    pstmt.setString(5, g.getStatus().name());
                    pstmt.addBatch(); // Queue for batch execution
                }
                pstmt.executeBatch(); // Execute all at once (much faster than one-by-one)
            }

            conn.commit(); // Commit transaction — all changes are saved
        } catch (SQLException e) {
            // If we get here, the try-with-resources already closed the connection,
            // which auto-rolls back uncommitted transactions in SQLite.
            throw e;
        }
    }

    /**
     * Returns the count of grievances in the database.
     * Demonstrates SQL aggregate functions (COUNT).
     */
    public int getCount() throws SQLException {
        String sql = "SELECT COUNT(*) FROM grievances";

        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            rs.next();
            return rs.getInt(1); // Column index 1 = the COUNT result
        }
    }

    // ========================================================================
    // Helper Methods
    // ========================================================================

    /**
     * Maps a ResultSet row to a Grievance object.
     *
     * JAVA CONCEPT: Data Mapping
     *
     * This is a common pattern — databases return raw rows, and we need to
     * convert them into our domain objects. In larger apps, you'd use an ORM
     * (like Hibernate) to do this automatically, but understanding the manual
     * process is essential for interviews.
     */
    private Grievance mapRowToGrievance(ResultSet rs) throws SQLException {
        String caseNumber = rs.getString("case_number");
        String grievantName = rs.getString("grievant_name");
        LocalDate incidentDate = LocalDate.parse(rs.getString("incident_date"));
        String description = rs.getString("description");
        GrievanceStatus status = GrievanceStatus.valueOf(rs.getString("status"));

        Grievance g = new Grievance(caseNumber, grievantName, incidentDate, description);
        g.setStatus(status);
        return g;
    }
}
