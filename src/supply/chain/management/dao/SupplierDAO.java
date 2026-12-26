package supply.chain.management.dao;

import supply.chain.management.config.DatabaseConfig;
import supply.chain.management.exception.DataAccessException;
import supply.chain.management.model.Supplier;
import supply.chain.management.model.SupplierLog;
import supply.chain.management.util.AppLogger;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SupplierDAO implements CrudRepository<Supplier> {

    @Override
    public List<Supplier> findAll() {
        String sql = "SELECT supplier_id, supplier_name, contact_person, phone, email, location, " +
                "rating, compliance_status FROM suppliers ORDER BY supplier_id";
        List<Supplier> list = new ArrayList<>();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            AppLogger.error("Failed to fetch suppliers", e);
            throw new DataAccessException("Unable to load suppliers: " + e.getMessage(), e);
        }
        return list;
    }

    @Override
    public List<Supplier> search(String keyword) {
        String pattern = "%" + (keyword == null ? "" : keyword.trim()) + "%";
        String sql = "SELECT supplier_id, supplier_name, contact_person, phone, email, location, " +
                "rating, compliance_status FROM suppliers " +
                "WHERE supplier_name LIKE ? OR contact_person LIKE ? OR location LIKE ? OR email LIKE ? " +
                "ORDER BY supplier_id";
        List<Supplier> list = new ArrayList<>();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 1; i <= 4; i++) {
                ps.setString(i, pattern);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            AppLogger.error("Failed to search suppliers", e);
            throw new DataAccessException("Unable to search suppliers: " + e.getMessage(), e);
        }
        return list;
    }

    @Override
    public Optional<Supplier> findById(int id) {
        String sql = "SELECT supplier_id, supplier_name, contact_person, phone, email, location, " +
                "rating, compliance_status FROM suppliers WHERE supplier_id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            AppLogger.error("Failed to find supplier " + id, e);
            throw new DataAccessException("Unable to load supplier: " + e.getMessage(), e);
        }
        return Optional.empty();
    }

    @Override
    public int insert(Supplier supplier) {
        supplier.validate();
        String sql = "INSERT INTO suppliers (supplier_name, contact_person, phone, email, location, rating, compliance_status) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, supplier.getName());
            ps.setString(2, supplier.getContactPerson());
            ps.setString(3, supplier.getPhone());
            ps.setString(4, supplier.getEmail());
            ps.setString(5, supplier.getLocation());
            ps.setBigDecimal(6, supplier.getRating());
            ps.setString(7, supplier.getComplianceStatus());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    supplier.setId(id);
                    return id;
                }
            }
            return -1;
        } catch (SQLException e) {
            AppLogger.error("Failed to insert supplier", e);
            throw new DataAccessException("Unable to add supplier: " + e.getMessage(), e);
        }
    }

    @Override
    public void update(Supplier supplier) {
        supplier.validate();
        String sql = "UPDATE suppliers SET supplier_name=?, contact_person=?, phone=?, email=?, " +
                "location=?, rating=?, compliance_status=? WHERE supplier_id=?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, supplier.getName());
            ps.setString(2, supplier.getContactPerson());
            ps.setString(3, supplier.getPhone());
            ps.setString(4, supplier.getEmail());
            ps.setString(5, supplier.getLocation());
            ps.setBigDecimal(6, supplier.getRating());
            ps.setString(7, supplier.getComplianceStatus());
            ps.setInt(8, supplier.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            AppLogger.error("Failed to update supplier " + supplier.getId(), e);
            throw new DataAccessException("Unable to update supplier: " + e.getMessage(), e);
        }
    }

    @Override
    public void delete(int id) {
        String sql = "DELETE FROM suppliers WHERE supplier_id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            AppLogger.error("Failed to delete supplier " + id, e);
            throw new DataAccessException("Unable to delete supplier: " + e.getMessage(), e);
        }
    }

    public List<SupplierLog> findLogsBySupplier(int supplierId) {
        String sql = "SELECT l.log_id, l.supplier_id, s.supplier_name, l.log_type, l.message, " +
                "l.rating, l.logged_by, l.created_at " +
                "FROM supplier_logs l JOIN suppliers s ON l.supplier_id = s.supplier_id " +
                "WHERE l.supplier_id = ? ORDER BY l.created_at DESC, l.log_id DESC";
        List<SupplierLog> logs = new ArrayList<>();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, supplierId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    SupplierLog log = new SupplierLog();
                    log.setLogId(rs.getInt("log_id"));
                    log.setSupplierId(rs.getInt("supplier_id"));
                    log.setSupplierName(rs.getString("supplier_name"));
                    log.setLogType(rs.getString("log_type"));
                    log.setMessage(rs.getString("message"));
                    log.setRating(rs.getBigDecimal("rating"));
                    log.setLoggedBy(rs.getString("logged_by"));
                    Timestamp ts = rs.getTimestamp("created_at");
                    if (ts != null) {
                        log.setCreatedAt(ts.toLocalDateTime());
                    }
                    logs.add(log);
                }
            }
        } catch (SQLException e) {
            AppLogger.error("Failed to load supplier logs for " + supplierId, e);
            throw new DataAccessException("Unable to load supplier logs: " + e.getMessage(), e);
        }
        return logs;
    }

    public void addLog(int supplierId, String logType, String message, BigDecimal rating, String loggedBy) {
        String insertLog = "INSERT INTO supplier_logs (supplier_id, log_type, message, rating, logged_by) " +
                "VALUES (?, ?, ?, ?, ?)";
        String updateRating = "UPDATE suppliers SET rating = ? WHERE supplier_id = ?";
        try (Connection conn = DatabaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(insertLog)) {
                ps.setInt(1, supplierId);
                ps.setString(2, logType);
                ps.setString(3, message);
                if (rating != null) {
                    ps.setBigDecimal(4, rating);
                } else {
                    ps.setNull(4, Types.DECIMAL);
                }
                ps.setString(5, loggedBy);
                ps.executeUpdate();

                if (rating != null) {
                    try (PreparedStatement ups = conn.prepareStatement(updateRating)) {
                        ups.setBigDecimal(1, rating);
                        ups.setInt(2, supplierId);
                        ups.executeUpdate();
                    }
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            AppLogger.error("Failed to add supplier log", e);
            throw new DataAccessException("Unable to save supplier log: " + e.getMessage(), e);
        }
    }

    private Supplier mapRow(ResultSet rs) throws SQLException {
        return new Supplier(
                rs.getInt("supplier_id"),
                rs.getString("supplier_name"),
                rs.getString("contact_person"),
                rs.getString("phone"),
                rs.getString("email"),
                rs.getString("location"),
                rs.getBigDecimal("rating"),
                rs.getString("compliance_status")
        );
    }
}
