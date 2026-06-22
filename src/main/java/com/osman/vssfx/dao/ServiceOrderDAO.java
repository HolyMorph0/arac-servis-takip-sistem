package com.osman.vssfx.dao;

import com.osman.vssfx.db.Db;
import com.osman.vssfx.model.FuelLevel;
import com.osman.vssfx.model.ServiceOrder;
import com.osman.vssfx.model.ServiceOrderStatus;
import com.osman.vssfx.model.ServicePriority;

import java.sql.*;
import java.time.LocalDateTime;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;

public class ServiceOrderDAO {

    public List<ServiceOrder> findAllByTenant(long tenantId) throws SQLException {
        String sql = """
            SELECT so.service_order_id, so.tenant_id, so.order_no, so.customer_id, so.vehicle_id,
                   so.assigned_user_id, so.opened_at, so.promised_at, so.closed_at, so.delivered_at,
                   so.odometer_km, so.fuel_level, so.priority, so.status,
                   so.customer_complaint, so.service_notes,
                   so.subtotal_parts, so.subtotal_labor, so.discount_amount, so.tax_amount,
                   so.grand_total, so.paid_amount, so.payment_status, so.qr_token,
                   CONCAT(COALESCE(c.first_name, ''), ' ', COALESCE(c.last_name, '')) AS customer_name,
                   v.plate_no,
                   CONCAT(v.plate_no, ' • ', v.make, ' ', v.model) AS vehicle_label
            FROM service_orders so
            JOIN customers c ON c.customer_id = so.customer_id AND c.tenant_id = so.tenant_id
            JOIN vehicle v ON v.vehicle_id = so.vehicle_id AND v.tenant_id = so.tenant_id
            WHERE so.tenant_id = ?
            ORDER BY so.opened_at DESC, so.service_order_id DESC
            """;

        try (Connection c = Db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, tenantId);
            try (ResultSet rs = ps.executeQuery()) {
                List<ServiceOrder> list = new ArrayList<>();
                while (rs.next()) list.add(map(rs));
                return list;
            }
        }
    }

    public long insert(long tenantId, ServiceOrder order) throws SQLException {
        String orderNo = nextOrderNo(tenantId);
        String sql = """
            INSERT INTO service_orders
              (tenant_id, order_no, customer_id, vehicle_id, assigned_user_id, promised_at,
               odometer_km, fuel_level, priority, status, customer_complaint, service_notes, qr_token)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

        try (Connection c = Db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, tenantId);
            ps.setString(2, orderNo);
            ps.setLong(3, order.getCustomerId());
            ps.setLong(4, order.getVehicleId());
            setNullableLong(ps, 5, order.getAssignedUserId());
            setNullableDateTime(ps, 6, order.getPromisedAt());
            setNullableLong(ps, 7, order.getOdometerKm());
            setNullableEnum(ps, 8, order.getFuelLevel());
            ps.setString(9, safePriority(order.getPriority()).name());
            ps.setString(10, safeStatus(order.getStatus()).name());
            setNullableString(ps, 11, order.getCustomerComplaint());
            setNullableString(ps, 12, order.getServiceNotes());
            ps.setString(13, "QR-" + orderNo);

            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getLong(1);
                throw new SQLException("İş emri ID alınamadı.");
            }
        }
    }

    public void update(long tenantId, ServiceOrder order) throws SQLException {
        String sql = """
            UPDATE service_orders
            SET customer_id=?, vehicle_id=?, assigned_user_id=?, promised_at=?, odometer_km=?,
                fuel_level=?, priority=?, status=?, customer_complaint=?, service_notes=?
            WHERE tenant_id=? AND service_order_id=?
            """;

        try (Connection c = Db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, order.getCustomerId());
            ps.setLong(2, order.getVehicleId());
            setNullableLong(ps, 3, order.getAssignedUserId());
            setNullableDateTime(ps, 4, order.getPromisedAt());
            setNullableLong(ps, 5, order.getOdometerKm());
            setNullableEnum(ps, 6, order.getFuelLevel());
            ps.setString(7, safePriority(order.getPriority()).name());
            ps.setString(8, safeStatus(order.getStatus()).name());
            setNullableString(ps, 9, order.getCustomerComplaint());
            setNullableString(ps, 10, order.getServiceNotes());
            ps.setLong(11, tenantId);
            ps.setLong(12, order.getServiceOrderId());

            int affected = ps.executeUpdate();
            if (affected == 0) throw new SQLException("İş emri güncellenemedi.");
        }
    }

    public void updateStatus(long tenantId, long serviceOrderId, ServiceOrderStatus status) throws SQLException {
        ServiceOrderStatus safe = safeStatus(status);
        String sql;
        if (safe == ServiceOrderStatus.DELIVERED) {
            sql = """
                UPDATE service_orders
                SET status=?, closed_at=COALESCE(closed_at, CURRENT_TIMESTAMP), delivered_at=COALESCE(delivered_at, CURRENT_TIMESTAMP)
                WHERE tenant_id=? AND service_order_id=?
                """;
        } else if (safe == ServiceOrderStatus.COMPLETED) {
            sql = """
                UPDATE service_orders
                SET status=?, closed_at=COALESCE(closed_at, CURRENT_TIMESTAMP)
                WHERE tenant_id=? AND service_order_id=?
                """;
        } else {
            sql = """
                UPDATE service_orders
                SET status=?
                WHERE tenant_id=? AND service_order_id=?
                """;
        }

        try (Connection c = Db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, safe.name());
            ps.setLong(2, tenantId);
            ps.setLong(3, serviceOrderId);
            int affected = ps.executeUpdate();
            if (affected == 0) throw new SQLException("İş emri durumu güncellenemedi.");
        }
    }

    public void delete(long tenantId, long serviceOrderId) throws SQLException {
        String sql = "DELETE FROM service_orders WHERE tenant_id=? AND service_order_id=?";
        try (Connection c = Db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, tenantId);
            ps.setLong(2, serviceOrderId);
            int affected = ps.executeUpdate();
            if (affected == 0) throw new SQLException("İş emri silinemedi.");
        }
    }

    private String nextOrderNo(long tenantId) throws SQLException {
        String prefix = "SRV-" + Year.now().getValue() + "-";
        String sql = "SELECT COUNT(*) + 1 AS next_no FROM service_orders WHERE tenant_id=? AND order_no LIKE ?";
        try (Connection c = Db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, tenantId);
            ps.setString(2, prefix + "%");
            try (ResultSet rs = ps.executeQuery()) {
                int next = rs.next() ? rs.getInt("next_no") : 1;
                return prefix + String.format("%04d", Math.max(next, 1));
            }
        }
    }

    private ServiceOrder map(ResultSet rs) throws SQLException {
        ServiceOrder o = new ServiceOrder();
        o.setServiceOrderId(rs.getLong("service_order_id"));
        o.setTenantId(rs.getLong("tenant_id"));
        o.setOrderNo(rs.getString("order_no"));
        o.setCustomerId(rs.getLong("customer_id"));
        o.setVehicleId(rs.getLong("vehicle_id"));

        long assigned = rs.getLong("assigned_user_id");
        o.setAssignedUserId(rs.wasNull() ? null : assigned);

        o.setOpenedAt(toLocalDateTime(rs.getTimestamp("opened_at")));
        o.setPromisedAt(toLocalDateTime(rs.getTimestamp("promised_at")));
        o.setClosedAt(toLocalDateTime(rs.getTimestamp("closed_at")));
        o.setDeliveredAt(toLocalDateTime(rs.getTimestamp("delivered_at")));

        long km = rs.getLong("odometer_km");
        o.setOdometerKm(rs.wasNull() ? null : km);

        o.setFuelLevel(FuelLevel.fromDb(rs.getString("fuel_level")));
        o.setPriority(ServicePriority.fromDb(rs.getString("priority")));
        o.setStatus(ServiceOrderStatus.fromDb(rs.getString("status")));
        o.setCustomerComplaint(rs.getString("customer_complaint"));
        o.setServiceNotes(rs.getString("service_notes"));

        o.setSubtotalParts(rs.getBigDecimal("subtotal_parts"));
        o.setSubtotalLabor(rs.getBigDecimal("subtotal_labor"));
        o.setDiscountAmount(rs.getBigDecimal("discount_amount"));
        o.setTaxAmount(rs.getBigDecimal("tax_amount"));
        o.setGrandTotal(rs.getBigDecimal("grand_total"));
        o.setPaidAmount(rs.getBigDecimal("paid_amount"));
        o.setPaymentStatus(rs.getString("payment_status"));
        o.setQrToken(rs.getString("qr_token"));

        o.setCustomerName(trim(rs.getString("customer_name")));
        o.setPlateNo(rs.getString("plate_no"));
        o.setVehicleLabel(rs.getString("vehicle_label"));
        return o;
    }

    private static ServiceOrderStatus safeStatus(ServiceOrderStatus status) {
        return status == null ? ServiceOrderStatus.NEW : status;
    }

    private static ServicePriority safePriority(ServicePriority priority) {
        return priority == null ? ServicePriority.NORMAL : priority;
    }

    private static LocalDateTime toLocalDateTime(Timestamp ts) {
        return ts == null ? null : ts.toLocalDateTime();
    }

    private static void setNullableDateTime(PreparedStatement ps, int idx, LocalDateTime value) throws SQLException {
        if (value == null) ps.setNull(idx, Types.TIMESTAMP);
        else ps.setTimestamp(idx, Timestamp.valueOf(value));
    }

    private static void setNullableLong(PreparedStatement ps, int idx, Long value) throws SQLException {
        if (value == null) ps.setNull(idx, Types.BIGINT);
        else ps.setLong(idx, value);
    }

    private static void setNullableString(PreparedStatement ps, int idx, String value) throws SQLException {
        if (value == null || value.isBlank()) ps.setNull(idx, Types.VARCHAR);
        else ps.setString(idx, value.trim());
    }

    private static void setNullableEnum(PreparedStatement ps, int idx, Enum<?> value) throws SQLException {
        if (value == null) ps.setNull(idx, Types.VARCHAR);
        else ps.setString(idx, value.name());
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
