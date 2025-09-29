package controllers;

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

import java.util.Comparator;
import java.util.List;

public class DoctorsController {

    // ===== FXML fields =====
    @FXML private TextField nameField;
    @FXML private TextField specialtyField;

    @FXML private TextField txtSearch;        // search by name/specialty
    @FXML private ComboBox<String> cmbSort;   // sort options
    @FXML private Button btnSearch;

    @FXML private TableView<Row> table;
    @FXML private TableColumn<Row, Number> colId;
    @FXML private TableColumn<Row, String> colName;
    @FXML private TableColumn<Row, String> colSpecialty;

    private final ObservableList<Row> data = FXCollections.observableArrayList();
    private FilteredList<Row> filtered;
    private SortedList<Row> sorted;

    private final DoctorsDAO dao = new DoctorsDAO();
    private Row selected = null;
    private boolean customSortActive = false;

    // lightweight row for the table
    public static class Row {
        private final int id;
        private final String name, specialty;
        public Row(int id, String name, String specialty) {
            this.id = id; this.name = name; this.specialty = specialty;
        }
        public int getId() { return id; }
        public String getName() { return name; }
        public String getSpecialty() { return specialty; }
    }

    @FXML
    private void initialize() {
        // columns binding
        colId.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getId()));
        colName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getName()));
        colSpecialty.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getSpecialty()));

        // filtered/sorted setup (no binding)
        filtered = new FilteredList<>(data, r -> true);
        sorted   = new SortedList<>(filtered);
        table.setItems(sorted);

        table.comparatorProperty().addListener((obs, oldComp, newComp) -> {
            if (!customSortActive) sorted.setComparator(newComp);
        });

        // sort & search options
        if (cmbSort != null && cmbSort.getItems().isEmpty()) {
            cmbSort.getItems().addAll(
                    "Newest first", "Oldest first",
                    "Name A→Z", "Name Z→A",
                    "Specialty A→Z", "Specialty Z→A"
            );
        }
        if (cmbSort != null) cmbSort.valueProperty().addListener((obs, o, n) -> applyFilters(false));
        if (txtSearch != null) txtSearch.textProperty().addListener((obs, o, n) -> applyFilters(false));
        if (btnSearch != null) btnSearch.setOnAction(e -> applyFilters(true));

        // load data
        refreshTable();

        // sync form on selection
        table.getSelectionModel().selectedItemProperty().addListener((obs, old, cur) -> {
            selected = cur;
            if (cur != null) {
                nameField.setText(cur.getName());
                specialtyField.setText(cur.getSpecialty());
            }
        });
    }

    private void refreshTable() {
        data.clear();
        List<DoctorsDAO.DoctorRow> rows = dao.listAll();
        for (DoctorsDAO.DoctorRow r : rows) data.add(new Row(r.id, r.name, r.specialty));
        applyFilters(false);
    }

    /** Apply filters/sorting. If showNoResultsAlert=true, show "No results found." when empty. */
    @FXML
    private void applyFilters(boolean showNoResultsAlert) {
        if (filtered == null || sorted == null) return;

        final String q = (txtSearch != null && txtSearch.getText() != null)
                ? txtSearch.getText().trim().toLowerCase() : "";

        // filter by name or specialty
        filtered.setPredicate(row -> {
            if (q.isEmpty()) return true;
            return (row.getName() != null && row.getName().toLowerCase().contains(q))
                || (row.getSpecialty() != null && row.getSpecialty().toLowerCase().contains(q));
        });

        // sort from combo
        Comparator<Row> comp = null;
        if (cmbSort != null && cmbSort.getValue() != null) {
            switch (cmbSort.getValue()) {
                case "Newest first":
                    comp = Comparator.comparingInt(Row::getId).reversed(); break;
                case "Oldest first":
                    comp = Comparator.comparingInt(Row::getId); break;
                case "Name A→Z":
                    comp = Comparator.comparing(Row::getName, String.CASE_INSENSITIVE_ORDER); break;
                case "Name Z→A":
                    comp = Comparator.comparing(Row::getName, String.CASE_INSENSITIVE_ORDER).reversed(); break;
                case "Specialty A→Z":
                    comp = Comparator.comparing(Row::getSpecialty, String.CASE_INSENSITIVE_ORDER); break;
                case "Specialty Z→A":
                    comp = Comparator.comparing(Row::getSpecialty, String.CASE_INSENSITIVE_ORDER).reversed(); break;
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

    // no-alert overload for listeners
    @FXML
    private void applyFilters() { applyFilters(false); }

    // ===== CRUD handlers (wired in FXML) =====
    @FXML private void handleAdd()    { onAdd(); }
    @FXML private void handleUpdate() { onUpdate(); }
    @FXML private void handleDelete() { onDelete(); }
    @FXML private void handleClear()  { onClear(); }

    private void onAdd() {
        String name = safe(nameField.getText());
        String spec = safe(specialtyField.getText());

        if (isBlank(name)) {
            Alerts.warn("Validation", "Doctor name is required.");
            return;
        }
        if (spec != null && spec.length() > 20) {
            Alerts.warn("Validation", "Specialty must be 20 characters or fewer.");
            return;
        }

        try {
            boolean ok = dao.insert(name, spec);
            if (ok) {
                Alerts.info("Success", "Doctor added successfully.");
                clearForm();
                refreshTable();
            } else {
                Alerts.error("Error", "Failed to add doctor.");
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            Alerts.error("Error", "An error occurred while adding the doctor:\n" + ex.getMessage());
        }
    }

    private void onUpdate() {
        if (selected == null) {
            Alerts.warn("Validation", "Please select a doctor to update.");
            return;
        }
        String name = safe(nameField.getText());
        String spec = safe(specialtyField.getText());

        if (isBlank(name)) {
            Alerts.warn("Validation", "Doctor name is required.");
            return;
        }
        if (spec != null && spec.length() > 20) {
            Alerts.warn("Validation", "Specialty must be 20 characters or fewer.");
            return;
        }

        try {
            boolean ok = dao.update(selected.getId(), name, spec);
            if (ok) {
                Alerts.info("Success", "Doctor updated successfully.");
                clearForm();
                refreshTable();
            } else {
                Alerts.error("Error", "Failed to update doctor.");
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            Alerts.error("Error", "An error occurred while updating the doctor:\n" + ex.getMessage());
        }
    }

    private void onDelete() {
        if (selected == null) {
            Alerts.warn("Validation", "Please select a doctor to delete.");
            return;
        }
        if (!Alerts.confirm("Confirm Delete", "Are you sure you want to delete the selected record?")) {
            return;
        }

        try {
            boolean ok = dao.delete(selected.getId());
            if (ok) {
                Alerts.info("Success", "Doctor deleted successfully.");
                clearForm();
                refreshTable();
                return;
            }

            // If deletion failed, check for linked appointments and offer navigation
            int cnt = 0;
            try {
                cnt = new dao.AppointmentsDAO().countByDoctor(selected.getId()); // needs countByDoctor in AppointmentsDAO
            } catch (Throwable ignored) { /* fallback to generic error */ }

            if (cnt > 0) {
                boolean go = Alerts.confirm(
                    "Cannot delete",
                    "This doctor has " + cnt + " linked appointment(s).\nGo to Appointments screen to manage them?"
                );
                if (go) switchTo("/views/appointments.fxml");
            } else {
                Alerts.error("Error", "Failed to delete doctor.");
            }

        } catch (Exception ex) {
            ex.printStackTrace();
            Alerts.error("Error", "An error occurred while deleting the doctor:\n" + ex.getMessage());
        }
    }

    private void clearForm() {
        if (nameField != null) nameField.clear();
        if (specialtyField != null) specialtyField.clear();
        if (txtSearch != null) txtSearch.clear();
        if (cmbSort != null) cmbSort.getSelectionModel().clearSelection();
        if (table != null) table.getSelectionModel().clearSelection();
        selected = null;

        customSortActive = false;
        if (sorted != null) sorted.setComparator(table != null ? table.getComparator() : null);
    }

    private void onClear() {
        clearForm();
        applyFilters(false);
    }

    // ===== Navigation =====
    @FXML private void goDashboard()    { switchTo("/views/dashboard.fxml"); }
    @FXML private void goPatients()     { switchTo("/views/patients.fxml"); }
    @FXML private void goDoctors()      { switchTo("/views/doctors.fxml"); }
    @FXML private void goAppointments() { switchTo("/views/appointments.fxml"); }
    @FXML private void logout()         { switchTo("/views/login.fxml"); }

    private void switchTo(String path) {
        Stage stage = (Stage) table.getScene().getWindow();
        boolean ok = SceneNavigator.switchTo(stage, path);
        if (!ok) {
            Alerts.error("Error", "Failed to open screen: " + path);
        }
    }

    // ===== Helpers =====
    private static String safe(String s) { return s == null ? "" : s.trim(); }
    private static boolean isBlank(String s) { return s == null || s.trim().isEmpty(); }
}
