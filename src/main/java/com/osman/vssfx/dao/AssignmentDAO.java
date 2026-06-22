package com.osman.vssfx.dao;

import com.osman.vssfx.model.Assignment;

import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class AssignmentDAO {

    public List<Assignment> findAllByTenant(long tenantId) throws Exception {
        String sql = """
                SELECT a.assignment_id, a.tenant_id, a.vehicle_id, a.driver_id, a.start_date, a.end_date,
                       a.status, a.notes, a.created_at,
                       v.plate_no, CONCAT(v.make, ' ', v.model) AS vehicle_text,
                       CONCAT(d.first_name, ' ', d.last_name) AS driver_name
                FROM assignments a
                JOIN vehicle v ON v.vehicle_id = a.vehicle_id AND v.tenant_id = a.tenant_id
                JOIN drivers d ON d.driver_id = a.driver_id AND d.tenant_id = a.tenant_id
                WHERE a.tenant_id = ?
                ORDER BY a.assignment_id DESC
                """;
        try (var conn = com.osman.vssfx.db.Db.getConnection();
             var ps = conn.prepareStatement(sql)) {
            ps.setLong(1, tenantId);
            try (var rs = ps.executeQuery()) {
                List<Assignment> out = new ArrayList<>();
                while (rs.next()) out.add(map(rs));
                return out;
            }
        }
    }

    public long insert(long tenantId, Assignment a) throws Exception {
        String sql = """
                INSERT INTO assignments (tenant_id, vehicle_id, driver_id, start_date, end_date, status, notes)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;

        try (var conn = com.osman.vssfx.db.Db.getConnection()) {
            conn.setAutoCommit(false);
            try (var ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setLong(1, tenantId);
                ps.setLong(2, a.getVehicleId());
                ps.setLong(3, a.getDriverId());
                ps.setDate(4, java.sql.Date.valueOf(a.getStartDate()));
                if (a.getEndDate() == null) ps.setNull(5, Types.DATE);
                else ps.setDate(5, java.sql.Date.valueOf(a.getEndDate()));
                ps.setString(6, normalizedStatus(a.getStatus()));
                setNullableString(ps, 7, a.getNotes());
                ps.executeUpdate();

                long id;
                try (var rs = ps.getGeneratedKeys()) {
                    if (!rs.next()) throw new IllegalStateException("assignment_id alınamadı.");
                    id = rs.getLong(1);
                }

                updateVehicleStatus(conn, tenantId, a.getVehicleId(), "ACTIVE".equals(normalizedStatus(a.getStatus())) ? "ASSIGNED" : "ACTIVE");
                conn.commit();
                return id;
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public void update(long tenantId, Assignment a) throws Exception {
        String sql = """
                UPDATE assignments
                SET vehicle_id = ?, driver_id = ?, start_date = ?, end_date = ?, status = ?, notes = ?
                WHERE tenant_id = ? AND assignment_id = ?
                """;

        try (var conn = com.osman.vssfx.db.Db.getConnection()) {
            conn.setAutoCommit(false);
            try (var ps = conn.prepareStatement(sql)) {
                ps.setLong(1, a.getVehicleId());
                ps.setLong(2, a.getDriverId());
                ps.setDate(3, java.sql.Date.valueOf(a.getStartDate()));
                if (a.getEndDate() == null) ps.setNull(4, Types.DATE);
                else ps.setDate(4, java.sql.Date.valueOf(a.getEndDate()));
                ps.setString(5, normalizedStatus(a.getStatus()));
                setNullableString(ps, 6, a.getNotes());
                ps.setLong(7, tenantId);
                ps.setLong(8, a.getAssignmentId());

                int affected = ps.executeUpdate();
                if (affected == 0) throw new IllegalStateException("Zimmet kaydı güncellenemedi.");

                syncVehicleStatuses(conn, tenantId);
                conn.commit();
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public void delete(long tenantId, long assignmentId) throws Exception {
        String sql = "DELETE FROM assignments WHERE tenant_id = ? AND assignment_id = ?";
        try (var conn = com.osman.vssfx.db.Db.getConnection()) {
            conn.setAutoCommit(false);
            try (var ps = conn.prepareStatement(sql)) {
                ps.setLong(1, tenantId);
                ps.setLong(2, assignmentId);
                ps.executeUpdate();
                syncVehicleStatuses(conn, tenantId);
                conn.commit();
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    private Assignment map(java.sql.ResultSet rs) throws Exception {
        Assignment a = new Assignment();
        a.setAssignmentId(rs.getLong("assignment_id"));
        a.setTenantId(rs.getLong("tenant_id"));
        a.setVehicleId(rs.getLong("vehicle_id"));
        a.setDriverId(rs.getLong("driver_id"));
        a.setStartDate(rs.getDate("start_date").toLocalDate());
        var end = rs.getDate("end_date");
        a.setEndDate(end == null ? null : end.toLocalDate());
        a.setStatus(rs.getString("status"));
        a.setNotes(rs.getString("notes"));
        var ts = rs.getTimestamp("created_at");
        a.setCreatedAt(ts == null ? null : ts.toLocalDateTime());
        a.setPlateNo(rs.getString("plate_no"));
        a.setVehicleText(rs.getString("vehicle_text"));
        a.setDriverName(rs.getString("driver_name"));
        return a;
    }

    private void updateVehicleStatus(java.sql.Connection conn, long tenantId, long vehicleId, String status) throws Exception {
        try (var ps = conn.prepareStatement("UPDATE vehicle SET status = ? WHERE tenant_id = ? AND vehicle_id = ?")) {
            ps.setString(1, status);
            ps.setLong(2, tenantId);
            ps.setLong(3, vehicleId);
            ps.executeUpdate();
        }
    }

    private void syncVehicleStatuses(java.sql.Connection conn, long tenantId) throws Exception {
        try (var ps = conn.prepareStatement("""
                UPDATE vehicle v
                JOIN (
                    SELECT DISTINCT vehicle_id
                    FROM assignments
                    WHERE tenant_id = ? AND status = 'ACTIVE'
                ) active_assignments ON active_assignments.vehicle_id = v.vehicle_id
                SET v.status = 'ASSIGNED'
                WHERE v.tenant_id = ?
                """)) {
            ps.setLong(1, tenantId);
            ps.setLong(2, tenantId);
            ps.executeUpdate();
        }
        try (var ps = conn.prepareStatement("""
                UPDATE vehicle v
                LEFT JOIN assignments a
                       ON a.tenant_id = v.tenant_id
                      AND a.vehicle_id = v.vehicle_id
                      AND a.status = 'ACTIVE'
                SET v.status = 'ACTIVE'
                WHERE v.tenant_id = ?
                  AND v.status = 'ASSIGNED'
                  AND a.assignment_id IS NULL
                """)) {
            ps.setLong(1, tenantId);
            ps.executeUpdate();
        }
    }

    private void setNullableString(java.sql.PreparedStatement ps, int idx, String value) throws Exception {
        if (value == null || value.isBlank()) ps.setNull(idx, Types.VARCHAR);
        else ps.setString(idx, value.trim());
    }

    private String normalizedStatus(String status) {
        if ("COMPLETED".equalsIgnoreCase(status)) return "COMPLETED";
        if ("CANCELLED".equalsIgnoreCase(status)) return "CANCELLED";
        return "ACTIVE";
    }
}
