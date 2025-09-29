package utils;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar.ButtonData;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DialogPane;

public class Alerts {

    // واجهات خاصة بالرسائل
    public static void info(String title, String message) {
        show(Alert.AlertType.INFORMATION, title, message);
    }

    public static void warn(String title, String message) {
        show(Alert.AlertType.WARNING, title, message);
    }

    public static void error(String title, String message) {
        show(Alert.AlertType.ERROR, title, message);
    }

    // رسالة تأكيد تعرض Confirm Dialog وتعيد true إذا ضغط المستخدم OK
    public static boolean confirm(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);

        // ترتيب الأزرار (Cancel يسار، OK يمين)
        ButtonType cancel = new ButtonType("Cancel", ButtonData.CANCEL_CLOSE);
        ButtonType ok = new ButtonType("OK", ButtonData.OK_DONE);
        alert.getButtonTypes().setAll(cancel, ok);

        style(alert);
        return alert.showAndWait().filter(bt -> bt == ok).isPresent();
    }

    // إظهار Alert عام (معلومات/تحذير/خطأ) مع ستايل موحد
    private static void show(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);   
        alert.setContentText(message);
        style(alert);
        alert.showAndWait();
    }

    // إضافة ستايل خاص  
    private static void style(Alert alert) {
        DialogPane dp = alert.getDialogPane();
        try {
            dp.getStylesheets().add(
                    Alerts.class.getResource("/assets/style.css").toExternalForm()
            );
        } catch (Exception ignored) {
        }
        dp.getStyleClass().add("app-dialog"); 
    }
}
