package controllers;

import dao.UsersDAO;
import javafx.fxml.FXML;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import utils.Alerts;
import utils.SceneNavigator;

public class LoginController {

    @FXML
    private TextField emailField;
    @FXML
    private PasswordField passwordField;

    private final UsersDAO usersDAO = new UsersDAO();

    @FXML
    private void initialize() {
        // init if needed
    }

    @FXML
    private void onLogin() {
        String email = safe(emailField.getText());
        String pass  = safe(passwordField.getText());

        if (isBlank(email) || isBlank(pass)) {
            Alerts.warn("Validation", "Please enter both email and password.");
            return;
        }

        try {
            String firstName = usersDAO.login(email, pass);
            if (firstName != null) {
                utils.Session.setFirstName(firstName);
                Stage stage = (Stage) emailField.getScene().getWindow();
                // adjust path if different in your project
                boolean ok = SceneNavigator.switchTo(stage, "/views/Dashboard.fxml");
                if (!ok) {
                    Alerts.error("Error", "Failed to open the Dashboard screen.");
                }
            } else {
                Alerts.error("Login Failed", "Invalid email or password.");
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            Alerts.error("Error", "An error occurred during login:\n" + ex.getMessage());
        }
    }

    @FXML
    private void onGoToSignup() {
        Stage stage = (Stage) emailField.getScene().getWindow();
        boolean ok = SceneNavigator.switchTo(stage, "/views/Signup.fxml");
        if (!ok) {
            Alerts.error("Error", "Failed to open the Signup screen.");
        }
    }

    // ===== Helpers =====
    private static String safe(String s) {
        return s == null ? "" : s.trim();
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
