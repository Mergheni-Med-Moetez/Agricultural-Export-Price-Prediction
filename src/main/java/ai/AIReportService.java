package ai;

import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.ollama.OllamaChatModel;
import model.ExportRecord;
import model.PredictionResult;

import java.time.Duration;
import java.util.List;

/**
 * AIReportService generates intelligent text reports using AI
 * (Ollama/LangChain4j).
 * 
 * HOW IT WORKS:
 * 1. We prepare data (statistics, predictions) as text
 * 2. We send a "prompt" (question) to the AI with this data
 * 3. The AI generates a human-readable market analysis report
 * 
 * REQUIREMENTS:
 * - Ollama must be installed and running
 * - A model must be downloaded (e.g., llama3.2)
 * 
 * FALLBACK:
 * If Ollama is not available, we use a simple template-based report instead.
 */
public class AIReportService {

    // The AI model we'll use to generate text
    private ChatLanguageModel chatModel;

    // Whether AI is available
    private boolean aiAvailable;

    /**
     * Creates the AI service and tries to connect to Ollama.
     */
    public AIReportService() {
        try {
            // Try to connect to Ollama running on localhost
            // Ollama runs on port 11434 by default
            this.chatModel = OllamaChatModel.builder()
                    .baseUrl("http://localhost:11434") // Ollama server URL
                    .modelName("llama3.2") // The AI model to use
                    .timeout(Duration.ofSeconds(120)) // Wait up to 2 minutes for response
                    .build();

            // Test if connection works
            String testResponse = chatModel.generate("Say 'OK' if you can hear me.");
            if (testResponse != null && !testResponse.isEmpty()) {
                this.aiAvailable = true;
                System.out.println("✓ AI Service connected to Ollama successfully!");
            } else {
                this.aiAvailable = false;
            }

        } catch (Exception e) {
            // Ollama not available, use fallback
            this.aiAvailable = false;
            System.out.println("⚠ Ollama not available. Using template-based reports.");
            System.out.println("  To enable AI: Start Ollama and run 'ollama pull llama3.2'");
        }
    }

    /**
     * Generates a market analysis report for the given data.
     * 
     * @param records     Historical export records
     * @param predictions Future predictions
     * @param productName The product being analyzed
     * @return A text report with market analysis
     */
    public String generateMarketReport(List<ExportRecord> records,
            List<PredictionResult> predictions,
            String productName) {
        if (aiAvailable) {
            return generateAIReport(records, predictions, productName);
        } else {
            return generateTemplateReport(records, predictions, productName);
        }
    }

    /**
     * Generates a report using AI (Ollama).
     * 
     * This method:
     * 1. Prepares the data as text
     * 2. Creates a prompt (instructions for the AI)
     * 3. Sends to Ollama and gets the response
     */
    private String generateAIReport(List<ExportRecord> records,
            List<PredictionResult> predictions,
            String productName) {
        // Build the data summary for the AI
        StringBuilder dataSummary = new StringBuilder();
        dataSummary.append("Historical Export Data for ").append(productName).append(":\n");

        for (ExportRecord record : records) {
            dataSummary.append(String.format("- Year %d: %.1f Million Dinars, %.1f thousand tons%n",
                    record.getYear(), record.getValueMD(), record.getQuantityThousandTons()));
        }

        dataSummary.append("\nPredictions:\n");
        for (PredictionResult pred : predictions) {
            dataSummary.append(String.format("- Year %d (predicted): %.1f Million Dinars%n",
                    pred.getPredictedYear(), pred.getPredictedValueMD()));
        }

        // Create the prompt for the AI
        // A prompt is like giving instructions to the AI
        String prompt = """
                You are an economic analyst specializing in Tunisian exports.

                Based on the following data, write a brief market analysis report in English.
                Keep it simple and easy to understand (suitable for a student presentation).

                Include:
                1. A summary of the export trend (growing, declining, stable)
                2. The best and worst years
                3. A brief comment on the predictions
                4. One recommendation for Tunisian exporters

                Keep the report under 200 words.

                DATA:
                """ + dataSummary.toString();

        try {
            // Send to AI and get response
            String aiResponse = chatModel.generate(prompt);
            return "=== AI-Generated Market Report ===\n\n" + aiResponse;

        } catch (Exception e) {
            System.err.println("AI generation failed: " + e.getMessage());
            return generateTemplateReport(records, predictions, productName);
        }
    }

    /**
     * Generates a simple template-based report (fallback when AI not available).
     * 
     * This uses simple logic to create a basic report.
     */
    private String generateTemplateReport(List<ExportRecord> records,
            List<PredictionResult> predictions,
            String productName) {
        StringBuilder report = new StringBuilder();
        report.append("=== Export Market Report: ").append(productName).append(" ===\n\n");

        if (records.isEmpty()) {
            report.append("No data available for analysis.\n");
            return report.toString();
        }

        // Find min, max, first, last
        ExportRecord first = records.get(0);
        ExportRecord last = records.get(records.size() - 1);
        ExportRecord max = records.stream()
                .max((a, b) -> Double.compare(a.getValueMD(), b.getValueMD()))
                .orElse(first);
        ExportRecord min = records.stream()
                .min((a, b) -> Double.compare(a.getValueMD(), b.getValueMD()))
                .orElse(first);

        // Calculate overall growth
        double overallGrowth = ((last.getValueMD() - first.getValueMD()) / first.getValueMD()) * 100;

        // Determine trend
        String trend;
        if (overallGrowth > 20) {
            trend = "strong growth";
        } else if (overallGrowth > 0) {
            trend = "moderate growth";
        } else if (overallGrowth > -20) {
            trend = "slight decline";
        } else {
            trend = "significant decline";
        }

        // Write report
        report.append("MARKET OVERVIEW\n");
        report.append("---------------\n");
        report.append(String.format("The %s export sector shows %s over the period %d-%d.%n",
                productName, trend, first.getYear(), last.getYear()));
        report.append(String.format("Overall change: %+.1f%%%n%n", overallGrowth));

        report.append("KEY STATISTICS\n");
        report.append("--------------\n");
        report.append(String.format("• Best year: %d with %.1f Million Dinars%n",
                max.getYear(), max.getValueMD()));
        report.append(String.format("• Lowest year: %d with %.1f Million Dinars%n",
                min.getYear(), min.getValueMD()));
        report.append(String.format("• Latest value (%d): %.1f Million Dinars%n%n",
                last.getYear(), last.getValueMD()));

        if (!predictions.isEmpty()) {
            report.append("FUTURE OUTLOOK\n");
            report.append("--------------\n");
            for (PredictionResult pred : predictions) {
                report.append(String.format("• %d forecast: %.1f Million Dinars (confidence: %.0f%%)%n",
                        pred.getPredictedYear(), pred.getPredictedValueMD(),
                        pred.getConfidence() * 100));
            }
            report.append("\n");
        }

        report.append("RECOMMENDATION\n");
        report.append("--------------\n");
        if (overallGrowth > 0) {
            report.append("The positive growth trend suggests continued investment in ");
            report.append(productName).append(" exports would be beneficial for Tunisia's economy.\n");
        } else {
            report.append("The sector may benefit from diversification strategies and ");
            report.append("exploring new international markets.\n");
        }

        return report.toString();
    }

    /**
     * Generates a simple summary using AI.
     * 
     * @param text Text to summarize
     * @return AI-generated summary
     */
    public String generateSummary(String text) {
        if (!aiAvailable) {
            return "Summary not available (AI offline)";
        }

        String prompt = "Summarize the following in 2-3 sentences:\n\n" + text;

        try {
            return chatModel.generate(prompt);
        } catch (Exception e) {
            return "Summary generation failed: " + e.getMessage();
        }
    }

    /**
     * Checks if AI is available.
     */
    public boolean isAIAvailable() {
        return aiAvailable;
    }
}
