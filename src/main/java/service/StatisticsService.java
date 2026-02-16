package service;

import model.ExportRecord;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * StatisticsService performs basic data analysis on export records.
 * 
 * Available calculations:
 * - Average (mean) value
 * - Minimum value
 * - Maximum value
 * - Total sum
 * - Year-to-year evolution (growth rate)
 */
public class StatisticsService {

    // ==========================================
    // AVERAGE CALCULATIONS
    // ==========================================

    /**
     * Calculates the average export VALUE across all records.
     * 
     * Formula: sum of all values / number of records
     * 
     * @param records List of export records
     * @return Average value in MD (Million Dinars)
     */
    public double calculateAverageValue(List<ExportRecord> records) {
        // If list is empty, return 0 to avoid division by zero
        if (records == null || records.isEmpty()) {
            return 0.0;
        }

        // Sum all values
        double total = 0.0;
        for (ExportRecord record : records) {
            total += record.getValueMD();
        }

        // Calculate average
        return total / records.size();
    }

    /**
     * Calculates the average export QUANTITY across all records.
     * 
     * @param records List of export records
     * @return Average quantity in thousand tons
     */
    public double calculateAverageQuantity(List<ExportRecord> records) {
        if (records == null || records.isEmpty()) {
            return 0.0;
        }

        double total = 0.0;
        for (ExportRecord record : records) {
            total += record.getQuantityThousandTons();
        }

        return total / records.size();
    }

    // ==========================================
    // MIN / MAX CALCULATIONS
    // ==========================================

    /**
     * Finds the record with the MINIMUM export value.
     * 
     * @param records List of export records
     * @return The record with lowest value, or null if list is empty
     */
    public ExportRecord findMinValue(List<ExportRecord> records) {
        if (records == null || records.isEmpty()) {
            return null;
        }

        // Start with first record as minimum
        ExportRecord minRecord = records.get(0);

        // Compare with all other records
        for (ExportRecord record : records) {
            if (record.getValueMD() < minRecord.getValueMD()) {
                minRecord = record;
            }
        }

        return minRecord;
    }

    /**
     * Finds the record with the MAXIMUM export value.
     * 
     * @param records List of export records
     * @return The record with highest value, or null if list is empty
     */
    public ExportRecord findMaxValue(List<ExportRecord> records) {
        if (records == null || records.isEmpty()) {
            return null;
        }

        ExportRecord maxRecord = records.get(0);

        for (ExportRecord record : records) {
            if (record.getValueMD() > maxRecord.getValueMD()) {
                maxRecord = record;
            }
        }

        return maxRecord;
    }

    // ==========================================
    // TOTAL SUM
    // ==========================================

    /**
     * Calculates the total sum of all export values.
     * 
     * @param records List of export records
     * @return Total value in MD
     */
    public double calculateTotalValue(List<ExportRecord> records) {
        if (records == null || records.isEmpty()) {
            return 0.0;
        }

        double total = 0.0;
        for (ExportRecord record : records) {
            total += record.getValueMD();
        }

        return total;
    }

    // ==========================================
    // YEAR-TO-YEAR EVOLUTION
    // ==========================================

    /**
     * Calculates the growth rate between two years for a specific product.
     * 
     * Formula: ((newValue - oldValue) / oldValue) * 100
     * 
     * Example: If 2023 = 3812.9 MD and 2024 = 4858.9 MD
     * Growth = ((4858.9 - 3812.9) / 3812.9) * 100 = 27.4%
     * 
     * @param records  All records (will be filtered by product)
     * @param product  Product name to analyze
     * @param fromYear Starting year
     * @param toYear   Ending year
     * @return Growth rate as percentage (e.g., 27.4 means 27.4%)
     */
    public double calculateGrowthRate(List<ExportRecord> records,
            String product,
            int fromYear,
            int toYear) {
        // Find the record for fromYear
        Double fromValue = null;
        Double toValue = null;

        for (ExportRecord record : records) {
            if (record.getProduct().equals(product)) {
                if (record.getYear() == fromYear) {
                    fromValue = record.getValueMD();
                }
                if (record.getYear() == toYear) {
                    toValue = record.getValueMD();
                }
            }
        }

        // Check if we found both years
        if (fromValue == null || toValue == null) {
            System.err.println("Could not find data for " + product +
                    " in years " + fromYear + " and " + toYear);
            return 0.0;
        }

        // Avoid division by zero
        if (fromValue == 0) {
            return 0.0;
        }

        // Calculate growth rate as percentage
        return ((toValue - fromValue) / fromValue) * 100;
    }

    /**
     * Calculates year-to-year evolution for all consecutive years.
     * 
     * Returns a map where:
     * - Key = "2015-2016", "2016-2017", etc.
     * - Value = growth rate percentage
     * 
     * @param records Records for ONE product
     * @return Map of year pairs to growth rates
     */
    public Map<String, Double> calculateYearlyEvolution(List<ExportRecord> records) {
        Map<String, Double> evolution = new HashMap<>();

        if (records == null || records.size() < 2) {
            return evolution;
        }

        // Sort records by year (simple bubble sort for clarity)
        records.sort((a, b) -> Integer.compare(a.getYear(), b.getYear()));

        // Calculate growth for each consecutive year pair
        for (int i = 0; i < records.size() - 1; i++) {
            ExportRecord current = records.get(i);
            ExportRecord next = records.get(i + 1);

            // Only calculate if years are consecutive
            if (next.getYear() == current.getYear() + 1) {
                double growth = 0.0;
                if (current.getValueMD() != 0) {
                    growth = ((next.getValueMD() - current.getValueMD())
                            / current.getValueMD()) * 100;
                }

                String yearPair = current.getYear() + "-" + next.getYear();
                evolution.put(yearPair, growth);
            }
        }

        return evolution;
    }

    // ==========================================
    // SUMMARY STATISTICS
    // ==========================================

    /**
     * Generates a complete statistics summary as text.
     * 
     * @param records     List of export records
     * @param productName Name of the product (for display)
     * @return Formatted statistics text
     */
    public String generateStatisticsSummary(List<ExportRecord> records, String productName) {
        StringBuilder summary = new StringBuilder();

        summary.append("=== Statistics for ").append(productName).append(" ===\n\n");

        // Basic stats
        double avgValue = calculateAverageValue(records);
        double avgQty = calculateAverageQuantity(records);
        double totalValue = calculateTotalValue(records);
        ExportRecord minRecord = findMinValue(records);
        ExportRecord maxRecord = findMaxValue(records);

        summary.append(String.format("Average Value: %.2f MD%n", avgValue));
        summary.append(String.format("Average Quantity: %.2f thousand tons%n", avgQty));
        summary.append(String.format("Total Value (all years): %.2f MD%n", totalValue));
        summary.append("\n");

        if (minRecord != null) {
            summary.append(String.format("Minimum: %.2f MD in %d%n",
                    minRecord.getValueMD(), minRecord.getYear()));
        }
        if (maxRecord != null) {
            summary.append(String.format("Maximum: %.2f MD in %d%n",
                    maxRecord.getValueMD(), maxRecord.getYear()));
        }

        // Year evolution
        summary.append("\n--- Year-to-Year Growth ---\n");
        Map<String, Double> evolution = calculateYearlyEvolution(records);
        for (Map.Entry<String, Double> entry : evolution.entrySet()) {
            String trend = entry.getValue() >= 0 ? "+" : "";
            summary.append(String.format("%s: %s%.1f%%%n",
                    entry.getKey(), trend, entry.getValue()));
        }

        return summary.toString();
    }
}
