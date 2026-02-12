package com.grievancetracker.io;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import com.grievancetracker.model.Grievance;
import com.grievancetracker.model.GrievanceDeadlines;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * JAVA CONCEPT: File I/O (Input/Output)
 *
 * This class handles saving and loading grievances to/from a JSON file.
 * JSON was chosen because:
 *   1. Human-readable — you can open the file and inspect it.
 *   2. You already know JSON from JavaScript — familiar format.
 *   3. Gson library makes serialization/deserialization easy.
 *
 * JAVA CONCEPT: Serialization / Deserialization
 *   - Serialization: Converting a Java object -> JSON string (saving)
 *   - Deserialization: Converting a JSON string -> Java object (loading)
 *
 * JAVA CONCEPT: try-with-resources
 *
 * In Java, you must CLOSE resources (files, streams, connections) after using them,
 * or you'll leak memory/file handles. The try-with-resources syntax:
 *
 *   try (FileWriter writer = new FileWriter("file.json")) {
 *       // use writer...
 *   } // writer is automatically closed here, even if an exception is thrown
 *
 * This is like Python's 'with open(...) as f:' pattern.
 * The old way was try/catch/finally, which was verbose and error-prone.
 *
 * JAVA CONCEPT: Gson TypeAdapter
 *
 * Gson doesn't know how to serialize Java 8's LocalDate out of the box.
 * A TypeAdapter tells Gson: "When you see a LocalDate, write it as a String
 * like '2025-03-15', and when reading, parse that String back into a LocalDate."
 */
public class GrievanceFileStore {

    private static final String DEFAULT_FILE_PATH = "grievances.json";
    private final String filePath;
    private final Gson gson;

    public GrievanceFileStore() {
        this(DEFAULT_FILE_PATH);
    }

    public GrievanceFileStore(String filePath) {
        this.filePath = filePath;

        // GsonBuilder lets you configure how Gson serializes/deserializes.
        // setPrettyPrinting() formats the JSON with indentation (easier to read).
        // registerTypeAdapter() teaches Gson how to handle LocalDate.
        this.gson = new GsonBuilder()
                .setPrettyPrinting()
                .registerTypeAdapter(LocalDate.class, new LocalDateAdapter())
                .create();
    }

    /**
     * Saves a list of grievances to the JSON file.
     *
     * JAVA CONCEPT: FileWriter
     * FileWriter creates/overwrites a file and lets you write text to it.
     * We wrap it in try-with-resources so it's auto-closed.
     *
     * JAVA CONCEPT: throws IOException
     * The 'throws' keyword means: "this method might throw an IOException,
     * and the CALLER must handle it." This is a CHECKED exception —
     * the compiler enforces handling it.
     */
    public void save(List<Grievance> grievances) throws IOException {
        try (FileWriter writer = new FileWriter(filePath)) {
            gson.toJson(grievances, writer);
        }
    }

    /**
     * Loads grievances from the JSON file.
     * Returns an empty list if the file doesn't exist (first run).
     *
     * JAVA CONCEPT: File.exists()
     * Before reading a file, check if it exists. On first launch,
     * there's no saved data — that's normal, not an error.
     */
    public List<Grievance> load() throws IOException {
        File file = new File(filePath);

        if (!file.exists()) {
            return new ArrayList<>();
        }

        try (FileReader reader = new FileReader(file)) {
            Grievance[] grievanceArray = gson.fromJson(reader, Grievance[].class);

            if (grievanceArray == null) {
                return new ArrayList<>();
            }

            // Recalculate deadlines from incident dates after loading.
            // Deadlines are computed values — we store the incident date
            // and recompute deadlines rather than storing them separately.
            List<Grievance> grievances = new ArrayList<>(Arrays.asList(grievanceArray));
            for (Grievance g : grievances) {
                if (g.getIncidentDate() != null) {
                    g.setDeadlines(new GrievanceDeadlines(g.getIncidentDate()));
                }
            }

            return grievances;
        }
    }

    /**
     * JAVA CONCEPT: Inner Class
     *
     * A static inner class is a class defined inside another class.
     * It's used here because LocalDateAdapter is only relevant to GrievanceFileStore —
     * no other class needs it.
     *
     * TypeAdapter<LocalDate> tells Gson how to convert LocalDate to/from JSON.
     */
    private static class LocalDateAdapter extends TypeAdapter<LocalDate> {

        @Override
        public void write(JsonWriter out, LocalDate value) throws IOException {
            if (value == null) {
                out.nullValue();
            } else {
                // Write LocalDate as ISO string: "2025-03-15"
                out.value(value.toString());
            }
        }

        @Override
        public LocalDate read(JsonReader in) throws IOException {
            String dateStr = in.nextString();
            return LocalDate.parse(dateStr);
        }
    }
}
