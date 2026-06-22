package com.osman.vssfx.ui.controllers;

import com.osman.vssfx.auth.SessionContext;
import com.osman.vssfx.db.Db;
import com.osman.vssfx.ui.ThemeManager;
import com.osman.vssfx.ui.UiMessages;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.List;

public class MainController {

    @FXML private ComboBox<String> themeBox;
    @FXML private StackPane contentPane;
    @FXML private Label viewTitleLabel;
    @FXML private Label tenantLabel;
    @FXML private Label userEmailLabel;
    @FXML private Label userRoleLabel;
    @FXML private Label dbStatusLabel;

    @FXML private Button dashboardBtn;
    @FXML private Button vehiclesBtn;
    @FXML private Button customersBtn;
    @FXML private Button maintenanceBtn;
    @FXML private Button serviceOrdersBtn;
    @FXML private Button driversBtn;
    @FXML private Button assignmentsBtn;

    private List<Button> navButtons;

    @FXML
    public void initialize() {
        if (!SessionContext.isLoggedIn()) {
            Platform.runLater(this::goToLogin);
            return;
        }

        navButtons = List.of(dashboardBtn, customersBtn, vehiclesBtn, serviceOrdersBtn, maintenanceBtn, driversBtn, assignmentsBtn);

        setupUserInfo();
        setupThemeBox();
        updateDbStatus();
        openView("Dashboard", "DashboardView.fxml", dashboardBtn);
    }

    @FXML public void onOpenDashboard() { openView("Dashboard", "DashboardView.fxml", dashboardBtn); }
    @FXML public void onOpenVehicles() { openView("Araçlar", "VehiclesView.fxml", vehiclesBtn); }
    @FXML public void onOpenCustomers() { openView("Müşteriler", "CustomersView.fxml", customersBtn); }
    @FXML public void onOpenMaintenance() { openView("Bakım Kayıtları", "MaintenanceView.fxml", maintenanceBtn); }
    @FXML public void onOpenServiceOrders() { openView("İş Emirleri", "ServiceOrdersView.fxml", serviceOrdersBtn); }
    @FXML public void onOpenDrivers() { openView("Sürücüler", "DriversView.fxml", driversBtn); }
    @FXML public void onOpenAssignments() { openView("Zimmetler", "AssignmentsView.fxml", assignmentsBtn); }

    @FXML
    public void onLogout() {
        SessionContext.clear();
        goToLogin();
    }

    private void setupUserInfo() {
        tenantLabel.setText("Firma/Tenant: " + SessionContext.tenantId());
        userEmailLabel.setText(SessionContext.email() == null ? "Kullanıcı" : SessionContext.email());
        userRoleLabel.setText(roleText(SessionContext.role()));
    }

    private void setupThemeBox() {
        themeBox.getItems().setAll("Açık", "Koyu");

        var current = ThemeManager.loadTheme();
        themeBox.getSelectionModel().select(current == ThemeManager.Theme.DARK ? "Koyu" : "Açık");

        themeBox.valueProperty().addListener((obs, oldV, newV) -> {
            if (newV == null) return;
            ThemeManager.Theme t = "Koyu".equals(newV) ? ThemeManager.Theme.DARK : ThemeManager.Theme.LIGHT;
            var scene = themeBox.getScene();
            if (scene == null) return;
            ThemeManager.apply(scene, t);
        });
    }

    private void updateDbStatus() {
        boolean ok = Db.ping();
        dbStatusLabel.setText(ok ? "DB Bağlı" : "DB Bağlantı Yok");
        dbStatusLabel.getStyleClass().removeAll("status-ok", "status-error");
        dbStatusLabel.getStyleClass().add(ok ? "status-ok" : "status-error");
    }

    private void openView(String title, String fxmlName, Button activeButton) {
        try {
            var url = getClass().getResource("/com/osman/vssfx/ui/views/" + fxmlName);
            if (url == null) throw new IllegalStateException(fxmlName + " bulunamadı.");

            Parent view = FXMLLoader.load(url);
            contentPane.getChildren().setAll(view);
            viewTitleLabel.setText(title);
            setActive(activeButton);
        } catch (Exception e) {
            UiMessages.log(title + " ekranı yüklenemedi", e);
            showLoadError(title, e);
        }
    }

    private void showLoadError(String title, Exception e) {
        Label head = new Label(title + " ekranı yüklenemedi");
        head.getStyleClass().add("section-title");

        Label body = new Label(UiMessages.friendly("Ekran yükleme", e));
        body.setWrapText(true);

        VBox box = new VBox(10, head, body);
        box.getStyleClass().add("card");
        box.setPadding(new Insets(18));
        box.setMaxWidth(640);
        contentPane.getChildren().setAll(box);
    }

    private void setActive(Button active) {
        if (navButtons == null) return;
        for (Button b : navButtons) {
            b.getStyleClass().remove("side-button-active");
        }
        if (active != null && !active.getStyleClass().contains("side-button-active")) {
            active.getStyleClass().add("side-button-active");
        }
    }

    private String roleText(String role) {
        if (role == null || role.isBlank()) return "Kullanıcı";
        return switch (role) {
            case "SERVICE_ADMIN" -> "Servis Yöneticisi";
            case "SERVICE_STAFF" -> "Servis Personeli";
            case "CUSTOMER" -> "Müşteri";
            default -> role;
        };
    }

    private void goToLogin() {
        try {
            var scene = (themeBox != null) ? themeBox.getScene() : null;
            if (scene == null) return;

            var url = getClass().getResource("/com/osman/vssfx/ui/views/LoginView.fxml");
            if (url == null) throw new IllegalStateException("LoginView.fxml bulunamadı!");

            Parent loginRoot = FXMLLoader.load(url);
            scene.setRoot(loginRoot);
            ThemeManager.apply(scene, ThemeManager.loadTheme());
        } catch (Exception e) {
            UiMessages.log("Login ekranına dönülemedi", e);
        }
    }
}
