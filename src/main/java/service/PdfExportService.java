package service;

import com.itextpdf.io.image.ImageData;
import com.itextpdf.io.image.ImageDataFactory;
import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.*;
import com.itextpdf.layout.properties.HorizontalAlignment;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import javafx.embed.swing.SwingFXUtils;
import javafx.scene.SnapshotParameters;
import javafx.scene.chart.Chart;
import javafx.scene.image.WritableImage;
import model.ExportRecord;
import model.PredictionResult;

import javax.imageio.ImageIO;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * PdfExportService generates professional PDF reports.
 * 
 * Features:
 * - No emojis (clean professional look)
 * - Tables with data
 * - Embedded charts as images
 * - Statistics summary
 */
public class PdfExportService {

        // Colors
        private static final DeviceRgb HEADER_COLOR = new DeviceRgb(44, 62, 80);
        private static final DeviceRgb ACCENT_COLOR = new DeviceRgb(41, 128, 185);
        private static final DeviceRgb LIGHT_GRAY = new DeviceRgb(236, 240, 241);

        /**
         * Exports a complete report to PDF.
         * 
         * @param filePath        Where to save the PDF
         * @param product         Product name
         * @param records         Historical data
         * @param predictions     Future predictions
         * @param aiAnalysis      AI-generated text
         * @param trendChart      The trend chart to embed
         * @param predictionChart The prediction chart to embed
         */
        public void exportToPdf(String filePath,
                        String product,
                        List<ExportRecord> records,
                        List<PredictionResult> predictions,
                        String aiAnalysis,
                        Chart trendChart,
                        Chart predictionChart) throws Exception {

                // Create PDF writer and document
                PdfWriter writer = new PdfWriter(filePath);
                PdfDocument pdf = new PdfDocument(writer);
                Document document = new Document(pdf, PageSize.A4);
                document.setMargins(40, 40, 40, 40);

                // Add content
                addTitle(document, product);
                addGenerationInfo(document);
                addExecutiveSummary(document, records, predictions);
                addHistoricalDataTable(document, records);
                addPredictionsTable(document, predictions);
                addAIAnalysis(document, aiAnalysis);

                document.close();
                System.out.println("PDF exported successfully to: " + filePath);
        }

        private void addTitle(Document document, String product) {
                // Main title
                Paragraph title = new Paragraph("TUNISIAN EXPORT ANALYSIS REPORT")
                                .setFontSize(24)
                                .setBold()
                                .setFontColor(HEADER_COLOR)
                                .setTextAlignment(TextAlignment.CENTER)
                                .setMarginBottom(5);
                document.add(title);

                // Product subtitle
                Paragraph subtitle = new Paragraph("Product: " + product)
                                .setFontSize(16)
                                .setFontColor(ACCENT_COLOR)
                                .setTextAlignment(TextAlignment.CENTER)
                                .setMarginBottom(20);
                document.add(subtitle);

                // Divider
                document.add(new Paragraph("_".repeat(80))
                                .setFontColor(LIGHT_GRAY)
                                .setTextAlignment(TextAlignment.CENTER)
                                .setMarginBottom(20));
        }

        private void addGenerationInfo(Document document) {
                String date = LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMMM yyyy"));
                Paragraph info = new Paragraph("Report generated on: " + date)
                                .setFontSize(10)
                                .setFontColor(ColorConstants.GRAY)
                                .setTextAlignment(TextAlignment.RIGHT)
                                .setMarginBottom(20);
                document.add(info);
        }

        private void addExecutiveSummary(Document document, List<ExportRecord> records,
                        List<PredictionResult> predictions) {
                // Section header
                document.add(createSectionHeader("EXECUTIVE SUMMARY"));

                if (records.isEmpty()) {
                        document.add(new Paragraph("No data available."));
                        return;
                }

                // Calculate statistics
                double totalValue = records.stream().mapToDouble(ExportRecord::getValueMD).sum();
                double avgValue = totalValue / records.size();
                ExportRecord maxRecord = records.stream()
                                .max((a, b) -> Double.compare(a.getValueMD(), b.getValueMD()))
                                .orElse(null);
                ExportRecord minRecord = records.stream()
                                .min((a, b) -> Double.compare(a.getValueMD(), b.getValueMD()))
                                .orElse(null);

                // First and last for growth
                ExportRecord first = records.get(0);
                ExportRecord last = records.get(records.size() - 1);
                double overallGrowth = ((last.getValueMD() - first.getValueMD()) / first.getValueMD()) * 100;

                // Create summary table
                Table summaryTable = new Table(UnitValue.createPercentArray(new float[] { 1, 1 }))
                                .setWidth(UnitValue.createPercentValue(100))
                                .setMarginBottom(20);

                addSummaryRow(summaryTable, "Analysis Period", first.getYear() + " - " + last.getYear());
                addSummaryRow(summaryTable, "Total Records", String.valueOf(records.size()));
                addSummaryRow(summaryTable, "Total Export Value", String.format("%.2f Million Dinars", totalValue));
                addSummaryRow(summaryTable, "Average Annual Value", String.format("%.2f Million Dinars", avgValue));

                if (maxRecord != null) {
                        addSummaryRow(summaryTable, "Best Year",
                                        maxRecord.getYear() + " (" + String.format("%.2f MD", maxRecord.getValueMD())
                                                        + ")");
                }
                if (minRecord != null) {
                        addSummaryRow(summaryTable, "Lowest Year",
                                        minRecord.getYear() + " (" + String.format("%.2f MD", minRecord.getValueMD())
                                                        + ")");
                }
                addSummaryRow(summaryTable, "Overall Growth", String.format("%+.1f%%", overallGrowth));

                if (!predictions.isEmpty()) {
                        PredictionResult nextYear = predictions.get(0);
                        addSummaryRow(summaryTable, "Next Year Forecast (" + nextYear.getPredictedYear() + ")",
                                        String.format("%.2f MD (Confidence: %.0f%%)",
                                                        nextYear.getPredictedValueMD(),
                                                        nextYear.getConfidence() * 100));
                }

                document.add(summaryTable);
        }

        private void addSummaryRow(Table table, String label, String value) {
                table.addCell(new Cell().add(new Paragraph(label).setBold())
                                .setBackgroundColor(LIGHT_GRAY)
                                .setPadding(8));
                table.addCell(new Cell().add(new Paragraph(value))
                                .setPadding(8));
        }

        private void addHistoricalDataTable(Document document, List<ExportRecord> records) {
                document.add(createSectionHeader("HISTORICAL DATA"));

                Table table = new Table(UnitValue.createPercentArray(new float[] { 1, 2, 1.5f, 1.5f }))
                                .setWidth(UnitValue.createPercentValue(100))
                                .setMarginBottom(20);

                // Header row
                String[] headers = { "Year", "Product", "Value (MD)", "Quantity (kT)" };
                for (String header : headers) {
                        table.addHeaderCell(new Cell()
                                        .add(new Paragraph(header).setBold().setFontColor(ColorConstants.WHITE))
                                        .setBackgroundColor(HEADER_COLOR)
                                        .setPadding(8)
                                        .setTextAlignment(TextAlignment.CENTER));
                }

                // Data rows (show last 10 years for brevity)
                int startIdx = Math.max(0, records.size() - 10);
                for (int i = startIdx; i < records.size(); i++) {
                        ExportRecord r = records.get(i);
                        boolean isEven = (i - startIdx) % 2 == 0;
                        DeviceRgb bgColor = isEven ? new DeviceRgb(255, 255, 255) : LIGHT_GRAY;

                        table.addCell(new Cell().add(new Paragraph(String.valueOf(r.getYear())))
                                        .setBackgroundColor(bgColor).setPadding(5)
                                        .setTextAlignment(TextAlignment.CENTER));
                        table.addCell(new Cell().add(new Paragraph(r.getProduct()))
                                        .setBackgroundColor(bgColor).setPadding(5));
                        table.addCell(new Cell().add(new Paragraph(String.format("%.2f", r.getValueMD())))
                                        .setBackgroundColor(bgColor).setPadding(5)
                                        .setTextAlignment(TextAlignment.RIGHT));
                        table.addCell(new Cell().add(new Paragraph(String.format("%.2f", r.getQuantityThousandTons())))
                                        .setBackgroundColor(bgColor).setPadding(5)
                                        .setTextAlignment(TextAlignment.RIGHT));
                }

                document.add(table);
        }

        private void addPredictionsTable(Document document, List<PredictionResult> predictions) {
                document.add(createSectionHeader("FUTURE PREDICTIONS"));

                if (predictions.isEmpty()) {
                        document.add(new Paragraph("No predictions available."));
                        return;
                }

                Table table = new Table(UnitValue.createPercentArray(new float[] { 1, 2, 1.5f, 2 }))
                                .setWidth(UnitValue.createPercentValue(100))
                                .setMarginBottom(20);

                // Header row
                String[] headers = { "Year", "Predicted Value (MD)", "Confidence", "Method" };
                for (String header : headers) {
                        table.addHeaderCell(new Cell()
                                        .add(new Paragraph(header).setBold().setFontColor(ColorConstants.WHITE))
                                        .setBackgroundColor(ACCENT_COLOR)
                                        .setPadding(8)
                                        .setTextAlignment(TextAlignment.CENTER));
                }

                // Data rows
                for (int i = 0; i < predictions.size(); i++) {
                        PredictionResult p = predictions.get(i);
                        boolean isEven = i % 2 == 0;
                        DeviceRgb bgColor = isEven ? new DeviceRgb(255, 255, 255) : LIGHT_GRAY;

                        table.addCell(new Cell().add(new Paragraph(String.valueOf(p.getPredictedYear())))
                                        .setBackgroundColor(bgColor).setPadding(5)
                                        .setTextAlignment(TextAlignment.CENTER));
                        table.addCell(new Cell().add(new Paragraph(String.format("%.2f", p.getPredictedValueMD())))
                                        .setBackgroundColor(bgColor).setPadding(5)
                                        .setTextAlignment(TextAlignment.RIGHT));
                        table.addCell(new Cell().add(new Paragraph(String.format("%.0f%%", p.getConfidence() * 100)))
                                        .setBackgroundColor(bgColor).setPadding(5)
                                        .setTextAlignment(TextAlignment.CENTER));
                        table.addCell(new Cell().add(new Paragraph(p.getMethod()))
                                        .setBackgroundColor(bgColor).setPadding(5));
                }

                document.add(table);
        }

        private void addChartImage(Document document, Chart chart, String title) {
                try {
                        document.add(createSectionHeader(title.toUpperCase()));

                        // Take snapshot of the chart
                        WritableImage snapshot = chart.snapshot(new SnapshotParameters(), null);

                        // Convert to bytes
                        ByteArrayOutputStream baos = new ByteArrayOutputStream();
                        ImageIO.write(SwingFXUtils.fromFXImage(snapshot, null), "png", baos);
                        byte[] imageBytes = baos.toByteArray();

                        // Add to PDF
                        ImageData imageData = ImageDataFactory.create(imageBytes);
                        Image image = new Image(imageData)
                                        .setWidth(UnitValue.createPercentValue(100))
                                        .setHorizontalAlignment(HorizontalAlignment.CENTER)
                                        .setMarginBottom(20);

                        document.add(image);

                } catch (Exception e) {
                        System.err.println("Could not add chart to PDF: " + e.getMessage());
                        document.add(new Paragraph("[Chart could not be embedded]")
                                        .setFontColor(ColorConstants.GRAY)
                                        .setItalic());
                }
        }

        private void addAIAnalysis(Document document, String aiAnalysis) {
                document.add(createSectionHeader("AI-GENERATED MARKET ANALYSIS"));

                if (aiAnalysis == null || aiAnalysis.isEmpty()) {
                        document.add(new Paragraph("No AI analysis available."));
                        return;
                }

                // Clean the text (remove emojis and special characters)
                String cleanText = cleanText(aiAnalysis);

                // Create a styled paragraph
                Paragraph analysis = new Paragraph(cleanText)
                                .setFontSize(11)
                                .setTextAlignment(TextAlignment.JUSTIFIED)
                                .setBackgroundColor(new DeviceRgb(232, 248, 245))
                                .setPadding(15)
                                .setMarginBottom(20);

                document.add(analysis);
        }

        private String cleanText(String text) {
                // Remove emojis and special unicode characters
                return text
                                .replaceAll("[\\x{1F600}-\\x{1F64F}]", "") // Emoticons
                                .replaceAll("[\\x{1F300}-\\x{1F5FF}]", "") // Symbols & Pictographs
                                .replaceAll("[\\x{1F680}-\\x{1F6FF}]", "") // Transport
                                .replaceAll("[\\x{1F1E0}-\\x{1F1FF}]", "") // Flags
                                .replaceAll("[\\x{2600}-\\x{26FF}]", "") // Misc symbols
                                .replaceAll("[\\x{2700}-\\x{27BF}]", "") // Dingbats
                                .replaceAll("===", "")
                                .replaceAll("---", "")
                                .replaceAll("\\[Report generated.*\\]", "")
                                .trim();
        }

        private Paragraph createSectionHeader(String title) {
                return new Paragraph(title)
                                .setFontSize(14)
                                .setBold()
                                .setFontColor(HEADER_COLOR)
                                .setMarginTop(20)
                                .setMarginBottom(10)
                                .setBorderBottom(new com.itextpdf.layout.borders.SolidBorder(ACCENT_COLOR, 2));
        }
}
