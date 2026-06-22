package com.osman.vssfx.dao;

import com.osman.vssfx.db.Db;
import com.osman.vssfx.model.Vehicle;
import com.osman.vssfx.model.VehicleStatus;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class VehicleDAO {

    public List<Vehicle> findAllByTenant(long tenantId) throws SQLException {
        String sql = """
            SELECT v.vehicle_id, v.tenant_id, v.customer_id, v.public_id,
                   v.plate_no, v.vin_no, v.make, v.model, v.model_year, v.colour,
                   v.current_km, v.status, v.notes, v.service_entry_date, v.created_at,
                   CONCAT(COALESCE(c.first_name, ''), ' ', COALESCE(c.last_name, '')) AS customer_name
            FROM vehicle v
            LEFT JOIN customers c ON c.customer_id = v.customer_id AND c.tenant_id = v.tenant_id
            WHERE v.tenant_id = ?
            ORDER BY v.vehicle_id DESC
            """;

        try (Connection c = Db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setLong(1, tenantId);

            try (ResultSet rs = ps.executeQuery()) {
                List<Vehicle> list = new ArrayList<>();
                while (rs.next()) list.add(map(rs));
                return list;
            }
        }
    }

    public long insert(long tenantId, Vehicle v) throws SQLException {
        String sql = """
            INSERT INTO vehicle
              (tenant_id, customer_id, public_id, plate_no, vin_no, make, model, model_year, colour,
               current_km, status, notes, service_entry_date)
            VALUES
              (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

        if (v.getPublicId() == null || v.getPublicId().isBlank()) {
            v.setPublicId(UUID.randomUUID().toString());
        }

        try (Connection c = Db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setLong(1, tenantId);
            setNullableLong(ps, 2, v.getCustomerId());
            ps.setString(3, v.getPublicId());
            ps.setString(4, v.getPlateNo());
            setNullableString(ps, 5, v.getVinNo());
            ps.setString(6, v.getMake());
            ps.setString(7, v.getModel());
            ps.setInt(8, v.getModelYear());
            setNullableString(ps, 9, v.getColour());
            ps.setLong(10, v.getCurrentKm());
            VehicleStatus st = (v.getStatus() == null) ? VehicleStatus.ACTIVE : v.getStatus();
            ps.setString(11, st.name());
            setNullableString(ps, 12, v.getNotes());
            if (v.getServiceEntryDate() == null) ps.setNull(13, Types.DATE);
            else ps.setDate(13, Date.valueOf(v.getServiceEntryDate()));

            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getLong(1);
                throw new SQLException("vehicle_id alınamadı.");
            }
        }
    }

    public void update(long tenantId, Vehicle v) throws SQLException {
        String sql = """
            UPDATE vehicle
            SET customer_id=?, plate_no=?, vin_no=?, make=?, model=?, model_year=?, colour=?,
                current_km=?, status=?, notes=?, service_entry_date=?
            WHERE vehicle_id=? AND tenant_id=?
            """;

        try (Connection c = Db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            setNullableLong(ps, 1, v.getCustomerId());
            ps.setString(2, v.getPlateNo());
            setNullableString(ps, 3, v.getVinNo());
            ps.setString(4, v.getMake());
            ps.setString(5, v.getModel());
            ps.setInt(6, v.getModelYear());
            setNullableString(ps, 7, v.getColour());
            ps.setLong(8, v.getCurrentKm());
            VehicleStatus st = (v.getStatus() == null) ? VehicleStatus.ACTIVE : v.getStatus();
            ps.setString(9, st.name());
            setNullableString(ps, 10, v.getNotes());
            if (v.getServiceEntryDate() == null) ps.setNull(11, Types.DATE);
            else ps.setDate(11, Date.valueOf(v.getServiceEntryDate()));
            ps.setLong(12, v.getVehicleId());
            ps.setLong(13, tenantId);

            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new SQLException("Güncelleme yapılamadı (kayıt bulunamadı veya tenant uyuşmuyor).");
            }
        }
    }

    public void delete(long tenantId, long vehicleId) throws SQLException {
        String sql = "DELETE FROM vehicle WHERE tenant_id=? AND vehicle_id=?";
        try (Connection c = Db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, tenantId);
            ps.setLong(2, vehicleId);

            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new SQLException("Silme yapılamadı (kayıt bulunamadı veya tenant uyuşmuyor).");
            }
        }
    }

    private Vehicle map(ResultSet rs) throws SQLException {
        Vehicle v = new Vehicle();
        v.setVehicleId(rs.getLong("vehicle_id"));
        v.setTenantId(rs.getLong("tenant_id"));

        long cust = rs.getLong("customer_id");
        v.setCustomerId(rs.wasNull() ? null : cust);
        try {
            String customerName = rs.getString("customer_name");
            v.setCustomerName(customerName == null ? "" : customerName.trim());
        } catch (SQLException ignored) {
            v.setCustomerName("");
        }

        v.setPublicId(rs.getString("public_id"));
        v.setPlateNo(rs.getString("plate_no"));
        v.setVinNo(rs.getString("vin_no"));
        v.setMake(rs.getString("make"));
        v.setModel(rs.getString("model"));
        v.setModelYear(rs.getInt("model_year"));
        v.setColour(rs.getString("colour"));
        v.setCurrentKm(rs.getLong("current_km"));
        v.setStatus(VehicleStatus.fromDb(rs.getString("status")));
        v.setNotes(rs.getString("notes"));

        Date d = rs.getDate("service_entry_date");
        v.setServiceEntryDate(d == null ? null : d.toLocalDate());

        Timestamp ts = rs.getTimestamp("created_at");
        v.setCreatedAt(ts == null ? null : ts.toLocalDateTime());

        return v;
    }

    private void setNullableString(PreparedStatement ps, int idx, String value) throws SQLException {
        if (value == null || value.isBlank()) ps.setNull(idx, Types.VARCHAR);
        else ps.setString(idx, value.trim());
    }

    private void setNullableLong(PreparedStatement ps, int idx, Long value) throws SQLException {
        if (value == null) ps.setNull(idx, Types.BIGINT);
        else ps.setLong(idx, value);
    }
}
