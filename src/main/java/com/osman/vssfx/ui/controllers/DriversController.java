package com.osman.vssfx.ui.controllers;

import com.osman.vssfx.ui.UiMessages;
import com.osman.vssfx.auth.SessionContext;
import com.osman.vssfx.dao.DriverDAO;
import com.osman.vssfx.model.Driver;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

public class DriversController {

    private final DriverDAO dao = new DriverDAO();
    private final ObservableList<Driver> master = FXCollections.observableArrayList();
    private FilteredList<Driver> filtered;

    @FXML private TextField searchField;
    @FXML private TableView<Driver> table;
    @FXML private TableColumn<Driver, Long> colId;
    @FXML private TableColumn<Driver, String> colName;
    @FXML private TableColumn<Driver, String> colPhone;
    @FXML private TableColumn<Driver, String> colLicense;
    @FXML private TableColumn<Driver, String> colStatus;

    @FXML private TextField firstNameField, lastNameField, phoneField, licenseField;
    @FXML private ComboBox<String> statusBox;
    @FXML private TextArea notesArea;
    @FXML private Label msgLabel;

    @FXML
    public void initialize() {
        colId.setCellValueFactory(new PropertyValueFactory<>("driverId"));
        colName.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getFullName()));
        colPhone.setCellValueFactory(new PropertyValueFactory<>("phone"));
        colLicense.setCellValueFactory(new PropertyValueFactory<>("licenseNo"));
        colStatus.setCellValueFactory(cell -> new SimpleStringProperty(statusText(cell.getValue().getStatus())));

        statusBox.getItems().setAll("Aktif", "Pasif");
        statusBox.setValue("Aktif");

        filtered = new FilteredList<>(master, d -> true);
        table.setItems(filtered);
        table.setPlaceholder(new Label("Henüz sürücü kaydı bulunmuyor."));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        searchField.textProperty().addListener((obs, oldV, q) -> applyFilter(q));
        table.getSelectionModel().selectedItemProperty().addListener((obs, oldV, d) -> {
            if (d != null) fillForm(d);
        });

        reload();
    }

    private long tenantId() {
        Long tid = SessionContext.tenantId();
        if (tid == null) throw new IllegalStateException("Oturum bulunamadı. Lütfen tekrar giriş yapın.");
        return tid;
    }

    private void applyFilter(String q) {
        String s = q == null ? "" : q.trim().toLowerCase();
        filtered.setPredicate(d -> s.isEmpty()
                || safe(d.getFullName()).contains(s)
                || safe(d.getPhone()).contains(s)
                || safe(d.getLicenseNo()).contains(s)
                || safe(statusText(d.getStatus())).contains(s));
    }

    private String safe(String value) { return value == null ? "" : value.toLowerCase(); }

    private void reload() {
        try {
            master.setAll(dao.findAllByTenant(tenantId()));
            msg("Sürücüler yüklendi: " + master.size());
        } catch (Exception e) {
            UiMessages.log("Sürücüler yüklenemedi", e);
            msg(UiMessages.loadFailed("Sürücüler", e));
        }
    }

    @FXML public void onRefresh() { reload(); }

    @FXML
    public void onAdd() {
        try {
            Driver d = readFormForInsert();
            long id = dao.insert(tenantId(), d);
            msg("Sürücü eklendi. ID=" + id);
            reload();
            onClear();
        } catch (Exception e) {
            UiMessages.log("Ekleme başarısız", e);
            msg(UiMessages.friendly("Ekleme", e));
        }
    }

    @FXML
    public void onUpdate() {
        Driver selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) { msg("Önce bir sürücü seçin."); return; }
        try {
            Driver d = readFormForUpdate(selected);
            dao.update(tenantId(), d);
            msg("Sürücü güncellendi.");
            reload();
        } catch (Exception e) {
            UiMessages.log("Güncelleme başarısız", e);
            msg(UiMessages.friendly("Güncelleme", e));
        }
    }

    @FXML
    public void onDelete() {
        Driver selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) { msg("Önce bir sürücü seçin."); return; }
        try {
            Alert a = new Alert(Alert.AlertType.CONFIRMATION);
            a.setTitle("Silme Onayı");
            a.setHeaderText("Seçili sürücü silinsin mi?");
            a.setContentText("Bu sürücüye bağlı zimmet kayıtları da silinir.");
            ButtonType ok = new ButtonType("Evet", ButtonBar.ButtonData.OK_DONE);
            ButtonType cancel = new ButtonType("Vazgeç", ButtonBar.ButtonData.CANCEL_CLOSE);
            a.getButtonTypes().setAll(ok, cancel);
            if (a.showAndWait().orElse(cancel) != ok) return;

            dao.delete(tenantId(), selected.getDriverId());
            msg("Sürücü silindi.");
            reload();
            onClear();
        } catch (Exception e) {
            UiMessages.log("Silme başarısız", e);
            msg(UiMessages.friendly("Silme", e));
        }
    }

    @FXML
    public void onClear() {
        firstNameField.clear();
        lastNameField.clear();
        phoneField.clear();
        licenseField.clear();
        notesArea.clear();
        statusBox.setValue("Aktif");
        table.getSelectionModel().clearSelection();
        msg("");
    }

    private Driver readFormForInsert() {
        Driver d = new Driver();
        d.setTenantId(tenantId());
        applyFormTo(d);
        return d;
    }

    private Driver readFormForUpdate(Driver base) {
        Driver d = new Driver();
        d.setDriverId(base.getDriverId());
        d.setTenantId(tenantId());
        applyFormTo(d);
        return d;
    }

    private void applyFormTo(Driver d) {
        String first = text(firstNameField);
        String last = text(lastNameField);
        if (first.isEmpty() || last.isEmpty()) throw new IllegalArgumentException("Ad ve soyad boş olamaz.");
        d.setFirstName(first);
        d.setLastName(last);
        d.setPhone(blankToNull(text(phoneField)));
        d.setLicenseNo(blankToNull(text(licenseField)));
        d.setStatus("Pasif".equals(statusBox.getValue()) ? "INACTIVE" : "ACTIVE");
        d.setNotes(blankToNull(notesArea.getText()));
    }

    private void fillForm(Driver d) {
        firstNameField.setText(d.getFirstName() == null ? "" : d.getFirstName());
        lastNameField.setText(d.getLastName() == null ? "" : d.getLastName());
        phoneField.setText(d.getPhone() == null ? "" : d.getPhone());
        licenseField.setText(d.getLicenseNo() == null ? "" : d.getLicenseNo());
        statusBox.setValue("INACTIVE".equalsIgnoreCase(d.getStatus()) ? "Pasif" : "Aktif");
        notesArea.setText(d.getNotes() == null ? "" : d.getNotes());
    }

    private String text(TextField f) { return f.getText() == null ? "" : f.getText().trim(); }

    private String blankToNull(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    private String statusText(String status) {
        return "INACTIVE".equalsIgnoreCase(status) ? "Pasif" : "Aktif";
    }

    private void msg(String s) { msgLabel.setText(s == null ? "" : s); }
}
