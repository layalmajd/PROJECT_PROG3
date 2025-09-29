package controllers;

import dao.PatientsDAO;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.scene.control.*;       // ← التصحيح هنا
import javafx.stage.Stage;
import utils.Alerts;
import utils.SceneNavigator;

import java.util.Comparator;
import java.util.List;

public class PatientsController {

    @FXML private TextField nameField;
    @FXML private TextField phoneField;
    @FXML private TextField emailField;

    @FXML private TextField txtSearchName;
    @FXML private ComboBox<String> cmbSort;
    @FXML private Button btnSearch;

    @FXML private TableView<Row> table;
    @FXML private TableColumn<Row, Number> colId;
    @FXML private TableColumn<Row, String> colName;
    @FXML private TableColumn<Row, String> colPhone;
    @FXML private TableColumn<Row, String> colEmail;

    private final ObservableList<Row> data = FXCollections.observableArrayList();
    private FilteredList<Row> filtered;
    private SortedList<Row> sorted;

    private final PatientsDAO dao = new PatientsDAO();
    private Row selected = null;

    // Whether a custom sort from the ComboBox is active now
    private boolean customSortActive = false;

    public static class Row {
        private final int id;
        private final String name, phone, email;

        public Row(int id, String name, String phone, String email) {
            this.id = id;
            this.name = name;
            this.phone = phone;
            this.email = email;
        }
        public int getId()     { return id; }
        public String getName(){ return name; }
        public String getPhone(){ return phone; }
        public String getEmail(){ return email; }
    }

    @FXML
    private void initialize() {
        // table bindings
        colId.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getId()));
        colName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getName()));
        colPhone.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPhone()));
        if (colEmail != null) {
            colEmail.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEmail()));
        }

        // filtered/sorted (no binding)
        filtered = new FilteredList<>(data, r -> true);
        sorted   = new SortedList<>(filtered);
        table.setItems(sorted);

        // keep table header sort unless custom sort is active
        table.comparatorProperty().addListener((obs, oldComp, newComp) -> {
            if (!customSortActive) {
                sorted.setComparator(newComp);
            }
        });

        // sort & search options
        if (cmbSort != null && cmbSort.getItems().isEmpty()) {
            cmbSort.getItems().addAll("Newest first", "Oldest first", "Name A→Z", "Name Z→A");
        }
        if (cmbSort != null) {
            cmbSort.valueProperty().addListener((obs, o, n) -> applyFilters(false));
        }
        if (txtSearchName != null) {
            // typing should filter silently without alerts
            txtSearchName.textProperty().addListener((obs, o, n) -> applyFilters(false));
        }
        if (btnSearch != null) {
            // clicking Search shows "No results found" if empty
            btnSearch.setOnAction(e -> applyFilters(true));
        }

        // load data
        refreshTable();

        // sync form on selection
        table.getSelectionModel().selectedItemProperty().addListener((obs, old, cur) -> {
            selected = cur;
            if (cur != null) {
                nameField.setText(cur.getName());
                phoneField.setText(cur.getPhone());
                if (emailField != null) emailField.setText(cur.getEmail());
            }
        });
    }

    private void refreshTable() {
        data.clear();
        List<PatientsDAO.PatientRow> rows = dao.listAll();
        for (PatientsDAO.PatientRow r : rows) {
            data.add(new Row(r.id, r.name, r.phone, r.email));
        }
        applyFilters(false);
    }

    /**
     * Apply filters and sorting.
     * @param showNoResultsAlert when true, show "No results found" if the result is empty.
     */
    @FXML
    private void applyFilters(boolean showNoResultsAlert) {
        if (filtered == null || sorted == null) return;

        // filter
        final String q = (txtSearchName != null && txtSearchName.getText() != null)
                ? txtSearchName.getText().trim().toLowerCase() : "";

        filtered.setPredicate(row -> {
            if (q.isEmpty()) return true;
            return (row.getName()  != null && row.getName().toLowerCase().contains(q))
                || (row.getPhone() != null && row.getPhone().toLowerCase().contains(q))
                || (row.getEmail() != null && row.getEmail().toLowerCase().contains(q));
        });

        // sorting (combo)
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

        // show "No results found" only when invoked by the Search button
        if (showNoResultsAlert) {
            if (sorted.isEmpty()) {
                Alerts.warn("Search", "No results found.");
            }
        }
    }

    // ← لازم تكون @FXML لأن الـFXML بينادي onAction="#applyFilters"
    @FXML
    private void applyFilters() { applyFilters(false); }

    // === wired to FXML onAction ===
    @FXML private void handleAdd()    { onAdd(); }
    @FXML private void handleUpdate() { onUpdate(); }
    @FXML private void handleDelete() { onDelete(); }
    @FXML private void handleClear()  { onClear(); }

    private void onAdd() {
        String name  = safe(nameField.getText());
        String phone = safe(phoneField.getText());
        String email = safe(emailField != null ? emailField.getText() : "");

        if (isBlank(name)) {
            Alerts.warn("Validation", "Name is required.");
            return;
        }
        if (!isBlank(email) && !isValidEmail(email)) {
            Alerts.warn("Validation", "Invalid email format.");
            return;
        }

        try {
            boolean ok = dao.insert(name, phone, email);
            if (ok) {
                Alerts.info("Success", "Patient added successfully.");
                clearForm();
                refreshTable();
            } else {
                Alerts.error("Error", "Failed to add patient.");
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            Alerts.error("Error", "An error occurred while adding the patient:\n" + ex.getMessage());
        }
    }

    private void onUpdate() {
        if (selected == null) {
            Alerts.warn("Validation", "Please select a patient to update.");
            return;
        }
        String name  = safe(nameField.getText());
        String phone = safe(phoneField.getText());
        String email = safe(emailField != null ? emailField.getText() : "");

        if (isBlank(name)) {
            Alerts.warn("Validation", "Name is required.");
            return;
        }
        if (!isBlank(email) && !isValidEmail(email)) {
            Alerts.warn("Validation", "Invalid email format.");
            return;
        }

        try {
            boolean ok = dao.update(selected.getId(), name, phone, email);
            if (ok) {
                Alerts.info("Success", "Patient updated successfully.");
                clearForm();
                refreshTable();
            } else {
                Alerts.error("Error", "Failed to update patient.");
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            Alerts.error("Error", "An error occurred while updating the patient:\n" + ex.getMessage());
        }
    }
private void onDelete() {
    if (selected == null) {
        Alerts.warn("Validation", "Please select a patient to delete.");
        return;
    }
    if (!Alerts.confirm("Confirm Delete", "Are you sure you want to delete the selected record?")) {
        return;
    }

    try {
        boolean ok = dao.delete(selected.getId());
        if (ok) {
            Alerts.info("Success", "Patient deleted successfully.");
            clearForm();
            refreshTable();
            return;
        }

        // إذا فشل الحذف، افحص إن كان السبب مواعيد مرتبطة
        int cnt = new dao.AppointmentsDAO().countByPatient(selected.getId());
        if (cnt > 0) {
            boolean go = Alerts.confirm(
                "Cannot delete",
                "This patient has " + cnt + " linked appointment(s).\nGo to Appointments screen to manage them?"
            );
            if (go) {
                switchTo("/views/appointments.fxml");
            }
        } else {
            Alerts.error("Error", "Failed to delete patient.");
        }
    } catch (Exception ex) {
        ex.printStackTrace();
        Alerts.error("Error", "An error occurred while deleting the patient:\n" + ex.getMessage());
    }
}


    private void clearForm() {
        if (nameField  != null) nameField.clear();
        if (phoneField != null) phoneField.clear();
        if (emailField != null) emailField.clear();
        if (txtSearchName != null) txtSearchName.clear();
        if (cmbSort != null) cmbSort.getSelectionModel().clearSelection();
        if (table != null) table.getSelectionModel().clearSelection();

        selected = null;
        customSortActive = false;
        if (sorted != null) {
            sorted.setComparator(table != null ? table.getComparator() : null);
        }
    }

    private void onClear() {
        clearForm();
        applyFilters(false);
    }

    // ===== Navigation =====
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

    // ===== Helpers =====
    private static String safe(String s) { return s == null ? "" : s.trim(); }
    private static boolean isBlank(String s) { return s == null || s.trim().isEmpty(); }
    private static boolean isValidEmail(String email) {
        return email != null && email.contains("@") && email.contains(".") && email.length() >= 5;
    }
}
