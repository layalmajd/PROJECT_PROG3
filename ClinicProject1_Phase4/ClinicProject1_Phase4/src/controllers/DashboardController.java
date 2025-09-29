package controllers;

import dao.AppointmentsDAO;
import dao.DoctorsDAO;
import dao.PatientsDAO;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.stage.Stage;
import utils.SceneNavigator;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public class DashboardController {

    // عدّلي المسارات إذا لزم
    private static final String PATH_PATIENTS     = "/views/patients.fxml";
    private static final String PATH_DOCTORS      = "/views/doctors.fxml";
    private static final String PATH_APPOINTMENTS = "/views/appointments.fxml";
    private static final String PATH_LOGIN        = "/views/login.fxml";

    @FXML private Label welcomeTitle;
    @FXML private Label patientsCount;
    @FXML private Label doctorsCount;
    @FXML private Label todayCount;
    @FXML private Label upcomingCount;

    private final PatientsDAO patientsDAO = new PatientsDAO();
    private final DoctorsDAO doctorsDAO   = new DoctorsDAO();
    private final AppointmentsDAO apptDAO = new AppointmentsDAO();

    private static final DateTimeFormatter ISO = DateTimeFormatter.ISO_DATE; // yyyy-MM-dd

    @FXML
    public void initialize() {
        // Welcome message with user name from Session
        if (welcomeTitle != null) {
            String name = utils.Session.getFirstName();
            welcomeTitle.setText(
                (name == null || name.isBlank()) ? "Welcome!" : ("Welcome, " + name + "!")
            );
        }

        // Patients / Doctors counts
        int pCount = safeSizePatients();
        int dCount = safeSizeDoctors();

        // Appointments counts (today + upcoming)
        var all = apptDAO.listAll();
        LocalDate today = LocalDate.now();

        long todayAppts = all.stream().filter(a -> isSameDate(a.date, today)).count();
        long upcomingAppts = all.stream().filter(a -> isAfterDate(a.date, today)).count();

        if (patientsCount != null) patientsCount.setText(String.valueOf(pCount));
        if (doctorsCount  != null) doctorsCount.setText(String.valueOf(dCount));
        if (todayCount    != null) todayCount.setText(String.valueOf(todayAppts));
        if (upcomingCount != null) upcomingCount.setText(String.valueOf(upcomingAppts));
    }

    // ========= Navigation =========
    @FXML private void goPatients(ActionEvent e){ SceneNavigator.switchTo(stageFrom(e), PATH_PATIENTS); }
    @FXML private void goDoctors(ActionEvent e){ SceneNavigator.switchTo(stageFrom(e), PATH_DOCTORS); }
    @FXML private void goAppointments(ActionEvent e){ SceneNavigator.switchTo(stageFrom(e), PATH_APPOINTMENTS); }
    @FXML private void logout(ActionEvent e){ 
        utils.Session.clear(); // نفضي الجلسة عند الخروج
        SceneNavigator.switchTo(stageFrom(e), PATH_LOGIN);
    }

    // ========= Helpers =========
    private Stage stageFrom(ActionEvent e) {
        return (Stage) ((Node) e.getSource()).getScene().getWindow();
    }

    private int safeSizePatients() {
        try {
            return patientsDAO.listAll().size();
        } catch (Exception ex) {
            return 0;
        }
    }

    private int safeSizeDoctors() {
        try {
            return doctorsDAO.listAll().size();
        } catch (Exception ex) {
            return 0;
        }
    }

    private static boolean isSameDate(String dateStr, LocalDate target) {
        LocalDate d = parseDate(dateStr);
        return d != null && d.isEqual(target);
    }

    private static boolean isAfterDate(String dateStr, LocalDate target) {
        LocalDate d = parseDate(dateStr);
        return d != null && d.isAfter(target);
    }

    private static LocalDate parseDate(String s) {
        if (s == null || s.isBlank()) return null;
        try {
            return LocalDate.parse(s.trim(), ISO);
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
