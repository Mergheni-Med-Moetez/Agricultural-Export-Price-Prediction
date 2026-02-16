import javafx.application.Application;
import javafx.stage.Stage;
import ui.MainView;

/**
 * MainApp is the entry point of the application.
 * 
 * WHAT THIS CLASS DOES:
 * 1. Launches JavaFX
 * 2. Creates the main window
 * 3. Shows the user interface
 * 
 * HOW JAVAFX WORKS:
 * - JavaFX is a framework for building graphical interfaces
 * - Application is the base class for all JavaFX apps
 * - The start() method is called automatically when the app runs
 * - Stage is like the "window" of your application
 * 
 * TO RUN THIS APP:
 * Option 1: mvn javafx:run
 * Option 2: Run this class from IntelliJ
 */
public class MainApp extends Application {

    /**
     * Main method - the first method Java calls when you run the program.
     * 
     * @param args Command line arguments (we don't use these)
     */
    public static void main(String[] args) {
        System.out.println("╔════════════════════════════════════════════════════════╗");
        System.out.println("║   🇹🇳 TUNISIAN EXPORT ANALYZER - Starting...           ║");
        System.out.println("║   AI-Powered Economic Intelligence System              ║");
        System.out.println("╚════════════════════════════════════════════════════════╝");
        System.out.println();

        // This launches the JavaFX application
        // It will call the start() method below
        launch(args);
    }

    /**
     * Start method - called by JavaFX after initialization.
     * This is where we create and show our main window.
     * 
     * @param primaryStage The main window provided by JavaFX
     */
    @Override
    public void start(Stage primaryStage) {
        System.out.println("[INFO] Initializing application...");

        try {
            // Create our main view (the UI we designed)
            MainView mainView = new MainView();

            // Show the window
            mainView.show(primaryStage);

            System.out.println("[INFO] Application started successfully!");
            System.out.println("[INFO] Window is now open.");
            System.out.println();

        } catch (Exception e) {
            // If something goes wrong, print the error
            System.err.println("[ERROR] Failed to start application:");
            e.printStackTrace();

            // Show error dialog
            showErrorAlert("Application Error",
                    "Failed to start the application.",
                    e.getMessage());
        }
    }

    /**
     * Stop method - called when the application is closing.
     * Good place to clean up resources.
     */
    @Override
    public void stop() {
        System.out.println("[INFO] Application is closing...");
        System.out.println("[INFO] Goodbye! 👋");
    }

    /**
     * Shows an error alert dialog.
     * 
     * @param title   Alert window title
     * @param header  Header text
     * @param content Detailed error message
     */
    private void showErrorAlert(String title, String header, String content) {
        javafx.scene.control.Alert alert = new javafx.scene.control.Alert(
                javafx.scene.control.Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(content);
        alert.showAndWait();
    }
}
