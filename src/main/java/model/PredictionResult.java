package model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * PredictionResult holds the result of a future prediction.
 * 
 * When we predict exports for a future year (like 2025),
 * this class stores that prediction.
 * 
 * LOMBOK ANNOTATIONS:
 * @Data = generates getters, setters, toString(), equals(), hashCode()
 * @NoArgsConstructor = generates empty constructor
 * @AllArgsConstructor = generates full constructor
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PredictionResult {
    
    // The year we are predicting (example: 2025)
    private int predictedYear;
    
    // The product name (example: "Huiles d'olive")
    private String product;
    
    // Predicted export value in Million Dinars
    private double predictedValueMD;
    
    // Predicted export quantity in thousand tons
    private double predictedQuantityThousandTons;
    
    // How confident we are in this prediction (0.0 to 1.0)
    // 1.0 = 100% confident, 0.5 = 50% confident
    private double confidence;
    
    // Simple explanation of how we made this prediction
    private String method;
    
    /**
     * Creates a simple text for display.
     * Example: "2025 Prediction - Huiles d'olive: 5200.0 MD (Average Growth method)"
     */
    public String toDisplayString() {
        return predictedYear + " Prediction - " + product + ": " 
               + String.format("%.1f", predictedValueMD) + " MD (" + method + ")";
    }
}
