package com.osman.vssfx.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class DashboardStats {
    private long totalVehicles;
    private long activeVehicles;
    private long inServiceVehicles;
    private long assignedVehicles;
    private long totalCustomers;
    private long totalDrivers;
    private long activeAssignments;
    private long totalMaintenance;
    private BigDecimal totalMaintenanceCost = BigDecimal.ZERO;
    private List<MaintenanceSummary> latestMaintenance = new ArrayList<>();
    private List<VehicleSummary> inServiceList = new ArrayList<>();

    public long getTotalVehicles() { return totalVehicles; }
    public void setTotalVehicles(long totalVehicles) { this.totalVehicles = totalVehicles; }

    public long getActiveVehicles() { return activeVehicles; }
    public void setActiveVehicles(long activeVehicles) { this.activeVehicles = activeVehicles; }

    public long getInServiceVehicles() { return inServiceVehicles; }
    public void setInServiceVehicles(long inServiceVehicles) { this.inServiceVehicles = inServiceVehicles; }

    public long getAssignedVehicles() { return assignedVehicles; }
    public void setAssignedVehicles(long assignedVehicles) { this.assignedVehicles = assignedVehicles; }

    public long getTotalCustomers() { return totalCustomers; }
    public void setTotalCustomers(long totalCustomers) { this.totalCustomers = totalCustomers; }

    public long getTotalDrivers() { return totalDrivers; }
    public void setTotalDrivers(long totalDrivers) { this.totalDrivers = totalDrivers; }

    public long getActiveAssignments() { return activeAssignments; }
    public void setActiveAssignments(long activeAssignments) { this.activeAssignments = activeAssignments; }

    public long getTotalMaintenance() { return totalMaintenance; }
    public void setTotalMaintenance(long totalMaintenance) { this.totalMaintenance = totalMaintenance; }

    public BigDecimal getTotalMaintenanceCost() { return totalMaintenanceCost; }
    public void setTotalMaintenanceCost(BigDecimal totalMaintenanceCost) { this.totalMaintenanceCost = totalMaintenanceCost == null ? BigDecimal.ZERO : totalMaintenanceCost; }

    public List<MaintenanceSummary> getLatestMaintenance() { return latestMaintenance; }
    public void setLatestMaintenance(List<MaintenanceSummary> latestMaintenance) { this.latestMaintenance = latestMaintenance; }

    public List<VehicleSummary> getInServiceList() { return inServiceList; }
    public void setInServiceList(List<VehicleSummary> inServiceList) { this.inServiceList = inServiceList; }

    public static class MaintenanceSummary {
        private String plateNo;
        private String maintDate;
        private String maintType;
        private String cost;

        public String getPlateNo() { return plateNo; }
        public void setPlateNo(String plateNo) { this.plateNo = plateNo; }
        public String getMaintDate() { return maintDate; }
        public void setMaintDate(String maintDate) { this.maintDate = maintDate; }
        public String getMaintType() { return maintType; }
        public void setMaintType(String maintType) { this.maintType = maintType; }
        public String getCost() { return cost; }
        public void setCost(String cost) { this.cost = cost; }
    }

    public static class VehicleSummary {
        private String plateNo;
        private String vehicleText;
        private String customerName;
        private String serviceEntryDate;

        public String getPlateNo() { return plateNo; }
        public void setPlateNo(String plateNo) { this.plateNo = plateNo; }
        public String getVehicleText() { return vehicleText; }
        public void setVehicleText(String vehicleText) { this.vehicleText = vehicleText; }
        public String getCustomerName() { return customerName; }
        public void setCustomerName(String customerName) { this.customerName = customerName; }
        public String getServiceEntryDate() { return serviceEntryDate; }
        public void setServiceEntryDate(String serviceEntryDate) { this.serviceEntryDate = serviceEntryDate; }
    }
}
