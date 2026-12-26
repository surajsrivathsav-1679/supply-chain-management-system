package supply.chain.management.dao;

import supply.chain.management.config.DatabaseConfig;
import supply.chain.management.exception.DataAccessException;
import supply.chain.management.model.DashboardMetrics;
import supply.chain.management.util.AppLogger;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

public class DashboardDAO {

    public DashboardMetrics loadMetrics() {
        DashboardMetrics m = new DashboardMetrics();
        try (Connection conn = DatabaseConfig.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT COUNT(*), COALESCE(SUM(quantity), 0), COALESCE(SUM(cost * quantity), 0), " +
                    "COALESCE(SUM(CASE WHEN quantity <= reorder_level THEN 1 ELSE 0 END), 0) " +
                    "FROM products WHERE archived = FALSE");
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    m.setTotalProducts(rs.getInt(1));
                    m.setTotalUnitsInStock(rs.getInt(2));
                    BigDecimal val = rs.getBigDecimal(3);
                    m.setTotalInventoryValue(val == null ? BigDecimal.ZERO : val);
                    m.setLowStockCount(rs.getInt(4));
                }
            }

            m.setSupplierCount(queryCount(conn, "SELECT COUNT(*) FROM suppliers"));
            m.setManufacturerCount(queryCount(conn, "SELECT COUNT(*) FROM manufacturers"));
            m.setRetailerCount(queryCount(conn, "SELECT COUNT(*) FROM retailers"));
            m.setActiveOrderCount(queryCount(conn,
                    "SELECT COUNT(*) FROM orders WHERE status NOT IN ('DELIVERED', 'CANCELLED')"));
            m.setInTransitShipmentCount(queryCount(conn,
                    "SELECT COUNT(*) FROM shipments WHERE status IN ('DISPATCHED', 'IN_TRANSIT')"));
            m.setDelayedShipmentCount(queryCount(conn,
                    "SELECT COUNT(*) FROM shipments WHERE status = 'DELAYED'"));

            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT COALESCE(SUM(total_amount), 0) FROM orders WHERE status <> 'CANCELLED'");
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    BigDecimal val = rs.getBigDecimal(1);
                    m.setTotalOrderValue(val == null ? BigDecimal.ZERO : val);
                }
            }

            Map<String, Integer> orderMap = new LinkedHashMap<>();
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT status, COUNT(*) FROM orders GROUP BY status ORDER BY status");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    orderMap.put(rs.getString(1), rs.getInt(2));
                }
            }
            m.setOrdersByStatus(orderMap);

            Map<String, Integer> shipMap = new LinkedHashMap<>();
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT status, COUNT(*) FROM shipments GROUP BY status ORDER BY status");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    shipMap.put(rs.getString(1), rs.getInt(2));
                }
            }
            m.setShipmentsByStatus(shipMap);

        } catch (SQLException e) {
            AppLogger.error("Failed to compute dashboard metrics", e);
            throw new DataAccessException("Unable to load dashboard metrics: " + e.getMessage(), e);
        }
        return m;
    }

    private int queryCount(Connection conn, String sql) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }
}
