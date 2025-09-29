package controllers;

import dao.UsersDAO;
import javafx.fxml.FXML;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import utils.Alerts;
import utils.SceneNavigator;

public class SignupController {

    @FXML
    private TextField firstNameField;
    @FXML
    private TextField lastNameField;
    @FXML
    private TextField emailField;
    @FXML
    private PasswordField passwordField;
    @FXML
    private PasswordField confirmPasswordField;

    private final UsersDAO usersDAO = new UsersDAO();

    @FXML
    private void initialize() {
        // init if needed
    }

    @FXML
    private void onSignup() {
        String first = safe(firstNameField.getText());
        String last  = safe(lastNameField.getText());
        String email = safe(emailField.getText());
        String pass  = safe(passwordField.getText());
        String conf  = safe(confirmPasswordField.getText());

        // validation
        if (isBlank(first) || isBlank(last) || isBlank(email) || isBlank(pass) || isBlank(conf)) {
            Alerts.warn("Validation", "Please fill in all fields.");
            return;
        }
        if (!pass.equals(conf)) {
            Alerts.warn("Validation", "Passwords do not match.");
            return;
        }
        if (!isValidEmail(email)) {
            Alerts.warn("Validation", "Invalid email format.");
            return;
        }

        try {
            boolean okSignup = usersDAO.signup(first, last, email, pass);
            if (okSignup) {
                Alerts.info("Success", "Account created successfully. You can log in now.");
                Stage stage = (Stage) firstNameField.getScene().getWindow();
                boolean ok = SceneNavigator.switchTo(stage, "/views/Login.fxml");
                if (!ok) {
                    Alerts.error("Error", "Failed to open the Login screen.");
                }
            } else {
                // DAO already shows specific alerts; provide a generic fallback:
                Alerts.warn("Validation", "Email already exists. Please use a different email.");
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            Alerts.error("Error", "An error occurred while creating the account:\n" + ex.getMessage());
        }
    }

    @FXML
    private void onGoToLogin() {
        Stage stage = (Stage) firstNameField.getScene().getWindow();
        boolean ok = SceneNavigator.switchTo(stage, "/views/Login.fxml");
        if (!ok) {
            Alerts.error("Error", "Failed to open the Login screen.");
        }
    }

    // ===== Helpers =====
    private static String safe(String s) {
        return s == null ? "" : s.trim();
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    private static boolean isValidEmail(String email) {
        // simple sanity check; keep consistent with your needs
        return email != null && email.contains("@") && email.contains(".") && email.length() >= 5;
    }
}
