package supply.chain.management.ui;

import supply.chain.management.dao.ShipmentDAO;
import supply.chain.management.model.Shipment;
import supply.chain.management.model.User;
import supply.chain.management.model.UserRole;
import supply.chain.management.util.SessionManager;
import supply.chain.management.util.ValidationUtil;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.util.List;

/**
 * Shipment & Logistics tracking module (Report Chapter 9.7).
 */
public class ShipmentPanel extends JPanel implements RefreshablePanel {

    private final ShipmentDAO shipmentDAO = new ShipmentDAO();
    private final Runnable onDataChanged;
    private final JComboBox<String> statusFilter = new JComboBox<>(
            new String[]{"ALL", "PREPARING", "DISPATCHED", "IN_TRANSIT", "DELIVERED", "DELAYED"});

    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"ID", "Tracking #", "Order", "Product", "Qty", "Origin", "Destination",
                    "Carrier", "Dispatch Date", "ETA", "Delivered", "Status"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private List<Shipment> currentList = List.of();

    public ShipmentPanel(Runnable onDataChanged) {
        this.onDataChanged = onDataChanged;
        setLayout(new BorderLayout(10, 12));
        setBackground(UiTheme.BG);
        setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        User u = SessionManager.getCurrentUser();
        boolean isRetailer = u != null && u.getRole() == UserRole.RETAILER;

        JPanel top = new JPanel(new BorderLayout(8, 8));
        top.setOpaque(false);
        top.add(UiTheme.sectionTitle("Shipment & Logistics Tracking"), BorderLayout.NORTH);

        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filterBar.setOpaque(false);
        filterBar.add(new JLabel("Filter by Status:"));
        statusFilter.setFont(UiTheme.FONT_BODY);
        statusFilter.addActionListener(e -> refreshData());
        filterBar.add(statusFilter);
        JButton refreshBtn = UiTheme.secondaryButton("Refresh");
        refreshBtn.addActionListener(e -> refreshData());
        filterBar.add(refreshBtn);
        top.add(filterBar, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        UiTheme.styleTable(table);
        add(UiTheme.wrapTable(table), BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        if (!isRetailer) {
            JButton updateBtn = UiTheme.primaryButton("Update Tracking / Status");
            updateBtn.addActionListener(e -> openUpdateDialog());
            actions.add(updateBtn);
        }
        JButton printBtn = UiTheme.secondaryButton("Print Table");
        printBtn.addActionListener(e -> UiTheme.printTable(this, table, "Shipment Tracking Report"));
        JButton exportBtn = UiTheme.secondaryButton("Export CSV");
        exportBtn.addActionListener(e -> UiTheme.exportTableWithDialog(this, table, "shipments_report.csv"));
        actions.add(printBtn);
        actions.add(exportBtn);
        add(actions, BorderLayout.SOUTH);
    }

    @Override
    public void refreshData() {
        try {
            User u = SessionManager.getCurrentUser();
            Integer supFilter = (u != null && u.getRole() == UserRole.SUPPLIER) ? u.getSupplierId() : null;
            Integer retFilter = (u != null && u.getRole() == UserRole.RETAILER) ? u.getRetailerId() : null;
            String st = (String) statusFilter.getSelectedItem();

            currentList = shipmentDAO.findAll(supFilter, retFilter, st);
            model.setRowCount(0);
            for (Shipment s : currentList) {
                model.addRow(new Object[]{
                        s.getShipmentId(),
                        s.getTrackingNumber(),
                        s.getOrderCode() == null ? "Direct Dispatch" : s.getOrderCode(),
                        s.getProductName(),
                        s.getQuantity(),
                        s.getOrigin(),
                        s.getDestination(),
                        s.getCarrier(),
                        s.getDispatchDate() == null ? "-" : s.getDispatchDate().toString(),
                        s.getEstimatedArrival() == null ? "-" : s.getEstimatedArrival().toString(),
                        s.getActualArrival() == null ? "-" : s.getActualArrival().toString(),
                        s.getStatus()
                });
            }
        } catch (Exception ex) {
            UiTheme.showError(this, "Unable to load shipments: " + ex.getMessage());
        }
    }

    private void openUpdateDialog() {
        int r = table.getSelectedRow();
        if (r < 0) {
            UiTheme.showInfo(this, "Please select a shipment row first.");
            return;
        }
        Shipment s = currentList.get(table.convertRowIndexToModel(r));

        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this),
                "Update Shipment " + s.getTrackingNumber(), JDialog.ModalityType.APPLICATION_MODAL);
        dialog.setSize(440, 290);
        dialog.setLocationRelativeTo(this);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(16, 20, 12, 20));
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(5, 5, 5, 5);
        gc.fill = GridBagConstraints.HORIZONTAL;

        JComboBox<String> statusBox = new JComboBox<>(Shipment.STATUSES);
        statusBox.setSelectedItem(s.getStatus());
        JTextField carrierField = UiTheme.textField(18);
        carrierField.setText(s.getCarrier());
        JTextField etaField = UiTheme.textField(12);
        etaField.setText(s.getEstimatedArrival() == null ? "" : s.getEstimatedArrival().toString());
        JTextField remarksField = UiTheme.textField(18);
        remarksField.setText(s.getRemarks() == null ? "" : s.getRemarks());

        int row = 0;
        addRow(form, gc, row++, "Status:", statusBox);
        addRow(form, gc, row++, "Carrier:", carrierField);
        addRow(form, gc, row++, "ETA (YYYY-MM-DD):", etaField);
        addRow(form, gc, row, "Remarks:", remarksField);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        footer.setBackground(UiTheme.BG);
        JButton cancel = UiTheme.secondaryButton("Cancel");
        cancel.addActionListener(e -> dialog.dispose());
        JButton save = UiTheme.primaryButton("Save Update");
        save.addActionListener(e -> {
            try {
                LocalDate eta = ValidationUtil.parseOptionalDate(etaField.getText(), "ETA");
                shipmentDAO.updateShipment(s.getShipmentId(), (String) statusBox.getSelectedItem(),
                        carrierField.getText().trim(), eta, remarksField.getText().trim());
                dialog.dispose();
                refreshData();
                if (onDataChanged != null) onDataChanged.run();
            } catch (Exception ex) {
                UiTheme.showError(dialog, ex.getMessage());
            }
        });
        footer.add(cancel);
        footer.add(save);

        dialog.setLayout(new BorderLayout());
        dialog.add(form, BorderLayout.CENTER);
        dialog.add(footer, BorderLayout.SOUTH);
        dialog.setVisible(true);
    }

    private void addRow(JPanel form, GridBagConstraints gc, int row, String label, java.awt.Component comp) {
        gc.gridx = 0; gc.gridy = row; gc.weightx = 0;
        JLabel l = new JLabel(label);
        l.setFont(UiTheme.FONT_BOLD);
        form.add(l, gc);
        gc.gridx = 1; gc.weightx = 1;
        form.add(comp, gc);
    }
}
