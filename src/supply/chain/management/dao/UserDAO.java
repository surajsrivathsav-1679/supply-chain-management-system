package supply.chain.management.dao;

import supply.chain.management.config.DatabaseConfig;
import supply.chain.management.exception.DataAccessException;
import supply.chain.management.exception.ValidationException;
import supply.chain.management.model.User;
import supply.chain.management.model.UserRole;
import supply.chain.management.util.AppLogger;
import supply.chain.management.util.PasswordUtil;
import supply.chain.management.util.ValidationUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class UserDAO {

    public Optional<User> authenticate(String username, String plainPassword, UserRole expectedRole) {
        String sql = "SELECT user_id, username, password_hash, salt, full_name, email, role, " +
                "supplier_id, retailer_id, active FROM users WHERE username = ? AND active = TRUE";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username == null ? "" : username.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    User user = mapRow(rs);
                    if (expectedRole != null && user.getRole() != expectedRole) {
                        return Optional.empty();
                    }
                    if (PasswordUtil.verifyPassword(plainPassword, user.getSalt(), user.getPasswordHash())) {
                        return Optional.of(user);
                    }
                }
            }
        } catch (SQLException e) {
            AppLogger.error("Authentication query failed for user " + username, e);
            throw new DataAccessException("Authentication error: " + e.getMessage(), e);
        }
        return Optional.empty();
    }

    public List<User> findAll() {
        String sql = "SELECT user_id, username, password_hash, salt, full_name, email, role, " +
                "supplier_id, retailer_id, active FROM users ORDER BY user_id";
        List<User> list = new ArrayList<>();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            AppLogger.error("Failed to fetch users", e);
            throw new DataAccessException("Unable to load users: " + e.getMessage(), e);
        }
        return list;
    }

    public int createUser(String username, String plainPassword, String fullName, String email,
                          UserRole role, Integer supplierId, Integer retailerId) {
        String u = ValidationUtil.requireNonBlank(username, "Username");
        String p = ValidationUtil.requireNonBlank(plainPassword, "Password");
        if (p.length() < 6) {
            throw new ValidationException("Password must be at least 6 characters.");
        }
        String fn = ValidationUtil.requireNonBlank(fullName, "Full name");
        String em = ValidationUtil.validateEmail(email, false);

        String salt = PasswordUtil.generateSalt();
        String hash = PasswordUtil.hashPassword(p, salt);

        String sql = "INSERT INTO users (username, password_hash, salt, full_name, email, role, " +
                "supplier_id, retailer_id, active) VALUES (?, ?, ?, ?, ?, ?, ?, ?, TRUE)";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, u);
            ps.setString(2, hash);
            ps.setString(3, salt);
            ps.setString(4, fn);
            ps.setString(5, em);
            ps.setString(6, role.name());
            if (supplierId != null && supplierId > 0) {
                ps.setInt(7, supplierId);
            } else {
                ps.setNull(7, Types.INTEGER);
            }
            if (retailerId != null && retailerId > 0) {
                ps.setInt(8, retailerId);
            } else {
                ps.setNull(8, Types.INTEGER);
            }
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
            return -1;
        } catch (SQLException e) {
            AppLogger.error("Failed to create user " + u, e);
            throw new DataAccessException("Unable to create user: " + e.getMessage(), e);
        }
    }

    public void setActive(int userId, boolean active) {
        String sql = "UPDATE users SET active = ? WHERE user_id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, active);
            ps.setInt(2, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            AppLogger.error("Failed to update user status " + userId, e);
            throw new DataAccessException("Unable to update user status: " + e.getMessage(), e);
        }
    }

    public void resetPassword(int userId, String newPlainPassword) {
        String p = ValidationUtil.requireNonBlank(newPlainPassword, "New password");
        if (p.length() < 6) {
            throw new ValidationException("Password must be at least 6 characters.");
        }
        String salt = PasswordUtil.generateSalt();
        String hash = PasswordUtil.hashPassword(p, salt);
        String sql = "UPDATE users SET password_hash = ?, salt = ? WHERE user_id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, hash);
            ps.setString(2, salt);
            ps.setInt(3, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            AppLogger.error("Failed to reset password for user " + userId, e);
            throw new DataAccessException("Unable to reset password: " + e.getMessage(), e);
        }
    }

    private User mapRow(ResultSet rs) throws SQLException {
        User u = new User();
        u.setUserId(rs.getInt("user_id"));
        u.setUsername(rs.getString("username"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setSalt(rs.getString("salt"));
        u.setFullName(rs.getString("full_name"));
        u.setEmail(rs.getString("email"));
        u.setRole(UserRole.valueOf(rs.getString("role")));
        int supId = rs.getInt("supplier_id");
        if (!rs.wasNull()) {
            u.setSupplierId(supId);
        }
        int retId = rs.getInt("retailer_id");
        if (!rs.wasNull()) {
            u.setRetailerId(retId);
        }
        u.setActive(rs.getBoolean("active"));
        return u;
    }
}
