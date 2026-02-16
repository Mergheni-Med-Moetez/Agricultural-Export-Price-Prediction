package service;

import model.ExportRecord;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

/**
 * CsvLoaderService reads the CSV file and converts it to Java objects.
 * 
 * HOW IT WORKS:
 * 1. Opens the CSV file from resources folder
 * 2. Reads each line
 * 3. Splits each line by comma
 * 4. Creates an ExportRecord object for each row
 * 5. Returns a list of all records
 */
public class CsvLoaderService {

    // Path to the CSV file inside src/main/resources/
    private static final String CSV_FILE_PATH = "/data/exports_2000_2024.csv";

    /**
     * Loads all export records from the CSV file.
     * 
     * @return List of ExportRecord objects
     */
    public List<ExportRecord> loadAllRecords() {
        // Create an empty list to store records
        List<ExportRecord> records = new ArrayList<>();

        try {
            // Get the CSV file from resources folder
            // InputStream is like a pipe that lets us read the file
            InputStream inputStream = getClass().getResourceAsStream(CSV_FILE_PATH);

            // Check if file exists
            if (inputStream == null) {
                System.err.println("ERROR: Could not find CSV file at: " + CSV_FILE_PATH);
                return records; // Return empty list
            }

            // BufferedReader reads the file line by line
            BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));

            // Read the first line (header) and skip it
            // Header: Year,Product,Value_MD,Quantity_Thousand_Tons
            String headerLine = reader.readLine();
            System.out.println("CSV Header: " + headerLine);

            // Read each remaining line
            String line;
            int lineNumber = 1;

            while ((line = reader.readLine()) != null) {
                lineNumber++;

                // Skip empty lines
                if (line.trim().isEmpty()) {
                    continue;
                }

                try {
                    // Parse the line and create a record
                    ExportRecord record = parseLine(line);
                    records.add(record);
                } catch (Exception e) {
                    // If a line has an error, print it and continue
                    System.err.println("Error on line " + lineNumber + ": " + e.getMessage());
                }
            }

            // Close the reader when done
            reader.close();

            System.out.println("Successfully loaded " + records.size() + " records from CSV.");

        } catch (Exception e) {
            System.err.println("Error reading CSV file: " + e.getMessage());
            e.printStackTrace();
        }

        return records;
    }

    /**
     * Parses one line of CSV into an ExportRecord object.
     * 
     * Example line: "2024,Huiles d'olive,4858.9,198.3"
     * 
     * @param line One line from the CSV file
     * @return ExportRecord object
     */
    private ExportRecord parseLine(String line) {
        // Split the line by comma
        // Result: ["2024", "Huiles d'olive", "4858.9", "198.3"]
        String[] parts = line.split(",");

        // Check if we have exactly 4 columns
        if (parts.length != 4) {
            throw new IllegalArgumentException("Expected 4 columns, got " + parts.length);
        }

        // Parse each column
        int year = Integer.parseInt(parts[0].trim()); // "2024" -> 2024
        String product = parts[1].trim(); // "Huiles d'olive"
        double valueMD = Double.parseDouble(parts[2].trim()); // "4858.9" -> 4858.9
        double quantity = Double.parseDouble(parts[3].trim()); // "198.3" -> 198.3

        // Create and return the record
        return new ExportRecord(year, product, valueMD, quantity);
    }

    /**
     * Gets all unique product names from the data.
     * 
     * @return List of product names (e.g., ["Huiles d'olive", "Dattes", ...])
     */
    public List<String> getUniqueProducts() {
        List<ExportRecord> records = loadAllRecords();
        List<String> products = new ArrayList<>();

        for (ExportRecord record : records) {
            // Only add if not already in the list
            if (!products.contains(record.getProduct())) {
                products.add(record.getProduct());
            }
        }

        return products;
    }

    /**
     * Gets records for a specific product only.
     * 
     * @param productName The product to filter by
     * @return List of records for that product
     */
    public List<ExportRecord> getRecordsByProduct(String productName) {
        List<ExportRecord> allRecords = loadAllRecords();
        List<ExportRecord> filtered = new ArrayList<>();

        for (ExportRecord record : allRecords) {
            if (record.getProduct().equals(productName)) {
                filtered.add(record);
            }
        }

        return filtered;
    }
}
