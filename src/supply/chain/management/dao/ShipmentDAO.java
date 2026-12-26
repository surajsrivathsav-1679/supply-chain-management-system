package supply.chain.management.dao;

import supply.chain.management.config.DatabaseConfig;
import supply.chain.management.exception.DataAccessException;
import supply.chain.management.model.Shipment;
import supply.chain.management.util.AppLogger;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ShipmentDAO {

    private static final String BASE_SELECT =
            "SELECT sh.shipment_id, sh.tracking_number, sh.order_id, o.order_code, sh.product_id, " +
            "p.product_name, sh.quantity, sh.origin, sh.destination, sh.carrier, sh.status, " +
            "sh.dispatch_date, sh.estimated_arrival, sh.actual_arrival, sh.remarks " +
            "FROM shipments sh " +
            "JOIN products p ON sh.product_id = p.product_id " +
            "LEFT JOIN orders o ON sh.order_id = o.order_id ";

    public List<Shipment> findAll(Integer supplierIdFilter, Integer retailerIdFilter, String statusFilter) {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append("WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        if (supplierIdFilter != null) {
            sql.append("AND p.supplier_id = ? ");
            params.add(supplierIdFilter);
        }
        if (retailerIdFilter != null) {
            sql.append("AND o.retailer_id = ? ");
            params.add(retailerIdFilter);
        }
        if (statusFilter != null && !statusFilter.isBlank() && !"ALL".equalsIgnoreCase(statusFilter)) {
            sql.append("AND sh.status = ? ");
            params.add(statusFilter);
        }
        sql.append("ORDER BY sh.shipment_id DESC");

        List<Shipment> list = new ArrayList<>();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            AppLogger.error("Failed to fetch shipments", e);
            throw new DataAccessException("Unable to load shipments: " + e.getMessage(), e);
        }
        return list;
    }

    public void updateShipment(int shipmentId, String status, String carrier,
                               LocalDate eta, String remarks) {
        String sql = "UPDATE shipments SET status = ?, carrier = ?, estimated_arrival = ?, " +
                "actual_arrival = ?, remarks = ? WHERE shipment_id = ?";
        try (Connection conn = DatabaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, status);
                    ps.setString(2, carrier);
                    if (eta != null) {
                        ps.setDate(3, Date.valueOf(eta));
                    } else {
                        ps.setNull(3, Types.DATE);
                    }
                    if ("DELIVERED".equals(status)) {
                        ps.setDate(4, Date.valueOf(LocalDate.now()));
                    } else {
                        ps.setNull(4, Types.DATE);
                    }
                    ps.setString(5, remarks);
                    ps.setInt(6, shipmentId);
                    ps.executeUpdate();
                }

                // Sync linked order status when delivered or in transit
                if ("DELIVERED".equals(status) || "IN_TRANSIT".equals(status)) {
                    try (PreparedStatement find = conn.prepareStatement(
                            "SELECT order_id FROM shipments WHERE shipment_id = ?")) {
                        find.setInt(1, shipmentId);
                        try (ResultSet rs = find.executeQuery()) {
                            if (rs.next()) {
                                int orderId = rs.getInt(1);
                                if (!rs.wasNull()) {
                                    try (PreparedStatement upOrder = conn.prepareStatement(
                                            "UPDATE orders SET status = ? WHERE order_id = ? AND status <> 'CANCELLED'")) {
                                        upOrder.setString(1, status);
                                        upOrder.setInt(2, orderId);
                                        upOrder.executeUpdate();
                                    }
                                }
                            }
                        }
                    }
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            AppLogger.error("Failed to update shipment " + shipmentId, e);
            throw new DataAccessException("Unable to update shipment: " + e.getMessage(), e);
        }
    }

    private Shipment mapRow(ResultSet rs) throws SQLException {
        Shipment s = new Shipment();
        s.setShipmentId(rs.getInt("shipment_id"));
        s.setTrackingNumber(rs.getString("tracking_number"));
        int oid = rs.getInt("order_id");
        if (!rs.wasNull()) {
            s.setOrderId(oid);
        }
        s.setOrderCode(rs.getString("order_code"));
        s.setProductId(rs.getInt("product_id"));
        s.setProductName(rs.getString("product_name"));
        s.setQuantity(rs.getInt("quantity"));
        s.setOrigin(rs.getString("origin"));
        s.setDestination(rs.getString("destination"));
        s.setCarrier(rs.getString("carrier"));
        s.setStatus(rs.getString("status"));
        Date dd = rs.getDate("dispatch_date");
        if (dd != null) {
            s.setDispatchDate(dd.toLocalDate());
        }
        Date ea = rs.getDate("estimated_arrival");
        if (ea != null) {
            s.setEstimatedArrival(ea.toLocalDate());
        }
        Date aa = rs.getDate("actual_arrival");
        if (aa != null) {
            s.setActualArrival(aa.toLocalDate());
        }
        s.setRemarks(rs.getString("remarks"));
        return s;
    }
}
