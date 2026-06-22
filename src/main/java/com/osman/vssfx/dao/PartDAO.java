package com.osman.vssfx.dao;

import com.osman.vssfx.db.Db;
import com.osman.vssfx.model.Part;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class PartDAO {

    public List<Part> findActiveByTenant(long tenantId) throws SQLException {
        String sql = """
            SELECT part_id, tenant_id, part_code, part_name, category, brand, unit,
                   purchase_price, sale_price, stock_quantity, min_stock_quantity, status, notes
            FROM parts
            WHERE tenant_id=? AND status='ACTIVE'
            ORDER BY part_name ASC
            """;

        try (Connection c = Db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, tenantId);
            try (ResultSet rs = ps.executeQuery()) {
                List<Part> list = new ArrayList<>();
                while (rs.next()) list.add(map(rs));
                return list;
            }
        }
    }

    public Part findById(long tenantId, long partId) throws SQLException {
        String sql = """
            SELECT part_id, tenant_id, part_code, part_name, category, brand, unit,
                   purchase_price, sale_price, stock_quantity, min_stock_quantity, status, notes
            FROM parts
            WHERE tenant_id=? AND part_id=?
            """;

        try (Connection c = Db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, tenantId);
            ps.setLong(2, partId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    private Part map(ResultSet rs) throws SQLException {
        Part p = new Part();
        p.setPartId(rs.getLong("part_id"));
        p.setTenantId(rs.getLong("tenant_id"));
        p.setPartCode(rs.getString("part_code"));
        p.setPartName(rs.getString("part_name"));
        p.setCategory(rs.getString("category"));
        p.setBrand(rs.getString("brand"));
        p.setUnit(rs.getString("unit"));
        p.setPurchasePrice(rs.getBigDecimal("purchase_price"));
        p.setSalePrice(rs.getBigDecimal("sale_price"));
        p.setStockQuantity(rs.getBigDecimal("stock_quantity"));
        p.setMinStockQuantity(rs.getBigDecimal("min_stock_quantity"));
        p.setStatus(rs.getString("status"));
        p.setNotes(rs.getString("notes"));
        return p;
    }
}
