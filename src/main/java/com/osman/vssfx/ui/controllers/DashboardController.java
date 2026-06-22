package com.osman.vssfx.ui.controllers;

import com.osman.vssfx.ui.UiMessages;
import com.osman.vssfx.auth.SessionContext;
import com.osman.vssfx.dao.DashboardDAO;
import com.osman.vssfx.model.DashboardStats;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;

import java.math.BigDecimal;

public class DashboardController {

    private final DashboardDAO dao = new DashboardDAO();

    @FXML private Label totalVehiclesLabel;
    @FXML private Label activeVehiclesLabel;
    @FXML private Label inServiceVehiclesLabel;
    @FXML private Label assignedVehiclesLabel;
    @FXML private Label totalCustomersLabel;
    @FXML private Label totalDriversLabel;
    @FXML private Label activeAssignmentsLabel;
    @FXML private Label totalMaintenanceLabel;
    @FXML private Label totalCostLabel;
    @FXML private Label msgLabel;

    @FXML private TableView<DashboardStats.MaintenanceSummary> latestMaintenanceTable;
    @FXML private TableColumn<DashboardStats.MaintenanceSummary, String> colMaintPlate;
    @FXML private TableColumn<DashboardStats.MaintenanceSummary, String> colMaintDate;
    @FXML private TableColumn<DashboardStats.MaintenanceSummary, String> colMaintType;
    @FXML private TableColumn<DashboardStats.MaintenanceSummary, String> colMaintCost;

    @FXML private TableView<DashboardStats.VehicleSummary> inServiceTable;
    @FXML private TableColumn<DashboardStats.VehicleSummary, String> colServicePlate;
    @FXML private TableColumn<DashboardStats.VehicleSummary, String> colServiceVehicle;
    @FXML private TableColumn<DashboardStats.VehicleSummary, String> colServiceCustomer;
    @FXML private TableColumn<DashboardStats.VehicleSummary, String> colServiceDate;

    @FXML
    public void initialize() {
        colMaintPlate.setCellValueFactory(new PropertyValueFactory<>("plateNo"));
        colMaintDate.setCellValueFactory(new PropertyValueFactory<>("maintDate"));
        colMaintType.setCellValueFactory(new PropertyValueFactory<>("maintType"));
        colMaintCost.setCellValueFactory(new PropertyValueFactory<>("cost"));

        colServicePlate.setCellValueFactory(new PropertyValueFactory<>("plateNo"));
        colServiceVehicle.setCellValueFactory(new PropertyValueFactory<>("vehicleText"));
        colServiceCustomer.setCellValueFactory(new PropertyValueFactory<>("customerName"));
        colServiceDate.setCellValueFactory(new PropertyValueFactory<>("serviceEntryDate"));

        latestMaintenanceTable.setPlaceholder(new Label("Henüz bakım hareketi bulunmuyor."));
        inServiceTable.setPlaceholder(new Label("Şu anda bakımda araç bulunmuyor."));

        latestMaintenanceTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        inServiceTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        reload();
    }

    @FXML
    public void onRefresh() {
        reload();
    }

    private void reload() {
        try {
            DashboardStats s = dao.load(tenantId());
            totalVehiclesLabel.setText(String.valueOf(s.getTotalVehicles()));
            activeVehiclesLabel.setText(String.valueOf(s.getActiveVehicles()));
            inServiceVehiclesLabel.setText(String.valueOf(s.getInServiceVehicles()));
            assignedVehiclesLabel.setText(String.valueOf(s.getAssignedVehicles()));
            totalCustomersLabel.setText(String.valueOf(s.getTotalCustomers()));
            totalDriversLabel.setText(String.valueOf(s.getTotalDrivers()));
            activeAssignmentsLabel.setText(String.valueOf(s.getActiveAssignments()));
            totalMaintenanceLabel.setText(String.valueOf(s.getTotalMaintenance()));
            totalCostLabel.setText(formatMoney(s.getTotalMaintenanceCost()));
            latestMaintenanceTable.getItems().setAll(s.getLatestMaintenance());
            inServiceTable.getItems().setAll(s.getInServiceList());
            msg("Dashboard güncellendi.");
        } catch (Exception e) {
            UiMessages.log("Dashboard yüklenemedi", e);
            msg(UiMessages.loadFailed("Dashboard", e));
        }
    }

    private long tenantId() {
        Long tid = SessionContext.tenantId();
        if (tid == null) throw new IllegalStateException("Oturum bulunamadı. Lütfen tekrar giriş yapın.");
        return tid;
    }

    private String formatMoney(BigDecimal value) {
        BigDecimal v = value == null ? BigDecimal.ZERO : value;
        return v.toPlainString() + " ₺";
    }

    private void msg(String text) {
        msgLabel.setText(text == null ? "" : text);
    }
}
