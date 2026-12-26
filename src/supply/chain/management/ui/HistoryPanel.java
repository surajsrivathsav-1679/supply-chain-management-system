package supply.chain.management.ui;

import supply.chain.management.dao.InventoryHistoryDAO;
import supply.chain.management.model.InventoryHistory;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Audit trail & historical movement log (covers Old Inventory & Send Inventory history).
 */
public class HistoryPanel extends JPanel implements RefreshablePanel {

    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private final InventoryHistoryDAO historyDAO = new InventoryHistoryDAO();
    private final JComboBox<String> actionFilter = new JComboBox<>(
            new String[]{"ALL", "ADD", "RESTOCK", "UPDATE", "DISPATCH", "ORDER_DEDUCT",
                    "ORDER_RESTORE", "ARCHIVE", "RESTORE", "DELETE"});

    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Timestamp", "Action", "Product", "Company/Supplier",
                    "Prev Qty", "Change", "New Qty", "Performed By", "Remarks"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable table = new JTable(model);

    public HistoryPanel() {
        setLayout(new BorderLayout(10, 12));
        setBackground(UiTheme.BG);
        setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        JPanel top = new JPanel(new BorderLayout(8, 8));
        top.setOpaque(false);
        top.add(UiTheme.sectionTitle("Inventory Audit History & Dispatch Log"), BorderLayout.NORTH);

        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filterBar.setOpaque(false);
        filterBar.add(new JLabel("Action Type:"));
        actionFilter.setFont(UiTheme.FONT_BODY);
        actionFilter.addActionListener(e -> refreshData());
        filterBar.add(actionFilter);
        JButton refreshBtn = UiTheme.secondaryButton("Refresh");
        refreshBtn.addActionListener(e -> refreshData());
        filterBar.add(refreshBtn);
        top.add(filterBar, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        UiTheme.styleTable(table);
        add(UiTheme.wrapTable(table), BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        JButton printBtn = UiTheme.secondaryButton("Print Log");
        printBtn.addActionListener(e -> UiTheme.printTable(this, table, "Inventory Audit History"));
        JButton exportBtn = UiTheme.secondaryButton("Export CSV");
        exportBtn.addActionListener(e -> UiTheme.exportTableWithDialog(this, table, "inventory_history.csv"));
        actions.add(printBtn);
        actions.add(exportBtn);
        add(actions, BorderLayout.SOUTH);
    }

    @Override
    public void refreshData() {
        try {
            List<InventoryHistory> logs = historyDAO.findAll((String) actionFilter.getSelectedItem());
            model.setRowCount(0);
            for (InventoryHistory h : logs) {
                model.addRow(new Object[]{
                        h.getCreatedAt() == null ? "-" : h.getCreatedAt().format(TS_FMT),
                        h.getActionType(),
                        h.getProductName(),
                        h.getCompany(),
                        h.getPreviousQty(),
                        (h.getQuantityChange() > 0 ? "+" : "") + h.getQuantityChange(),
                        h.getNewQty(),
                        h.getPerformedBy(),
                        h.getRemarks()
                });
            }
        } catch (Exception ex) {
            UiTheme.showError(this, "Unable to load inventory history: " + ex.getMessage());
        }
    }
}
