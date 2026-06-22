package com.osman.vssfx.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class Assignment {
    private Long assignmentId;
    private Long tenantId;
    private Long vehicleId;
    private Long driverId;
    private LocalDate startDate;
    private LocalDate endDate;
    private String status = "ACTIVE";
    private String notes;
    private LocalDateTime createdAt;

    private String plateNo;
    private String vehicleText;
    private String driverName;

    public Long getAssignmentId() { return assignmentId; }
    public void setAssignmentId(Long assignmentId) { this.assignmentId = assignmentId; }

    public Long getTenantId() { return tenantId; }
    public void setTenantId(Long tenantId) { this.tenantId = tenantId; }

    public Long getVehicleId() { return vehicleId; }
    public void setVehicleId(Long vehicleId) { this.vehicleId = vehicleId; }

    public Long getDriverId() { return driverId; }
    public void setDriverId(Long driverId) { this.driverId = driverId; }

    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }

    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = (status == null || status.isBlank()) ? "ACTIVE" : status; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public String getPlateNo() { return plateNo; }
    public void setPlateNo(String plateNo) { this.plateNo = plateNo; }

    public String getVehicleText() { return vehicleText; }
    public void setVehicleText(String vehicleText) { this.vehicleText = vehicleText; }

    public String getDriverName() { return driverName; }
    public void setDriverName(String driverName) { this.driverName = driverName; }
}
