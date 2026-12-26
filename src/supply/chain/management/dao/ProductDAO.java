package supply.chain.management.dao;

import supply.chain.management.config.DatabaseConfig;
import supply.chain.management.exception.DataAccessException;
import supply.chain.management.exception.ValidationException;
import supply.chain.management.model.Product;
import supply.chain.management.util.AppLogger;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ProductDAO {

    private static final String BASE_SELECT =
            "SELECT p.product_id, p.sku, p.product_name, p.category, p.supplier_id, s.supplier_name, " +
            "p.manufacturer_id, m.manufacturer_name, p.cost, p.quantity, p.reorder_level, " +
            "p.dispatch_date, p.archived " +
            "FROM products p " +
            "JOIN suppliers s ON p.supplier_id = s.supplier_id " +
            "JOIN manufacturers m ON p.manufacturer_id = m.manufacturer_id ";

    public List<Product> findAll(boolean includeArchived, Integer supplierIdFilter) {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append("WHERE 1=1 ");
        if (!includeArchived) {
            sql.append("AND p.archived = FALSE ");
        }
        if (supplierIdFilter != null) {
            sql.append("AND p.supplier_id = ? ");
        }
        sql.append("ORDER BY p.product_id");

        List<Product> list = new ArrayList<>();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            if (supplierIdFilter != null) {
                ps.setInt(1, supplierIdFilter);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            AppLogger.error("Failed to fetch products", e);
            throw new DataAccessException("Unable to load products: " + e.getMessage(), e);
        }
        return list;
    }

    public List<Product> findArchivedOnly(Integer supplierIdFilter) {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append("WHERE p.archived = TRUE ");
        if (supplierIdFilter != null) {
            sql.append("AND p.supplier_id = ? ");
        }
        sql.append("ORDER BY p.product_id");
        List<Product> list = new ArrayList<>();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            if (supplierIdFilter != null) {
                ps.setInt(1, supplierIdFilter);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            AppLogger.error("Failed to fetch archived products", e);
            throw new DataAccessException("Unable to load old/archived inventory: " + e.getMessage(), e);
        }
        return list;
    }

    public List<Product> findLowStock(Integer supplierIdFilter) {
        StringBuilder sql = new StringBuilder(BASE_SELECT)
                .append("WHERE p.archived = FALSE AND p.quantity <= p.reorder_level ");
        if (supplierIdFilter != null) {
            sql.append("AND p.supplier_id = ? ");
        }
        sql.append("ORDER BY p.quantity ASC");
        List<Product> list = new ArrayList<>();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            if (supplierIdFilter != null) {
                ps.setInt(1, supplierIdFilter);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            AppLogger.error("Failed to fetch low stock products", e);
            throw new DataAccessException("Unable to load low stock alerts: " + e.getMessage(), e);
        }
        return list;
    }

    public List<Product> search(String keyword, boolean includeArchived, Integer supplierIdFilter) {
        String trimmed = keyword == null ? "" : keyword.trim();
        String pattern = "%" + trimmed + "%";
        StringBuilder sql = new StringBuilder(BASE_SELECT).append("WHERE 1=1 ");
        if (!includeArchived) {
            sql.append("AND p.archived = FALSE ");
        }
        if (supplierIdFilter != null) {
            sql.append("AND p.supplier_id = ? ");
        }
        sql.append("AND (CAST(p.product_id AS CHAR) = ? OR p.sku LIKE ? OR p.product_name LIKE ? " +
                "OR p.category LIKE ? OR s.supplier_name LIKE ? OR m.manufacturer_name LIKE ?) ");
        sql.append("ORDER BY p.product_id");

        List<Product> list = new ArrayList<>();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            int idx = 1;
            if (supplierIdFilter != null) {
                ps.setInt(idx++, supplierIdFilter);
            }
            ps.setString(idx++, trimmed);
            ps.setString(idx++, pattern);
            ps.setString(idx++, pattern);
            ps.setString(idx++, pattern);
            ps.setString(idx++, pattern);
            ps.setString(idx, pattern);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            AppLogger.error("Failed to search products", e);
            throw new DataAccessException("Unable to search products: " + e.getMessage(), e);
        }
        return list;
    }

    public Optional<Product> findById(int productId) {
        String sql = BASE_SELECT + "WHERE p.product_id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            AppLogger.error("Failed to find product " + productId, e);
            throw new DataAccessException("Unable to load product: " + e.getMessage(), e);
        }
        return Optional.empty();
    }

    public int insert(Product p, String performedBy) {
        p.validate();
        String sku = (p.getSku() == null || p.getSku().isEmpty())
                ? "SKU-" + (System.currentTimeMillis() % 1000000)
                : p.getSku();
        p.setSku(sku);

        String sql = "INSERT INTO products (sku, product_name, category, supplier_id, manufacturer_id, " +
                "cost, quantity, reorder_level, dispatch_date, archived) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, FALSE)";
        try (Connection conn = DatabaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, p.getSku());
                ps.setString(2, p.getProductName());
                ps.setString(3, p.getCategory());
                ps.setInt(4, p.getSupplierId());
                ps.setInt(5, p.getManufacturerId());
                ps.setBigDecimal(6, p.getCost());
                ps.setInt(7, p.getQuantity());
                ps.setInt(8, p.getReorderLevel());
                if (p.getDispatchDate() != null) {
                    ps.setDate(9, Date.valueOf(p.getDispatchDate()));
                } else {
                    ps.setNull(9, Types.DATE);
                }
                ps.executeUpdate();
                int id = -1;
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        id = keys.getInt(1);
                        p.setProductId(id);
                    }
                }
                String company = lookupSupplierName(conn, p.getSupplierId());
                recordHistory(conn, id, p.getProductName(), company, "ADD",
                        p.getQuantity(), 0, p.getQuantity(), "Added new product SKU " + p.getSku(), performedBy);
                conn.commit();
                return id;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            AppLogger.error("Failed to insert product", e);
            throw new DataAccessException("Unable to add product: " + e.getMessage(), e);
        }
    }

    public void update(Product p, String performedBy) {
        p.validate();
        String fetchOld = "SELECT quantity, product_name FROM products WHERE product_id = ? FOR UPDATE";
        String sql = "UPDATE products SET sku=?, product_name=?, category=?, supplier_id=?, manufacturer_id=?, " +
                "cost=?, quantity=?, reorder_level=?, dispatch_date=? WHERE product_id=?";
        try (Connection conn = DatabaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int oldQty = 0;
                try (PreparedStatement fs = conn.prepareStatement(fetchOld)) {
                    fs.setInt(1, p.getProductId());
                    try (ResultSet rs = fs.executeQuery()) {
                        if (!rs.next()) {
                            throw new ValidationException("Product #" + p.getProductId() + " no longer exists.");
                        }
                        oldQty = rs.getInt("quantity");
                    }
                }
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, p.getSku());
                    ps.setString(2, p.getProductName());
                    ps.setString(3, p.getCategory());
                    ps.setInt(4, p.getSupplierId());
                    ps.setInt(5, p.getManufacturerId());
                    ps.setBigDecimal(6, p.getCost());
                    ps.setInt(7, p.getQuantity());
                    ps.setInt(8, p.getReorderLevel());
                    if (p.getDispatchDate() != null) {
                        ps.setDate(9, Date.valueOf(p.getDispatchDate()));
                    } else {
                        ps.setNull(9, Types.DATE);
                    }
                    ps.setInt(10, p.getProductId());
                    ps.executeUpdate();
                }
                String company = lookupSupplierName(conn, p.getSupplierId());
                int diff = p.getQuantity() - oldQty;
                String action = diff > 0 ? "RESTOCK" : "UPDATE";
                recordHistory(conn, p.getProductId(), p.getProductName(), company, action,
                        diff, oldQty, p.getQuantity(), "Product updated via inventory module", performedBy);
                conn.commit();
            } catch (RuntimeException | SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            AppLogger.error("Failed to update product " + p.getProductId(), e);
            throw new DataAccessException("Unable to update product: " + e.getMessage(), e);
        }
    }

    public void setArchived(int productId, boolean archived, String performedBy) {
        String fetchSql = "SELECT p.product_name, p.quantity, s.supplier_name FROM products p " +
                "JOIN suppliers s ON p.supplier_id = s.supplier_id WHERE p.product_id = ? FOR UPDATE";
        String updateSql = "UPDATE products SET archived = ? WHERE product_id = ?";
        try (Connection conn = DatabaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String name;
                String supplier;
                int qty;
                try (PreparedStatement fs = conn.prepareStatement(fetchSql)) {
                    fs.setInt(1, productId);
                    try (ResultSet rs = fs.executeQuery()) {
                        if (!rs.next()) {
                            throw new ValidationException("Product not found.");
                        }
                        name = rs.getString("product_name");
                        supplier = rs.getString("supplier_name");
                        qty = rs.getInt("quantity");
                    }
                }
                try (PreparedStatement ups = conn.prepareStatement(updateSql)) {
                    ups.setBoolean(1, archived);
                    ups.setInt(2, productId);
                    ups.executeUpdate();
                }
                recordHistory(conn, productId, name, supplier, archived ? "ARCHIVE" : "RESTORE",
                        0, qty, qty,
                        archived ? "Moved to Old Inventory archive" : "Restored to active inventory",
                        performedBy);
                conn.commit();
            } catch (RuntimeException | SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            AppLogger.error("Failed to archive/restore product " + productId, e);
            throw new DataAccessException("Unable to update archive status: " + e.getMessage(), e);
        }
    }

    public void delete(int productId, String performedBy) {
        String fetchSql = "SELECT p.product_name, p.quantity, s.supplier_name FROM products p " +
                "JOIN suppliers s ON p.supplier_id = s.supplier_id WHERE p.product_id = ? FOR UPDATE";
        String deleteSql = "DELETE FROM products WHERE product_id = ?";
        try (Connection conn = DatabaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String name = "Unknown";
                String supplier = "";
                int qty = 0;
                try (PreparedStatement fs = conn.prepareStatement(fetchSql)) {
                    fs.setInt(1, productId);
                    try (ResultSet rs = fs.executeQuery()) {
                        if (rs.next()) {
                            name = rs.getString("product_name");
                            supplier = rs.getString("supplier_name");
                            qty = rs.getInt("quantity");
                        }
                    }
                }
                recordHistory(conn, null, name, supplier, "DELETE", -qty, qty, 0,
                        "Deleted product #" + productId, performedBy);
                try (PreparedStatement ds = conn.prepareStatement(deleteSql)) {
                    ds.setInt(1, productId);
                    ds.executeUpdate();
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            AppLogger.error("Failed to delete product " + productId, e);
            throw new DataAccessException("Unable to delete product: " + e.getMessage(), e);
        }
    }

    /**
     * Atomic transaction for "Send Inventory": deducts quantity, updates dispatch_date,
     * creates a shipment record, and writes an audit history log.
     */
    public String sendInventory(int productId, int dispatchQty, String destination, String carrier,
                                LocalDate eta, String remarks, String performedBy) {
        if (dispatchQty <= 0) {
            throw new ValidationException("Dispatch quantity must be greater than zero.");
        }
        String fetchSql = "SELECT p.product_name, p.quantity, s.supplier_name, s.location " +
                "FROM products p JOIN suppliers s ON p.supplier_id = s.supplier_id " +
                "WHERE p.product_id = ? FOR UPDATE";
        String updateSql = "UPDATE products SET quantity = ?, dispatch_date = ? WHERE product_id = ?";
        String shipSql = "INSERT INTO shipments (tracking_number, order_id, product_id, quantity, " +
                "origin, destination, carrier, status, dispatch_date, estimated_arrival, remarks) " +
                "VALUES (?, NULL, ?, ?, ?, ?, ?, 'DISPATCHED', ?, ?, ?)";

        String trackingNumber = "TRK-" + System.currentTimeMillis() % 10000000L;

        try (Connection conn = DatabaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String productName;
                String supplierName;
                String origin;
                int currentQty;
                try (PreparedStatement fs = conn.prepareStatement(fetchSql)) {
                    fs.setInt(1, productId);
                    try (ResultSet rs = fs.executeQuery()) {
                        if (!rs.next()) {
                            throw new ValidationException("Product #" + productId + " not found.");
                        }
                        productName = rs.getString("product_name");
                        currentQty = rs.getInt("quantity");
                        supplierName = rs.getString("supplier_name");
                        origin = rs.getString("location");
                    }
                }
                if (dispatchQty > currentQty) {
                    throw new ValidationException("Insufficient stock! Available: " + currentQty
                            + ", requested: " + dispatchQty + ".");
                }
                int newQty = currentQty - dispatchQty;
                LocalDate today = LocalDate.now();
                try (PreparedStatement ups = conn.prepareStatement(updateSql)) {
                    ups.setInt(1, newQty);
                    ups.setDate(2, Date.valueOf(today));
                    ups.setInt(3, productId);
                    ups.executeUpdate();
                }
                try (PreparedStatement ss = conn.prepareStatement(shipSql)) {
                    ss.setString(1, trackingNumber);
                    ss.setInt(2, productId);
                    ss.setInt(3, dispatchQty);
                    ss.setString(4, (origin == null || origin.isBlank()) ? "Central Warehouse" : origin);
                    ss.setString(5, destination);
                    ss.setString(6, (carrier == null || carrier.isBlank()) ? "Express Freight" : carrier);
                    ss.setDate(7, Date.valueOf(today));
                    if (eta != null) {
                        ss.setDate(8, Date.valueOf(eta));
                    } else {
                        ss.setDate(8, Date.valueOf(today.plusDays(5)));
                    }
                    ss.setString(9, remarks == null ? "Direct inventory dispatch" : remarks);
                    ss.executeUpdate();
                }
                recordHistory(conn, productId, productName, supplierName, "DISPATCH",
                        -dispatchQty, currentQty, newQty,
                        "Dispatched to " + destination + " (" + trackingNumber + ")", performedBy);
                conn.commit();
                return trackingNumber;
            } catch (RuntimeException | SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            AppLogger.error("Failed to dispatch inventory for product " + productId, e);
            throw new DataAccessException("Unable to dispatch inventory: " + e.getMessage(), e);
        }
    }

    static String lookupSupplierName(Connection conn, int supplierId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT supplier_name FROM suppliers WHERE supplier_id = ?")) {
            ps.setInt(1, supplierId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : "";
            }
        }
    }

    static void recordHistory(Connection conn, Integer productId, String productName, String company,
                              String actionType, int qtyChange, int prevQty, int newQty,
                              String remarks, String performedBy) throws SQLException {
        String sql = "INSERT INTO inventory_history (product_id, product_name, company, action_type, " +
                "quantity_change, previous_qty, new_qty, remarks, performed_by) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            if (productId != null) {
                ps.setInt(1, productId);
            } else {
                ps.setNull(1, Types.INTEGER);
            }
            ps.setString(2, productName);
            ps.setString(3, company);
            ps.setString(4, actionType);
            ps.setInt(5, qtyChange);
            ps.setInt(6, prevQty);
            ps.setInt(7, newQty);
            ps.setString(8, remarks);
            ps.setString(9, performedBy == null ? "system" : performedBy);
            ps.executeUpdate();
        }
    }

    private Product mapRow(ResultSet rs) throws SQLException {
        Product p = new Product();
        p.setProductId(rs.getInt("product_id"));
        p.setSku(rs.getString("sku"));
        p.setProductName(rs.getString("product_name"));
        p.setCategory(rs.getString("category"));
        p.setSupplierId(rs.getInt("supplier_id"));
        p.setSupplierName(rs.getString("supplier_name"));
        p.setManufacturerId(rs.getInt("manufacturer_id"));
        p.setManufacturerName(rs.getString("manufacturer_name"));
        p.setCost(rs.getBigDecimal("cost"));
        p.setQuantity(rs.getInt("quantity"));
        p.setReorderLevel(rs.getInt("reorder_level"));
        Date d = rs.getDate("dispatch_date");
        if (d != null) {
            p.setDispatchDate(d.toLocalDate());
        }
        p.setArchived(rs.getBoolean("archived"));
        return p;
    }
}
