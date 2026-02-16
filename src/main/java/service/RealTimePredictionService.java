package service;

import model.ExportRecord;

import java.time.LocalDate;
import java.util.List;

/**
 * RealTimePredictionService calculates today's estimated prices for each
 * product.
 * 
 * HOW IT WORKS:
 * 1. Takes the latest data (2024)
 * 2. Calculates price per unit (TND/kg or TND/L)
 * 3. Applies daily growth adjustment based on historical trends
 * 
 * UNITS:
 * - Olive Oil: TND per Liter (using 0.92 kg/L density)
 * - All others: TND per Kilogram
 */
public class RealTimePredictionService {

    // Olive oil density: approximately 0.92 kg per liter
    private static final double OLIVE_OIL_DENSITY = 0.92;

    private CsvLoaderService csvLoader;
    private StatisticsService statisticsService;

    public RealTimePredictionService() {
        this.csvLoader = new CsvLoaderService();
        this.statisticsService = new StatisticsService();
    }

    /**
     * Data class to hold today's price prediction for a product.
     */
    public static class TodayPrice {
        private String product;
        private double price;
        private String unit;
        private double dailyChange;
        private boolean isUp;

        public TodayPrice(String product, double price, String unit, double dailyChange) {
            this.product = product;
            this.price = price;
            this.unit = unit;
            this.dailyChange = dailyChange;
            this.isUp = dailyChange >= 0;
        }

        public String getProduct() {
            return product;
        }

        public double getPrice() {
            return price;
        }

        public String getUnit() {
            return unit;
        }

        public double getDailyChange() {
            return dailyChange;
        }

        public boolean isUp() {
            return isUp;
        }

        public String getFormattedPrice() {
            return String.format("%.2f %s", price, unit);
        }

        public String getTrendIcon() {
            return isUp ? "📈" : "📉";
        }
    }

    /**
     * Gets today's estimated price for a specific product.
     * 
     * @param productName The product to get price for
     * @return TodayPrice object with price details
     */
    public TodayPrice getTodayPrice(String productName) {
        List<ExportRecord> records = csvLoader.getRecordsByProduct(productName);

        if (records.isEmpty()) {
            return new TodayPrice(productName, 0, getUnit(productName), 0);
        }

        // Sort by year (most recent last)
        records.sort((a, b) -> Integer.compare(a.getYear(), b.getYear()));

        // Get the most recent record (2024)
        ExportRecord latestRecord = records.get(records.size() - 1);

        // Calculate base price per unit
        double basePricePerKg = calculatePricePerKg(latestRecord);

        // Convert to per liter for olive oil
        double basePrice;
        if (isOliveOil(productName)) {
            basePrice = basePricePerKg * OLIVE_OIL_DENSITY;
        } else {
            basePrice = basePricePerKg;
        }

        // Calculate average yearly growth rate
        double avgGrowthRate = calculateAverageGrowthRate(records);

        // Calculate daily growth rate (yearly rate / 365)
        double dailyGrowthRate = avgGrowthRate / 365.0;

        // Calculate days since start of 2025
        LocalDate today = LocalDate.now();
        int dayOfYear = today.getDayOfYear();

        // Apply growth for days elapsed in current year
        double todayPrice = basePrice * Math.pow(1 + dailyGrowthRate / 100, dayOfYear);

        // Simulate daily change (small random variation based on trend)
        double dailyChange = dailyGrowthRate * (0.8 + Math.random() * 0.4);

        return new TodayPrice(
                productName,
                Math.round(todayPrice * 100.0) / 100.0,
                getUnit(productName),
                Math.round(dailyChange * 1000.0) / 1000.0);
    }

    /**
     * Gets today's prices for ALL products.
     * 
     * @return Array of TodayPrice for each product
     */
    public TodayPrice[] getAllTodayPrices() {
        String[] products = {
                "Huiles d'olive",
                "Poissons crustaces et mollusques",
                "Dattes",
                "Agrumes"
        };

        TodayPrice[] prices = new TodayPrice[products.length];
        for (int i = 0; i < products.length; i++) {
            prices[i] = getTodayPrice(products[i]);
        }

        return prices;
    }

    /**
     * Calculates price per kilogram from export data.
     * 
     * Formula: (Value in MD × 1,000,000 TND) / (Quantity × 1,000,000 kg)
     * = Value_MD / Quantity (TND per kg)
     */
    private double calculatePricePerKg(ExportRecord record) {
        if (record.getQuantityThousandTons() == 0) {
            return 0;
        }
        // Value is in Million Dinars, Quantity is in Thousand Tons
        // 1 MD = 1,000,000 TND, 1 Thousand Tons = 1,000,000 kg
        // So: (Value_MD × 1,000,000) / (Qty × 1,000,000) = Value_MD / Qty
        return record.getValueMD() / record.getQuantityThousandTons();
    }

    /**
     * Calculates average yearly growth rate from historical data.
     */
    private double calculateAverageGrowthRate(List<ExportRecord> records) {
        if (records.size() < 2)
            return 0;

        double totalGrowth = 0;
        int count = 0;

        for (int i = 0; i < records.size() - 1; i++) {
            ExportRecord current = records.get(i);
            ExportRecord next = records.get(i + 1);

            if (next.getYear() == current.getYear() + 1) {
                double currentPrice = calculatePricePerKg(current);
                double nextPrice = calculatePricePerKg(next);

                if (currentPrice > 0) {
                    double growth = ((nextPrice - currentPrice) / currentPrice) * 100;
                    totalGrowth += growth;
                    count++;
                }
            }
        }

        return count > 0 ? totalGrowth / count : 0;
    }

    /**
     * Gets the appropriate unit for a product.
     */
    public String getUnit(String productName) {
        return isOliveOil(productName) ? "TND/L" : "TND/kg";
    }

    /**
     * Checks if product is olive oil.
     */
    private boolean isOliveOil(String productName) {
        return productName.toLowerCase().contains("olive") ||
                productName.toLowerCase().contains("huile");
    }

    /**
     * Gets a short display name for a product.
     */
    public String getShortName(String productName) {
        if (productName.contains("olive"))
            return "🫒 Olive Oil";
        if (productName.contains("Poissons"))
            return "🐟 Seafood";
        if (productName.contains("Dattes"))
            return "🌴 Dates";
        if (productName.contains("Agrumes"))
            return "🍊 Citrus";
        return productName;
    }
}
