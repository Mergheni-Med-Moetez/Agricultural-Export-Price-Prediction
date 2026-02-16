package model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * ExportRecord represents ONE ROW from the CSV file.
 * 
 * Each record contains:
 * - year: the year of export (2015-2024)
 * - product: the product name (Huiles d'olive, Dattes, etc.)
 * - valueMD: export value in Million Dinars
 * - quantityThousandTons: export quantity in thousand tons
 * 
 * LOMBOK ANNOTATIONS EXPLAINED:
 * @Data = generates getters, setters, toString(), equals(), hashCode()
 * @NoArgsConstructor = generates empty constructor: new ExportRecord()
 * @AllArgsConstructor = generates full constructor: new ExportRecord(year, product, ...)
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExportRecord {
    
    // The year of export (example: 2024)
    private int year;
    
    // The product name (example: "Huiles d'olive")
    private String product;
    
    // Export value in Million Dinars (example: 4858.9)
    private double valueMD;
    
    // Export quantity in thousand tons (example: 198.3)
    private double quantityThousandTons;
    
    /**
     * Creates a simple text representation for display.
     * Example: "2024 - Huiles d'olive: 4858.9 MD"
     */
    public String toDisplayString() {
        return year + " - " + product + ": " + valueMD + " MD";
    }
}
