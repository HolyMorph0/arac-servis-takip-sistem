package com.osman.vssfx.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class ServiceOrder {
    private long serviceOrderId;
    private long tenantId;
    private String orderNo;
    private long customerId;
    private long vehicleId;
    private Long assignedUserId;

    private LocalDateTime openedAt;
    private LocalDateTime promisedAt;
    private LocalDateTime closedAt;
    private LocalDateTime deliveredAt;

    private Long odometerKm;
    private FuelLevel fuelLevel;
    private ServicePriority priority = ServicePriority.NORMAL;
    private ServiceOrderStatus status = ServiceOrderStatus.NEW;

    private String customerComplaint;
    private String serviceNotes;

    private BigDecimal subtotalParts = BigDecimal.ZERO;
    private BigDecimal subtotalLabor = BigDecimal.ZERO;
    private BigDecimal discountAmount = BigDecimal.ZERO;
    private BigDecimal taxAmount = BigDecimal.ZERO;
    private BigDecimal grandTotal = BigDecimal.ZERO;
    private BigDecimal paidAmount = BigDecimal.ZERO;
    private String paymentStatus = "UNPAID";
    private String qrToken;

    // Joined/display fields
    private String customerName;
    private String vehicleLabel;
    private String plateNo;

    public long getServiceOrderId() { return serviceOrderId; }
    public void setServiceOrderId(long serviceOrderId) { this.serviceOrderId = serviceOrderId; }

    public long getTenantId() { return tenantId; }
    public void setTenantId(long tenantId) { this.tenantId = tenantId; }

    public String getOrderNo() { return orderNo; }
    public void setOrderNo(String orderNo) { this.orderNo = orderNo; }

    public long getCustomerId() { return customerId; }
    public void setCustomerId(long customerId) { this.customerId = customerId; }

    public long getVehicleId() { return vehicleId; }
    public void setVehicleId(long vehicleId) { this.vehicleId = vehicleId; }

    public Long getAssignedUserId() { return assignedUserId; }
    public void setAssignedUserId(Long assignedUserId) { this.assignedUserId = assignedUserId; }

    public LocalDateTime getOpenedAt() { return openedAt; }
    public void setOpenedAt(LocalDateTime openedAt) { this.openedAt = openedAt; }

    public LocalDateTime getPromisedAt() { return promisedAt; }
    public void setPromisedAt(LocalDateTime promisedAt) { this.promisedAt = promisedAt; }

    public LocalDateTime getClosedAt() { return closedAt; }
    public void setClosedAt(LocalDateTime closedAt) { this.closedAt = closedAt; }

    public LocalDateTime getDeliveredAt() { return deliveredAt; }
    public void setDeliveredAt(LocalDateTime deliveredAt) { this.deliveredAt = deliveredAt; }

    public Long getOdometerKm() { return odometerKm; }
    public void setOdometerKm(Long odometerKm) { this.odometerKm = odometerKm; }

    public FuelLevel getFuelLevel() { return fuelLevel; }
    public void setFuelLevel(FuelLevel fuelLevel) { this.fuelLevel = fuelLevel; }

    public ServicePriority getPriority() { return priority; }
    public void setPriority(ServicePriority priority) { this.priority = priority == null ? ServicePriority.NORMAL : priority; }

    public ServiceOrderStatus getStatus() { return status; }
    public void setStatus(ServiceOrderStatus status) { this.status = status == null ? ServiceOrderStatus.NEW : status; }

    public String getCustomerComplaint() { return customerComplaint; }
    public void setCustomerComplaint(String customerComplaint) { this.customerComplaint = customerComplaint; }

    public String getServiceNotes() { return serviceNotes; }
    public void setServiceNotes(String serviceNotes) { this.serviceNotes = serviceNotes; }

    public BigDecimal getSubtotalParts() { return subtotalParts; }
    public void setSubtotalParts(BigDecimal subtotalParts) { this.subtotalParts = subtotalParts == null ? BigDecimal.ZERO : subtotalParts; }

    public BigDecimal getSubtotalLabor() { return subtotalLabor; }
    public void setSubtotalLabor(BigDecimal subtotalLabor) { this.subtotalLabor = subtotalLabor == null ? BigDecimal.ZERO : subtotalLabor; }

    public BigDecimal getDiscountAmount() { return discountAmount; }
    public void setDiscountAmount(BigDecimal discountAmount) { this.discountAmount = discountAmount == null ? BigDecimal.ZERO : discountAmount; }

    public BigDecimal getTaxAmount() { return taxAmount; }
    public void setTaxAmount(BigDecimal taxAmount) { this.taxAmount = taxAmount == null ? BigDecimal.ZERO : taxAmount; }

    public BigDecimal getGrandTotal() { return grandTotal; }
    public void setGrandTotal(BigDecimal grandTotal) { this.grandTotal = grandTotal == null ? BigDecimal.ZERO : grandTotal; }

    public BigDecimal getPaidAmount() { return paidAmount; }
    public void setPaidAmount(BigDecimal paidAmount) { this.paidAmount = paidAmount == null ? BigDecimal.ZERO : paidAmount; }

    public String getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }

    public String getQrToken() { return qrToken; }
    public void setQrToken(String qrToken) { this.qrToken = qrToken; }

    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }

    public String getVehicleLabel() { return vehicleLabel; }
    public void setVehicleLabel(String vehicleLabel) { this.vehicleLabel = vehicleLabel; }

    public String getPlateNo() { return plateNo; }
    public void setPlateNo(String plateNo) { this.plateNo = plateNo; }

    public String getStatusLabel() { return status == null ? "" : status.label(); }
    public String getPriorityLabel() { return priority == null ? "" : priority.label(); }
    public String getFuelLevelLabel() { return fuelLevel == null ? "" : fuelLevel.label(); }

    public BigDecimal getRemainingAmount() {
        return getGrandTotal().subtract(getPaidAmount());
    }

    @Override
    public String toString() {
        return (orderNo == null ? "İş Emri" : orderNo) + " • " + (plateNo == null ? "" : plateNo);
    }
}
