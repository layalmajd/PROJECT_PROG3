package app;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class MainApp extends Application {

    @Override
    public void start(Stage stage) throws Exception {
        //طباعة مسارات
        System.out.println("== APP START ==");
        System.out.println("CWD = " + new java.io.File(".").getAbsolutePath());
        System.out.println("DATA DIR = " + java.nio.file.Paths.get("data").toAbsolutePath());
        System.out.println("patients.txt exists? " + java.nio.file.Files.exists(java.nio.file.Paths.get("data/patients.txt")));
        System.out.println("doctors.txt exists? " + java.nio.file.Files.exists(java.nio.file.Paths.get("data/doctors.txt")));
        System.out.println("appointments.txt exists? " + java.nio.file.Files.exists(java.nio.file.Paths.get("data/appointments.txt")));

        Parent root = FXMLLoader.load(getClass().getResource("/views/login.fxml"));
        Scene scene = new Scene(root, 1280, 720);
        scene.getStylesheets().add(getClass().getResource("/assets/style.css").toExternalForm());

        stage.setTitle("Clinic Appointment Scheduler");
        stage.setScene(scene);

        stage.setMinWidth(1280);
        stage.setMinHeight(720);
        stage.centerOnScreen();
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
