package utils;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class SceneNavigator {

    public static boolean switchTo(Stage stage, String fxmlPath) {
        try {
            // تأكد أن المسار يبدأ بـ "/" (مثلاً "/views/patients.fxml")
            var url = SceneNavigator.class.getResource(fxmlPath);
            if (url == null) {
                utils.Alerts.error("Error", "FXML not found on classpath: " + fxmlPath);
                return false;
            }

            Parent root = FXMLLoader.load(url);
            Scene scene = new Scene(root, 1280, 720);

            var css = SceneNavigator.class.getResource("/assets/style.css");
            if (css != null) scene.getStylesheets().add(css.toExternalForm());

            stage.setScene(scene);
            stage.setMinWidth(1200);
            stage.setMinHeight(680);
            stage.centerOnScreen();
            stage.show();
            return true;

        } catch (Exception e) {
            e.printStackTrace(); // مهم: راقب الـ Output لتشوف "Caused by"
            utils.Alerts.error("Error", "Failed to open screen:\n" +
                    e.getClass().getSimpleName() + ": " + e.getMessage());
            return false;
        }
    }
}
