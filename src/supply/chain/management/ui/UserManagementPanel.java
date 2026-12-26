package supply.chain.management.ui;

import supply.chain.management.dao.RetailerDAO;
import supply.chain.management.dao.SupplierDAO;
import supply.chain.management.dao.UserDAO;
import supply.chain.management.model.Retailer;
import supply.chain.management.model.Supplier;
import supply.chain.management.model.User;
import supply.chain.management.model.UserRole;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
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
import java.util.List;

/**
 * Admin-only user account & RBAC management panel.
 */
public class UserManagementPanel extends JPanel implements RefreshablePanel {

    private final UserDAO userDAO = new UserDAO();
    private final SupplierDAO supplierDAO = new SupplierDAO();
    private final RetailerDAO retailerDAO = new RetailerDAO();

    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"ID", "Username", "Full Name", "Email", "Role", "Linked Supplier ID", "Linked Retailer ID", "Active"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private List<User> currentList = List.of();

    public UserManagementPanel() {
        setLayout(new BorderLayout(10, 12));
        setBackground(UiTheme.BG);
        setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        add(UiTheme.sectionTitle("User Access & Role Management (Admin Only)"), BorderLayout.NORTH);

        UiTheme.styleTable(table);
        add(UiTheme.wrapTable(table), BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        JButton createBtn = UiTheme.primaryButton("+ Create User");
        createBtn.addActionListener(e -> openCreateDialog());
        JButton toggleBtn = UiTheme.warningButton("Activate / Deactivate");
        toggleBtn.addActionListener(e -> toggleActive());
        JButton resetPwdBtn = UiTheme.secondaryButton("Reset Password");
        resetPwdBtn.addActionListener(e -> resetPassword());
        JButton refreshBtn = UiTheme.secondaryButton("Refresh");
        refreshBtn.addActionListener(e -> refreshData());

        actions.add(createBtn);
        actions.add(toggleBtn);
        actions.add(resetPwdBtn);
        actions.add(refreshBtn);
        add(actions, BorderLayout.SOUTH);
    }

    @Override
    public void refreshData() {
        try {
            currentList = userDAO.findAll();
            model.setRowCount(0);
            for (User u : currentList) {
                model.addRow(new Object[]{
                        u.getUserId(), u.getUsername(), u.getFullName(), u.getEmail(),
                        u.getRole().name(),
                        u.getSupplierId() == null ? "-" : u.getSupplierId(),
                        u.getRetailerId() == null ? "-" : u.getRetailerId(),
                        u.isActive() ? "ACTIVE" : "INACTIVE"
                });
            }
        } catch (Exception ex) {
            UiTheme.showError(this, "Unable to load users: " + ex.getMessage());
        }
    }

    private User getSelected() {
        int r = table.getSelectedRow();
        if (r < 0) {
            UiTheme.showInfo(this, "Please select a user row first.");
            return null;
        }
        return currentList.get(table.convertRowIndexToModel(r));
    }

    private void toggleActive() {
        User u = getSelected();
        if (u == null) return;
        boolean next = !u.isActive();
        if (UiTheme.confirm(this, (next ? "Activate" : "Deactivate") + " user '" + u.getUsername() + "'?")) {
            try {
                userDAO.setActive(u.getUserId(), next);
                refreshData();
            } catch (Exception ex) {
                UiTheme.showError(this, ex.getMessage());
            }
        }
    }

    private void resetPassword() {
        User u = getSelected();
        if (u == null) return;
        String pwd = JOptionPane.showInputDialog(this, "Enter new password (min 6 chars) for '" + u.getUsername() + "':");
        if (pwd == null) return;
        try {
            userDAO.resetPassword(u.getUserId(), pwd);
            UiTheme.showInfo(this, "Password updated securely (salted SHA-256).");
        } catch (Exception ex) {
            UiTheme.showError(this, ex.getMessage());
        }
    }

    private void openCreateDialog() {
        List<Supplier> suppliers = supplierDAO.findAll();
        List<Retailer> retailers = retailerDAO.findAll();

        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this),
                "Create User Account", JDialog.ModalityType.APPLICATION_MODAL);
        dialog.setSize(450, 380);
        dialog.setLocationRelativeTo(this);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(16, 20, 12, 20));
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(5, 5, 5, 5);
        gc.fill = GridBagConstraints.HORIZONTAL;

        JTextField userField = UiTheme.textField(18);
        JPasswordField passField = new JPasswordField(18);
        JTextField nameField = UiTheme.textField(18);
        JTextField emailField = UiTheme.textField(18);
        JComboBox<UserRole> roleBox = new JComboBox<>(UserRole.values());
        JComboBox<Supplier> supBox = new JComboBox<>();
        supBox.addItem(null);
        for (Supplier s : suppliers) supBox.addItem(s);
        JComboBox<Retailer> retBox = new JComboBox<>();
        retBox.addItem(null);
        for (Retailer r : retailers) retBox.addItem(r);

        int row = 0;
        addRow(form, gc, row++, "Username *:", userField);
        addRow(form, gc, row++, "Password (min 6) *:", passField);
        addRow(form, gc, row++, "Full Name *:", nameField);
        addRow(form, gc, row++, "Email:", emailField);
        addRow(form, gc, row++, "Role *:", roleBox);
        addRow(form, gc, row++, "Link Supplier (optional):", supBox);
        addRow(form, gc, row, "Link Retailer (optional):", retBox);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        footer.setBackground(UiTheme.BG);
        JButton cancel = UiTheme.secondaryButton("Cancel");
        cancel.addActionListener(e -> dialog.dispose());
        JButton save = UiTheme.primaryButton("Create User");
        save.addActionListener(e -> {
            try {
                Supplier s = (Supplier) supBox.getSelectedItem();
                Retailer r = (Retailer) retBox.getSelectedItem();
                userDAO.createUser(
                        userField.getText(),
                        new String(passField.getPassword()),
                        nameField.getText(),
                        emailField.getText(),
                        (UserRole) roleBox.getSelectedItem(),
                        s == null ? null : s.getId(),
                        r == null ? null : r.getId()
                );
                UiTheme.showInfo(dialog, "User created successfully!");
                dialog.dispose();
                refreshData();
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
