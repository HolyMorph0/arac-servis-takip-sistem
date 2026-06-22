package com.osman.vssfx.dao;

import com.osman.vssfx.model.Driver;

import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class DriverDAO {

    public List<Driver> findAllByTenant(long tenantId) throws Exception {
        String sql = """
                SELECT driver_id, tenant_id, first_name, last_name, phone, license_no, status, notes, created_at
                FROM drivers
                WHERE tenant_id = ?
                ORDER BY driver_id DESC
                """;

        try (var conn = com.osman.vssfx.db.Db.getConnection();
             var ps = conn.prepareStatement(sql)) {
            ps.setLong(1, tenantId);
            try (var rs = ps.executeQuery()) {
                List<Driver> out = new ArrayList<>();
                while (rs.next()) out.add(map(rs));
                return out;
            }
        }
    }

    public List<Driver> findActiveByTenant(long tenantId) throws Exception {
        String sql = """
                SELECT driver_id, tenant_id, first_name, last_name, phone, license_no, status, notes, created_at
                FROM drivers
                WHERE tenant_id = ? AND status = 'ACTIVE'
                ORDER BY first_name, last_name
                """;

        try (var conn = com.osman.vssfx.db.Db.getConnection();
             var ps = conn.prepareStatement(sql)) {
            ps.setLong(1, tenantId);
            try (var rs = ps.executeQuery()) {
                List<Driver> out = new ArrayList<>();
                while (rs.next()) out.add(map(rs));
                return out;
            }
        }
    }

    public long insert(long tenantId, Driver d) throws Exception {
        String sql = """
                INSERT INTO drivers (tenant_id, first_name, last_name, phone, license_no, status, notes)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;

        try (var conn = com.osman.vssfx.db.Db.getConnection();
             var ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, tenantId);
            ps.setString(2, d.getFirstName());
            ps.setString(3, d.getLastName());
            setNullableString(ps, 4, d.getPhone());
            setNullableString(ps, 5, d.getLicenseNo());
            ps.setString(6, normalizedStatus(d.getStatus()));
            setNullableString(ps, 7, d.getNotes());
            ps.executeUpdate();

            try (var rs = ps.getGeneratedKeys()) {
                if (!rs.next()) throw new IllegalStateException("driver_id alınamadı.");
                return rs.getLong(1);
            }
        }
    }

    public void update(long tenantId, Driver d) throws Exception {
        String sql = """
                UPDATE drivers
                SET first_name = ?, last_name = ?, phone = ?, license_no = ?, status = ?, notes = ?
                WHERE tenant_id = ? AND driver_id = ?
                """;

        try (var conn = com.osman.vssfx.db.Db.getConnection();
             var ps = conn.prepareStatement(sql)) {
            ps.setString(1, d.getFirstName());
            ps.setString(2, d.getLastName());
            setNullableString(ps, 3, d.getPhone());
            setNullableString(ps, 4, d.getLicenseNo());
            ps.setString(5, normalizedStatus(d.getStatus()));
            setNullableString(ps, 6, d.getNotes());
            ps.setLong(7, tenantId);
            ps.setLong(8, d.getDriverId());

            int affected = ps.executeUpdate();
            if (affected == 0) throw new IllegalStateException("Sürücü güncellenemedi.");
        }
    }

    public void delete(long tenantId, long driverId) throws Exception {
        String sql = "DELETE FROM drivers WHERE tenant_id = ? AND driver_id = ?";
        try (var conn = com.osman.vssfx.db.Db.getConnection();
             var ps = conn.prepareStatement(sql)) {
            ps.setLong(1, tenantId);
            ps.setLong(2, driverId);
            ps.executeUpdate();
        }
    }

    private Driver map(java.sql.ResultSet rs) throws Exception {
        Driver d = new Driver();
        d.setDriverId(rs.getLong("driver_id"));
        d.setTenantId(rs.getLong("tenant_id"));
        d.setFirstName(rs.getString("first_name"));
        d.setLastName(rs.getString("last_name"));
        d.setPhone(rs.getString("phone"));
        d.setLicenseNo(rs.getString("license_no"));
        d.setStatus(rs.getString("status"));
        d.setNotes(rs.getString("notes"));
        var ts = rs.getTimestamp("created_at");
        d.setCreatedAt(ts == null ? null : ts.toLocalDateTime());
        return d;
    }

    private void setNullableString(java.sql.PreparedStatement ps, int idx, String value) throws Exception {
        if (value == null || value.isBlank()) ps.setNull(idx, Types.VARCHAR);
        else ps.setString(idx, value.trim());
    }

    private String normalizedStatus(String status) {
        return "INACTIVE".equalsIgnoreCase(status) ? "INACTIVE" : "ACTIVE";
    }
}
