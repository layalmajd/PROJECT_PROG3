package controllers;

import dao.AppointmentsDAO;
import dao.PatientsDAO;
import dao.DoctorsDAO;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;
import utils.Alerts;
import utils.SceneNavigator;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

public class AppointmentsController {

    // ====== FXML fields (as in appointments.fxml) ======
    @FXML private ComboBox<ComboItem> patientBox;
    @FXML private ComboBox<ComboItem> doctorBox;
    @FXML private DatePicker datePicker;
    @FXML private TextField timeField; // HH:mm

    // search/sort
    @FXML private TextField txtSearchName;
    @FXML private DatePicker dpSearchDate;
    @FXML private ComboBox<String> cmbSort;
    @FXML private Button btnSearch;

    // table
    @FXML private TableView<Row> table;
    @FXML private TableColumn<Row, Number> colId;
    @FXML private TableColumn<Row, String> colPatient;
    @FXML private TableColumn<Row, String> colDoctor;
    @FXML private TableColumn<Row, String> colDate;
    @FXML private TableColumn<Row, String> colTime;

    private final ObservableList<Row> data = FXCollections.observableArrayList();
    private FilteredList<Row> filtered;
    private SortedList<Row> sorted;
    private boolean customSortActive = false;

    private final AppointmentsDAO dao = new AppointmentsDAO();
    private final PatientsDAO patientsDAO = new PatientsDAO();
    private final DoctorsDAO doctorsDAO = new DoctorsDAO();

    private Row selected;

    // ====== Combo item for patients/doctors ======
    public static class ComboItem {
        public final int id;
        public final String name;
        public ComboItem(int id, String name) {
            this.id = id; this.name = name;
        }
        @Override public String toString() { return name; }
    }

    // ====== Lightweight row for table ======
    public static class Row {
        private final int id;
        private final String patient, doctor, date, time;
        public Row(int id, String patient, String doctor, String date, String time) {
            this.id = id; this.patient = patient; this.doctor = doctor; this.date = date; this.time = time;
        }
        public int getId() { return id; }
        public String getPatient() { return patient; }
        public String getDoctor() { return doctor; }
        public String getDate() { return date; }
        public String getTime() { return time; }
    }

    @FXML
    private void initialize() {
        // table columns
        colId.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getId()));
        colPatient.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPatient()));
        colDoctor.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDoctor()));
        colDate.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDate()));
        colTime.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTime()));

        // filtered/sorted without binding
        filtered = new FilteredList<>(data, r -> true);
        sorted   = new SortedList<>(filtered);
        table.setItems(sorted);

        table.comparatorProperty().addListener((obs, oldCmp, newCmp) -> {
            if (!customSortActive) sorted.setComparator(newCmp);
        });

        // sort & search options
        if (cmbSort != null && cmbSort.getItems().isEmpty()) {
            cmbSort.getItems().addAll(
                "Newest first", "Oldest first",
                "Date ↑", "Date ↓",
                "Patient A→Z", "Doctor A→Z"
            );
        }
        if (cmbSort != null)  cmbSort.valueProperty().addListener((o, ov, nv) -> applyFilters(false));
        if (txtSearchName != null) txtSearchName.textProperty().addListener((o, ov, nv) -> applyFilters(false));
        if (dpSearchDate != null)  dpSearchDate.valueProperty().addListener((o, ov, nv) -> applyFilters(false));
        if (btnSearch != null)     btnSearch.setOnAction(e -> applyFilters(true)); // show "No results found"

        // disable past dates in the picker (UI level)
        if (datePicker != null) {
            datePicker.setDayCellFactory(p -> new DateCell() {
                @Override
                public void updateItem(LocalDate item, boolean empty) {
                    super.updateItem(item, empty);
                    LocalDate today = LocalDate.now();
                    setDisable(empty || item.isBefore(today));
                }
            });
        }

        // load patient/doctor combo boxes
        loadComboBoxes();

        // load table data
        refreshTable();

        // sync selection -> form
        table.getSelectionModel().selectedItemProperty().addListener((obs, old, cur) -> {
            selected = cur;
            if (cur != null) {
                // set combos by matching name
                selectComboByName(patientBox, cur.getPatient());
                selectComboByName(doctorBox,  cur.getDoctor());
                // set date/time
                if (datePicker != null) {
                    try { datePicker.setValue(LocalDate.parse(cur.getDate())); }
                    catch (Exception ignored) { datePicker.setValue(null); }
                }
                if (timeField != null) timeField.setText(Objects.toString(cur.getTime(), ""));
            }
        });
    }

    private void loadComboBoxes() {
        var pItems = FXCollections.<ComboItem>observableArrayList();
        for (PatientsDAO.PatientRow r : patientsDAO.listAll()) {
            pItems.add(new ComboItem(r.id, r.name));
        }
        patientBox.setItems(pItems);

        var dItems = FXCollections.<ComboItem>observableArrayList();
        for (DoctorsDAO.DoctorRow r : doctorsDAO.listAll()) {
            dItems.add(new ComboItem(r.id, r.name));
        }
        doctorBox.setItems(dItems);
    }

    private void refreshTable() {
        data.clear();
        List<AppointmentsDAO.AppointmentRow> rows = dao.listAll();
        for (AppointmentsDAO.AppointmentRow r : rows) {
            data.add(new Row(r.id, r.patientName, r.doctorName, r.date, r.time));
        }
        applyFilters(false);
    }

    // ====== filtering/sorting ======
    @FXML
    private void applyFilters(boolean showNoResultsAlert) {
        if (filtered == null || sorted == null) return;

        final String q = (txtSearchName != null && txtSearchName.getText() != null)
                ? txtSearchName.getText().trim().toLowerCase() : "";
        final String dateFilter = (dpSearchDate != null && dpSearchDate.getValue() != null)
                ? dpSearchDate.getValue().toString() : "";

        filtered.setPredicate(row -> {
            boolean matchText = q.isEmpty()
                    || (row.getPatient() != null && row.getPatient().toLowerCase().contains(q))
                    || (row.getDoctor() != null && row.getDoctor().toLowerCase().contains(q));
            boolean matchDate = dateFilter.isEmpty()
                    || (row.getDate() != null && row.getDate().startsWith(dateFilter));
            return matchText && matchDate;
        });

        Comparator<Row> comp = null;
        if (cmbSort != null && cmbSort.getValue() != null) {
            switch (cmbSort.getValue()) {
                case "Newest first": comp = Comparator.comparingInt(Row::getId).reversed(); break;
                case "Oldest first": comp = Comparator.comparingInt(Row::getId); break;
                case "Date ↑":       comp = Comparator.comparing(Row::getDate, Comparator.nullsLast(String::compareTo)); break;
                case "Date ↓":       comp = Comparator.comparing(Row::getDate, Comparator.nullsLast(String::compareTo)).reversed(); break;
                case "Patient A→Z":  comp = Comparator.comparing(Row::getPatient, String.CASE_INSENSITIVE_ORDER); break;
                case "Doctor A→Z":   comp = Comparator.comparing(Row::getDoctor, String.CASE_INSENSITIVE_ORDER); break;
            }
        }

        if (comp != null) {
            customSortActive = true;
            sorted.setComparator(comp);
            table.getSortOrder().clear();
        } else {
            customSortActive = false;
            sorted.setComparator(table.getComparator());
        }

        if (showNoResultsAlert && sorted.isEmpty()) {
            Alerts.warn("Search", "No results found.");
        }
    }

    // overload for listeners
    @FXML
    private void applyFilters() { applyFilters(false); }

    // ====== CRUD handlers ======
    @FXML private void handleSchedule()          { onAdd(); }
    @FXML private void handleUpdateAppointment() { onUpdate(); }
    @FXML private void handleDeleteAppointment() { onDelete(); }
    @FXML private void handleClear()             { onClear(); }

    private void onAdd() {
        ComboItem p = patientBox.getValue();
        ComboItem d = doctorBox.getValue();
        String date = (datePicker != null && datePicker.getValue() != null) ? datePicker.getValue().toString() : "";
        String time = safe(timeField.getText());

        // validations
        if (p == null || d == null) {
            Alerts.warn("Validation", "Patient and Doctor are required.");
            return;
        }
        if (date.isBlank()) {
            Alerts.warn("Validation", "Date is required.");
            return;
        }
        if (!isValidTime(time)) {
            Alerts.warn("Validation", "Time must be in HH:mm format (e.g., 09:30).");
            return;
        }
        if (isPast(date, time)) {
            Alerts.warn("Validation", "You cannot schedule an appointment in the past.");
            return;
        }
        if (hasDoctorConflict(d.id, date, time)) {
            Alerts.error("Conflict", "This doctor already has an appointment at the same date and time.");
            return;
        }
        if (hasPatientConflict(p.id, date, time)) {
            Alerts.error("Conflict", "This patient already has an appointment at the same date and time.");
            return;
        }

        try {
            boolean ok = dao.insert(p.id, d.id, date, time);
            if (ok) {
                Alerts.info("Success", "Appointment scheduled successfully.");
                clearForm();
                refreshTable();
            } else {
                Alerts.error("Error", "Failed to add appointment.");
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            Alerts.error("Error", "An error occurred while adding the appointment:\n" + ex.getMessage());
        }
    }

    private void onUpdate() {
        if (selected == null) {
            Alerts.warn("Validation", "Please select an appointment to update.");
            return;
        }
        ComboItem p = patientBox.getValue();
        ComboItem d = doctorBox.getValue();
        String date = (datePicker != null && datePicker.getValue() != null) ? datePicker.getValue().toString() : "";
        String time = safe(timeField.getText());

        if (p == null || d == null) {
            Alerts.warn("Validation", "Patient and Doctor are required.");
            return;
        }
        if (date.isBlank()) {
            Alerts.warn("Validation", "Date is required.");
            return;
        }
        if (!isValidTime(time)) {
            Alerts.warn("Validation", "Time must be in HH:mm format (e.g., 09:30).");
            return;
        }
        if (isPast(date, time)) {
            Alerts.warn("Validation", "You cannot schedule an appointment in the past.");
            return;
        }

        // conflict checks should ignore the current appointment id
        if (hasDoctorConflict(d.id, date, time, selected.getId())) {
            Alerts.error("Conflict", "This doctor already has an appointment at the same date and time.");
            return;
        }
        if (hasPatientConflict(p.id, date, time, selected.getId())) {
            Alerts.error("Conflict", "This patient already has an appointment at the same date and time.");
            return;
        }

        try {
            boolean ok = dao.update(selected.getId(), p.id, d.id, date, time);
            if (ok) {
                Alerts.info("Success", "Appointment updated successfully.");
                clearForm();
                refreshTable();
            } else {
                Alerts.error("Error", "Failed to update appointment.");
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            Alerts.error("Error", "An error occurred while updating the appointment:\n" + ex.getMessage());
        }
    }

    private void onDelete() {
        if (selected == null) {
            Alerts.warn("Validation", "Please select an appointment to delete.");
            return;
        }
        if (!Alerts.confirm("Confirm Delete", "Are you sure you want to delete this appointment?")) {
            return;
        }

        try {
            boolean ok = dao.delete(selected.getId());
            if (ok) {
                Alerts.info("Success", "Appointment deleted successfully.");
                clearForm();
                refreshTable();
            } else {
                Alerts.error("Error", "Failed to delete appointment.");
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            Alerts.error("Error", "An error occurred while deleting the appointment:\n" + ex.getMessage());
        }
    }

    private void onClear() {
        clearForm();
        table.getSelectionModel().clearSelection();
        selected = null;
        applyFilters(false);
    }

    // ====== navigation ======
    @FXML private void goDashboard()   { switchTo("/views/dashboard.fxml"); }
    @FXML private void goPatients()    { switchTo("/views/patients.fxml"); }
    @FXML private void goDoctors()     { switchTo("/views/doctors.fxml"); }
    @FXML private void goAppointments(){ switchTo("/views/appointments.fxml"); }
    @FXML private void logout()        { switchTo("/views/login.fxml"); }

    private void switchTo(String path) {
        Stage stage = (Stage) table.getScene().getWindow();
        boolean ok = SceneNavigator.switchTo(stage, path);
        if (!ok) {
            Alerts.error("Error", "Failed to open screen: " + path);
        }
    }

    // ====== helpers ======
    private void clearForm() {
        if (patientBox != null) patientBox.getSelectionModel().clearSelection();
        if (doctorBox  != null) doctorBox.getSelectionModel().clearSelection();
        if (datePicker != null) datePicker.setValue(null);
        if (timeField  != null) timeField.clear();
        if (txtSearchName != null) txtSearchName.clear();
        if (dpSearchDate  != null) dpSearchDate.setValue(null);
        if (cmbSort != null) cmbSort.getSelectionModel().clearSelection();

        customSortActive = false;
        if (sorted != null) sorted.setComparator(table != null ? table.getComparator() : null);
    }

    private static String safe(String s) { return s == null ? "" : s.trim(); }

    private static boolean isValidTime(String hhmm) {
        if (hhmm == null || hhmm.isBlank()) return false;
        try {
            LocalTime.parse(hhmm.trim());
            return true;
        } catch (DateTimeParseException ex) {
            return false;
        }
    }

    private static boolean isPast(String date, String time) {
        try {
            LocalDate d = LocalDate.parse(date);
            LocalTime t = LocalTime.parse(time);
            var appointmentDT = d.atTime(t);
            return appointmentDT.isBefore(java.time.LocalDateTime.now());
        } catch (Exception e) {
            return false; // لو فشل البارس، نخلي التحقق الثاني يمنع عبر isValidTime/isBlank
        }
    }

    private boolean hasDoctorConflict(int doctorId, String date, String time) {
        return hasDoctorConflict(doctorId, date, time, -1);
    }

    private boolean hasDoctorConflict(int doctorId, String date, String time, int ignoreApptId) {
        for (Row r : data) {
            if (ignoreApptId != -1 && r.getId() == ignoreApptId) continue;
            if (r.getDoctor() != null && findDoctorIdByName(r.getDoctor()) == doctorId
                    && date.equals(r.getDate()) && time.equals(r.getTime())) {
                return true;
            }
        }
        return false;
    }

    private boolean hasPatientConflict(int patientId, String date, String time) {
        return hasPatientConflict(patientId, date, time, -1);
    }

    private boolean hasPatientConflict(int patientId, String date, String time, int ignoreApptId) {
        for (Row r : data) {
            if (ignoreApptId != -1 && r.getId() == ignoreApptId) continue;
            if (r.getPatient() != null && findPatientIdByName(r.getPatient()) == patientId
                    && date.equals(r.getDate()) && time.equals(r.getTime())) {
                return true;
            }
        }
        return false;
    }

    private void selectComboByName(ComboBox<ComboItem> box, String name) {
        if (box == null || name == null) return;
        for (ComboItem it : box.getItems()) {
            if (name.equals(it.name)) {
                box.getSelectionModel().select(it);
                break;
            }
        }
    }

    private int findDoctorIdByName(String name) {
        if (name == null) return -1;
        for (ComboItem it : doctorBox.getItems()) {
            if (name.equals(it.name)) return it.id;
        }
        return -1;
    }

    private int findPatientIdByName(String name) {
        if (name == null) return -1;
        for (ComboItem it : patientBox.getItems()) {
        if (name.equals(it.name)) return it.id;
        }
        return -1;
    }
}
