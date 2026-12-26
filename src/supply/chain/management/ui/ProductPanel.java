package supply.chain.management.ui;

import supply.chain.management.dao.ManufacturerDAO;
import supply.chain.management.dao.ProductDAO;
import supply.chain.management.dao.SupplierDAO;
import supply.chain.management.exception.ValidationException;
import supply.chain.management.model.Manufacturer;
import supply.chain.management.model.Product;
import supply.chain.management.model.Supplier;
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
 * Inventory / Products management module (CRUD, SKU search, Low Stock, Send Inventory, Old/Archived).
 */
public class ProductPanel extends JPanel implements RefreshablePanel {

    private final ProductDAO productDAO = new ProductDAO();
    private final SupplierDAO supplierDAO = new SupplierDAO();
    private final ManufacturerDAO manufacturerDAO = new ManufacturerDAO();
    private final Runnable onDataChanged;

    private final JTextField searchField = UiTheme.textField(20);
    private final JComboBox<String> viewFilter = new JComboBox<>(
            new String[]{"Active Inventory", "Low Stock Only", "Old / Archived Inventory", "All Products"});

    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"ID", "SKU", "Product Name", "Category", "Supplier", "Manufacturer",
                    "Cost", "Qty", "Reorder", "Dispatch Date", "Status"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable table = new JTable(model);

    private List<Product> currentProducts = List.of();

    public ProductPanel(Runnable onDataChanged) {
        this.onDataChanged = onDataChanged;
        setLayout(new BorderLayout(10, 12));
        setBackground(UiTheme.BG);
        setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        User user = SessionManager.getCurrentUser();
        boolean isRetailer = user != null && user.getRole() == UserRole.RETAILER;

        // Top search + filter bar
        JPanel top = new JPanel(new BorderLayout(10, 8));
        top.setOpaque(false);
        top.add(UiTheme.sectionTitle("Product Inventory Management"), BorderLayout.NORTH);

        JPanel searchBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        searchBar.setOpaque(false);
        searchBar.add(new JLabel("Search (ID / SKU / Name / Partner):"));
        searchBar.add(searchField);
        searchBar.add(new JLabel("View:"));
        viewFilter.setFont(UiTheme.FONT_BODY);
        viewFilter.addActionListener(e -> refreshData());
        searchBar.add(viewFilter);
        JButton searchBtn = UiTheme.primaryButton("Search");
        searchBtn.addActionListener(e -> refreshData());
        JButton clearBtn = UiTheme.secondaryButton("Reset");
        clearBtn.addActionListener(e -> {
            searchField.setText("");
            viewFilter.setSelectedIndex(0);
            refreshData();
        });
        searchField.addActionListener(e -> refreshData());
        searchBar.add(searchBtn);
        searchBar.add(clearBtn);
        top.add(searchBar, BorderLayout.CENTER);

        add(top, BorderLayout.NORTH);

        UiTheme.styleTable(table);
        add(UiTheme.wrapTable(table), BorderLayout.CENTER);

        // Action buttons
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        if (!isRetailer) {
            JButton addBtn = UiTheme.primaryButton("+ Add Inventory");
            addBtn.addActionListener(e -> openProductDialog(null));
            JButton editBtn = UiTheme.secondaryButton("Edit Selected");
            editBtn.addActionListener(e -> editSelected());
            JButton sendBtn = UiTheme.accentButton("Send / Dispatch Stock");
            sendBtn.addActionListener(e -> sendSelected());
            JButton archiveBtn = UiTheme.warningButton("Archive / Restore");
            archiveBtn.addActionListener(e -> toggleArchiveSelected());
            actions.add(addBtn);
            actions.add(editBtn);
            actions.add(sendBtn);
            actions.add(archiveBtn);
            if (SessionManager.isManagerOrAdmin()) {
                JButton deleteBtn = UiTheme.dangerButton("Delete");
                deleteBtn.addActionListener(e -> deleteSelected());
                actions.add(deleteBtn);
            }
        }
        JButton printBtn = UiTheme.secondaryButton("Print Table");
        printBtn.addActionListener(e -> UiTheme.printTable(this, table, "Supply Chain Inventory Report"));
        JButton exportBtn = UiTheme.secondaryButton("Export CSV");
        exportBtn.addActionListener(e -> UiTheme.exportTableWithDialog(this, table, "inventory_report.csv"));
        actions.add(printBtn);
        actions.add(exportBtn);

        add(actions, BorderLayout.SOUTH);
    }

    @Override
    public void refreshData() {
        try {
            User user = SessionManager.getCurrentUser();
            Integer supFilter = (user != null && user.getRole() == UserRole.SUPPLIER) ? user.getSupplierId() : null;
            String keyword = searchField.getText().trim();
            int mode = viewFilter.getSelectedIndex();

            if (!keyword.isEmpty()) {
                boolean includeArchived = (mode == 2 || mode == 3);
                currentProducts = productDAO.search(keyword, includeArchived, supFilter);
                if (mode == 1) {
                    currentProducts = currentProducts.stream().filter(Product::isLowStock).toList();
                } else if (mode == 2) {
                    currentProducts = currentProducts.stream().filter(Product::isArchived).toList();
                }
            } else if (mode == 1) {
                currentProducts = productDAO.findLowStock(supFilter);
            } else if (mode == 2) {
                currentProducts = productDAO.findArchivedOnly(supFilter);
            } else if (mode == 3) {
                currentProducts = productDAO.findAll(true, supFilter);
            } else {
                currentProducts = productDAO.findAll(false, supFilter);
            }

            model.setRowCount(0);
            for (Product p : currentProducts) {
                model.addRow(new Object[]{
                        p.getProductId(),
                        p.getSku(),
                        p.getProductName(),
                        p.getCategory(),
                        p.getSupplierName(),
                        p.getManufacturerName(),
                        UiTheme.CURRENCY.format(p.getCost()),
                        p.getQuantity(),
                        p.getReorderLevel(),
                        p.getDispatchDate() == null ? "-" : p.getDispatchDate().toString(),
                        p.isArchived() ? "ARCHIVED" : p.getStockStatus()
                });
            }
        } catch (Exception ex) {
            UiTheme.showError(this, "Unable to load products: " + ex.getMessage());
        }
    }

    private Product getSelectedProduct() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            UiTheme.showInfo(this, "Please select a product row first.");
            return null;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        return currentProducts.get(modelRow);
    }

    private void editSelected() {
        Product selected = getSelectedProduct();
        if (selected != null) {
            openProductDialog(selected);
        }
    }

    private void toggleArchiveSelected() {
        Product p = getSelectedProduct();
        if (p == null) return;
        boolean target = !p.isArchived();
        String msg = target
                ? "Move '" + p.getProductName() + "' to Old / Archived Inventory?"
                : "Restore '" + p.getProductName() + "' to Active Inventory?";
        if (UiTheme.confirm(this, msg)) {
            try {
                productDAO.setArchived(p.getProductId(), target, SessionManager.getCurrentUsername());
                refreshAll();
            } catch (Exception ex) {
                UiTheme.showError(this, ex.getMessage());
            }
        }
    }

    private void deleteSelected() {
        Product p = getSelectedProduct();
        if (p == null) return;
        if (UiTheme.confirm(this, "Permanently delete '" + p.getProductName()
                + "'? Related orders/shipments will also be removed.")) {
            try {
                productDAO.delete(p.getProductId(), SessionManager.getCurrentUsername());
                refreshAll();
            } catch (Exception ex) {
                UiTheme.showError(this, ex.getMessage());
            }
        }
    }

    private void openProductDialog(Product existing) {
        List<Supplier> suppliers = supplierDAO.findAll();
        List<Manufacturer> manufacturers = manufacturerDAO.findAll();
        if (suppliers.isEmpty() || manufacturers.isEmpty()) {
            UiTheme.showError(this, "Add at least one Supplier and one Manufacturer before creating products.");
            return;
        }

        User user = SessionManager.getCurrentUser();
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this),
                existing == null ? "Add Inventory Item" : "Edit Inventory Item",
                JDialog.ModalityType.APPLICATION_MODAL);
        dialog.setSize(490, 460);
        dialog.setLocationRelativeTo(this);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(16, 20, 12, 20));
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(5, 5, 5, 5);
        gc.fill = GridBagConstraints.HORIZONTAL;

        JTextField skuField = UiTheme.textField(18);
        JTextField nameField = UiTheme.textField(18);
        JTextField catField = UiTheme.textField(18);
        JComboBox<Supplier> supCombo = new JComboBox<>(suppliers.toArray(new Supplier[0]));
        JComboBox<Manufacturer> mfgCombo = new JComboBox<>(manufacturers.toArray(new Manufacturer[0]));
        JTextField costField = UiTheme.textField(12);
        JTextField qtyField = UiTheme.textField(12);
        JTextField reorderField = UiTheme.textField(12);
        JTextField dateField = UiTheme.textField(12);

        if (existing != null) {
            skuField.setText(existing.getSku());
            nameField.setText(existing.getProductName());
            catField.setText(existing.getCategory());
            costField.setText(existing.getCost().toPlainString());
            qtyField.setText(String.valueOf(existing.getQuantity()));
            reorderField.setText(String.valueOf(existing.getReorderLevel()));
            dateField.setText(existing.getDispatchDate() == null ? "" : existing.getDispatchDate().toString());
            for (Supplier s : suppliers) {
                if (s.getId() == existing.getSupplierId()) supCombo.setSelectedItem(s);
            }
            for (Manufacturer m : manufacturers) {
                if (m.getId() == existing.getManufacturerId()) mfgCombo.setSelectedItem(m);
            }
        } else {
            catField.setText("Electronics");
            reorderField.setText("25");
            dateField.setText(LocalDate.now().toString());
            if (user != null && user.getRole() == UserRole.SUPPLIER && user.getSupplierId() != null) {
                for (Supplier s : suppliers) {
                    if (s.getId() == user.getSupplierId()) supCombo.setSelectedItem(s);
                }
                supCombo.setEnabled(false);
            }
        }

        int r = 0;
        addFormRow(form, gc, r++, "SKU Code:", skuField);
        addFormRow(form, gc, r++, "Product Name *:", nameField);
        addFormRow(form, gc, r++, "Category:", catField);
        addFormRow(form, gc, r++, "Supplier *:", supCombo);
        addFormRow(form, gc, r++, "Manufacturer *:", mfgCombo);
        addFormRow(form, gc, r++, "Unit Cost (USD) *:", costField);
        addFormRow(form, gc, r++, "Stock Quantity *:", qtyField);
        addFormRow(form, gc, r++, "Reorder Level *:", reorderField);
        addFormRow(form, gc, r, "Dispatch Date (YYYY-MM-DD):", dateField);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        footer.setBackground(UiTheme.BG);
        JButton cancel = UiTheme.secondaryButton("Cancel");
        cancel.addActionListener(e -> dialog.dispose());
        JButton save = UiTheme.primaryButton(existing == null ? "Save Product" : "Update Product");
        save.addActionListener(e -> {
            try {
                Product p = existing == null ? new Product() : existing;
                p.setSku(skuField.getText().trim());
                p.setProductName(nameField.getText());
                p.setCategory(catField.getText());
                Supplier s = (Supplier) supCombo.getSelectedItem();
                Manufacturer m = (Manufacturer) mfgCombo.getSelectedItem();
                p.setSupplierId(s == null ? 0 : s.getId());
                p.setManufacturerId(m == null ? 0 : m.getId());
                BigDecimal cost = ValidationUtil.parseNonNegativeDecimal(costField.getText(), "Unit cost");
                int qty = ValidationUtil.parseNonNegativeInt(qtyField.getText(), "Quantity");
                int reorder = ValidationUtil.parseNonNegativeInt(reorderField.getText(), "Reorder level");
                LocalDate dd = ValidationUtil.parseOptionalDate(dateField.getText(), "Dispatch date");
                p.setCost(cost);
                p.setQuantity(qty);
                p.setReorderLevel(reorder);
                p.setDispatchDate(dd);

                if (existing == null) {
                    productDAO.insert(p, SessionManager.getCurrentUsername());
                    UiTheme.showInfo(dialog, "Product added successfully!");
                } else {
                    productDAO.update(p, SessionManager.getCurrentUsername());
                    UiTheme.showInfo(dialog, "Product updated successfully!");
                }
                dialog.dispose();
                refreshAll();
            } catch (ValidationException ve) {
                UiTheme.showError(dialog, ve.getMessage());
            } catch (Exception ex) {
                UiTheme.showError(dialog, "Database error: " + ex.getMessage());
            }
        });
        footer.add(cancel);
        footer.add(save);

        dialog.setLayout(new BorderLayout());
        dialog.add(form, BorderLayout.CENTER);
        dialog.add(footer, BorderLayout.SOUTH);
        dialog.setVisible(true);
    }

    private void sendSelected() {
        Product p = getSelectedProduct();
        if (p == null) return;
        if (p.isArchived()) {
            UiTheme.showError(this, "Cannot dispatch an archived/old inventory item. Restore it first.");
            return;
        }
        if (p.getQuantity() <= 0) {
            UiTheme.showError(this, "No stock available to dispatch for '" + p.getProductName() + "'.");
            return;
        }

        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this),
                "Send / Dispatch Inventory", JDialog.ModalityType.APPLICATION_MODAL);
        dialog.setSize(450, 340);
        dialog.setLocationRelativeTo(this);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(16, 20, 12, 20));
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(5, 5, 5, 5);
        gc.fill = GridBagConstraints.HORIZONTAL;

        JLabel info = new JLabel(p.getProductName() + "  (Available: " + p.getQuantity() + ")");
        info.setFont(UiTheme.FONT_BOLD);
        JTextField qtyField = UiTheme.textField(12);
        JTextField destField = UiTheme.textField(18);
        JTextField carrierField = UiTheme.textField(18);
        carrierField.setText("BlueDart Logistics");
        JTextField etaField = UiTheme.textField(12);
        etaField.setText(LocalDate.now().plusDays(4).toString());
        JTextField remarksField = UiTheme.textField(18);

        int r = 0;
        addFormRow(form, gc, r++, "Item:", info);
        addFormRow(form, gc, r++, "Dispatch Qty *:", qtyField);
        addFormRow(form, gc, r++, "Destination *:", destField);
        addFormRow(form, gc, r++, "Carrier:", carrierField);
        addFormRow(form, gc, r++, "ETA (YYYY-MM-DD):", etaField);
        addFormRow(form, gc, r, "Remarks:", remarksField);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        footer.setBackground(UiTheme.BG);
        JButton cancel = UiTheme.secondaryButton("Cancel");
        cancel.addActionListener(e -> dialog.dispose());
        JButton send = UiTheme.accentButton("Dispatch & Create Shipment");
        send.addActionListener(e -> {
            try {
                int qty = ValidationUtil.parsePositiveInt(qtyField.getText(), "Dispatch quantity");
                String dest = ValidationUtil.requireNonBlank(destField.getText(), "Destination");
                LocalDate eta = ValidationUtil.parseOptionalDate(etaField.getText(), "ETA");
                String tracking = productDAO.sendInventory(
                        p.getProductId(), qty, dest, carrierField.getText().trim(),
                        eta, remarksField.getText().trim(), SessionManager.getCurrentUsername());
                UiTheme.showInfo(dialog, "Dispatched " + qty + " unit(s)!\nTracking #: " + tracking);
                dialog.dispose();
                refreshAll();
            } catch (Exception ex) {
                UiTheme.showError(dialog, ex.getMessage());
            }
        });
        footer.add(cancel);
        footer.add(send);

        dialog.setLayout(new BorderLayout());
        dialog.add(form, BorderLayout.CENTER);
        dialog.add(footer, BorderLayout.SOUTH);
        dialog.setVisible(true);
    }

    private void addFormRow(JPanel form, GridBagConstraints gc, int row, String label, java.awt.Component comp) {
        gc.gridx = 0;
        gc.gridy = row;
        gc.weightx = 0;
        JLabel l = new JLabel(label);
        l.setFont(UiTheme.FONT_BOLD);
        form.add(l, gc);
        gc.gridx = 1;
        gc.weightx = 1;
        form.add(comp, gc);
    }

    private void refreshAll() {
        refreshData();
        if (onDataChanged != null) {
            onDataChanged.run();
        }
    }
}
