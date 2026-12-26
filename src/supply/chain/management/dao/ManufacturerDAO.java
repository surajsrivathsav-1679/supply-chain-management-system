package supply.chain.management.dao;

import supply.chain.management.config.DatabaseConfig;
import supply.chain.management.exception.DataAccessException;
import supply.chain.management.model.Manufacturer;
import supply.chain.management.util.AppLogger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ManufacturerDAO implements CrudRepository<Manufacturer> {

    @Override
    public List<Manufacturer> findAll() {
        String sql = "SELECT manufacturer_id, manufacturer_name, contact_person, phone, email, factory_location " +
                "FROM manufacturers ORDER BY manufacturer_id";
        List<Manufacturer> list = new ArrayList<>();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            AppLogger.error("Failed to fetch manufacturers", e);
            throw new DataAccessException("Unable to load manufacturers: " + e.getMessage(), e);
        }
        return list;
    }

    @Override
    public List<Manufacturer> search(String keyword) {
        String pattern = "%" + (keyword == null ? "" : keyword.trim()) + "%";
        String sql = "SELECT manufacturer_id, manufacturer_name, contact_person, phone, email, factory_location " +
                "FROM manufacturers WHERE manufacturer_name LIKE ? OR contact_person LIKE ? " +
                "OR factory_location LIKE ? OR email LIKE ? ORDER BY manufacturer_id";
        List<Manufacturer> list = new ArrayList<>();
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
            AppLogger.error("Failed to search manufacturers", e);
            throw new DataAccessException("Unable to search manufacturers: " + e.getMessage(), e);
        }
        return list;
    }

    @Override
    public Optional<Manufacturer> findById(int id) {
        String sql = "SELECT manufacturer_id, manufacturer_name, contact_person, phone, email, factory_location " +
                "FROM manufacturers WHERE manufacturer_id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            AppLogger.error("Failed to find manufacturer " + id, e);
            throw new DataAccessException("Unable to load manufacturer: " + e.getMessage(), e);
        }
        return Optional.empty();
    }

    @Override
    public int insert(Manufacturer m) {
        m.validate();
        String sql = "INSERT INTO manufacturers (manufacturer_name, contact_person, phone, email, factory_location) " +
                "VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, m.getName());
            ps.setString(2, m.getContactPerson());
            ps.setString(3, m.getPhone());
            ps.setString(4, m.getEmail());
            ps.setString(5, m.getLocation());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    m.setId(id);
                    return id;
                }
            }
            return -1;
        } catch (SQLException e) {
            AppLogger.error("Failed to insert manufacturer", e);
            throw new DataAccessException("Unable to add manufacturer: " + e.getMessage(), e);
        }
    }

    @Override
    public void update(Manufacturer m) {
        m.validate();
        String sql = "UPDATE manufacturers SET manufacturer_name=?, contact_person=?, phone=?, email=?, " +
                "factory_location=? WHERE manufacturer_id=?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, m.getName());
            ps.setString(2, m.getContactPerson());
            ps.setString(3, m.getPhone());
            ps.setString(4, m.getEmail());
            ps.setString(5, m.getLocation());
            ps.setInt(6, m.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            AppLogger.error("Failed to update manufacturer " + m.getId(), e);
            throw new DataAccessException("Unable to update manufacturer: " + e.getMessage(), e);
        }
    }

    @Override
    public void delete(int id) {
        String sql = "DELETE FROM manufacturers WHERE manufacturer_id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            AppLogger.error("Failed to delete manufacturer " + id, e);
            throw new DataAccessException("Unable to delete manufacturer: " + e.getMessage(), e);
        }
    }

    private Manufacturer mapRow(ResultSet rs) throws SQLException {
        return new Manufacturer(
                rs.getInt("manufacturer_id"),
                rs.getString("manufacturer_name"),
                rs.getString("contact_person"),
                rs.getString("phone"),
                rs.getString("email"),
                rs.getString("factory_location")
        );
    }
}
