package com.osman.vssfx.ui.controllers;

import com.osman.vssfx.ui.UiMessages;
import com.osman.vssfx.auth.SessionContext;
import com.osman.vssfx.dao.CustomerDAO;
import com.osman.vssfx.dao.VehicleDAO;
import com.osman.vssfx.model.Customer;
import com.osman.vssfx.model.Vehicle;
import com.osman.vssfx.model.VehicleStatus;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

public class VehiclesController {

    private final VehicleDAO dao = new VehicleDAO();
    private final CustomerDAO customerDAO = new CustomerDAO();
    private final ObservableList<Vehicle> master = FXCollections.observableArrayList();
    private final ObservableList<Customer> customers = FXCollections.observableArrayList();
    private FilteredList<Vehicle> filtered;

    @FXML private TextField searchField;

    @FXML private TableView<Vehicle> table;
    @FXML private TableColumn<Vehicle, Long> colId;
    @FXML private TableColumn<Vehicle, String> colPlate;
    @FXML private TableColumn<Vehicle, String> colCustomer;
    @FXML private TableColumn<Vehicle, String> colMake;
    @FXML private TableColumn<Vehicle, String> colModel;
    @FXML private TableColumn<Vehicle, Integer> colYear;
    @FXML private TableColumn<Vehicle, Long> colKm;
    @FXML private TableColumn<Vehicle, String> colStatus;

    @FXML private ComboBox<Customer> customerBox;
    @FXML private TextField plateField, vinField, makeField, modelField, yearField, kmField, colorField;
    @FXML private ComboBox<VehicleStatus> statusBox;
    @FXML private DatePicker serviceDatePicker;
    @FXML private TextArea notesArea;
    @FXML private Label msgLabel;

    @FXML
    public void initialize() {
        colId.setCellValueFactory(new PropertyValueFactory<>("vehicleId"));
        colPlate.setCellValueFactory(new PropertyValueFactory<>("plateNo"));
        colCustomer.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getCustomerName()));
        colMake.setCellValueFactory(new PropertyValueFactory<>("make"));
        colModel.setCellValueFactory(new PropertyValueFactory<>("model"));
        colYear.setCellValueFactory(new PropertyValueFactory<>("modelYear"));
        colKm.setCellValueFactory(new PropertyValueFactory<>("currentKm"));

        colStatus.setCellValueFactory(cell -> new SimpleStringProperty(statusText(cell.getValue().getStatus())));
        colStatus.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                getStyleClass().removeAll("badge-active", "badge-inservice", "badge-assigned", "badge-inactive");
                if (empty || item == null || item.isBlank()) {
                    setText(null);
                    return;
                }
                setText(item);
                Vehicle v = getTableRow() == null ? null : (Vehicle) getTableRow().getItem();
                VehicleStatus st = (v == null) ? null : v.getStatus();
                if (st == null) return;
                switch (st) {
                    case ACTIVE -> getStyleClass().add("badge-active");
                    case IN_SERVICE -> getStyleClass().add("badge-inservice");
                    case ASSIGNED -> getStyleClass().add("badge-assigned");
                    case INACTIVE -> getStyleClass().add("badge-inactive");
                }
            }
        });

        setupCustomerBox();
        setupStatusBox();
        setupFormatters();

        filtered = new FilteredList<>(master, v -> true);
        table.setItems(filtered);
        table.setPlaceholder(new Label("Henüz araç kaydı bulunmuyor."));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        searchField.textProperty().addListener((obs, oldV, q) -> applyFilter(q));
        table.getSelectionModel().selectedItemProperty().addListener((obs, oldV, v) -> {
            if (v != null) fillForm(v);
        });

        reloadCustomers();
        reload();
    }

    private void setupCustomerBox() {
        customerBox.setItems(customers);
        customerBox.setPromptText("Müşteri seçin (opsiyonel)");
        customerBox.setCellFactory(cb -> new ListCell<>() {
            @Override protected void updateItem(Customer c, boolean empty) {
                super.updateItem(c, empty);
                setText(empty || c == null ? null : formatCustomer(c));
            }
        });
        customerBox.setButtonCell(new ListCell<>() {
            @Override protected void updateItem(Customer c, boolean empty) {
                super.updateItem(c, empty);
                setText(empty || c == null ? null : formatCustomer(c));
            }
        });
    }

    private void setupStatusBox() {
        statusBox.setItems(FXCollections.observableArrayList(VehicleStatus.values()));
        statusBox.setValue(VehicleStatus.ACTIVE);
        statusBox.setCellFactory(cb -> new ListCell<>() {
            @Override protected void updateItem(VehicleStatus item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : statusText(item));
            }
        });
        statusBox.setButtonCell(new ListCell<>() {
            @Override protected void updateItem(VehicleStatus item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : statusText(item));
            }
        });
    }

    private void setupFormatters() {
        yearField.setTextFormatter(new TextFormatter<>(c -> c.getControlNewText().matches("\\d{0,4}") ? c : null));
        kmField.setTextFormatter(new TextFormatter<>(c -> c.getControlNewText().matches("\\d{0,10}") ? c : null));
    }

    private long tenantId() {
        Long tid = SessionContext.tenantId();
        if (tid == null) throw new IllegalStateException("Oturum bulunamadı. Lütfen tekrar giriş yapın.");
        return tid;
    }

    private void applyFilter(String q) {
        String s = (q == null) ? "" : q.trim().toLowerCase();
        filtered.setPredicate(v -> {
            if (s.isEmpty()) return true;
            return safe(v.getPlateNo()).contains(s)
                    || safe(v.getMake()).contains(s)
                    || safe(v.getModel()).contains(s)
                    || safe(v.getVinNo()).contains(s)
                    || safe(v.getCustomerName()).contains(s);
        });
    }

    private String safe(String x) { return x == null ? "" : x.toLowerCase(); }

    private void reloadCustomers() {
        try {
            customers.setAll(customerDAO.findAllByTenant(tenantId()));
        } catch (Exception e) {
            UiMessages.log("Müşteriler yüklenemedi", e);
            msg(UiMessages.loadFailed("Müşteriler", e));
        }
    }

    private void reload() {
        try {
            master.setAll(dao.findAllByTenant(tenantId()));
            msg("Araçlar yüklendi: " + master.size());
        } catch (Exception e) {
            UiMessages.log("Veritabanı hatası", e);
            msg(UiMessages.loadFailed("Veriler", e));
        }
    }

    @FXML public void onRefresh() {
        reloadCustomers();
        reload();
    }

    @FXML
    public void onAdd() {
        try {
            Vehicle v = readFormForInsert();
            long id = dao.insert(tenantId(), v);
            msg("Araç eklendi. ID=" + id);
            reload();
            onClear();
        } catch (Exception e) {
            UiMessages.log("Ekleme başarısız", e);
            msg(UiMessages.friendly("Ekleme", e));
        }
    }

    @FXML
    public void onUpdate() {
        Vehicle selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) { msg("Önce bir satır seçin."); return; }
        try {
            Vehicle v = readFormForUpdate(selected);
            dao.update(tenantId(), v);
            msg("Araç güncellendi.");
            reload();
        } catch (Exception e) {
            UiMessages.log("Güncelleme başarısız", e);
            msg(UiMessages.friendly("Güncelleme", e));
        }
    }

    @FXML
    public void onDelete() {
        Vehicle selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) { msg("Önce bir satır seçin."); return; }
        try {
            Alert a = new Alert(Alert.AlertType.CONFIRMATION);
            a.setTitle("Silme Onayı");
            a.setHeaderText("Seçili araç silinsin mi?");
            a.setContentText("Bu işlem geri alınamaz. Bakım ve zimmet kayıtları da silinir.");
            ButtonType ok = new ButtonType("Evet", ButtonBar.ButtonData.OK_DONE);
            ButtonType cancel = new ButtonType("Vazgeç", ButtonBar.ButtonData.CANCEL_CLOSE);
            a.getButtonTypes().setAll(ok, cancel);
            if (a.showAndWait().orElse(cancel) != ok) return;
            dao.delete(tenantId(), selected.getVehicleId());
            msg("Araç silindi.");
            reload();
            onClear();
        } catch (Exception e) {
            UiMessages.log("Silme başarısız", e);
            msg(UiMessages.friendly("Silme", e));
        }
    }

    @FXML
    public void onClear() {
        customerBox.getSelectionModel().clearSelection();
        plateField.clear();
        vinField.clear();
        makeField.clear();
        modelField.clear();
        yearField.clear();
        kmField.clear();
        colorField.clear();
        notesArea.clear();
        serviceDatePicker.setValue(null);
        statusBox.setValue(VehicleStatus.ACTIVE);
        table.getSelectionModel().clearSelection();
        msg("");
    }

    private Vehicle readFormForInsert() {
        Vehicle v = new Vehicle();
        v.setTenantId(tenantId());
        applyFormToVehicle(v);
        return v;
    }

    private Vehicle readFormForUpdate(Vehicle base) {
        Vehicle v = new Vehicle();
        v.setVehicleId(base.getVehicleId());
        v.setTenantId(tenantId());
        v.setPublicId(base.getPublicId());
        applyFormToVehicle(v);
        return v;
    }

    private void applyFormToVehicle(Vehicle v) {
        String plate = text(plateField).toUpperCase();
        String make  = text(makeField);
        String model = text(modelField);
        String yearRaw = text(yearField);
        String kmRaw = text(kmField);

        if (plate.isEmpty() || make.isEmpty() || model.isEmpty()) throw new IllegalArgumentException("Plaka / Marka / Model boş olamaz.");
        if (yearRaw.isEmpty() || kmRaw.isEmpty()) throw new IllegalArgumentException("Model yılı ve KM boş olamaz.");

        int year = Integer.parseInt(yearRaw);
        long km = Long.parseLong(kmRaw);
        if (year < 1950 || year > 2100) throw new IllegalArgumentException("Model yılı geçerli aralıkta olmalı.");
        if (km < 0) throw new IllegalArgumentException("KM negatif olamaz.");

        Customer customer = customerBox.getValue();
        v.setCustomerId(customer == null ? null : customer.getCustomerId());
        v.setPlateNo(plate);
        v.setVinNo(blankToNull(text(vinField)));
        v.setMake(make);
        v.setModel(model);
        v.setModelYear(year);
        v.setCurrentKm(km);
        v.setColour(blankToNull(text(colorField)));
        v.setStatus(statusBox.getValue() == null ? VehicleStatus.ACTIVE : statusBox.getValue());
        v.setNotes(blankToNull(notesArea.getText()));
        v.setServiceEntryDate(serviceDatePicker.getValue());
    }

    private void fillForm(Vehicle v) {
        selectCustomer(v.getCustomerId());
        plateField.setText(v.getPlateNo());
        vinField.setText(v.getVinNo() == null ? "" : v.getVinNo());
        makeField.setText(v.getMake());
        modelField.setText(v.getModel());
        yearField.setText(String.valueOf(v.getModelYear()));
        kmField.setText(String.valueOf(v.getCurrentKm()));
        colorField.setText(v.getColour() == null ? "" : v.getColour());
        notesArea.setText(v.getNotes() == null ? "" : v.getNotes());
        serviceDatePicker.setValue(v.getServiceEntryDate());
        statusBox.setValue(v.getStatus() == null ? VehicleStatus.ACTIVE : v.getStatus());
    }

    private void selectCustomer(Long customerId) {
        if (customerId == null) {
            customerBox.getSelectionModel().clearSelection();
            return;
        }
        customers.stream()
                .filter(c -> customerId.equals(c.getCustomerId()))
                .findFirst()
                .ifPresent(c -> customerBox.getSelectionModel().select(c));
    }

    private String text(TextField f) { return f.getText() == null ? "" : f.getText().trim(); }

    private String blankToNull(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    private String formatCustomer(Customer c) {
        String name = c.getFullName();
        String phone = c.getPhone() == null || c.getPhone().isBlank() ? "" : " • " + c.getPhone();
        return name + phone;
    }

    private void msg(String s) { msgLabel.setText(s == null ? "" : s); }

    private String statusText(VehicleStatus st) {
        if (st == null) return "";
        return switch (st) {
            case ACTIVE -> "Aktif";
            case IN_SERVICE -> "Bakımda";
            case ASSIGNED -> "Zimmetli";
            case INACTIVE -> "Pasif";
        };
    }
}
