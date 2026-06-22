package com.osman.vssfx.dao;

import com.osman.vssfx.db.Db;
import com.osman.vssfx.model.ServiceOrderItem;
import com.osman.vssfx.model.ServiceOrderItemType;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class ServiceOrderItemDAO {
    private static final BigDecimal VAT_RATE = new BigDecimal("0.18");

    public List<ServiceOrderItem> findByOrder(long tenantId, long serviceOrderId) throws SQLException {
        String sql = """
            SELECT i.item_id, i.tenant_id, i.service_order_id, i.line_type, i.part_id,
                   i.description, i.quantity, i.unit_price, i.line_total, i.created_at,
                   p.part_code, p.part_name, p.stock_quantity, p.unit
            FROM service_order_items i
            LEFT JOIN parts p ON p.part_id = i.part_id AND p.tenant_id = i.tenant_id
            WHERE i.tenant_id=? AND i.service_order_id=?
            ORDER BY i.item_id ASC
            """;

        try (Connection c = Db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, tenantId);
            ps.setLong(2, serviceOrderId);
            try (ResultSet rs = ps.executeQuery()) {
                List<ServiceOrderItem> list = new ArrayList<>();
                while (rs.next()) list.add(map(rs));
                return list;
            }
        }
    }

    public long insert(long tenantId, ServiceOrderItem item) throws SQLException {
        item.recalculate();
        validate(item);

        try (Connection c = Db.getConnection()) {
            c.setAutoCommit(false);
            try {
                lockOrder(c, tenantId, item.getServiceOrderId());
                handleStockOutIfNeeded(c, tenantId, item, "İş emri kalemi eklendi");

                String sql = """
                    INSERT INTO service_order_items
                      (tenant_id, service_order_id, line_type, part_id, description, quantity, unit_price, line_total)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                    """;
                long id;
                try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setLong(1, tenantId);
                    ps.setLong(2, item.getServiceOrderId());
                    ps.setString(3, safeType(item.getLineType()).name());
                    setNullableLong(ps, 4, item.getPartId());
                    ps.setString(5, item.getDescription().trim());
                    ps.setBigDecimal(6, money(item.getQuantity()));
                    ps.setBigDecimal(7, money(item.getUnitPrice()));
                    ps.setBigDecimal(8, money(item.getLineTotal()));
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("Kalem ID alınamadı.");
                        id = keys.getLong(1);
                    }
                }

                recalculateOrderTotals(c, tenantId, item.getServiceOrderId());
                c.commit();
                return id;
            } catch (Exception e) {
                c.rollback();
                if (e instanceof SQLException se) throw se;
                throw new SQLException(e.getMessage(), e);
            } finally {
                c.setAutoCommit(true);
            }
        }
    }

    public void update(long tenantId, ServiceOrderItem item) throws SQLException {
        item.recalculate();
        validate(item);

        try (Connection c = Db.getConnection()) {
            c.setAutoCommit(false);
            try {
                lockOrder(c, tenantId, item.getServiceOrderId());
                ServiceOrderItem old = findByIdForUpdate(c, tenantId, item.getItemId());
                if (old == null) throw new SQLException("Güncellenecek kalem bulunamadı.");
                if (old.getServiceOrderId() != item.getServiceOrderId()) throw new SQLException("Kalem iş emri uyuşmuyor.");

                reverseStockIfNeeded(c, tenantId, old, "Kalem güncellemesi için stok iadesi");
                handleStockOutIfNeeded(c, tenantId, item, "İş emri kalemi güncellendi");

                String sql = """
                    UPDATE service_order_items
                    SET line_type=?, part_id=?, description=?, quantity=?, unit_price=?, line_total=?
                    WHERE tenant_id=? AND item_id=?
                    """;
                try (PreparedStatement ps = c.prepareStatement(sql)) {
                    ps.setString(1, safeType(item.getLineType()).name());
                    setNullableLong(ps, 2, item.getPartId());
                    ps.setString(3, item.getDescription().trim());
                    ps.setBigDecimal(4, money(item.getQuantity()));
                    ps.setBigDecimal(5, money(item.getUnitPrice()));
                    ps.setBigDecimal(6, money(item.getLineTotal()));
                    ps.setLong(7, tenantId);
                    ps.setLong(8, item.getItemId());
                    int affected = ps.executeUpdate();
                    if (affected == 0) throw new SQLException("Kalem güncellenemedi.");
                }

                recalculateOrderTotals(c, tenantId, item.getServiceOrderId());
                c.commit();
            } catch (Exception e) {
                c.rollback();
                if (e instanceof SQLException se) throw se;
                throw new SQLException(e.getMessage(), e);
            } finally {
                c.setAutoCommit(true);
            }
        }
    }

    public void delete(long tenantId, long itemId) throws SQLException {
        try (Connection c = Db.getConnection()) {
            c.setAutoCommit(false);
            try {
                ServiceOrderItem old = findByIdForUpdate(c, tenantId, itemId);
                if (old == null) throw new SQLException("Silinecek kalem bulunamadı.");
                lockOrder(c, tenantId, old.getServiceOrderId());
                reverseStockIfNeeded(c, tenantId, old, "Kalem silindi, stok iade edildi");

                try (PreparedStatement ps = c.prepareStatement("DELETE FROM service_order_items WHERE tenant_id=? AND item_id=?")) {
                    ps.setLong(1, tenantId);
                    ps.setLong(2, itemId);
                    int affected = ps.executeUpdate();
                    if (affected == 0) throw new SQLException("Kalem silinemedi.");
                }

                recalculateOrderTotals(c, tenantId, old.getServiceOrderId());
                c.commit();
            } catch (Exception e) {
                c.rollback();
                if (e instanceof SQLException se) throw se;
                throw new SQLException(e.getMessage(), e);
            } finally {
                c.setAutoCommit(true);
            }
        }
    }

    public void recalculateOrderTotals(long tenantId, long serviceOrderId) throws SQLException {
        try (Connection c = Db.getConnection()) {
            c.setAutoCommit(false);
            try {
                lockOrder(c, tenantId, serviceOrderId);
                recalculateOrderTotals(c, tenantId, serviceOrderId);
                c.commit();
            } catch (Exception e) {
                c.rollback();
                if (e instanceof SQLException se) throw se;
                throw new SQLException(e.getMessage(), e);
            } finally {
                c.setAutoCommit(true);
            }
        }
    }

    private void validate(ServiceOrderItem item) throws SQLException {
        if (item == null) throw new SQLException("Kalem bilgisi boş olamaz.");
        if (item.getServiceOrderId() <= 0) throw new SQLException("Önce iş emri seçin.");
        if (safeType(item.getLineType()) == ServiceOrderItemType.PART && item.getPartId() == null) {
            throw new SQLException("Parça kalemi için stok parçası seçin.");
        }
        if (item.getDescription() == null || item.getDescription().trim().isEmpty()) {
            throw new SQLException("Kalem açıklaması boş olamaz.");
        }
        if (money(item.getQuantity()).compareTo(BigDecimal.ZERO) <= 0) {
            throw new SQLException("Adet/miktar sıfırdan büyük olmalı.");
        }
        if (money(item.getUnitPrice()).compareTo(BigDecimal.ZERO) < 0) {
            throw new SQLException("Birim fiyat negatif olamaz.");
        }
    }

    private void handleStockOutIfNeeded(Connection c, long tenantId, ServiceOrderItem item, String reason) throws SQLException {
        if (safeType(item.getLineType()) != ServiceOrderItemType.PART || item.getPartId() == null) return;
        BigDecimal quantity = money(item.getQuantity());
        BigDecimal current = currentStockForUpdate(c, tenantId, item.getPartId());
        if (current.compareTo(quantity) < 0) {
            throw new SQLException("Stok yetersiz. Mevcut stok: " + current.stripTrailingZeros().toPlainString());
        }
        updateStock(c, tenantId, item.getPartId(), quantity.negate());
        addStockMovement(c, tenantId, item.getPartId(), item.getServiceOrderId(), "OUT", quantity, item.getUnitPrice(), reason + ": " + item.getDescription());
    }

    private void reverseStockIfNeeded(Connection c, long tenantId, ServiceOrderItem item, String reason) throws SQLException {
        if (safeType(item.getLineType()) != ServiceOrderItemType.PART || item.getPartId() == null) return;
        BigDecimal quantity = money(item.getQuantity());
        updateStock(c, tenantId, item.getPartId(), quantity);
        addStockMovement(c, tenantId, item.getPartId(), item.getServiceOrderId(), "IN", quantity, item.getUnitPrice(), reason + ": " + item.getDescription());
    }

    private BigDecimal currentStockForUpdate(Connection c, long tenantId, long partId) throws SQLException {
        String sql = "SELECT stock_quantity FROM parts WHERE tenant_id=? AND part_id=? FOR UPDATE";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, tenantId);
            ps.setLong(2, partId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new SQLException("Parça bulunamadı.");
                return money(rs.getBigDecimal("stock_quantity"));
            }
        }
    }

    private void updateStock(Connection c, long tenantId, long partId, BigDecimal delta) throws SQLException {
        String sql = "UPDATE parts SET stock_quantity = stock_quantity + ? WHERE tenant_id=? AND part_id=?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setBigDecimal(1, money(delta));
            ps.setLong(2, tenantId);
            ps.setLong(3, partId);
            int affected = ps.executeUpdate();
            if (affected == 0) throw new SQLException("Stok güncellenemedi.");
        }
    }

    private void addStockMovement(Connection c, long tenantId, long partId, long serviceOrderId, String movementType,
                                  BigDecimal quantity, BigDecimal unitPrice, String description) throws SQLException {
        String sql = """
            INSERT INTO stock_movements
              (tenant_id, part_id, service_order_id, movement_type, quantity, unit_price, description)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, tenantId);
            ps.setLong(2, partId);
            ps.setLong(3, serviceOrderId);
            ps.setString(4, movementType);
            ps.setBigDecimal(5, money(quantity));
            ps.setBigDecimal(6, money(unitPrice));
            ps.setString(7, description == null ? null : trim(description, 255));
            ps.executeUpdate();
        }
    }

    private void recalculateOrderTotals(Connection c, long tenantId, long serviceOrderId) throws SQLException {
        BigDecimal parts;
        BigDecimal labor;
        String totalSql = """
            SELECT
              COALESCE(SUM(CASE WHEN line_type = 'PART' THEN line_total ELSE 0 END), 0) AS subtotal_parts,
              COALESCE(SUM(CASE WHEN line_type IN ('LABOR', 'SERVICE', 'OTHER') THEN line_total ELSE 0 END), 0) AS subtotal_labor
            FROM service_order_items
            WHERE tenant_id=? AND service_order_id=?
            """;
        try (PreparedStatement ps = c.prepareStatement(totalSql)) {
            ps.setLong(1, tenantId);
            ps.setLong(2, serviceOrderId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                parts = money(rs.getBigDecimal("subtotal_parts"));
                labor = money(rs.getBigDecimal("subtotal_labor"));
            }
        }

        BigDecimal discount = BigDecimal.ZERO;
        BigDecimal paid = BigDecimal.ZERO;
        try (PreparedStatement ps = c.prepareStatement("SELECT discount_amount, paid_amount FROM service_orders WHERE tenant_id=? AND service_order_id=? FOR UPDATE")) {
            ps.setLong(1, tenantId);
            ps.setLong(2, serviceOrderId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new SQLException("İş emri bulunamadı.");
                discount = money(rs.getBigDecimal("discount_amount"));
                paid = money(rs.getBigDecimal("paid_amount"));
            }
        }

        BigDecimal base = parts.add(labor).subtract(discount).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        BigDecimal tax = base.multiply(VAT_RATE).setScale(2, RoundingMode.HALF_UP);
        BigDecimal grand = base.add(tax).setScale(2, RoundingMode.HALF_UP);
        String paymentStatus = paymentStatusFor(paid, grand);

        String updateSql = """
            UPDATE service_orders
            SET subtotal_parts=?, subtotal_labor=?, tax_amount=?, grand_total=?, payment_status=?
            WHERE tenant_id=? AND service_order_id=?
            """;
        try (PreparedStatement ps = c.prepareStatement(updateSql)) {
            ps.setBigDecimal(1, parts);
            ps.setBigDecimal(2, labor);
            ps.setBigDecimal(3, tax);
            ps.setBigDecimal(4, grand);
            ps.setString(5, paymentStatus);
            ps.setLong(6, tenantId);
            ps.setLong(7, serviceOrderId);
            ps.executeUpdate();
        }
    }

    private String paymentStatusFor(BigDecimal paid, BigDecimal grand) {
        BigDecimal p = money(paid);
        BigDecimal g = money(grand);
        if (p.compareTo(BigDecimal.ZERO) <= 0) return "UNPAID";
        if (p.compareTo(g) >= 0) return "PAID";
        return "PARTIAL";
    }

    private void lockOrder(Connection c, long tenantId, long serviceOrderId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT service_order_id FROM service_orders WHERE tenant_id=? AND service_order_id=? FOR UPDATE")) {
            ps.setLong(1, tenantId);
            ps.setLong(2, serviceOrderId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new SQLException("İş emri bulunamadı.");
            }
        }
    }

    private ServiceOrderItem findByIdForUpdate(Connection c, long tenantId, long itemId) throws SQLException {
        String sql = """
            SELECT i.item_id, i.tenant_id, i.service_order_id, i.line_type, i.part_id,
                   i.description, i.quantity, i.unit_price, i.line_total, i.created_at,
                   p.part_code, p.part_name, p.stock_quantity, p.unit
            FROM service_order_items i
            LEFT JOIN parts p ON p.part_id = i.part_id AND p.tenant_id = i.tenant_id
            WHERE i.tenant_id=? AND i.item_id=?
            FOR UPDATE
            """;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, tenantId);
            ps.setLong(2, itemId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    private ServiceOrderItem map(ResultSet rs) throws SQLException {
        ServiceOrderItem item = new ServiceOrderItem();
        item.setItemId(rs.getLong("item_id"));
        item.setTenantId(rs.getLong("tenant_id"));
        item.setServiceOrderId(rs.getLong("service_order_id"));
        item.setLineType(ServiceOrderItemType.fromDb(rs.getString("line_type")));
        long part = rs.getLong("part_id");
        item.setPartId(rs.wasNull() ? null : part);
        item.setDescription(rs.getString("description"));
        item.setQuantity(rs.getBigDecimal("quantity"));
        item.setUnitPrice(rs.getBigDecimal("unit_price"));
        item.setLineTotal(rs.getBigDecimal("line_total"));
        item.setPartCode(rs.getString("part_code"));
        item.setPartName(rs.getString("part_name"));
        item.setStockQuantity(rs.getBigDecimal("stock_quantity"));
        item.setUnit(rs.getString("unit"));
        Timestamp created = rs.getTimestamp("created_at");
        item.setCreatedAt(created == null ? null : created.toLocalDateTime());
        return item;
    }

    private ServiceOrderItemType safeType(ServiceOrderItemType type) {
        return type == null ? ServiceOrderItemType.LABOR : type;
    }

    private BigDecimal money(BigDecimal value) {
        return (value == null ? BigDecimal.ZERO : value).setScale(2, RoundingMode.HALF_UP);
    }

    private void setNullableLong(PreparedStatement ps, int idx, Long value) throws SQLException {
        if (value == null) ps.setNull(idx, Types.BIGINT);
        else ps.setLong(idx, value);
    }

    private String trim(String value, int max) {
        if (value == null) return null;
        return value.length() <= max ? value : value.substring(0, max);
    }
}
