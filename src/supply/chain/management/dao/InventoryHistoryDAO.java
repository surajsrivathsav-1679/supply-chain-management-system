package supply.chain.management.dao;

import supply.chain.management.config.DatabaseConfig;
import supply.chain.management.exception.DataAccessException;
import supply.chain.management.model.InventoryHistory;
import supply.chain.management.util.AppLogger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class InventoryHistoryDAO {

    public List<InventoryHistory> findAll(String actionFilter) {
        StringBuilder sql = new StringBuilder(
                "SELECT history_id, product_id, product_name, company, action_type, " +
                "quantity_change, previous_qty, new_qty, remarks, performed_by, created_at " +
                "FROM inventory_history ");
        boolean filtered = actionFilter != null && !actionFilter.isBlank() && !"ALL".equalsIgnoreCase(actionFilter);
        if (filtered) {
            sql.append("WHERE action_type = ? ");
        }
        sql.append("ORDER BY created_at DESC, history_id DESC LIMIT 500");

        List<InventoryHistory> list = new ArrayList<>();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            if (filtered) {
                ps.setString(1, actionFilter);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    InventoryHistory h = new InventoryHistory();
                    h.setHistoryId(rs.getInt("history_id"));
                    int pid = rs.getInt("product_id");
                    if (!rs.wasNull()) {
                        h.setProductId(pid);
                    }
                    h.setProductName(rs.getString("product_name"));
                    h.setCompany(rs.getString("company"));
                    h.setActionType(rs.getString("action_type"));
                    h.setQuantityChange(rs.getInt("quantity_change"));
                    h.setPreviousQty(rs.getInt("previous_qty"));
                    h.setNewQty(rs.getInt("new_qty"));
                    h.setRemarks(rs.getString("remarks"));
                    h.setPerformedBy(rs.getString("performed_by"));
                    Timestamp ts = rs.getTimestamp("created_at");
                    if (ts != null) {
                        h.setCreatedAt(ts.toLocalDateTime());
                    }
                    list.add(h);
                }
            }
        } catch (SQLException e) {
            AppLogger.error("Failed to load inventory history", e);
            throw new DataAccessException("Unable to load inventory history: " + e.getMessage(), e);
        }
        return list;
    }
}
