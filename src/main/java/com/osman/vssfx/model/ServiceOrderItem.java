package com.osman.vssfx.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

public class ServiceOrderItem {
    private long itemId;
    private long tenantId;
    private long serviceOrderId;
    private ServiceOrderItemType lineType = ServiceOrderItemType.LABOR;
    private Long partId;
    private String partCode;
    private String partName;
    private String description;
    private BigDecimal quantity = BigDecimal.ONE;
    private BigDecimal unitPrice = BigDecimal.ZERO;
    private BigDecimal lineTotal = BigDecimal.ZERO;
    private BigDecimal stockQuantity;
    private String unit;
    private LocalDateTime createdAt;

    public long getItemId() { return itemId; }
    public void setItemId(long itemId) { this.itemId = itemId; }

    public long getTenantId() { return tenantId; }
    public void setTenantId(long tenantId) { this.tenantId = tenantId; }

    public long getServiceOrderId() { return serviceOrderId; }
    public void setServiceOrderId(long serviceOrderId) { this.serviceOrderId = serviceOrderId; }

    public ServiceOrderItemType getLineType() { return lineType; }
    public void setLineType(ServiceOrderItemType lineType) { this.lineType = lineType == null ? ServiceOrderItemType.LABOR : lineType; }

    public Long getPartId() { return partId; }
    public void setPartId(Long partId) { this.partId = partId; }

    public String getPartCode() { return partCode; }
    public void setPartCode(String partCode) { this.partCode = partCode; }

    public String getPartName() { return partName; }
    public void setPartName(String partName) { this.partName = partName; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public BigDecimal getQuantity() { return quantity; }
    public void setQuantity(BigDecimal quantity) { this.quantity = sanitize(quantity, BigDecimal.ONE); recalculate(); }

    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = sanitize(unitPrice, BigDecimal.ZERO); recalculate(); }

    public BigDecimal getLineTotal() { return lineTotal; }
    public void setLineTotal(BigDecimal lineTotal) { this.lineTotal = sanitize(lineTotal, BigDecimal.ZERO); }

    public BigDecimal getStockQuantity() { return stockQuantity; }
    public void setStockQuantity(BigDecimal stockQuantity) { this.stockQuantity = stockQuantity; }

    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public String getTypeLabel() {
        return lineType == null ? "" : lineType.label();
    }

    public String getStockInfo() {
        if (lineType != ServiceOrderItemType.PART || stockQuantity == null) return "";
        String unitText = unit == null || unit.isBlank() ? "" : " " + unit;
        return stockQuantity.stripTrailingZeros().toPlainString() + unitText;
    }

    public void recalculate() {
        lineTotal = sanitize(quantity, BigDecimal.ZERO)
                .multiply(sanitize(unitPrice, BigDecimal.ZERO))
                .setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal sanitize(BigDecimal value, BigDecimal fallback) {
        return value == null ? fallback : value.setScale(2, RoundingMode.HALF_UP);
    }
}
