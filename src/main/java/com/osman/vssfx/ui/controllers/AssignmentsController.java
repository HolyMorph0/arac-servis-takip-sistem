package com.osman.vssfx.ui.controllers;

import com.osman.vssfx.ui.UiMessages;
import com.osman.vssfx.auth.SessionContext;
import com.osman.vssfx.dao.AssignmentDAO;
import com.osman.vssfx.dao.DriverDAO;
import com.osman.vssfx.dao.VehicleDAO;
import com.osman.vssfx.model.Assignment;
import com.osman.vssfx.model.Driver;
import com.osman.vssfx.model.Vehicle;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.time.LocalDate;

public class AssignmentsController {

    private final AssignmentDAO assignmentDAO = new AssignmentDAO();
    private final VehicleDAO vehicleDAO = new VehicleDAO();
    private final DriverDAO driverDAO = new DriverDAO();

    private final ObservableList<Assignment> master = FXCollections.observableArrayList();
    private final ObservableList<Vehicle> vehicles = FXCollections.observableArrayList();
    private final ObservableList<Driver> drivers = FXCollections.observableArrayList();
    private FilteredList<Assignment> filtered;

    @FXML private TextField searchField;
    @FXML private TableView<Assignment> table;
    @FXML private TableColumn<Assignment, Long> colId;
    @FXML private TableColumn<Assignment, String> colPlate;
    @FXML private TableColumn<Assignment, String> colVehicle;
    @FXML private TableColumn<Assignment, String> colDriver;
    @FXML private TableColumn<Assignment, LocalDate> colStartDate;
    @FXML private TableColumn<Assignment, LocalDate> colEndDate;
    @FXML private TableColumn<Assignment, String> colStatus;

    @FXML private ComboBox<Vehicle> vehicleBox;
    @FXML private ComboBox<Driver> driverBox;
    @FXML private DatePicker startDatePicker;
    @FXML private DatePicker endDatePicker;
    @FXML private ComboBox<String> statusBox;
    @FXML private TextArea notesArea;
    @FXML private Label msgLabel;

    @FXML
    public void initialize() {
        setupBoxes();

        colId.setCellValueFactory(new PropertyValueFactory<>("assignmentId"));
        colPlate.setCellValueFactory(new PropertyValueFactory<>("plateNo"));
        colVehicle.setCellValueFactory(new PropertyValueFactory<>("vehicleText"));
        colDriver.setCellValueFactory(new PropertyValueFactory<>("driverName"));
        colStartDate.setCellValueFactory(new PropertyValueFactory<>("startDate"));
        colEndDate.setCellValueFactory(new PropertyValueFactory<>("endDate"));
        colStatus.setCellValueFactory(cell -> new SimpleStringProperty(statusText(cell.getValue().getStatus())));

        filtered = new FilteredList<>(master, a -> true);
        table.setItems(filtered);
        table.setPlaceholder(new Label("Henüz zimmet kaydı bulunmuyor."));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        searchField.textProperty().addListener((obs, oldV, q) -> applyFilter(q));
        table.getSelectionModel().selectedItemProperty().addListener((obs, oldV, a) -> {
            if (a != null) fillForm(a);
        });

        startDatePicker.setValue(LocalDate.now());
        reloadLists();
        reload();
    }

    private void setupBoxes() {
        vehicleBox.setItems(vehicles);
        vehicleBox.setCellFactory(cb -> new ListCell<>() {
            @Override protected void updateItem(Vehicle v, boolean empty) {
                super.updateItem(v, empty);
                setText(empty || v == null ? null : formatVehicle(v));
            }
        });
        vehicleBox.setButtonCell(new ListCell<>() {
            @Override protected void updateItem(Vehicle v, boolean empty) {
                super.updateItem(v, empty);
                setText(empty || v == null ? null : formatVehicle(v));
            }
        });

        driverBox.setItems(drivers);
        driverBox.setCellFactory(cb -> new ListCell<>() {
            @Override protected void updateItem(Driver d, boolean empty) {
                super.updateItem(d, empty);
                setText(empty || d == null ? null : d.getFullName());
            }
        });
        driverBox.setButtonCell(new ListCell<>() {
            @Override protected void updateItem(Driver d, boolean empty) {
                super.updateItem(d, empty);
                setText(empty || d == null ? null : d.getFullName());
            }
        });

        statusBox.getItems().setAll("Aktif", "Tamamlandı", "İptal");
        statusBox.setValue("Aktif");
    }

    private long tenantId() {
        Long tid = SessionContext.tenantId();
        if (tid == null) throw new IllegalStateException("Oturum bulunamadı. Lütfen tekrar giriş yapın.");
        return tid;
    }

    private void applyFilter(String q) {
        String s = q == null ? "" : q.trim().toLowerCase();
        filtered.setPredicate(a -> s.isEmpty()
                || safe(a.getPlateNo()).contains(s)
                || safe(a.getVehicleText()).contains(s)
                || safe(a.getDriverName()).contains(s)
                || safe(statusText(a.getStatus())).contains(s));
    }

    private String safe(String value) { return value == null ? "" : value.toLowerCase(); }

    private void reloadLists() {
        try {
            vehicles.setAll(vehicleDAO.findAllByTenant(tenantId()));
            drivers.setAll(driverDAO.findActiveByTenant(tenantId()));
        } catch (Exception e) {
            UiMessages.log("Liste yüklenemedi", e);
            msg(UiMessages.loadFailed("Liste", e));
        }
    }

    private void reload() {
        try {
            master.setAll(assignmentDAO.findAllByTenant(tenantId()));
            msg("Zimmet kayıtları yüklendi: " + master.size());
        } catch (Exception e) {
            UiMessages.log("Zimmet kayıtları yüklenemedi", e);
            msg(UiMessages.loadFailed("Zimmet kayıtları", e));
        }
    }

    @FXML public void onRefresh() {
        reloadLists();
        reload();
    }

    @FXML
    public void onAdd() {
        try {
            Assignment a = readFormForInsert();
            long id = assignmentDAO.insert(tenantId(), a);
            msg("Zimmet kaydı eklendi. ID=" + id);
            onRefresh();
            onClear();
        } catch (Exception e) {
            UiMessages.log("Ekleme başarısız", e);
            msg(UiMessages.friendly("Ekleme", e));
        }
    }

    @FXML
    public void onUpdate() {
        Assignment selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) { msg("Önce bir zimmet kaydı seçin."); return; }
        try {
            Assignment a = readFormForUpdate(selected);
            assignmentDAO.update(tenantId(), a);
            msg("Zimmet kaydı güncellendi.");
            onRefresh();
        } catch (Exception e) {
            UiMessages.log("Güncelleme başarısız", e);
            msg(UiMessages.friendly("Güncelleme", e));
        }
    }

    @FXML
    public void onComplete() {
        Assignment selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) { msg("Önce bir zimmet kaydı seçin."); return; }
        try {
            Assignment a = readFormForUpdate(selected);
            a.setStatus("COMPLETED");
            if (a.getEndDate() == null) a.setEndDate(LocalDate.now());
            assignmentDAO.update(tenantId(), a);
            msg("Zimmet tamamlandı.");
            onRefresh();
            onClear();
        } catch (Exception e) {
            UiMessages.log("Tamamlama başarısız", e);
            msg(UiMessages.friendly("Tamamlama", e));
        }
    }

    @FXML
    public void onDelete() {
        Assignment selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) { msg("Önce bir zimmet kaydı seçin."); return; }
        try {
            Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
            alert.setTitle("Silme Onayı");
            alert.setHeaderText("Seçili zimmet kaydı silinsin mi?");
            ButtonType ok = new ButtonType("Evet", ButtonBar.ButtonData.OK_DONE);
            ButtonType cancel = new ButtonType("Vazgeç", ButtonBar.ButtonData.CANCEL_CLOSE);
            alert.getButtonTypes().setAll(ok, cancel);
            if (alert.showAndWait().orElse(cancel) != ok) return;

            assignmentDAO.delete(tenantId(), selected.getAssignmentId());
            msg("Zimmet kaydı silindi.");
            onRefresh();
            onClear();
        } catch (Exception e) {
            UiMessages.log("Silme başarısız", e);
            msg(UiMessages.friendly("Silme", e));
        }
    }

    @FXML
    public void onClear() {
        vehicleBox.getSelectionModel().clearSelection();
        driverBox.getSelectionModel().clearSelection();
        startDatePicker.setValue(LocalDate.now());
        endDatePicker.setValue(null);
        statusBox.setValue("Aktif");
        notesArea.clear();
        table.getSelectionModel().clearSelection();
        msg("");
    }

    private Assignment readFormForInsert() {
        Assignment a = new Assignment();
        a.setTenantId(tenantId());
        applyFormTo(a);
        return a;
    }

    private Assignment readFormForUpdate(Assignment base) {
        Assignment a = new Assignment();
        a.setAssignmentId(base.getAssignmentId());
        a.setTenantId(tenantId());
        applyFormTo(a);
        return a;
    }

    private void applyFormTo(Assignment a) {
        Vehicle v = vehicleBox.getValue();
        Driver d = driverBox.getValue();
        if (v == null) throw new IllegalArgumentException("Araç seçilmelidir.");
        if (d == null) throw new IllegalArgumentException("Sürücü seçilmelidir.");
        if (startDatePicker.getValue() == null) throw new IllegalArgumentException("Başlangıç tarihi boş olamaz.");
        if (endDatePicker.getValue() != null && endDatePicker.getValue().isBefore(startDatePicker.getValue())) {
            throw new IllegalArgumentException("Bitiş tarihi başlangıç tarihinden önce olamaz.");
        }
        a.setVehicleId(v.getVehicleId());
        a.setDriverId(d.getDriverId());
        a.setStartDate(startDatePicker.getValue());
        a.setEndDate(endDatePicker.getValue());
        a.setStatus(statusCode(statusBox.getValue()));
        a.setNotes(blankToNull(notesArea.getText()));
    }

    private void fillForm(Assignment a) {
        selectVehicle(a.getVehicleId());
        selectDriver(a.getDriverId());
        startDatePicker.setValue(a.getStartDate());
        endDatePicker.setValue(a.getEndDate());
        statusBox.setValue(statusText(a.getStatus()));
        notesArea.setText(a.getNotes() == null ? "" : a.getNotes());
    }

    private void selectVehicle(Long vehicleId) {
        if (vehicleId == null) return;
        vehicles.stream().filter(v -> vehicleId.equals(v.getVehicleId())).findFirst()
                .ifPresent(v -> vehicleBox.getSelectionModel().select(v));
    }

    private void selectDriver(Long driverId) {
        if (driverId == null) return;
        drivers.stream().filter(d -> driverId.equals(d.getDriverId())).findFirst()
                .ifPresent(d -> driverBox.getSelectionModel().select(d));
    }

    private String formatVehicle(Vehicle v) {
        return v.getPlateNo() + " • " + v.getMake() + " " + v.getModel();
    }

    private String statusCode(String text) {
        if ("Tamamlandı".equals(text)) return "COMPLETED";
        if ("İptal".equals(text)) return "CANCELLED";
        return "ACTIVE";
    }

    private String statusText(String code) {
        if ("COMPLETED".equalsIgnoreCase(code)) return "Tamamlandı";
        if ("CANCELLED".equalsIgnoreCase(code)) return "İptal";
        return "Aktif";
    }

    private String blankToNull(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    private void msg(String s) { msgLabel.setText(s == null ? "" : s); }
}
