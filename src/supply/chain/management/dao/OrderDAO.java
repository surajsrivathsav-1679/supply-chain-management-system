package supply.chain.management.dao;

import supply.chain.management.config.DatabaseConfig;
import supply.chain.management.exception.DataAccessException;
import supply.chain.management.exception.ValidationException;
import supply.chain.management.model.Order;
import supply.chain.management.util.AppLogger;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class OrderDAO {

    private static final String BASE_SELECT =
            "SELECT o.order_id, o.order_code, o.product_id, p.product_name, o.retailer_id, r.retailer_name, " +
            "o.supplier_id, s.supplier_name, o.quantity, o.unit_price, o.total_amount, o.status, " +
            "o.order_date, o.expected_delivery, o.notes, o.created_by " +
            "FROM orders o " +
            "JOIN products p ON o.product_id = p.product_id " +
            "JOIN retailers r ON o.retailer_id = r.retailer_id " +
            "JOIN suppliers s ON o.supplier_id = s.supplier_id ";

    public List<Order> findAll(Integer supplierIdFilter, Integer retailerIdFilter, String statusFilter) {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append("WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        if (supplierIdFilter != null) {
            sql.append("AND o.supplier_id = ? ");
            params.add(supplierIdFilter);
        }
        if (retailerIdFilter != null) {
            sql.append("AND o.retailer_id = ? ");
            params.add(retailerIdFilter);
        }
        if (statusFilter != null && !statusFilter.isBlank() && !"ALL".equalsIgnoreCase(statusFilter)) {
            sql.append("AND o.status = ? ");
            params.add(statusFilter);
        }
        sql.append("ORDER BY o.order_id DESC");

        List<Order> list = new ArrayList<>();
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
            AppLogger.error("Failed to fetch orders", e);
            throw new DataAccessException("Unable to load orders: " + e.getMessage(), e);
        }
        return list;
    }

    /**
     * Transactional order placement: validates stock availability, locks row,
     * deducts inventory, inserts order, and records audit history atomically.
     */
    public String placeOrder(int productId, int retailerId, int quantity,
                             LocalDate expectedDelivery, String notes, String createdBy) {
        if (quantity <= 0) {
            throw new ValidationException("Order quantity must be greater than zero.");
        }
        String fetchProduct = "SELECT p.product_name, p.supplier_id, p.cost, p.quantity, p.archived, s.supplier_name " +
                "FROM products p JOIN suppliers s ON p.supplier_id = s.supplier_id " +
                "WHERE p.product_id = ? FOR UPDATE";
        String updateStock = "UPDATE products SET quantity = ? WHERE product_id = ?";
        String insertOrder = "INSERT INTO orders (order_code, product_id, retailer_id, supplier_id, quantity, " +
                "unit_price, total_amount, status, order_date, expected_delivery, notes, created_by) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, 'PENDING', ?, ?, ?, ?)";

        String orderCode = "ORD-" + LocalDate.now().getYear() + "-" + (1000 + (int) (System.currentTimeMillis() % 9000));

        try (Connection conn = DatabaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String productName;
                String supplierName;
                int supplierId;
                int currentQty;
                BigDecimal unitPrice;
                boolean archived;
                try (PreparedStatement fs = conn.prepareStatement(fetchProduct)) {
                    fs.setInt(1, productId);
                    try (ResultSet rs = fs.executeQuery()) {
                        if (!rs.next()) {
                            throw new ValidationException("Selected product does not exist.");
                        }
                        productName = rs.getString("product_name");
                        supplierId = rs.getInt("supplier_id");
                        supplierName = rs.getString("supplier_name");
                        unitPrice = rs.getBigDecimal("cost");
                        currentQty = rs.getInt("quantity");
                        archived = rs.getBoolean("archived");
                    }
                }
                if (archived) {
                    throw new ValidationException("Cannot order an archived/old inventory item.");
                }
                if (quantity > currentQty) {
                    throw new ValidationException("Insufficient stock for '" + productName + "'. Available: "
                            + currentQty + ", requested: " + quantity + ".");
                }
                int newQty = currentQty - quantity;
                BigDecimal total = unitPrice.multiply(BigDecimal.valueOf(quantity));
                LocalDate today = LocalDate.now();
                LocalDate eta = expectedDelivery != null ? expectedDelivery : today.plusDays(7);

                try (PreparedStatement ups = conn.prepareStatement(updateStock)) {
                    ups.setInt(1, newQty);
                    ups.setInt(2, productId);
                    ups.executeUpdate();
                }

                try (PreparedStatement ins = conn.prepareStatement(insertOrder, Statement.RETURN_GENERATED_KEYS)) {
                    ins.setString(1, orderCode);
                    ins.setInt(2, productId);
                    ins.setInt(3, retailerId);
                    ins.setInt(4, supplierId);
                    ins.setInt(5, quantity);
                    ins.setBigDecimal(6, unitPrice);
                    ins.setBigDecimal(7, total);
                    ins.setDate(8, Date.valueOf(today));
                    ins.setDate(9, Date.valueOf(eta));
                    ins.setString(10, notes == null ? "" : notes.trim());
                    ins.setString(11, createdBy);
                    ins.executeUpdate();
                }

                ProductDAO.recordHistory(conn, productId, productName, supplierName, "ORDER_DEDUCT",
                        -quantity, currentQty, newQty, "Reserved for order " + orderCode, createdBy);
                conn.commit();
                return orderCode;
            } catch (RuntimeException | SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            AppLogger.error("Failed to place order", e);
            throw new DataAccessException("Unable to place order: " + e.getMessage(), e);
        }
    }

    /**
     * Updates order status transactionally.
     * - If transitioning to CANCELLED (from non-cancelled/non-delivered), restores stock.
     * - If transitioning to DISPATCHED, auto-creates a shipment record if none exists.
     * - Syncs linked shipment status for IN_TRANSIT / DELIVERED.
     */
    public void updateOrderStatus(int orderId, String newStatus, String performedBy) {
        String fetchOrder = "SELECT o.order_code, o.product_id, o.retailer_id, o.quantity, o.status, o.expected_delivery, " +
                "p.product_name, p.quantity AS stock_qty, s.supplier_name, s.location AS origin, " +
                "r.store_location AS destination " +
                "FROM orders o " +
                "JOIN products p ON o.product_id = p.product_id " +
                "JOIN suppliers s ON o.supplier_id = s.supplier_id " +
                "JOIN retailers r ON o.retailer_id = r.retailer_id " +
                "WHERE o.order_id = ? FOR UPDATE";

        try (Connection conn = DatabaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String oldStatus;
                String orderCode;
                int productId;
                int qty;
                int stockQty;
                String productName;
                String supplierName;
                String origin;
                String destination;
                LocalDate expectedDelivery;

                try (PreparedStatement fs = conn.prepareStatement(fetchOrder)) {
                    fs.setInt(1, orderId);
                    try (ResultSet rs = fs.executeQuery()) {
                        if (!rs.next()) {
                            throw new ValidationException("Order #" + orderId + " not found.");
                        }
                        orderCode = rs.getString("order_code");
                        oldStatus = rs.getString("status");
                        productId = rs.getInt("product_id");
                        qty = rs.getInt("quantity");
                        stockQty = rs.getInt("stock_qty");
                        productName = rs.getString("product_name");
                        supplierName = rs.getString("supplier_name");
                        origin = rs.getString("origin");
                        destination = rs.getString("destination");
                        Date d = rs.getDate("expected_delivery");
                        expectedDelivery = d == null ? LocalDate.now().plusDays(5) : d.toLocalDate();
                    }
                }

                if ("CANCELLED".equals(oldStatus)) {
                    throw new ValidationException("Cancelled orders cannot be modified.");
                }
                if ("DELIVERED".equals(oldStatus) && !"DELIVERED".equals(newStatus)) {
                    throw new ValidationException("Delivered orders cannot be reverted.");
                }

                try (PreparedStatement ups = conn.prepareStatement(
                        "UPDATE orders SET status = ? WHERE order_id = ?")) {
                    ups.setString(1, newStatus);
                    ups.setInt(2, orderId);
                    ups.executeUpdate();
                }

                if ("CANCELLED".equals(newStatus)) {
                    int restored = stockQty + qty;
                    try (PreparedStatement rs = conn.prepareStatement(
                            "UPDATE products SET quantity = ? WHERE product_id = ?")) {
                        rs.setInt(1, restored);
                        rs.setInt(2, productId);
                        rs.executeUpdate();
                    }
                    ProductDAO.recordHistory(conn, productId, productName, supplierName, "ORDER_RESTORE",
                            qty, stockQty, restored, "Restored from cancelled order " + orderCode, performedBy);
                } else if ("DISPATCHED".equals(newStatus)) {
                    ensureShipmentExists(conn, orderId, orderCode, productId, qty,
                            origin, destination, expectedDelivery);
                } else if ("IN_TRANSIT".equals(newStatus)) {
                    ensureShipmentExists(conn, orderId, orderCode, productId, qty,
                            origin, destination, expectedDelivery);
                    try (PreparedStatement ss = conn.prepareStatement(
                            "UPDATE shipments SET status = 'IN_TRANSIT' WHERE order_id = ?")) {
                        ss.setInt(1, orderId);
                        ss.executeUpdate();
                    }
                } else if ("DELIVERED".equals(newStatus)) {
                    try (PreparedStatement ss = conn.prepareStatement(
                            "UPDATE shipments SET status = 'DELIVERED', actual_arrival = ? WHERE order_id = ?")) {
                        ss.setDate(1, Date.valueOf(LocalDate.now()));
                        ss.setInt(2, orderId);
                        ss.executeUpdate();
                    }
                }

                conn.commit();
            } catch (RuntimeException | SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            AppLogger.error("Failed to update order status for #" + orderId, e);
            throw new DataAccessException("Unable to update order status: " + e.getMessage(), e);
        }
    }

    private void ensureShipmentExists(Connection conn, int orderId, String orderCode, int productId,
                                      int qty, String origin, String destination, LocalDate eta) throws SQLException {
        try (PreparedStatement check = conn.prepareStatement(
                "SELECT shipment_id FROM shipments WHERE order_id = ?")) {
            check.setInt(1, orderId);
            try (ResultSet rs = check.executeQuery()) {
                if (rs.next()) {
                    return;
                }
            }
        }
        String tracking = "TRK-" + System.currentTimeMillis() % 10000000L;
        String sql = "INSERT INTO shipments (tracking_number, order_id, product_id, quantity, origin, " +
                "destination, carrier, status, dispatch_date, estimated_arrival, remarks) " +
                "VALUES (?, ?, ?, ?, ?, ?, 'Express Freight', 'DISPATCHED', ?, ?, ?)";
        try (PreparedStatement ins = conn.prepareStatement(sql)) {
            ins.setString(1, tracking);
            ins.setInt(2, orderId);
            ins.setInt(3, productId);
            ins.setInt(4, qty);
            ins.setString(5, (origin == null || origin.isBlank()) ? "Supplier Hub" : origin);
            ins.setString(6, (destination == null || destination.isBlank()) ? "Retailer Store" : destination);
            ins.setDate(7, Date.valueOf(LocalDate.now()));
            ins.setDate(8, Date.valueOf(eta));
            ins.setString(9, "Auto-created on dispatch of " + orderCode);
            ins.executeUpdate();
        }
    }

    private Order mapRow(ResultSet rs) throws SQLException {
        Order o = new Order();
        o.setOrderId(rs.getInt("order_id"));
        o.setOrderCode(rs.getString("order_code"));
        o.setProductId(rs.getInt("product_id"));
        o.setProductName(rs.getString("product_name"));
        o.setRetailerId(rs.getInt("retailer_id"));
        o.setRetailerName(rs.getString("retailer_name"));
        o.setSupplierId(rs.getInt("supplier_id"));
        o.setSupplierName(rs.getString("supplier_name"));
        o.setQuantity(rs.getInt("quantity"));
        o.setUnitPrice(rs.getBigDecimal("unit_price"));
        o.setTotalAmount(rs.getBigDecimal("total_amount"));
        o.setStatus(rs.getString("status"));
        Date od = rs.getDate("order_date");
        if (od != null) {
            o.setOrderDate(od.toLocalDate());
        }
        Date ed = rs.getDate("expected_delivery");
        if (ed != null) {
            o.setExpectedDelivery(ed.toLocalDate());
        }
        o.setNotes(rs.getString("notes"));
        o.setCreatedBy(rs.getString("created_by"));
        return o;
    }
}
