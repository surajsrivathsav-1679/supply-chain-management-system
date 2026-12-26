package supply.chain.management.ui;

import supply.chain.management.dao.OrderDAO;
import supply.chain.management.dao.ProductDAO;
import supply.chain.management.dao.RetailerDAO;
import supply.chain.management.model.Order;
import supply.chain.management.model.Product;
import supply.chain.management.model.Retailer;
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
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Order lifecycle management with transactional stock deduction/restoration & auto-shipment creation.
 */
public class OrderPanel extends JPanel implements RefreshablePanel {

    private final OrderDAO orderDAO = new OrderDAO();
    private final ProductDAO productDAO = new ProductDAO();
    private final RetailerDAO retailerDAO = new RetailerDAO();
    private final Runnable onDataChanged;

    private final JComboBox<String> statusFilter = new JComboBox<>(
            new String[]{"ALL", "PENDING", "APPROVED", "DISPATCHED", "IN_TRANSIT", "DELIVERED", "CANCELLED"});

    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"ID", "Order Code", "Product", "Retailer", "Supplier", "Qty",
                    "Unit Price", "Total", "Order Date", "Expected ETA", "Status"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private List<Order> currentList = List.of();

    public OrderPanel(Runnable onDataChanged) {
        this.onDataChanged = onDataChanged;
        setLayout(new BorderLayout(10, 12));
        setBackground(UiTheme.BG);
        setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        User user = SessionManager.getCurrentUser();
        boolean isSupplier = user != null && user.getRole() == UserRole.SUPPLIER;
        boolean isRetailer = user != null && user.getRole() == UserRole.RETAILER;

        JPanel top = new JPanel(new BorderLayout(8, 8));
        top.setOpaque(false);
        top.add(UiTheme.sectionTitle("Order Lifecycle Management"), BorderLayout.NORTH);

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
        if (!isSupplier) {
            JButton placeBtn = UiTheme.primaryButton("+ Place Order");
            placeBtn.addActionListener(e -> openPlaceOrderDialog());
            actions.add(placeBtn);
        }
        if (!isRetailer) {
            JButton updateBtn = UiTheme.accentButton("Update Status");
            updateBtn.addActionListener(e -> openUpdateStatusDialog());
            actions.add(updateBtn);
        }
        JButton cancelBtn = UiTheme.dangerButton("Cancel Order");
        cancelBtn.addActionListener(e -> cancelSelected());
        JButton exportBtn = UiTheme.secondaryButton("Export CSV");
        exportBtn.addActionListener(e -> UiTheme.exportTableWithDialog(this, table, "orders_report.csv"));

        actions.add(cancelBtn);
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

            currentList = orderDAO.findAll(supFilter, retFilter, st);
            model.setRowCount(0);
            for (Order o : currentList) {
                model.addRow(new Object[]{
                        o.getOrderId(),
                        o.getOrderCode(),
                        o.getProductName(),
                        o.getRetailerName(),
                        o.getSupplierName(),
                        o.getQuantity(),
                        UiTheme.CURRENCY.format(o.getUnitPrice()),
                        UiTheme.CURRENCY.format(o.getTotalAmount()),
                        o.getOrderDate() == null ? "-" : o.getOrderDate().toString(),
                        o.getExpectedDelivery() == null ? "-" : o.getExpectedDelivery().toString(),
                        o.getStatus()
                });
            }
        } catch (Exception ex) {
            UiTheme.showError(this, "Unable to load orders: " + ex.getMessage());
        }
    }

    private Order getSelected() {
        int r = table.getSelectedRow();
        if (r < 0) {
            UiTheme.showInfo(this, "Please select an order row first.");
            return null;
        }
        return currentList.get(table.convertRowIndexToModel(r));
    }

    private void openPlaceOrderDialog() {
        List<Product> products = productDAO.findAll(false, null).stream()
                .filter(p -> p.getQuantity() > 0).toList();
        List<Retailer> retailers = retailerDAO.findAll();
        if (products.isEmpty() || retailers.isEmpty()) {
            UiTheme.showError(this, "Need at least one in-stock product and one retailer to place an order.");
            return;
        }

        User u = SessionManager.getCurrentUser();
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this),
                "Place New Order (Transactional)", JDialog.ModalityType.APPLICATION_MODAL);
        dialog.setSize(480, 360);
        dialog.setLocationRelativeTo(this);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(16, 20, 12, 20));
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(5, 5, 5, 5);
        gc.fill = GridBagConstraints.HORIZONTAL;

        JComboBox<Product> prodCombo = new JComboBox<>(products.toArray(new Product[0]));
        JComboBox<Retailer> retCombo = new JComboBox<>(retailers.toArray(new Retailer[0]));
        if (u != null && u.getRole() == UserRole.RETAILER && u.getRetailerId() != null) {
            for (Retailer r : retailers) {
                if (r.getId() == u.getRetailerId()) retCombo.setSelectedItem(r);
            }
            retCombo.setEnabled(false);
        }
        JTextField qtyField = UiTheme.textField(10);
        qtyField.setText("1");
        JLabel totalLbl = new JLabel("$0.00");
        totalLbl.setFont(UiTheme.FONT_BOLD);
        totalLbl.setForeground(UiTheme.PRIMARY);
        JTextField etaField = UiTheme.textField(12);
        etaField.setText(LocalDate.now().plusDays(7).toString());
        JTextField notesField = UiTheme.textField(18);

        Runnable calcTotal = () -> {
            Product p = (Product) prodCombo.getSelectedItem();
            if (p == null) return;
            try {
                int q = Integer.parseInt(qtyField.getText().trim());
                if (q > 0) {
                    totalLbl.setText(UiTheme.CURRENCY.format(p.getCost().multiply(BigDecimal.valueOf(q))));
                } else {
                    totalLbl.setText("-");
                }
            } catch (NumberFormatException ignored) {
                totalLbl.setText("-");
            }
        };
        prodCombo.addActionListener(e -> calcTotal.run());
        qtyField.addActionListener(e -> calcTotal.run());
        qtyField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { calcTotal.run(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { calcTotal.run(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { calcTotal.run(); }
        });
        calcTotal.run();

        int row = 0;
        addRow(form, gc, row++, "Product *:", prodCombo);
        addRow(form, gc, row++, "Retailer *:", retCombo);
        addRow(form, gc, row++, "Quantity *:", qtyField);
        addRow(form, gc, row++, "Estimated Total:", totalLbl);
        addRow(form, gc, row++, "Expected Delivery:", etaField);
        addRow(form, gc, row, "Notes:", notesField);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        footer.setBackground(UiTheme.BG);
        JButton cancel = UiTheme.secondaryButton("Cancel");
        cancel.addActionListener(e -> dialog.dispose());
        JButton save = UiTheme.primaryButton("Confirm & Reserve Stock");
        save.addActionListener(e -> {
            try {
                Product p = (Product) prodCombo.getSelectedItem();
                Retailer ret = (Retailer) retCombo.getSelectedItem();
                int qty = ValidationUtil.parsePositiveInt(qtyField.getText(), "Order quantity");
                LocalDate eta = ValidationUtil.parseOptionalDate(etaField.getText(), "Expected delivery");
                String code = orderDAO.placeOrder(p.getProductId(), ret.getId(), qty,
                        eta, notesField.getText(), SessionManager.getCurrentUsername());
                UiTheme.showInfo(dialog, "Order placed successfully!\nOrder Code: " + code
                        + "\nStock has been atomically reserved.");
                dialog.dispose();
                refreshAll();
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

    private void openUpdateStatusDialog() {
        Order o = getSelected();
        if (o == null) return;
        if ("CANCELLED".equals(o.getStatus()) || "DELIVERED".equals(o.getStatus())) {
            UiTheme.showInfo(this, "Orders in status '" + o.getStatus() + "' cannot be changed.");
            return;
        }
        JComboBox<String> statusBox = new JComboBox<>(Order.STATUSES);
        statusBox.setSelectedItem(o.getStatus());
        int res = javax.swing.JOptionPane.showConfirmDialog(this, statusBox,
                "Update Status for " + o.getOrderCode(),
                javax.swing.JOptionPane.OK_CANCEL_OPTION, javax.swing.JOptionPane.PLAIN_MESSAGE);
        if (res == javax.swing.JOptionPane.OK_OPTION) {
            String next = (String) statusBox.getSelectedItem();
            try {
                orderDAO.updateOrderStatus(o.getOrderId(), next, SessionManager.getCurrentUsername());
                String extra = "DISPATCHED".equals(next) ? "\nA shipment tracking record has been created." :
                        "CANCELLED".equals(next) ? "\nReserved stock has been restored to inventory." : "";
                UiTheme.showInfo(this, "Order " + o.getOrderCode() + " updated to " + next + "." + extra);
                refreshAll();
            } catch (Exception ex) {
                UiTheme.showError(this, ex.getMessage());
            }
        }
    }

    private void cancelSelected() {
        Order o = getSelected();
        if (o == null) return;
        if ("CANCELLED".equals(o.getStatus()) || "DELIVERED".equals(o.getStatus())) {
            UiTheme.showInfo(this, "Order cannot be cancelled from status '" + o.getStatus() + "'.");
            return;
        }
        if (UiTheme.confirm(this, "Cancel order " + o.getOrderCode()
                + " and restore " + o.getQuantity() + " unit(s) back to stock?")) {
            try {
                orderDAO.updateOrderStatus(o.getOrderId(), "CANCELLED", SessionManager.getCurrentUsername());
                refreshAll();
            } catch (Exception ex) {
                UiTheme.showError(this, ex.getMessage());
            }
        }
    }

    private void addRow(JPanel form, GridBagConstraints gc, int row, String label, java.awt.Component comp) {
        gc.gridx = 0; gc.gridy = row; gc.weightx = 0;
        JLabel l = new JLabel(label);
        l.setFont(UiTheme.FONT_BOLD);
        form.add(l, gc);
        gc.gridx = 1; gc.weightx = 1;
        form.add(comp, gc);
    }

    private void refreshAll() {
        refreshData();
        if (onDataChanged != null) onDataChanged.run();
    }
}
