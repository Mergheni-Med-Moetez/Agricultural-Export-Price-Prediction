package service;

import model.ExportRecord;
import model.PredictionResult;

import java.util.ArrayList;
import java.util.List;

/**
 * PredictionService makes simple predictions for future export values.
 * 
 * HOW IT WORKS:
 * We use the "Average Growth Rate" method, which is simple and easy to
 * understand:
 * 
 * 1. Calculate the average yearly growth rate from historical data
 * 2. Apply that growth rate to the last known value
 * 3. Result = predicted value for next year
 * 
 * Example:
 * - If olive oil grew on average 15% per year
 * - And 2024 value was 4858.9 MD
 * - Then 2025 prediction = 4858.9 × 1.15 = 5587.7 MD
 * 
 * NOTE: This is a SIMPLE prediction method, not advanced machine learning.
 * Real-world predictions would use more sophisticated models.
 */
public class PredictionService {

    /**
     * Predicts the export value for the next year using average growth rate.
     * 
     * @param records    Historical records for ONE product (sorted by year)
     * @param targetYear The year to predict (e.g., 2025)
     * @return PredictionResult with the predicted values
     */
    public PredictionResult predictNextYear(List<ExportRecord> records, int targetYear) {
        // Need at least 2 records to calculate growth
        if (records == null || records.size() < 2) {
            return createEmptyPrediction(targetYear, "Not enough data");
        }

        // Sort records by year (oldest first)
        records.sort((a, b) -> Integer.compare(a.getYear(), b.getYear()));

        // Get the product name from first record
        String product = records.get(0).getProduct();

        // Get the last (most recent) record
        ExportRecord lastRecord = records.get(records.size() - 1);

        // Calculate average growth rate
        double avgGrowthRate = calculateAverageGrowthRate(records);

        // Apply growth rate to predict next value
        // Formula: newValue = oldValue × (1 + growthRate/100)
        double predictedValue = lastRecord.getValueMD() * (1 + avgGrowthRate / 100);
        double predictedQuantity = lastRecord.getQuantityThousandTons() * (1 + avgGrowthRate / 100);

        // Calculate confidence based on data consistency
        double confidence = calculateConfidence(records);

        // Create and return the prediction result
        PredictionResult result = new PredictionResult();
        result.setPredictedYear(targetYear);
        result.setProduct(product);
        result.setPredictedValueMD(Math.round(predictedValue * 10.0) / 10.0); // Round to 1 decimal
        result.setPredictedQuantityThousandTons(Math.round(predictedQuantity * 10.0) / 10.0);
        result.setConfidence(confidence);
        result.setMethod("Average Growth Rate (" + String.format("%.1f", avgGrowthRate) + "% per year)");

        return result;
    }

    /**
     * Predicts values for multiple future years.
     * 
     * @param records       Historical records for ONE product
     * @param startYear     First year to predict (e.g., 2025)
     * @param numberOfYears How many years to predict (e.g., 3 = 2025, 2026, 2027)
     * @return List of predictions
     */
    public List<PredictionResult> predictMultipleYears(List<ExportRecord> records,
            int startYear,
            int numberOfYears) {
        List<PredictionResult> predictions = new ArrayList<>();

        if (records == null || records.size() < 2) {
            return predictions;
        }

        // Sort and get product name
        records.sort((a, b) -> Integer.compare(a.getYear(), b.getYear()));
        String product = records.get(0).getProduct();

        // Calculate growth rate once
        double avgGrowthRate = calculateAverageGrowthRate(records);
        double confidence = calculateConfidence(records);

        // Get last known values
        ExportRecord lastRecord = records.get(records.size() - 1);
        double currentValue = lastRecord.getValueMD();
        double currentQuantity = lastRecord.getQuantityThousandTons();

        // Predict each year
        for (int i = 0; i < numberOfYears; i++) {
            int year = startYear + i;

            // Apply growth for this year
            currentValue = currentValue * (1 + avgGrowthRate / 100);
            currentQuantity = currentQuantity * (1 + avgGrowthRate / 100);

            // Confidence decreases for further predictions
            double yearConfidence = confidence * Math.pow(0.9, i); // Reduces by 10% each year

            PredictionResult prediction = new PredictionResult();
            prediction.setPredictedYear(year);
            prediction.setProduct(product);
            prediction.setPredictedValueMD(Math.round(currentValue * 10.0) / 10.0);
            prediction.setPredictedQuantityThousandTons(Math.round(currentQuantity * 10.0) / 10.0);
            prediction.setConfidence(yearConfidence);
            prediction.setMethod("Average Growth Rate");

            predictions.add(prediction);
        }

        return predictions;
    }

    /**
     * Calculates the average yearly growth rate from historical data.
     * 
     * Formula for each year: (newValue - oldValue) / oldValue × 100
     * Then average all growth rates.
     * 
     * @param records List of records (must be sorted by year)
     * @return Average growth rate as percentage (e.g., 15.0 = 15%)
     */
    private double calculateAverageGrowthRate(List<ExportRecord> records) {
        if (records.size() < 2) {
            return 0.0;
        }

        double totalGrowth = 0.0;
        int count = 0;

        // Calculate growth between each consecutive year
        for (int i = 0; i < records.size() - 1; i++) {
            ExportRecord current = records.get(i);
            ExportRecord next = records.get(i + 1);

            // Only if years are consecutive
            if (next.getYear() == current.getYear() + 1 && current.getValueMD() > 0) {
                double growth = ((next.getValueMD() - current.getValueMD())
                        / current.getValueMD()) * 100;
                totalGrowth += growth;
                count++;
            }
        }

        // Return average growth
        return count > 0 ? totalGrowth / count : 0.0;
    }

    /**
     * Calculates a confidence score based on how consistent the historical data is.
     * 
     * More consistent growth = higher confidence
     * Very volatile data = lower confidence
     * 
     * @param records Historical records
     * @return Confidence between 0.0 and 1.0
     */
    private double calculateConfidence(List<ExportRecord> records) {
        if (records.size() < 3) {
            return 0.5; // Medium confidence if not enough data
        }

        // Calculate standard deviation of growth rates
        double avgGrowth = calculateAverageGrowthRate(records);
        double sumSquaredDiff = 0.0;
        int count = 0;

        for (int i = 0; i < records.size() - 1; i++) {
            ExportRecord current = records.get(i);
            ExportRecord next = records.get(i + 1);

            if (next.getYear() == current.getYear() + 1 && current.getValueMD() > 0) {
                double growth = ((next.getValueMD() - current.getValueMD())
                        / current.getValueMD()) * 100;
                sumSquaredDiff += Math.pow(growth - avgGrowth, 2);
                count++;
            }
        }

        if (count == 0)
            return 0.5;

        double stdDev = Math.sqrt(sumSquaredDiff / count);

        // Convert standard deviation to confidence (0 to 1)
        // Lower stdDev = higher confidence
        // stdDev of 0 = confidence 1.0
        // stdDev of 50 or more = confidence 0.3
        double confidence = Math.max(0.3, 1.0 - (stdDev / 50.0));

        return Math.round(confidence * 100.0) / 100.0; // Round to 2 decimals
    }

    /**
     * Creates an empty prediction when we can't calculate.
     */
    private PredictionResult createEmptyPrediction(int year, String reason) {
        PredictionResult result = new PredictionResult();
        result.setPredictedYear(year);
        result.setProduct("Unknown");
        result.setPredictedValueMD(0.0);
        result.setPredictedQuantityThousandTons(0.0);
        result.setConfidence(0.0);
        result.setMethod(reason);
        return result;
    }

    /**
     * Generates a text explanation of the prediction.
     * 
     * @param prediction The prediction result
     * @return Human-readable explanation
     */
    public String explainPrediction(PredictionResult prediction) {
        StringBuilder explanation = new StringBuilder();

        explanation.append("=== Prediction for ").append(prediction.getProduct())
                .append(" in ").append(prediction.getPredictedYear()).append(" ===\n\n");

        explanation.append(String.format("Predicted Value: %.1f MD%n",
                prediction.getPredictedValueMD()));
        explanation.append(String.format("Predicted Quantity: %.1f thousand tons%n",
                prediction.getPredictedQuantityThousandTons()));
        explanation.append(String.format("Confidence: %.0f%%%n",
                prediction.getConfidence() * 100));
        explanation.append("Method: ").append(prediction.getMethod()).append("\n\n");

        explanation.append("HOW THIS WAS CALCULATED:\n");
        explanation.append("1. We looked at historical data from 2015-2024\n");
        explanation.append("2. We calculated the average yearly growth rate\n");
        explanation.append("3. We applied that growth rate to the 2024 value\n");

        return explanation.toString();
    }
}
