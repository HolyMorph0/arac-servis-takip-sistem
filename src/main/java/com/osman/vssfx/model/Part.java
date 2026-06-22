package com.osman.vssfx.model;

import java.math.BigDecimal;

public class Part {
    private long partId;
    private long tenantId;
    private String partCode;
    private String partName;
    private String category;
    private String brand;
    private String unit;
    private BigDecimal purchasePrice = BigDecimal.ZERO;
    private BigDecimal salePrice = BigDecimal.ZERO;
    private BigDecimal stockQuantity = BigDecimal.ZERO;
    private BigDecimal minStockQuantity = BigDecimal.ZERO;
    private String status;
    private String notes;

    public long getPartId() { return partId; }
    public void setPartId(long partId) { this.partId = partId; }

    public long getTenantId() { return tenantId; }
    public void setTenantId(long tenantId) { this.tenantId = tenantId; }

    public String getPartCode() { return partCode; }
    public void setPartCode(String partCode) { this.partCode = partCode; }

    public String getPartName() { return partName; }
    public void setPartName(String partName) { this.partName = partName; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getBrand() { return brand; }
    public void setBrand(String brand) { this.brand = brand; }

    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }

    public BigDecimal getPurchasePrice() { return purchasePrice; }
    public void setPurchasePrice(BigDecimal purchasePrice) { this.purchasePrice = purchasePrice == null ? BigDecimal.ZERO : purchasePrice; }

    public BigDecimal getSalePrice() { return salePrice; }
    public void setSalePrice(BigDecimal salePrice) { this.salePrice = salePrice == null ? BigDecimal.ZERO : salePrice; }

    public BigDecimal getStockQuantity() { return stockQuantity; }
    public void setStockQuantity(BigDecimal stockQuantity) { this.stockQuantity = stockQuantity == null ? BigDecimal.ZERO : stockQuantity; }

    public BigDecimal getMinStockQuantity() { return minStockQuantity; }
    public void setMinStockQuantity(BigDecimal minStockQuantity) { this.minStockQuantity = minStockQuantity == null ? BigDecimal.ZERO : minStockQuantity; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public String getDisplayName() {
        String code = partCode == null || partCode.isBlank() ? "" : partCode.trim() + " • ";
        String brandText = brand == null || brand.isBlank() ? "" : " / " + brand.trim();
        return code + (partName == null ? "Parça" : partName.trim()) + brandText;
    }

    @Override
    public String toString() {
        return getDisplayName();
    }
}
