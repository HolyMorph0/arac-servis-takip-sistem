package com.osman.vssfx.dao;

import com.osman.vssfx.model.DashboardStats;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class DashboardDAO {

    public DashboardStats load(long tenantId) throws Exception {
        DashboardStats s = new DashboardStats();
        s.setTotalVehicles(count(tenantId, "SELECT COUNT(*) FROM vehicle WHERE tenant_id = ?"));
        s.setActiveVehicles(count(tenantId, "SELECT COUNT(*) FROM vehicle WHERE tenant_id = ? AND status = 'ACTIVE'"));
        s.setInServiceVehicles(count(tenantId, "SELECT COUNT(*) FROM vehicle WHERE tenant_id = ? AND status = 'IN_SERVICE'"));
        s.setAssignedVehicles(count(tenantId, "SELECT COUNT(*) FROM vehicle WHERE tenant_id = ? AND status = 'ASSIGNED'"));
        s.setTotalCustomers(count(tenantId, "SELECT COUNT(*) FROM customers WHERE tenant_id = ?"));
        s.setTotalDrivers(count(tenantId, "SELECT COUNT(*) FROM drivers WHERE tenant_id = ?"));
        s.setActiveAssignments(count(tenantId, "SELECT COUNT(*) FROM assignments WHERE tenant_id = ? AND status = 'ACTIVE'"));
        s.setTotalMaintenance(count(tenantId, "SELECT COUNT(*) FROM maintenance WHERE tenant_id = ?"));
        s.setTotalMaintenanceCost(sumCost(tenantId));
        s.setLatestMaintenance(latestMaintenance(tenantId));
        s.setInServiceList(inServiceVehicles(tenantId));
        return s;
    }

    private long count(long tenantId, String sql) throws Exception {
        try (var conn = com.osman.vssfx.db.Db.getConnection();
             var ps = conn.prepareStatement(sql)) {
            ps.setLong(1, tenantId);
            try (var rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0;
            }
        }
    }

    private BigDecimal sumCost(long tenantId) throws Exception {
        String sql = "SELECT COALESCE(SUM(cost), 0) FROM maintenance WHERE tenant_id = ?";
        try (var conn = com.osman.vssfx.db.Db.getConnection();
             var ps = conn.prepareStatement(sql)) {
            ps.setLong(1, tenantId);
            try (var rs = ps.executeQuery()) {
                return rs.next() ? rs.getBigDecimal(1) : BigDecimal.ZERO;
            }
        }
    }

    private List<DashboardStats.MaintenanceSummary> latestMaintenance(long tenantId) throws Exception {
        String sql = """
                SELECT v.plate_no, m.maint_date, m.maint_type, m.cost
                FROM maintenance m
                JOIN vehicle v ON v.vehicle_id = m.vehicle_id AND v.tenant_id = m.tenant_id
                WHERE m.tenant_id = ?
                ORDER BY m.maint_date DESC, m.maint_id DESC
                LIMIT 8
                """;
        try (var conn = com.osman.vssfx.db.Db.getConnection();
             var ps = conn.prepareStatement(sql)) {
            ps.setLong(1, tenantId);
            try (var rs = ps.executeQuery()) {
                List<DashboardStats.MaintenanceSummary> out = new ArrayList<>();
                while (rs.next()) {
                    DashboardStats.MaintenanceSummary row = new DashboardStats.MaintenanceSummary();
                    row.setPlateNo(rs.getString("plate_no"));
                    row.setMaintDate(String.valueOf(rs.getDate("maint_date")));
                    row.setMaintType(rs.getString("maint_type"));
                    BigDecimal cost = rs.getBigDecimal("cost");
                    row.setCost(cost == null ? "0.00" : cost.toPlainString());
                    out.add(row);
                }
                return out;
            }
        }
    }

    private List<DashboardStats.VehicleSummary> inServiceVehicles(long tenantId) throws Exception {
        String sql = """
                SELECT v.plate_no,
                       CONCAT(v.make, ' ', v.model) AS vehicle_text,
                       CONCAT(COALESCE(c.first_name, ''), ' ', COALESCE(c.last_name, '')) AS customer_name,
                       v.service_entry_date
                FROM vehicle v
                LEFT JOIN customers c ON c.customer_id = v.customer_id AND c.tenant_id = v.tenant_id
                WHERE v.tenant_id = ? AND v.status = 'IN_SERVICE'
                ORDER BY v.service_entry_date DESC, v.vehicle_id DESC
                LIMIT 8
                """;
        try (var conn = com.osman.vssfx.db.Db.getConnection();
             var ps = conn.prepareStatement(sql)) {
            ps.setLong(1, tenantId);
            try (var rs = ps.executeQuery()) {
                List<DashboardStats.VehicleSummary> out = new ArrayList<>();
                while (rs.next()) {
                    DashboardStats.VehicleSummary row = new DashboardStats.VehicleSummary();
                    row.setPlateNo(rs.getString("plate_no"));
                    row.setVehicleText(rs.getString("vehicle_text"));
                    row.setCustomerName(rs.getString("customer_name") == null ? "" : rs.getString("customer_name").trim());
                    var d = rs.getDate("service_entry_date");
                    row.setServiceEntryDate(d == null ? "" : d.toString());
                    out.add(row);
                }
                return out;
            }
        }
    }
}
