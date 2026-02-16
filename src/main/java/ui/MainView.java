package ui;

import ai.AIReportService;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;
import javafx.scene.web.WebView;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import model.ExportRecord;
import model.PredictionResult;
import service.CsvLoaderService;
import service.PdfExportService;
import service.PredictionService;
import service.RealTimePredictionService;
import service.StatisticsService;

import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * MainView - Modern Dashboard with PDF Export
 * 
 * Features:
 * - Sidebar Navigation with Live Prices
 * - Summary Statistics Cards
 * - Interactive Charts (Line & Bar)
 * - Prediction Table
 * - Rich HTML Reports (no emojis)
 * - PDF Export functionality
 */
public class MainView {

    // Services
    private CsvLoaderService csvLoader;
    private StatisticsService statisticsService;
    private PredictionService predictionService;
    private AIReportService aiReportService;
    private RealTimePredictionService realTimePredictionService;
    private PdfExportService pdfExportService;

    // Data
    private List<ExportRecord> allRecords;
    private String currentProduct = "All Products";
    private String lastGeneratedReport = "";

    // UI Components
    private Stage primaryStage;
    private BorderPane mainLayout;
    private Label totalValueLabel, avgGrowthLabel, bestYearLabel;
    private TableView<ExportRecord> dataTable;
    private TableView<PredictionResult> predictionTable;
    private LineChart<String, Number> trendChart;
    private BarChart<String, Number> predictionChart;
    private WebView analysisWebView;
    private Label statusLabel;
    private Button exportPdfBtn;

    // Live price labels
    private VBox livePricesPanel;

    public void show(Stage primaryStage) {
        this.primaryStage = primaryStage;
        initializeServices();
        loadData();

        mainLayout = new BorderPane();
        mainLayout.getStyleClass().add("root");

        // Build Layout Parts
        VBox sidebar = createSidebar();
        VBox contentArea = createContentArea();

        mainLayout.setLeft(sidebar);
        mainLayout.setCenter(contentArea);

        Scene scene = new Scene(mainLayout, 1200, 800);

        // Load CSS
        try {
            String cssPath = getClass().getResource("/css/style.css").toExternalForm();
            scene.getStylesheets().add(cssPath);
        } catch (Exception e) {
            System.err.println("Warning: Could not load CSS file.");
        }

        primaryStage.setTitle("Tunisian Export Intelligence Dashboard");
        primaryStage.setScene(scene);
        primaryStage.show();

        updateDashboard();
        updateLivePrices();
    }

    private void initializeServices() {
        csvLoader = new CsvLoaderService();
        statisticsService = new StatisticsService();
        predictionService = new PredictionService();
        aiReportService = new AIReportService();
        realTimePredictionService = new RealTimePredictionService();
        pdfExportService = new PdfExportService();
    }

    private void loadData() {
        allRecords = csvLoader.loadAllRecords();
    }

    // ==========================================
    // LAYOUT BUILDERS
    // ==========================================

    private VBox createSidebar() {
        VBox sidebar = new VBox(15);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPrefWidth(320);

        Label title = new Label("ExportAI Tunisia");
        title.getStyleClass().add("sidebar-title");

        // --- Live Prices Section ---
        Label livePricesLabel = new Label("TODAY'S PRICES");
        livePricesLabel.getStyleClass().add("sidebar-label");
        livePricesLabel.setStyle("-fx-text-fill: #2ecc71; -fx-font-weight: bold;");

        livePricesPanel = createLivePricesPanel();

        // --- Product Selection ---
        Label menuLabel = new Label("PRODUCT SELECTION");
        menuLabel.getStyleClass().add("sidebar-label");

        ComboBox<String> productSelector = new ComboBox<>();
        productSelector.getItems().add("All Products");
        productSelector.getItems().addAll(csvLoader.getUniqueProducts());
        productSelector.setValue("All Products");
        productSelector.setMaxWidth(Double.MAX_VALUE);
        productSelector.setOnAction(e -> {
            currentProduct = productSelector.getValue();
            updateDashboard();
        });

        // --- Actions ---
        Label actionLabel = new Label("ACTIONS");
        actionLabel.getStyleClass().add("sidebar-label");

        Button refreshBtn = new Button("Refresh Prices");
        refreshBtn.getStyleClass().add("button");
        refreshBtn.setMaxWidth(Double.MAX_VALUE);
        refreshBtn.setOnAction(e -> {
            updateDashboard();
            updateLivePrices();
        });

        Button aiReportBtn = new Button("Generate AI Report");
        aiReportBtn.getStyleClass().add("button");
        aiReportBtn.getStyleClass().add("action-button");
        aiReportBtn.setMaxWidth(Double.MAX_VALUE);
        aiReportBtn.setOnAction(e -> generateAIReport());

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        statusLabel = new Label("System Ready");
        statusLabel.setStyle("-fx-text-fill: gray; -fx-font-size: 10px;");

        // Add date label
        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy"));
        Label dateLabel = new Label("Date: " + today);
        dateLabel.setStyle("-fx-text-fill: #bdc3c7; -fx-font-size: 11px;");

        sidebar.getChildren().addAll(
                title,
                livePricesLabel, livePricesPanel,
                new Separator(),
                menuLabel, productSelector,
                actionLabel, refreshBtn, aiReportBtn,
                spacer, dateLabel, statusLabel);

        return sidebar;
    }

    private VBox createLivePricesPanel() {
        VBox panel = new VBox(8);
        panel.setStyle("-fx-background-color: rgba(46, 204, 113, 0.1); -fx-background-radius: 8; -fx-padding: 10;");
        return panel;
    }

    private void updateLivePrices() {
        livePricesPanel.getChildren().clear();

        RealTimePredictionService.TodayPrice[] prices = realTimePredictionService.getAllTodayPrices();

        for (RealTimePredictionService.TodayPrice price : prices) {
            HBox priceRow = new HBox(10);
            priceRow.setAlignment(Pos.CENTER_LEFT);

            String shortName = realTimePredictionService.getShortName(price.getProduct());
            // Remove emoji from short name for cleaner look
            shortName = shortName.replaceAll("[^a-zA-Z\\s]", "").trim();

            Label nameLabel = new Label(shortName);
            nameLabel.setStyle("-fx-text-fill: white; -fx-font-size: 12px;");
            nameLabel.setPrefWidth(100);

            Label priceLabel = new Label(price.getFormattedPrice());
            priceLabel.setStyle("-fx-text-fill: #2ecc71; -fx-font-weight: bold; -fx-font-size: 13px;");

            String trendColor = price.isUp() ? "#2ecc71" : "#e74c3c";
            String trendSign = price.isUp() ? "+" : "";
            String arrow = price.isUp() ? "^" : "v";
            Label trendLabel = new Label(arrow + " " + trendSign +
                    String.format("%.2f%%", price.getDailyChange()));
            trendLabel.setStyle("-fx-text-fill: " + trendColor + "; -fx-font-size: 10px;");

            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);

            priceRow.getChildren().addAll(nameLabel, spacer, priceLabel, trendLabel);
            livePricesPanel.getChildren().add(priceRow);
        }

        statusLabel.setText("Prices updated: " +
                LocalDate.now().format(DateTimeFormatter.ofPattern("HH:mm")));
    }

    private VBox createContentArea() {
        VBox content = new VBox(20);
        content.setPadding(new Insets(20));
        content.setStyle("-fx-background-color: #f4f6f9;");

        HBox statsCards = createStatsCards();

        TabPane tabPane = new TabPane();
        tabPane.getStyleClass().add("tab-pane");
        VBox.setVgrow(tabPane, Priority.ALWAYS);

        Tab dashboardTab = new Tab("Dashboard", createDashboardTab());
        dashboardTab.setClosable(false);

        Tab dataTab = new Tab("Raw Data", createDataTab());
        dataTab.setClosable(false);

        Tab analysisTab = new Tab("AI Analysis", createAnalysisTab());
        analysisTab.setClosable(false);

        tabPane.getTabs().addAll(dashboardTab, dataTab, analysisTab);

        content.getChildren().addAll(statsCards, tabPane);
        return content;
    }

    private HBox createStatsCards() {
        HBox cards = new HBox(20);
        cards.setAlignment(Pos.CENTER_LEFT);

        totalValueLabel = new Label("0.0 MD");
        totalValueLabel.getStyleClass().add("stat-value");
        VBox outputCard = createCard("Total Export Value", totalValueLabel, "TND");

        avgGrowthLabel = new Label("+0.0%");
        avgGrowthLabel.getStyleClass().add("stat-value");
        VBox growthCard = createCard("Avg Growth Rate", avgGrowthLabel, "%");

        bestYearLabel = new Label("2024");
        bestYearLabel.getStyleClass().add("stat-value");
        VBox bestYearCard = createCard("Best Performance", bestYearLabel, "YEAR");

        cards.getChildren().addAll(outputCard, growthCard, bestYearCard);
        return cards;
    }

    private VBox createCard(String title, Label valueLabel, String icon) {
        VBox card = new VBox(5);
        card.getStyleClass().add("stat-card");
        HBox top = new HBox(10);
        Label iconLabel = new Label("[" + icon + "]");
        iconLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #3498db;");
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("stat-title");
        top.getChildren().addAll(iconLabel, titleLabel);
        card.getChildren().addAll(top, valueLabel);
        return card;
    }

    // ==========================================
    // TAB CONTENTS
    // ==========================================

    private Node createDashboardTab() {
        GridPane grid = new GridPane();
        grid.setHgap(20);
        grid.setVgap(20);
        grid.setPadding(new Insets(20));

        // Trend Chart (Line)
        CategoryAxis xAxis = new CategoryAxis();
        NumberAxis yAxis = new NumberAxis();
        xAxis.setLabel("Year");
        yAxis.setLabel("Value (MD)");
        trendChart = new LineChart<>(xAxis, yAxis);
        trendChart.setTitle("Export Trends (2000-2024)");
        trendChart.getStyleClass().add("chart");
        trendChart.setAnimated(true);

        // Prediction Chart (Bar)
        CategoryAxis pXAxis = new CategoryAxis();
        NumberAxis pYAxis = new NumberAxis();
        pXAxis.setLabel("Year");
        pYAxis.setLabel("Projected Value (MD)");
        predictionChart = new BarChart<>(pXAxis, pYAxis);
        predictionChart.setTitle("Future Predictions (2025-2029)");
        predictionChart.getStyleClass().add("chart");

        // Prediction Table
        predictionTable = new TableView<>();
        predictionTable.getStyleClass().add("table-view");
        predictionTable.setPrefHeight(180);

        TableColumn<PredictionResult, Integer> yearCol = new TableColumn<>("Year");
        yearCol.setCellValueFactory(new PropertyValueFactory<>("predictedYear"));

        TableColumn<PredictionResult, Double> valCol = new TableColumn<>("Predicted Value (MD)");
        valCol.setCellValueFactory(new PropertyValueFactory<>("predictedValueMD"));

        TableColumn<PredictionResult, Double> confCol = new TableColumn<>("Confidence");
        confCol.setCellValueFactory(new PropertyValueFactory<>("confidence"));
        confCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(String.format("%.0f%%", item * 100));
                }
            }
        });

        TableColumn<PredictionResult, String> methodCol = new TableColumn<>("Method");
        methodCol.setCellValueFactory(new PropertyValueFactory<>("method"));

        predictionTable.getColumns().addAll(yearCol, valCol, confCol, methodCol);
        predictionTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        grid.add(trendChart, 0, 0);
        grid.add(predictionChart, 1, 0);

        Label predLabel = new Label("Prediction Detail View");
        predLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #7f8c8d;");
        VBox tableBox = new VBox(5, predLabel, predictionTable);

        grid.add(tableBox, 0, 1, 2, 1);

        GridPane.setHgrow(trendChart, Priority.ALWAYS);
        GridPane.setHgrow(predictionChart, Priority.ALWAYS);
        GridPane.setVgrow(trendChart, Priority.ALWAYS);

        return grid;
    }

    private Node createDataTab() {
        dataTable = new TableView<>();
        dataTable.getStyleClass().add("table-view");

        TableColumn<ExportRecord, Integer> yearCol = new TableColumn<>("Year");
        yearCol.setCellValueFactory(new PropertyValueFactory<>("year"));

        TableColumn<ExportRecord, String> prodCol = new TableColumn<>("Product");
        prodCol.setCellValueFactory(new PropertyValueFactory<>("product"));
        prodCol.setPrefWidth(200);

        TableColumn<ExportRecord, Double> valCol = new TableColumn<>("Value (MD)");
        valCol.setCellValueFactory(new PropertyValueFactory<>("valueMD"));

        TableColumn<ExportRecord, Double> qtyCol = new TableColumn<>("Quantity (Kt)");
        qtyCol.setCellValueFactory(new PropertyValueFactory<>("quantityThousandTons"));

        dataTable.getColumns().addAll(yearCol, prodCol, valCol, qtyCol);
        dataTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        return dataTable;
    }

    private Node createAnalysisTab() {
        VBox box = new VBox(10);
        box.setPadding(new Insets(20));

        // Header with Export PDF button
        HBox header = new HBox(20);
        header.setAlignment(Pos.CENTER_LEFT);

        Label headerLabel = new Label("AI Analysis Report");
        headerLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        exportPdfBtn = new Button("Export to PDF");
        exportPdfBtn.setStyle(
                "-fx-background-color: #e74c3c; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 20;");
        exportPdfBtn.setDisable(true); // Disabled until report is generated
        exportPdfBtn.setOnAction(e -> exportToPdf());

        header.getChildren().addAll(headerLabel, spacer, exportPdfBtn);

        // WebView for report
        analysisWebView = new WebView();
        VBox.setVgrow(analysisWebView, Priority.ALWAYS);

        String initialContent = """
                <html>
                <body style='font-family: Segoe UI, sans-serif; background-color: #f4f6f9; color: #555; padding: 20px; text-align: center;'>
                    <h2>AI Analysis Center</h2>
                    <p>Select a product from the sidebar and click <b>'Generate AI Report'</b> to see intelligent insights.</p>
                    <p style='color: #999;'>After generating a report, you can export it to PDF.</p>
                </body>
                </html>
                """;
        analysisWebView.getEngine().loadContent(initialContent);

        box.getChildren().addAll(header, analysisWebView);
        return box;
    }

    // ==========================================
    // LOGIC & UPDATES
    // ==========================================

    private void updateDashboard() {
        List<ExportRecord> filteredData;

        if (currentProduct.equals("All Products")) {
            filteredData = allRecords;
            predictionChart.setVisible(false);
            predictionTable.setVisible(false);
            trendChart.setTitle("All Products Export Trends");
        } else {
            filteredData = csvLoader.getRecordsByProduct(currentProduct);
            predictionChart.setVisible(true);
            predictionTable.setVisible(true);
            trendChart.setTitle(currentProduct + " Trends");
        }

        double totalVal = statisticsService.calculateTotalValue(filteredData);
        ExportRecord maxRec = statisticsService.findMaxValue(filteredData);

        totalValueLabel.setText(String.format("%.1f MD", totalVal));
        if (maxRec != null) {
            bestYearLabel.setText(maxRec.getYear() + " (" + maxRec.getValueMD() + ")");
        } else {
            bestYearLabel.setText("-");
        }

        if (!currentProduct.equals("All Products") && filteredData.size() > 1) {
            double growth = statisticsService.calculateGrowthRate(filteredData, currentProduct,
                    filteredData.get(0).getYear(),
                    filteredData.get(filteredData.size() - 1).getYear());
            avgGrowthLabel.setText(String.format("%+.1f%%", growth));
            avgGrowthLabel.setStyle("-fx-text-fill: " + (growth >= 0 ? "#27ae60" : "#e74c3c"));
        } else {
            avgGrowthLabel.setText("-");
        }

        updateChartsAndTable(filteredData);
        dataTable.setItems(FXCollections.observableArrayList(filteredData));
    }

    private void updateChartsAndTable(List<ExportRecord> records) {
        trendChart.getData().clear();

        if (currentProduct.equals("All Products")) {
            XYChart.Series<String, Number> series = new XYChart.Series<>();
            series.setName("Total Value");
            Map<Integer, Double> sumByYear = records.stream()
                    .collect(Collectors.groupingBy(ExportRecord::getYear,
                            Collectors.summingDouble(ExportRecord::getValueMD)));
            sumByYear.entrySet().stream()
                    .sorted(Map.Entry.comparingByKey())
                    .forEach(e -> series.getData().add(new XYChart.Data<>(String.valueOf(e.getKey()), e.getValue())));
            trendChart.getData().add(series);
        } else {
            XYChart.Series<String, Number> series = new XYChart.Series<>();
            series.setName(currentProduct);
            for (ExportRecord r : records) {
                series.getData().add(new XYChart.Data<>(String.valueOf(r.getYear()), r.getValueMD()));
            }
            trendChart.getData().add(series);
            updatePredictionView(records);
        }
    }

    private void updatePredictionView(List<ExportRecord> history) {
        predictionChart.getData().clear();

        XYChart.Series<String, Number> historySeries = new XYChart.Series<>();
        historySeries.setName("Actual");
        int startIdx = Math.max(0, history.size() - 2);
        for (int i = startIdx; i < history.size(); i++) {
            ExportRecord r = history.get(i);
            historySeries.getData().add(new XYChart.Data<>(String.valueOf(r.getYear()), r.getValueMD()));
        }

        List<PredictionResult> preds = predictionService.predictMultipleYears(history, 2025, 5);
        XYChart.Series<String, Number> predSeries = new XYChart.Series<>();
        predSeries.setName("Forecast");

        for (PredictionResult p : preds) {
            predSeries.getData().add(new XYChart.Data<>(String.valueOf(p.getPredictedYear()), p.getPredictedValueMD()));
        }
        predictionChart.getData().addAll(historySeries, predSeries);
        predictionTable.setItems(FXCollections.observableArrayList(preds));
    }

    private void generateAIReport() {
        if (currentProduct.equals("All Products")) {
            statusLabel.setText("Select a product first");
            return;
        }

        statusLabel.setText("Generating AI Report...");
        exportPdfBtn.setDisable(true);

        analysisWebView.getEngine().loadContent("""
                <html><body style='font-family: sans-serif; text-align: center; margin-top: 50px; color: #666;'>
                    <h2>Analyzing Data...</h2>
                    <div style='font-size: 20px;'>Please wait while the AI writes your report.</div>
                </body></html>
                """);

        new Thread(() -> {
            List<ExportRecord> records = csvLoader.getRecordsByProduct(currentProduct);
            List<PredictionResult> preds = predictionService.predictMultipleYears(records, 2025, 5);

            String rawReport = aiReportService.generateMarketReport(records, preds, currentProduct);
            lastGeneratedReport = rawReport;

            String htmlReport = convertToHtml(rawReport, currentProduct, records, preds);

            javafx.application.Platform.runLater(() -> {
                analysisWebView.getEngine().loadContent(htmlReport);
                statusLabel.setText("Report Generated");
                exportPdfBtn.setDisable(false);
            });
        }).start();
    }

    private String convertToHtml(String text, String product, List<ExportRecord> records,
            List<PredictionResult> predictions) {
        // Clean text - remove emojis
        String cleanText = text
                .replaceAll("[\\x{1F600}-\\x{1F64F}]", "")
                .replaceAll("[\\x{1F300}-\\x{1F5FF}]", "")
                .replaceAll("[\\x{1F680}-\\x{1F6FF}]", "")
                .replaceAll("[\\x{1F1E0}-\\x{1F1FF}]", "")
                .replaceAll("[\\x{2600}-\\x{26FF}]", "")
                .replaceAll("[\\x{2700}-\\x{27BF}]", "");

        // Calculate statistics for the report
        double totalValue = records.stream().mapToDouble(ExportRecord::getValueMD).sum();
        double avgValue = totalValue / records.size();
        ExportRecord maxRecord = records.stream()
                .max((a, b) -> Double.compare(a.getValueMD(), b.getValueMD()))
                .orElse(null);
        ExportRecord minRecord = records.stream()
                .min((a, b) -> Double.compare(a.getValueMD(), b.getValueMD()))
                .orElse(null);

        ExportRecord first = records.get(0);
        ExportRecord last = records.get(records.size() - 1);
        double overallGrowth = ((last.getValueMD() - first.getValueMD()) / first.getValueMD()) * 100;

        StringBuilder html = new StringBuilder();
        html.append("<html><head><style>");
        html.append(
                "body { font-family: 'Segoe UI', sans-serif; line-height: 1.6; color: #333; padding: 20px; background-color: #ffffff; }");
        html.append("h1 { color: #2c3e50; border-bottom: 2px solid #3498db; padding-bottom: 10px; }");
        html.append("h2 { color: #2980b9; margin-top: 25px; border-left: 4px solid #3498db; padding-left: 10px; }");
        html.append("h3 { color: #34495e; }");
        html.append(".stats-grid { display: grid; grid-template-columns: repeat(2, 1fr); gap: 15px; margin: 20px 0; }");
        html.append(".stat-box { background: #f8f9fa; border: 1px solid #e9ecef; border-radius: 8px; padding: 15px; }");
        html.append(".stat-label { color: #6c757d; font-size: 12px; text-transform: uppercase; }");
        html.append(".stat-value { color: #2c3e50; font-size: 24px; font-weight: bold; }");
        html.append(
                ".highlight { background-color: #e8f8f5; padding: 15px; border-left: 5px solid #2ecc71; margin: 20px 0; }");
        html.append(
                ".warning { background-color: #fef9e7; padding: 15px; border-left: 5px solid #f1c40f; margin: 20px 0; }");
        html.append("table { width: 100%; border-collapse: collapse; margin: 20px 0; }");
        html.append("th { background: #2c3e50; color: white; padding: 12px; text-align: left; }");
        html.append("td { padding: 10px; border-bottom: 1px solid #ddd; }");
        html.append("tr:nth-child(even) { background: #f8f9fa; }");
        html.append("</style></head><body>");

        // Title
        html.append("<h1>Market Intelligence Report: ").append(product).append("</h1>");
        html.append("<p style='color: #7f8c8d;'>Generated on ")
                .append(LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMMM yyyy"))).append("</p>");

        // Executive Summary Stats
        html.append("<h2>Executive Summary</h2>");
        html.append("<div class='stats-grid'>");
        html.append("<div class='stat-box'><div class='stat-label'>Analysis Period</div><div class='stat-value'>")
                .append(first.getYear()).append(" - ").append(last.getYear()).append("</div></div>");
        html.append("<div class='stat-box'><div class='stat-label'>Total Export Value</div><div class='stat-value'>")
                .append(String.format("%.2f MD", totalValue)).append("</div></div>");
        html.append("<div class='stat-box'><div class='stat-label'>Average Annual Value</div><div class='stat-value'>")
                .append(String.format("%.2f MD", avgValue)).append("</div></div>");
        html.append(
                "<div class='stat-box'><div class='stat-label'>Overall Growth</div><div class='stat-value' style='color:")
                .append(overallGrowth >= 0 ? "#27ae60" : "#e74c3c").append("'>")
                .append(String.format("%+.1f%%", overallGrowth)).append("</div></div>");
        html.append("</div>");

        // Best/Worst Years
        if (maxRecord != null && minRecord != null) {
            html.append("<div class='highlight'><h3>Key Findings</h3>");
            html.append("<p><strong>Best Year:</strong> ").append(maxRecord.getYear()).append(" with ")
                    .append(String.format("%.2f MD", maxRecord.getValueMD())).append(" in exports</p>");
            html.append("<p><strong>Lowest Year:</strong> ").append(minRecord.getYear()).append(" with ")
                    .append(String.format("%.2f MD", minRecord.getValueMD())).append(" in exports</p>");
            html.append("</div>");
        }

        // Historical Data Table (last 5 years)
        html.append("<h2>Recent Historical Data</h2>");
        html.append("<table><tr><th>Year</th><th>Value (MD)</th><th>Quantity (kT)</th><th>Price/kg</th></tr>");
        int startIdx = Math.max(0, records.size() - 5);
        for (int i = startIdx; i < records.size(); i++) {
            ExportRecord r = records.get(i);
            double pricePerKg = r.getQuantityThousandTons() > 0 ? r.getValueMD() / r.getQuantityThousandTons() : 0;
            html.append("<tr><td>").append(r.getYear()).append("</td>");
            html.append("<td>").append(String.format("%.2f", r.getValueMD())).append("</td>");
            html.append("<td>").append(String.format("%.2f", r.getQuantityThousandTons())).append("</td>");
            html.append("<td>").append(String.format("%.2f TND", pricePerKg)).append("</td></tr>");
        }
        html.append("</table>");

        // Predictions Table
        html.append("<h2>Future Projections</h2>");
        html.append("<table><tr><th>Year</th><th>Predicted Value (MD)</th><th>Confidence</th></tr>");
        for (PredictionResult p : predictions) {
            html.append("<tr><td>").append(p.getPredictedYear()).append("</td>");
            html.append("<td>").append(String.format("%.2f", p.getPredictedValueMD())).append("</td>");
            html.append("<td>").append(String.format("%.0f%%", p.getConfidence() * 100)).append("</td></tr>");
        }
        html.append("</table>");

        // AI Analysis
        html.append("<h2>AI Market Analysis</h2>");
        html.append("<div style='background: #f8f9fa; padding: 20px; border-radius: 8px;'>");
        html.append(cleanText.replace("\n", "<br>").replace("---", "<hr>").replace("===", ""));
        html.append("</div>");

        html.append("</body></html>");

        return html.toString();
    }

    private void exportToPdf() {
        if (currentProduct.equals("All Products")) {
            statusLabel.setText("Select a product first");
            return;
        }

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Save Report as PDF");
        fileChooser.setInitialFileName("Export_Report_" + currentProduct.replace(" ", "_") + ".pdf");
        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("PDF Files", "*.pdf"));

        File file = fileChooser.showSaveDialog(primaryStage);

        if (file != null) {
            statusLabel.setText("Exporting to PDF...");

            new Thread(() -> {
                try {
                    List<ExportRecord> records = csvLoader.getRecordsByProduct(currentProduct);
                    List<PredictionResult> preds = predictionService.predictMultipleYears(records, 2025, 5);

                    pdfExportService.exportToPdf(
                            file.getAbsolutePath(),
                            currentProduct,
                            records,
                            preds,
                            lastGeneratedReport,
                            null,
                            null);

                    javafx.application.Platform.runLater(() -> {
                        statusLabel.setText("PDF Exported: " + file.getName());

                        // Show success dialog
                        Alert alert = new Alert(Alert.AlertType.INFORMATION);
                        alert.setTitle("Export Successful");
                        alert.setHeaderText("PDF Report Exported");
                        alert.setContentText("Report saved to:\n" + file.getAbsolutePath());
                        alert.showAndWait();
                    });
                } catch (Exception e) {
                    e.printStackTrace();
                    javafx.application.Platform.runLater(() -> {
                        statusLabel.setText("PDF Export Failed");
                        Alert alert = new Alert(Alert.AlertType.ERROR);
                        alert.setTitle("Export Failed");
                        alert.setHeaderText("Could not export PDF");
                        alert.setContentText("Error: " + e.getMessage());
                        alert.showAndWait();
                    });
                }
            }).start();
        }
    }
}
