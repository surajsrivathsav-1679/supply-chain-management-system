package supply.chain.management.dao;

import supply.chain.management.config.DatabaseConfig;
import supply.chain.management.exception.DataAccessException;
import supply.chain.management.model.Retailer;
import supply.chain.management.util.AppLogger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class RetailerDAO implements CrudRepository<Retailer> {

    @Override
    public List<Retailer> findAll() {
        String sql = "SELECT retailer_id, retailer_name, contact_person, phone, email, store_location " +
                "FROM retailers ORDER BY retailer_id";
        List<Retailer> list = new ArrayList<>();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            AppLogger.error("Failed to fetch retailers", e);
            throw new DataAccessException("Unable to load retailers: " + e.getMessage(), e);
        }
        return list;
    }

    @Override
    public List<Retailer> search(String keyword) {
        String pattern = "%" + (keyword == null ? "" : keyword.trim()) + "%";
        String sql = "SELECT retailer_id, retailer_name, contact_person, phone, email, store_location " +
                "FROM retailers WHERE retailer_name LIKE ? OR contact_person LIKE ? " +
                "OR store_location LIKE ? OR email LIKE ? ORDER BY retailer_id";
        List<Retailer> list = new ArrayList<>();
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
            AppLogger.error("Failed to search retailers", e);
            throw new DataAccessException("Unable to search retailers: " + e.getMessage(), e);
        }
        return list;
    }

    @Override
    public Optional<Retailer> findById(int id) {
        String sql = "SELECT retailer_id, retailer_name, contact_person, phone, email, store_location " +
                "FROM retailers WHERE retailer_id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            AppLogger.error("Failed to find retailer " + id, e);
            throw new DataAccessException("Unable to load retailer: " + e.getMessage(), e);
        }
        return Optional.empty();
    }

    @Override
    public int insert(Retailer r) {
        r.validate();
        String sql = "INSERT INTO retailers (retailer_name, contact_person, phone, email, store_location) " +
                "VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, r.getName());
            ps.setString(2, r.getContactPerson());
            ps.setString(3, r.getPhone());
            ps.setString(4, r.getEmail());
            ps.setString(5, r.getLocation());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    r.setId(id);
                    return id;
                }
            }
            return -1;
        } catch (SQLException e) {
            AppLogger.error("Failed to insert retailer", e);
            throw new DataAccessException("Unable to add retailer: " + e.getMessage(), e);
        }
    }

    @Override
    public void update(Retailer r) {
        r.validate();
        String sql = "UPDATE retailers SET retailer_name=?, contact_person=?, phone=?, email=?, " +
                "store_location=? WHERE retailer_id=?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, r.getName());
            ps.setString(2, r.getContactPerson());
            ps.setString(3, r.getPhone());
            ps.setString(4, r.getEmail());
            ps.setString(5, r.getLocation());
            ps.setInt(6, r.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            AppLogger.error("Failed to update retailer " + r.getId(), e);
            throw new DataAccessException("Unable to update retailer: " + e.getMessage(), e);
        }
    }

    @Override
    public void delete(int id) {
        String sql = "DELETE FROM retailers WHERE retailer_id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            AppLogger.error("Failed to delete retailer " + id, e);
            throw new DataAccessException("Unable to delete retailer: " + e.getMessage(), e);
        }
    }

    private Retailer mapRow(ResultSet rs) throws SQLException {
        return new Retailer(
                rs.getInt("retailer_id"),
                rs.getString("retailer_name"),
                rs.getString("contact_person"),
                rs.getString("phone"),
                rs.getString("email"),
                rs.getString("store_location")
        );
    }
}
