package com.osman.vssfx.ui.controllers;

import com.osman.vssfx.auth.SessionContext;
import com.osman.vssfx.dao.*;
import com.osman.vssfx.model.*;
import com.osman.vssfx.ui.UiMessages;
import com.osman.vssfx.report.ServiceOrderPdfService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.FileChooser;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.io.File;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class ServiceOrdersController {

    private static final String FILTER_ALL = "Tümü";
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
    private static final NumberFormat MONEY = NumberFormat.getCurrencyInstance(new Locale("tr", "TR"));

    private final ServiceOrderDAO serviceOrderDAO = new ServiceOrderDAO();
    private final ServiceOrderItemDAO itemDAO = new ServiceOrderItemDAO();
    private final CustomerDAO customerDAO = new CustomerDAO();
    private final VehicleDAO vehicleDAO = new VehicleDAO();
    private final PartDAO partDAO = new PartDAO();
    private final ServiceOrderPdfService pdfService = new ServiceOrderPdfService();

    private final ObservableList<ServiceOrder> master = FXCollections.observableArrayList();
    private final ObservableList<ServiceOrderItem> orderItems = FXCollections.observableArrayList();
    private final ObservableList<Customer> customers = FXCollections.observableArrayList();
    private final ObservableList<Vehicle> vehicles = FXCollections.observableArrayList();
    private final ObservableList<Part> parts = FXCollections.observableArrayList();
    private FilteredList<ServiceOrder> filtered;

    @FXML private TextField searchField;
    @FXML private ComboBox<String> statusFilterBox;
    @FXML private Label msgLabel;

    @FXML private Label totalOrdersLabel;
    @FXML private Label openOrdersLabel;
    @FXML private Label waitingPartLabel;
    @FXML private Label completedLabel;

    @FXML private TableView<ServiceOrder> table;
    @FXML private TableColumn<ServiceOrder, String> colOrderNo;
    @FXML private TableColumn<ServiceOrder, String> colCustomer;
    @FXML private TableColumn<ServiceOrder, String> colVehicle;
    @FXML private TableColumn<ServiceOrder, String> colOpened;
    @FXML private TableColumn<ServiceOrder, String> colPromised;
    @FXML private TableColumn<ServiceOrder, String> colStatus;
    @FXML private TableColumn<ServiceOrder, String> colPriority;
    @FXML private TableColumn<ServiceOrder, String> colTotal;
    @FXML private TableColumn<ServiceOrder, String> colPayment;

    @FXML private Label selectedOrderLabel;
    @FXML private Label itemCountLabel;
    @FXML private Label itemTotalsLabel;
    @FXML private TableView<ServiceOrderItem> itemsTable;
    @FXML private TableColumn<ServiceOrderItem, String> colItemType;
    @FXML private TableColumn<ServiceOrderItem, String> colItemDescription;
    @FXML private TableColumn<ServiceOrderItem, String> colItemQty;
    @FXML private TableColumn<ServiceOrderItem, String> colItemUnit;
    @FXML private TableColumn<ServiceOrderItem, String> colItemTotal;
    @FXML private TableColumn<ServiceOrderItem, String> colItemStock;

    @FXML private TextField orderNoField;
    @FXML private ComboBox<Customer> customerBox;
    @FXML private ComboBox<Vehicle> vehicleBox;
    @FXML private DatePicker promisedPicker;
    @FXML private TextField kmField;
    @FXML private ComboBox<FuelLevel> fuelBox;
    @FXML private ComboBox<ServicePriority> priorityBox;
    @FXML private ComboBox<ServiceOrderStatus> statusBox;
    @FXML private TextArea complaintArea;
    @FXML private TextArea notesArea;
    @FXML private Label totalInfoLabel;
    @FXML private Label paymentInfoLabel;

    @FXML private ComboBox<ServiceOrderItemType> itemTypeBox;
    @FXML private ComboBox<Part> partBox;
    @FXML private TextField itemDescriptionField;
    @FXML private TextField itemQuantityField;
    @FXML private TextField itemUnitPriceField;
    @FXML private Label itemPreviewLabel;
    @FXML private Label partStockLabel;
    @FXML private Button itemAddBtn;
    @FXML private Button itemUpdateBtn;
    @FXML private Button itemDeleteBtn;

    @FXML private Button pdfBtn;
    @FXML private Button updateBtn;
    @FXML private Button completeBtn;
    @FXML private Button deliverBtn;
    @FXML private Button deleteBtn;

    @FXML
    public void initialize() {
        setupFilters();
        setupCombos();
        setupTable();
        setupItemsTable();
        setupFormatters();
        reloadAll();
        updateActionButtons(null);
        updateItemButtons();
    }

    private long tenantId() {
        Long tid = SessionContext.tenantId();
        if (tid == null) throw new IllegalStateException("Oturum bulunamadı. Lütfen tekrar giriş yapın.");
        return tid;
    }

    private void setupFilters() {
        statusFilterBox.getItems().setAll(
                FILTER_ALL,
                ServiceOrderStatus.NEW.label(),
                ServiceOrderStatus.INSPECTION.label(),
                ServiceOrderStatus.REPAIR.label(),
                ServiceOrderStatus.WAITING_PART.label(),
                ServiceOrderStatus.COMPLETED.label(),
                ServiceOrderStatus.DELIVERED.label(),
                ServiceOrderStatus.CANCELLED.label()
        );
        statusFilterBox.getSelectionModel().select(FILTER_ALL);

        searchField.textProperty().addListener((obs, oldV, newV) -> applyFilter());
        statusFilterBox.valueProperty().addListener((obs, oldV, newV) -> applyFilter());
    }

    private void setupCombos() {
        customerBox.setItems(customers);
        customerBox.setCellFactory(cb -> new ListCell<>() {
            @Override protected void updateItem(Customer c, boolean empty) {
                super.updateItem(c, empty);
                setText(empty || c == null ? null : c.getFullName());
            }
        });
        customerBox.setButtonCell(new ListCell<>() {
            @Override protected void updateItem(Customer c, boolean empty) {
                super.updateItem(c, empty);
                setText(empty || c == null ? null : c.getFullName());
            }
        });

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
        vehicleBox.valueProperty().addListener((obs, oldV, v) -> selectVehicleCustomer(v));

        fuelBox.getItems().setAll(FuelLevel.values());
        priorityBox.getItems().setAll(ServicePriority.values());
        statusBox.getItems().setAll(ServiceOrderStatus.values());
        priorityBox.getSelectionModel().select(ServicePriority.NORMAL);
        statusBox.getSelectionModel().select(ServiceOrderStatus.NEW);

        itemTypeBox.getItems().setAll(ServiceOrderItemType.values());
        itemTypeBox.getSelectionModel().select(ServiceOrderItemType.PART);
        itemTypeBox.valueProperty().addListener((obs, oldV, newV) -> onItemTypeChanged());

        partBox.setItems(parts);
        partBox.setCellFactory(cb -> new ListCell<>() {
            @Override protected void updateItem(Part p, boolean empty) {
                super.updateItem(p, empty);
                setText(empty || p == null ? null : p.getDisplayName());
            }
        });
        partBox.setButtonCell(new ListCell<>() {
            @Override protected void updateItem(Part p, boolean empty) {
                super.updateItem(p, empty);
                setText(empty || p == null ? null : p.getDisplayName());
            }
        });
        partBox.valueProperty().addListener((obs, oldV, p) -> onPartSelected(p));
    }

    private void setupTable() {
        colOrderNo.setCellValueFactory(v -> str(v.getValue().getOrderNo()));
        colCustomer.setCellValueFactory(v -> str(v.getValue().getCustomerName()));
        colVehicle.setCellValueFactory(v -> str(v.getValue().getVehicleLabel()));
        colOpened.setCellValueFactory(v -> str(formatDateTime(v.getValue().getOpenedAt())));
        colPromised.setCellValueFactory(v -> str(formatDateTime(v.getValue().getPromisedAt())));
        colStatus.setCellValueFactory(v -> str(v.getValue().getStatusLabel()));
        colPriority.setCellValueFactory(v -> str(v.getValue().getPriorityLabel()));
        colTotal.setCellValueFactory(v -> str(formatMoney(v.getValue().getGrandTotal())));
        colPayment.setCellValueFactory(v -> str(paymentLabel(v.getValue())));

        colStatus.setCellFactory(col -> new BadgeCell());
        colPriority.setCellFactory(col -> new PriorityCell());

        filtered = new FilteredList<>(master, o -> true);
        table.setItems(filtered);
        table.setPlaceholder(new Label("İş emri bulunmuyor. Sağdaki formdan yeni servis kabul kaydı oluşturabilirsiniz."));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        table.getSelectionModel().selectedItemProperty().addListener((obs, oldV, order) -> {
            fillForm(order);
            loadItems(order);
            updateActionButtons(order);
            updateItemButtons();
        });
    }

    private void setupItemsTable() {
        colItemType.setCellValueFactory(v -> str(v.getValue().getTypeLabel()));
        colItemDescription.setCellValueFactory(v -> str(v.getValue().getDescription()));
        colItemQty.setCellValueFactory(v -> str(formatQuantity(v.getValue().getQuantity())));
        colItemUnit.setCellValueFactory(v -> str(formatMoney(v.getValue().getUnitPrice())));
        colItemTotal.setCellValueFactory(v -> str(formatMoney(v.getValue().getLineTotal())));
        colItemStock.setCellValueFactory(v -> str(v.getValue().getStockInfo()));
        colItemType.setCellFactory(col -> new ItemTypeCell());
        itemsTable.setItems(orderItems);
        itemsTable.setPlaceholder(new Label("İş emri seçince parça ve işçilik kalemleri burada görünür."));
        itemsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        itemsTable.getSelectionModel().selectedItemProperty().addListener((obs, oldV, item) -> {
            fillItemForm(item);
            updateItemButtons();
        });
    }

    private void setupFormatters() {
        kmField.setTextFormatter(new TextFormatter<>(c -> c.getControlNewText().matches("\\d{0,10}") ? c : null));
        itemQuantityField.setTextFormatter(decimalFormatter());
        itemUnitPriceField.setTextFormatter(decimalFormatter());
        itemQuantityField.textProperty().addListener((obs, oldV, newV) -> updateItemPreview());
        itemUnitPriceField.textProperty().addListener((obs, oldV, newV) -> updateItemPreview());
        itemQuantityField.setText("1");
        itemUnitPriceField.setText("0");
        updateItemPreview();
    }

    private TextFormatter<String> decimalFormatter() {
        return new TextFormatter<>(c -> c.getControlNewText().matches("[0-9.,]{0,14}") ? c : null);
    }

    @FXML
    public void onRefresh() {
        long selectedId = selectedOrderId();
        reloadAll();
        if (selectedId > 0) selectById(selectedId);
    }

    private void reloadAll() {
        try {
            customers.setAll(customerDAO.findAllByTenant(tenantId()));
            vehicles.setAll(vehicleDAO.findAllByTenant(tenantId()));
            parts.setAll(partDAO.findActiveByTenant(tenantId()));
            master.setAll(serviceOrderDAO.findAllByTenant(tenantId()));
            applyFilter();
            updateStats();
            msg("İş emirleri yüklendi: " + master.size());
        } catch (Exception e) {
            UiMessages.log("İş emirleri yüklenemedi", e);
            msg(UiMessages.loadFailed("İş emirleri", e));
        }
    }

    private void loadItems(ServiceOrder order) {
        orderItems.clear();
        if (order == null) {
            selectedOrderLabel.setText("İş emri seçilmedi");
            itemCountLabel.setText("0 kalem");
            itemTotalsLabel.setText("Parça: " + formatMoney(BigDecimal.ZERO) + " • İşçilik: " + formatMoney(BigDecimal.ZERO));
            clearItemFormOnly();
            return;
        }

        try {
            orderItems.setAll(itemDAO.findByOrder(tenantId(), order.getServiceOrderId()));
            selectedOrderLabel.setText(order.getOrderNo() + " • " + nvl(order.getPlateNo()));
            itemCountLabel.setText(orderItems.size() + " kalem");
            itemTotalsLabel.setText("Parça: " + formatMoney(order.getSubtotalParts())
                    + " • İşçilik: " + formatMoney(order.getSubtotalLabor())
                    + " • KDV: " + formatMoney(order.getTaxAmount()));
        } catch (Exception e) {
            UiMessages.log("İş emri kalemleri yüklenemedi", e);
            msg(UiMessages.loadFailed("İş emri kalemleri", e));
        }
    }

    @FXML
    public void onAdd() {
        try {
            ServiceOrder order = readFormForInsert();
            long id = serviceOrderDAO.insert(tenantId(), order);
            msg("İş emri oluşturuldu. Şimdi parça/işçilik kalemleri ekleyebilirsiniz.");
            reloadAll();
            selectById(id);
        } catch (Exception e) {
            UiMessages.log("İş emri ekleme başarısız", e);
            msg(UiMessages.friendly("İş emri ekleme", e));
        }
    }

    @FXML
    public void onUpdate() {
        ServiceOrder selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) { msg("Güncellemek için önce iş emri seçin."); return; }

        try {
            ServiceOrder order = readFormForUpdate(selected);
            serviceOrderDAO.update(tenantId(), order);
            msg("İş emri güncellendi.");
            reloadAll();
            selectById(selected.getServiceOrderId());
        } catch (Exception e) {
            UiMessages.log("İş emri güncelleme başarısız", e);
            msg(UiMessages.friendly("İş emri güncelleme", e));
        }
    }

    @FXML
    public void onComplete() {
        changeStatus(ServiceOrderStatus.COMPLETED, "İş emri tamamlandı.");
    }

    @FXML
    public void onDeliver() {
        changeStatus(ServiceOrderStatus.DELIVERED, "Araç teslim edildi.");
    }

    @FXML
    public void onDelete() {
        ServiceOrder selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) { msg("Silmek için önce iş emri seçin."); return; }

        Alert a = new Alert(Alert.AlertType.CONFIRMATION);
        a.setTitle("İş Emri Silme");
        a.setHeaderText(selected.getOrderNo() + " silinsin mi?");
        a.setContentText("Bu işlem iş emrinin parça/işçilik kalemlerini de siler. Geri alınamaz.");
        ButtonType ok = new ButtonType("Evet, sil", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancel = new ButtonType("Vazgeç", ButtonBar.ButtonData.CANCEL_CLOSE);
        a.getButtonTypes().setAll(ok, cancel);
        if (a.showAndWait().orElse(cancel) != ok) return;

        try {
            serviceOrderDAO.delete(tenantId(), selected.getServiceOrderId());
            msg("İş emri silindi.");
            reloadAll();
            onClear();
        } catch (Exception e) {
            UiMessages.log("İş emri silme başarısız", e);
            msg(UiMessages.friendly("İş emri silme", e));
        }
    }

    @FXML
    public void onExportPdf() {
        ServiceOrder selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            msg("PDF oluşturmak için önce iş emri seçin.");
            return;
        }

        try {
            if (orderItems.isEmpty()) {
                orderItems.setAll(itemDAO.findByOrder(tenantId(), selected.getServiceOrderId()));
            }

            FileChooser chooser = new FileChooser();
            chooser.setTitle("PDF Servis Formu Kaydet");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF dosyası", "*.pdf"));
            chooser.setInitialFileName(safeFileName(selected.getOrderNo()) + "-servis-formu.pdf");
            File exportDir = new File("data/exports");
            if (!exportDir.exists()) exportDir.mkdirs();
            if (exportDir.exists()) chooser.setInitialDirectory(exportDir);

            File target = chooser.showSaveDialog(table.getScene().getWindow());
            if (target == null) {
                msg("PDF oluşturma iptal edildi.");
                return;
            }

            File saved = pdfService.export(
                    selected,
                    java.util.List.copyOf(orderItems),
                    customerById(selected.getCustomerId()),
                    vehicleById(selected.getVehicleId()),
                    target
            );
            msg("PDF servis formu oluşturuldu: " + saved.getName());
        } catch (Exception e) {
            UiMessages.log("PDF servis formu oluşturulamadı", e);
            msg(UiMessages.friendly("PDF oluşturma", e));
        }
    }

    @FXML
    public void onClear() {
        table.getSelectionModel().clearSelection();
        clearOrderFormOnly();
        orderItems.clear();
        selectedOrderLabel.setText("İş emri seçilmedi");
        itemCountLabel.setText("0 kalem");
        itemTotalsLabel.setText("Parça: " + formatMoney(BigDecimal.ZERO) + " • İşçilik: " + formatMoney(BigDecimal.ZERO));
        clearItemFormOnly();
        updateActionButtons(null);
        updateItemButtons();
        msg("");
    }

    @FXML
    public void onAddItem() {
        ServiceOrder selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) { msg("Kalem eklemek için önce iş emri seçin."); return; }
        try {
            ServiceOrderItem item = readItemForm(selected);
            long itemId = itemDAO.insert(tenantId(), item);
            msg("Kalem eklendi. İş emri toplamı güncellendi.");
            reloadAfterItemChange(selected.getServiceOrderId(), itemId);
        } catch (Exception e) {
            UiMessages.log("Kalem ekleme başarısız", e);
            msg(UiMessages.friendly("Kalem ekleme", e));
        }
    }

    @FXML
    public void onUpdateItem() {
        ServiceOrder selected = table.getSelectionModel().getSelectedItem();
        ServiceOrderItem selectedItem = itemsTable.getSelectionModel().getSelectedItem();
        if (selected == null) { msg("Kalem güncellemek için önce iş emri seçin."); return; }
        if (selectedItem == null) { msg("Güncellemek için önce kalem seçin."); return; }
        try {
            ServiceOrderItem item = readItemForm(selected);
            item.setItemId(selectedItem.getItemId());
            itemDAO.update(tenantId(), item);
            msg("Kalem güncellendi. Toplam yeniden hesaplandı.");
            reloadAfterItemChange(selected.getServiceOrderId(), selectedItem.getItemId());
        } catch (Exception e) {
            UiMessages.log("Kalem güncelleme başarısız", e);
            msg(UiMessages.friendly("Kalem güncelleme", e));
        }
    }

    @FXML
    public void onDeleteItem() {
        ServiceOrder selected = table.getSelectionModel().getSelectedItem();
        ServiceOrderItem item = itemsTable.getSelectionModel().getSelectedItem();
        if (selected == null) { msg("Kalem silmek için önce iş emri seçin."); return; }
        if (item == null) { msg("Silmek için önce kalem seçin."); return; }

        Alert a = new Alert(Alert.AlertType.CONFIRMATION);
        a.setTitle("Kalem Silme");
        a.setHeaderText(item.getDescription() + " silinsin mi?");
        a.setContentText("Parça kalemlerinde stok iadesi yapılır ve iş emri toplamı yeniden hesaplanır.");
        ButtonType ok = new ButtonType("Evet, sil", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancel = new ButtonType("Vazgeç", ButtonBar.ButtonData.CANCEL_CLOSE);
        a.getButtonTypes().setAll(ok, cancel);
        if (a.showAndWait().orElse(cancel) != ok) return;

        try {
            itemDAO.delete(tenantId(), item.getItemId());
            msg("Kalem silindi. Toplam yeniden hesaplandı.");
            reloadAfterItemChange(selected.getServiceOrderId(), 0);
        } catch (Exception e) {
            UiMessages.log("Kalem silme başarısız", e);
            msg(UiMessages.friendly("Kalem silme", e));
        }
    }

    @FXML
    public void onClearItem() {
        itemsTable.getSelectionModel().clearSelection();
        clearItemFormOnly();
        updateItemButtons();
    }

    private void reloadAfterItemChange(long orderId, long itemId) {
        reloadAll();
        selectById(orderId);
        if (itemId > 0) selectItemById(itemId);
    }

    private void changeStatus(ServiceOrderStatus status, String successMessage) {
        ServiceOrder selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) { msg("Önce iş emri seçin."); return; }
        try {
            serviceOrderDAO.updateStatus(tenantId(), selected.getServiceOrderId(), status);
            msg(successMessage);
            reloadAll();
            selectById(selected.getServiceOrderId());
        } catch (Exception e) {
            UiMessages.log("İş emri durumu güncellenemedi", e);
            msg(UiMessages.friendly("Durum güncelleme", e));
        }
    }

    private ServiceOrder readFormForInsert() {
        ServiceOrder o = new ServiceOrder();
        o.setTenantId(tenantId());
        applyFormTo(o);
        return o;
    }

    private ServiceOrder readFormForUpdate(ServiceOrder base) {
        ServiceOrder o = new ServiceOrder();
        o.setServiceOrderId(base.getServiceOrderId());
        o.setTenantId(tenantId());
        applyFormTo(o);
        return o;
    }

    private void applyFormTo(ServiceOrder o) {
        Customer customer = customerBox.getValue();
        Vehicle vehicle = vehicleBox.getValue();
        if (customer == null) throw new IllegalArgumentException("Müşteri seçimi zorunlu.");
        if (vehicle == null) throw new IllegalArgumentException("Araç seçimi zorunlu.");

        if (vehicle.getCustomerId() != null && !vehicle.getCustomerId().equals(customer.getCustomerId())) {
            throw new IllegalArgumentException("Seçilen araç, seçilen müşteriye ait görünmüyor.");
        }

        o.setCustomerId(customer.getCustomerId());
        o.setVehicleId(vehicle.getVehicleId());
        o.setPromisedAt(toPromisedDateTime(promisedPicker.getValue()));
        o.setOdometerKm(parseNullableLong(kmField.getText(), "KM"));
        o.setFuelLevel(fuelBox.getValue());
        o.setPriority(priorityBox.getValue());
        o.setStatus(statusBox.getValue());
        o.setCustomerComplaint(blankToNull(complaintArea.getText()));
        o.setServiceNotes(blankToNull(notesArea.getText()));

        if (o.getCustomerComplaint() == null) {
            throw new IllegalArgumentException("Müşteri şikayeti / talep alanı boş olamaz.");
        }
    }

    private ServiceOrderItem readItemForm(ServiceOrder order) {
        ServiceOrderItem item = new ServiceOrderItem();
        item.setTenantId(tenantId());
        item.setServiceOrderId(order.getServiceOrderId());
        item.setLineType(itemTypeBox.getValue());
        if (item.getLineType() == ServiceOrderItemType.PART) {
            Part p = partBox.getValue();
            if (p == null) throw new IllegalArgumentException("Parça kalemi için stok parçası seçin.");
            item.setPartId(p.getPartId());
        } else {
            item.setPartId(null);
        }
        item.setDescription(blankToNull(itemDescriptionField.getText()));
        if (item.getDescription() == null) throw new IllegalArgumentException("Kalem açıklaması boş olamaz.");
        item.setQuantity(parseMoney(itemQuantityField.getText(), "Adet/Miktar"));
        item.setUnitPrice(parseMoney(itemUnitPriceField.getText(), "Birim fiyat"));
        item.recalculate();
        return item;
    }

    private void fillForm(ServiceOrder o) {
        if (o == null) {
            clearOrderFormOnly();
            return;
        }

        orderNoField.setText(nvl(o.getOrderNo()));
        selectCustomer(o.getCustomerId());
        selectVehicle(o.getVehicleId());
        promisedPicker.setValue(o.getPromisedAt() == null ? null : o.getPromisedAt().toLocalDate());
        kmField.setText(o.getOdometerKm() == null ? "" : String.valueOf(o.getOdometerKm()));
        fuelBox.getSelectionModel().select(o.getFuelLevel());
        priorityBox.getSelectionModel().select(o.getPriority());
        statusBox.getSelectionModel().select(o.getStatus());
        complaintArea.setText(nvl(o.getCustomerComplaint()));
        notesArea.setText(nvl(o.getServiceNotes()));
        totalInfoLabel.setText("Toplam: " + formatMoney(o.getGrandTotal()) + "  |  Parça: " + formatMoney(o.getSubtotalParts()) + "  |  İşçilik: " + formatMoney(o.getSubtotalLabor()));
        paymentInfoLabel.setText("Ödeme: " + paymentLabel(o));
    }

    private void fillItemForm(ServiceOrderItem item) {
        if (item == null) {
            clearItemFormOnly();
            return;
        }
        itemTypeBox.getSelectionModel().select(item.getLineType());
        selectPart(item.getPartId());
        itemDescriptionField.setText(nvl(item.getDescription()));
        itemQuantityField.setText(formatPlain(item.getQuantity()));
        itemUnitPriceField.setText(formatPlain(item.getUnitPrice()));
        updateItemPreview();
    }

    private void clearOrderFormOnly() {
        orderNoField.clear();
        customerBox.getSelectionModel().clearSelection();
        vehicleBox.getSelectionModel().clearSelection();
        promisedPicker.setValue(null);
        kmField.clear();
        fuelBox.getSelectionModel().clearSelection();
        priorityBox.getSelectionModel().select(ServicePriority.NORMAL);
        statusBox.getSelectionModel().select(ServiceOrderStatus.NEW);
        complaintArea.clear();
        notesArea.clear();
        totalInfoLabel.setText("Toplam: " + formatMoney(BigDecimal.ZERO));
        paymentInfoLabel.setText("Ödeme: Bekliyor");
    }

    private void clearItemFormOnly() {
        itemTypeBox.getSelectionModel().select(ServiceOrderItemType.PART);
        partBox.getSelectionModel().clearSelection();
        itemDescriptionField.clear();
        itemQuantityField.setText("1");
        itemUnitPriceField.setText("0");
        partStockLabel.setText("Stok: -");
        updateItemPreview();
        onItemTypeChanged();
    }

    private void applyFilter() {
        if (filtered == null) return;
        String q = normalize(searchField == null ? "" : searchField.getText());
        String statusLabel = statusFilterBox == null ? FILTER_ALL : statusFilterBox.getValue();

        filtered.setPredicate(order -> {
            if (order == null) return false;
            boolean statusOk = statusLabel == null || FILTER_ALL.equals(statusLabel)
                    || statusLabel.equals(order.getStatusLabel());
            if (!statusOk) return false;

            if (q.isBlank()) return true;
            String blob = normalize(String.join(" ",
                    nvl(order.getOrderNo()),
                    nvl(order.getCustomerName()),
                    nvl(order.getVehicleLabel()),
                    nvl(order.getPlateNo()),
                    nvl(order.getStatusLabel()),
                    nvl(order.getPriorityLabel()),
                    nvl(order.getCustomerComplaint())
            ));
            return blob.contains(q);
        });
        updateStats();
    }

    private void updateStats() {
        long total = master.size();
        long open = master.stream().filter(o -> o.getStatus() != null && o.getStatus().isOpen()).count();
        long waiting = master.stream().filter(o -> o.getStatus() == ServiceOrderStatus.WAITING_PART).count();
        long completed = master.stream().filter(o -> o.getStatus() == ServiceOrderStatus.COMPLETED || o.getStatus() == ServiceOrderStatus.DELIVERED).count();

        totalOrdersLabel.setText(String.valueOf(total));
        openOrdersLabel.setText(String.valueOf(open));
        waitingPartLabel.setText(String.valueOf(waiting));
        completedLabel.setText(String.valueOf(completed));
    }

    private void updateActionButtons(ServiceOrder selected) {
        boolean has = selected != null;
        updateBtn.setDisable(!has);
        completeBtn.setDisable(!has || selected.getStatus() == ServiceOrderStatus.COMPLETED || selected.getStatus() == ServiceOrderStatus.DELIVERED);
        deliverBtn.setDisable(!has || selected.getStatus() == ServiceOrderStatus.DELIVERED || selected.getStatus() == ServiceOrderStatus.CANCELLED);
        deleteBtn.setDisable(!has);
        if (pdfBtn != null) pdfBtn.setDisable(!has);
    }

    private void updateItemButtons() {
        boolean hasOrder = table.getSelectionModel().getSelectedItem() != null;
        boolean hasItem = itemsTable.getSelectionModel().getSelectedItem() != null;
        itemAddBtn.setDisable(!hasOrder);
        itemUpdateBtn.setDisable(!hasOrder || !hasItem);
        itemDeleteBtn.setDisable(!hasOrder || !hasItem);
    }

    private void onItemTypeChanged() {
        ServiceOrderItemType type = itemTypeBox.getValue();
        boolean isPart = type == ServiceOrderItemType.PART;
        partBox.setDisable(!isPart);
        if (!isPart) {
            partBox.getSelectionModel().clearSelection();
            partStockLabel.setText("Stok: işçilik/servis kaleminde uygulanmaz");
        } else {
            Part p = partBox.getValue();
            partStockLabel.setText(p == null ? "Stok: parça seçin" : "Stok: " + formatQuantity(p.getStockQuantity()) + " " + nvl(p.getUnit()));
        }
    }

    private void onPartSelected(Part part) {
        if (part == null) {
            if (itemTypeBox.getValue() == ServiceOrderItemType.PART) partStockLabel.setText("Stok: parça seçin");
            return;
        }
        if (itemTypeBox.getValue() == ServiceOrderItemType.PART) {
            itemDescriptionField.setText(part.getPartName());
            itemUnitPriceField.setText(formatPlain(part.getSalePrice()));
            partStockLabel.setText("Stok: " + formatQuantity(part.getStockQuantity()) + " " + nvl(part.getUnit()));
            updateItemPreview();
        }
    }

    private void updateItemPreview() {
        try {
            BigDecimal qty = parseMoneyAllowBlank(itemQuantityField.getText());
            BigDecimal unit = parseMoneyAllowBlank(itemUnitPriceField.getText());
            BigDecimal total = qty.multiply(unit).setScale(2, RoundingMode.HALF_UP);
            itemPreviewLabel.setText("Kalem toplamı: " + formatMoney(total));
        } catch (Exception ignored) {
            itemPreviewLabel.setText("Kalem toplamı: -");
        }
    }

    private long selectedOrderId() {
        ServiceOrder selected = table == null ? null : table.getSelectionModel().getSelectedItem();
        return selected == null ? 0 : selected.getServiceOrderId();
    }

    private void selectById(long id) {
        for (ServiceOrder o : table.getItems()) {
            if (o.getServiceOrderId() == id) {
                table.getSelectionModel().select(o);
                table.scrollTo(o);
                return;
            }
        }
    }

    private void selectItemById(long id) {
        for (ServiceOrderItem item : itemsTable.getItems()) {
            if (item.getItemId() == id) {
                itemsTable.getSelectionModel().select(item);
                itemsTable.scrollTo(item);
                return;
            }
        }
    }

    private void selectCustomer(long customerId) {
        for (Customer c : customers) {
            if (c.getCustomerId() != null && c.getCustomerId() == customerId) {
                customerBox.getSelectionModel().select(c);
                return;
            }
        }
        customerBox.getSelectionModel().clearSelection();
    }

    private void selectVehicle(long vehicleId) {
        for (Vehicle v : vehicles) {
            if (v.getVehicleId() == vehicleId) {
                vehicleBox.getSelectionModel().select(v);
                return;
            }
        }
        vehicleBox.getSelectionModel().clearSelection();
    }

    private void selectPart(Long partId) {
        if (partId == null) {
            partBox.getSelectionModel().clearSelection();
            return;
        }
        for (Part p : parts) {
            if (p.getPartId() == partId) {
                partBox.getSelectionModel().select(p);
                return;
            }
        }
        partBox.getSelectionModel().clearSelection();
    }

    private void selectVehicleCustomer(Vehicle vehicle) {
        if (vehicle == null || vehicle.getCustomerId() == null) return;
        Customer current = customerBox.getValue();
        if (current != null && current.getCustomerId() != null && current.getCustomerId().equals(vehicle.getCustomerId())) return;
        selectCustomer(vehicle.getCustomerId());
    }

    private Customer customerById(long customerId) {
        for (Customer c : customers) {
            if (c.getCustomerId() != null && c.getCustomerId() == customerId) return c;
        }
        return null;
    }

    private Vehicle vehicleById(long vehicleId) {
        for (Vehicle v : vehicles) {
            if (v.getVehicleId() == vehicleId) return v;
        }
        return null;
    }

    private String safeFileName(String raw) {
        String value = nvl(raw).trim();
        if (value.isBlank()) value = "servis-formu";
        return value.replaceAll("[^a-zA-Z0-9._-]", "-");
    }

    private String formatVehicle(Vehicle v) {
        if (v == null) return "";
        return nvl(v.getPlateNo()) + " • " + nvl(v.getMake()) + " " + nvl(v.getModel());
    }

    private String paymentLabel(ServiceOrder o) {
        if (o == null) return "";
        String status = o.getPaymentStatus() == null ? "UNPAID" : o.getPaymentStatus();
        return switch (status) {
            case "PAID" -> "Ödendi";
            case "PARTIAL" -> "Kısmi • Kalan " + formatMoney(o.getRemainingAmount());
            default -> "Bekliyor";
        };
    }

    private String formatDateTime(LocalDateTime dateTime) {
        if (dateTime == null) return "";
        return dateTime.format(DATE_TIME);
    }

    private String formatMoney(BigDecimal amount) {
        return MONEY.format(amount == null ? BigDecimal.ZERO : amount);
    }

    private String formatQuantity(BigDecimal amount) {
        if (amount == null) return "0";
        return amount.stripTrailingZeros().toPlainString();
    }

    private String formatPlain(BigDecimal amount) {
        if (amount == null) return "0";
        return amount.setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }

    private LocalDateTime toPromisedDateTime(LocalDate date) {
        return date == null ? null : date.atTime(18, 0);
    }

    private Long parseNullableLong(String raw, String fieldName) {
        String value = raw == null ? "" : raw.trim();
        if (value.isBlank()) return null;
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(fieldName + " sayısal olmalı.");
        }
    }

    private BigDecimal parseMoney(String raw, String fieldName) {
        String value = raw == null ? "" : raw.trim();
        if (value.isBlank()) throw new IllegalArgumentException(fieldName + " boş olamaz.");
        try {
            return parseDecimal(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(fieldName + " geçerli bir sayı olmalı.");
        }
    }

    private BigDecimal parseMoneyAllowBlank(String raw) {
        String value = raw == null ? "" : raw.trim();
        if (value.isBlank()) return BigDecimal.ZERO;
        return parseDecimal(value);
    }

    private BigDecimal parseDecimal(String raw) {
        String value = raw.trim();
        if (value.contains(",")) value = value.replace(".", "").replace(",", ".");
        return new BigDecimal(value).setScale(2, RoundingMode.HALF_UP);
    }

    private String blankToNull(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    private String normalize(String s) {
        return nvl(s).toLowerCase(new Locale("tr", "TR")).trim();
    }

    private String nvl(String s) {
        return s == null ? "" : s;
    }

    private SimpleStringProperty str(String s) {
        return new SimpleStringProperty(s == null ? "" : s);
    }

    private void msg(String text) {
        msgLabel.setText(text == null ? "" : text);
    }

    private static final class BadgeCell extends TableCell<ServiceOrder, String> {
        @Override protected void updateItem(String item, boolean empty) {
            super.updateItem(item, empty);
            getStyleClass().removeAll("badge-new", "badge-inspection", "badge-repair", "badge-waiting", "badge-completed", "badge-delivered", "badge-cancelled");
            setText(empty || item == null ? null : item);
            if (empty || item == null) return;
            switch (item) {
                case "Yeni" -> getStyleClass().add("badge-new");
                case "Kontrolde" -> getStyleClass().add("badge-inspection");
                case "Onarımda" -> getStyleClass().add("badge-repair");
                case "Parça Bekliyor" -> getStyleClass().add("badge-waiting");
                case "Tamamlandı" -> getStyleClass().add("badge-completed");
                case "Teslim Edildi" -> getStyleClass().add("badge-delivered");
                case "İptal" -> getStyleClass().add("badge-cancelled");
            }
        }
    }

    private static final class PriorityCell extends TableCell<ServiceOrder, String> {
        @Override protected void updateItem(String item, boolean empty) {
            super.updateItem(item, empty);
            getStyleClass().removeAll("priority-low", "priority-normal", "priority-high", "priority-urgent");
            setText(empty || item == null ? null : item);
            if (empty || item == null) return;
            switch (item) {
                case "Düşük" -> getStyleClass().add("priority-low");
                case "Normal" -> getStyleClass().add("priority-normal");
                case "Yüksek" -> getStyleClass().add("priority-high");
                case "Acil" -> getStyleClass().add("priority-urgent");
            }
        }
    }

    private static final class ItemTypeCell extends TableCell<ServiceOrderItem, String> {
        @Override protected void updateItem(String item, boolean empty) {
            super.updateItem(item, empty);
            getStyleClass().removeAll("item-type-part", "item-type-labor", "item-type-service", "item-type-other");
            setText(empty || item == null ? null : item);
            if (empty || item == null) return;
            switch (item) {
                case "Parça" -> getStyleClass().add("item-type-part");
                case "İşçilik" -> getStyleClass().add("item-type-labor");
                case "Servis" -> getStyleClass().add("item-type-service");
                case "Diğer" -> getStyleClass().add("item-type-other");
            }
        }
    }
}
