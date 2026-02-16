package service;

import ai.djl.ndarray.NDArray;
import ai.djl.ndarray.NDManager;
import model.ExportRecord;
import model.PredictionResult;

import java.util.ArrayList;
import java.util.List;

/**
 * DJLPredictionService uses Deep Java Library (DJL) for machine learning
 * predictions.
 * 
 * HOW IT WORKS:
 * This service implements Linear Regression using DJL's NDArray API.
 * Linear Regression finds the best-fit line through historical data points:
 * 
 * y = mx + b
 * where:
 * y = predicted value
 * m = slope (trend direction)
 * x = year
 * b = intercept
 * 
 * FORMULA:
 * slope (m) = Σ((x - x̄)(y - ȳ)) / Σ((x - x̄)²)
 * intercept (b) = ȳ - m × x̄
 * 
 * ADVANTAGES over simple average growth:
 * 1. Considers the overall trend, not just consecutive years
 * 2. More stable predictions (less affected by outliers)
 * 3. Mathematically optimized "best fit"
 * 
 * @author Tunisian Export Analyzer
 */
public class DJLPredictionService {

    private boolean djlAvailable;
    private final PredictionService fallbackService;

    // Model parameters (learned from data)
    private double slope;
    private double intercept;

    /**
     * Constructor - initializes DJL and creates fallback service.
     */
    public DJLPredictionService() {
        this.fallbackService = new PredictionService();
        this.djlAvailable = checkDJLAvailability();

        if (djlAvailable) {
            System.out.println("✅ DJL Machine Learning initialized successfully!");
        } else {
            System.out.println("⚠️ DJL not available, using fallback prediction method");
        }
    }

    /**
     * Checks if DJL is properly loaded and available.
     */
    private boolean checkDJLAvailability() {
        try {
            // Try to create an NDManager to verify DJL works
            try (NDManager manager = NDManager.newBaseManager()) {
                NDArray test = manager.create(new float[] { 1, 2, 3 });
                test.close();
            }
            return true;
        } catch (Exception e) {
            System.err.println("DJL initialization error: " + e.getMessage());
            return false;
        }
    }

    /**
     * Trains the linear regression model on historical data using DJL.
     * 
     * @param records Historical export records for one product
     */
    public void trainModel(List<ExportRecord> records) {
        if (!djlAvailable || records == null || records.size() < 2) {
            return;
        }

        // Sort by year
        records.sort((a, b) -> Integer.compare(a.getYear(), b.getYear()));

        try (NDManager manager = NDManager.newBaseManager()) {

            // Prepare data: x = years, y = values
            float[] years = new float[records.size()];
            float[] values = new float[records.size()];

            for (int i = 0; i < records.size(); i++) {
                years[i] = records.get(i).getYear();
                values[i] = (float) records.get(i).getValueMD();
            }

            // Create NDArrays
            NDArray x = manager.create(years);
            NDArray y = manager.create(values);

            // Calculate means
            float xMean = x.mean().getFloat();
            float yMean = y.mean().getFloat();

            // Calculate slope: m = Σ((x - x̄)(y - ȳ)) / Σ((x - x̄)²)
            NDArray xDiff = x.sub(xMean);
            NDArray yDiff = y.sub(yMean);

            float numerator = xDiff.mul(yDiff).sum().getFloat();
            float denominator = xDiff.pow(2).sum().getFloat();

            this.slope = numerator / denominator;
            this.intercept = yMean - this.slope * xMean;

            System.out.printf("📊 DJL Model trained: y = %.2f × year + %.2f%n", slope, intercept);

        } catch (Exception e) {
            System.err.println("Training error: " + e.getMessage());
            djlAvailable = false;
        }
    }

    /**
     * Predicts export value for a future year using the trained model.
     * 
     * @param records    Historical records (used for training if not already done)
     * @param targetYear The year to predict
     * @return PredictionResult with the predicted value
     */
    public PredictionResult predictNextYear(List<ExportRecord> records, int targetYear) {
        if (!djlAvailable || records == null || records.size() < 2) {
            return fallbackService.predictNextYear(records, targetYear);
        }

        // Train the model on this data
        trainModel(records);

        // Get product name
        String product = records.get(0).getProduct();

        try {
            // Predict: y = mx + b
            double predictedValue = slope * targetYear + intercept;

            // Predict quantity using same ratio as last record
            ExportRecord lastRecord = records.get(records.size() - 1);
            double valueToQuantityRatio = lastRecord.getQuantityThousandTons() / lastRecord.getValueMD();
            double predictedQuantity = predictedValue * valueToQuantityRatio;

            // Calculate R² for confidence
            double confidence = calculateRSquared(records);

            // Create prediction result
            PredictionResult result = new PredictionResult();
            result.setPredictedYear(targetYear);
            result.setProduct(product);
            result.setPredictedValueMD(Math.round(predictedValue * 10.0) / 10.0);
            result.setPredictedQuantityThousandTons(Math.round(predictedQuantity * 10.0) / 10.0);
            result.setConfidence(confidence);
            result.setMethod("DJL Linear Regression (ML)");

            return result;

        } catch (Exception e) {
            System.err.println("Prediction error: " + e.getMessage());
            return fallbackService.predictNextYear(records, targetYear);
        }
    }

    /**
     * Predicts multiple future years.
     * 
     * @param records       Historical records
     * @param startYear     First year to predict
     * @param numberOfYears How many years to predict
     * @return List of predictions
     */
    public List<PredictionResult> predictMultipleYears(List<ExportRecord> records,
            int startYear,
            int numberOfYears) {
        List<PredictionResult> predictions = new ArrayList<>();

        if (!djlAvailable || records == null || records.size() < 2) {
            return fallbackService.predictMultipleYears(records, startYear, numberOfYears);
        }

        // Train model once
        trainModel(records);

        String product = records.get(0).getProduct();
        ExportRecord lastRecord = records.get(records.size() - 1);
        double valueToQuantityRatio = lastRecord.getQuantityThousandTons() / lastRecord.getValueMD();
        double baseConfidence = calculateRSquared(records);

        for (int i = 0; i < numberOfYears; i++) {
            int year = startYear + i;

            // Predict using linear model
            double predictedValue = slope * year + intercept;
            double predictedQuantity = predictedValue * valueToQuantityRatio;

            // Confidence decreases for predictions further in the future
            double confidence = baseConfidence * Math.pow(0.95, i);

            PredictionResult result = new PredictionResult();
            result.setPredictedYear(year);
            result.setProduct(product);
            result.setPredictedValueMD(Math.round(predictedValue * 10.0) / 10.0);
            result.setPredictedQuantityThousandTons(Math.round(predictedQuantity * 10.0) / 10.0);
            result.setConfidence(Math.round(confidence * 100.0) / 100.0);
            result.setMethod("DJL Linear Regression (ML)");

            predictions.add(result);
        }

        return predictions;
    }

    /**
     * Calculates R² (coefficient of determination) as a confidence measure.
     * R² measures how well the linear model fits the data.
     * 
     * R² = 1 - (SS_res / SS_tot)
     * where:
     * SS_res = sum of squared residuals (prediction errors)
     * SS_tot = total sum of squares (variance from mean)
     * 
     * @param records Historical data
     * @return R² value between 0.0 and 1.0
     */
    private double calculateRSquared(List<ExportRecord> records) {
        if (records.size() < 2)
            return 0.5;

        double sumSquaredResiduals = 0;
        double sumSquaredTotal = 0;

        // Calculate mean
        double mean = records.stream()
                .mapToDouble(ExportRecord::getValueMD)
                .average()
                .orElse(0);

        for (ExportRecord record : records) {
            double actual = record.getValueMD();
            double predicted = slope * record.getYear() + intercept;

            sumSquaredResiduals += Math.pow(actual - predicted, 2);
            sumSquaredTotal += Math.pow(actual - mean, 2);
        }

        if (sumSquaredTotal == 0)
            return 0.5;

        double rSquared = 1 - (sumSquaredResiduals / sumSquaredTotal);

        // Clamp between 0.3 and 1.0
        return Math.max(0.3, Math.min(1.0, rSquared));
    }

    /**
     * Checks if DJL is available for predictions.
     */
    public boolean isAvailable() {
        return djlAvailable;
    }

    /**
     * Gets a description of the prediction method being used.
     */
    public String getMethodDescription() {
        if (djlAvailable) {
            return String.format("DJL Linear Regression: y = %.2f × year + %.2f", slope, intercept);
        }
        return "Fallback: Average Growth Rate";
    }

    /**
     * Generates a detailed explanation of the DJL prediction.
     */
    public String explainPrediction(PredictionResult prediction) {
        StringBuilder sb = new StringBuilder();

        sb.append("=== DJL Machine Learning Prediction ===\n\n");
        sb.append("Product: ").append(prediction.getProduct()).append("\n");
        sb.append("Target Year: ").append(prediction.getPredictedYear()).append("\n\n");

        sb.append("📊 Model: Linear Regression\n");
        sb.append("   Formula: y = mx + b\n");
        sb.append(String.format("   Slope (m): %.4f (trend per year)%n", slope));
        sb.append(String.format("   Intercept (b): %.2f%n", intercept));
        sb.append("\n");

        sb.append("📈 Prediction:\n");
        sb.append(String.format("   Value: %.1f MD%n", prediction.getPredictedValueMD()));
        sb.append(String.format("   Quantity: %.1f thousand tons%n", prediction.getPredictedQuantityThousandTons()));
        sb.append(String.format("   Confidence (R²): %.0f%%%n", prediction.getConfidence() * 100));
        sb.append("\n");

        sb.append("ℹ️ How it works:\n");
        sb.append("   1. DJL trains a linear regression on historical data\n");
        sb.append("   2. Finds the best-fit line through all data points\n");
        sb.append("   3. Uses this line to extrapolate future values\n");
        sb.append("   4. R² score indicates how well the model fits the data\n");

        return sb.toString();
    }
}
