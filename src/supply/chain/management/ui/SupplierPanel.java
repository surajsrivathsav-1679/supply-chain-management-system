package supply.chain.management.ui;

import supply.chain.management.dao.SupplierDAO;
import supply.chain.management.model.Supplier;
import supply.chain.management.model.SupplierLog;
import supply.chain.management.util.SessionManager;
import supply.chain.management.util.ValidationUtil;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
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
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Supplier Relationship Management (SRM): CRUD, ratings, compliance status & communication logs.
 */
public class SupplierPanel extends JPanel implements RefreshablePanel {

    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private final SupplierDAO supplierDAO = new SupplierDAO();
    private final Runnable onDataChanged;

    private final JTextField searchField = UiTheme.textField(20);
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"ID", "Supplier Name", "Contact Person", "Phone", "Email", "Location", "Rating", "Compliance"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private List<Supplier> currentList = List.of();

    public SupplierPanel(Runnable onDataChanged) {
        this.onDataChanged = onDataChanged;
        setLayout(new BorderLayout(10, 12));
        setBackground(UiTheme.BG);
        setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        JPanel top = new JPanel(new BorderLayout(8, 8));
        top.setOpaque(false);
        top.add(UiTheme.sectionTitle("Supplier Relationship Management (SRM)"), BorderLayout.NORTH);

        JPanel searchBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        searchBar.setOpaque(false);
        searchBar.add(new JLabel("Search:"));
        searchBar.add(searchField);
        searchField.addActionListener(e -> refreshData());
        JButton searchBtn = UiTheme.primaryButton("Search");
        searchBtn.addActionListener(e -> refreshData());
        JButton resetBtn = UiTheme.secondaryButton("Reset");
        resetBtn.addActionListener(e -> {
            searchField.setText("");
            refreshData();
        });
        searchBar.add(searchBtn);
        searchBar.add(resetBtn);
        top.add(searchBar, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        UiTheme.styleTable(table);
        add(UiTheme.wrapTable(table), BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        JButton addBtn = UiTheme.primaryButton("+ Add Supplier");
        addBtn.addActionListener(e -> openDialog(null));
        JButton editBtn = UiTheme.secondaryButton("Edit Selected");
        editBtn.addActionListener(e -> {
            Supplier s = getSelected();
            if (s != null) openDialog(s);
        });
        JButton logsBtn = UiTheme.accentButton("Communication & Rating Logs");
        logsBtn.addActionListener(e -> {
            Supplier s = getSelected();
            if (s != null) openLogsDialog(s);
        });
        JButton deleteBtn = UiTheme.dangerButton("Delete");
        deleteBtn.addActionListener(e -> deleteSelected());
        JButton exportBtn = UiTheme.secondaryButton("Export CSV");
        exportBtn.addActionListener(e -> UiTheme.exportTableWithDialog(this, table, "suppliers_report.csv"));

        actions.add(addBtn);
        actions.add(editBtn);
        actions.add(logsBtn);
        actions.add(deleteBtn);
        actions.add(exportBtn);
        add(actions, BorderLayout.SOUTH);
    }

    @Override
    public void refreshData() {
        try {
            String kw = searchField.getText().trim();
            currentList = kw.isEmpty() ? supplierDAO.findAll() : supplierDAO.search(kw);
            model.setRowCount(0);
            for (Supplier s : currentList) {
                model.addRow(new Object[]{
                        s.getId(), s.getName(), s.getContactPerson(), s.getPhone(),
                        s.getEmail(), s.getLocation(), s.getRating(), s.getComplianceStatus()
                });
            }
        } catch (Exception ex) {
            UiTheme.showError(this, "Unable to load suppliers: " + ex.getMessage());
        }
    }

    private Supplier getSelected() {
        int r = table.getSelectedRow();
        if (r < 0) {
            UiTheme.showInfo(this, "Please select a supplier row first.");
            return null;
        }
        return currentList.get(table.convertRowIndexToModel(r));
    }

    private void deleteSelected() {
        Supplier s = getSelected();
        if (s == null) return;
        if (UiTheme.confirm(this, "Delete supplier '" + s.getName() + "'? Linked products will also be removed.")) {
            try {
                supplierDAO.delete(s.getId());
                refreshData();
                if (onDataChanged != null) onDataChanged.run();
            } catch (Exception ex) {
                UiTheme.showError(this, ex.getMessage());
            }
        }
    }

    private void openDialog(Supplier existing) {
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this),
                existing == null ? "Add Supplier" : "Edit Supplier",
                JDialog.ModalityType.APPLICATION_MODAL);
        dialog.setSize(450, 380);
        dialog.setLocationRelativeTo(this);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(16, 20, 12, 20));
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(5, 5, 5, 5);
        gc.fill = GridBagConstraints.HORIZONTAL;

        JTextField nameField = UiTheme.textField(18);
        JTextField contactField = UiTheme.textField(18);
        JTextField phoneField = UiTheme.textField(18);
        JTextField emailField = UiTheme.textField(18);
        JTextField locField = UiTheme.textField(18);
        JTextField ratingField = UiTheme.textField(8);
        JComboBox<String> compCombo = new JComboBox<>(
                new String[]{"COMPLIANT", "PENDING_REVIEW", "NON_COMPLIANT"});

        if (existing != null) {
            nameField.setText(existing.getName());
            contactField.setText(existing.getContactPerson());
            phoneField.setText(existing.getPhone());
            emailField.setText(existing.getEmail());
            locField.setText(existing.getLocation());
            ratingField.setText(existing.getRating().toPlainString());
            compCombo.setSelectedItem(existing.getComplianceStatus());
        } else {
            ratingField.setText("4.00");
        }

        int r = 0;
        addRow(form, gc, r++, "Supplier Name *:", nameField);
        addRow(form, gc, r++, "Contact Person:", contactField);
        addRow(form, gc, r++, "Phone:", phoneField);
        addRow(form, gc, r++, "Email:", emailField);
        addRow(form, gc, r++, "Location:", locField);
        addRow(form, gc, r++, "Rating (0 - 5):", ratingField);
        addRow(form, gc, r, "Compliance:", compCombo);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        footer.setBackground(UiTheme.BG);
        JButton cancel = UiTheme.secondaryButton("Cancel");
        cancel.addActionListener(e -> dialog.dispose());
        JButton save = UiTheme.primaryButton(existing == null ? "Save Supplier" : "Update Supplier");
        save.addActionListener(e -> {
            try {
                Supplier s = existing == null ? new Supplier() : existing;
                s.setName(nameField.getText());
                s.setContactPerson(contactField.getText());
                s.setPhone(phoneField.getText());
                s.setEmail(emailField.getText());
                s.setLocation(locField.getText());
                s.setRating(ValidationUtil.parseNonNegativeDecimal(ratingField.getText(), "Rating"));
                s.setComplianceStatus((String) compCombo.getSelectedItem());

                if (existing == null) {
                    supplierDAO.insert(s);
                } else {
                    supplierDAO.update(s);
                }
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

    private void openLogsDialog(Supplier supplier) {
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this),
                "Communication Logs - " + supplier.getName(),
                JDialog.ModalityType.APPLICATION_MODAL);
        dialog.setSize(680, 480);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout(10, 10));

        DefaultTableModel logModel = new DefaultTableModel(
                new String[]{"Date", "Type", "Rating", "Logged By", "Message"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        JTable logTable = new JTable(logModel);
        UiTheme.styleTable(logTable);

        Runnable reload = () -> {
            logModel.setRowCount(0);
            for (SupplierLog l : supplierDAO.findLogsBySupplier(supplier.getId())) {
                logModel.addRow(new Object[]{
                        l.getCreatedAt() == null ? "" : l.getCreatedAt().format(TS_FMT),
                        l.getLogType(),
                        l.getRating() == null ? "-" : l.getRating(),
                        l.getLoggedBy(),
                        l.getMessage()
                });
            }
        };
        reload.run();

        JPanel addForm = new JPanel(new BorderLayout(8, 8));
        addForm.setBackground(Color.WHITE);
        addForm.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UiTheme.BORDER),
                BorderFactory.createEmptyBorder(12, 16, 12, 16)
        ));

        JPanel metaRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        metaRow.setOpaque(false);
        JComboBox<String> typeCombo = new JComboBox<>(SupplierLog.LOG_TYPES);
        JTextField ratingField = UiTheme.textField(6);
        ratingField.setText(supplier.getRating().toPlainString());
        metaRow.add(new JLabel("Type:"));
        metaRow.add(typeCombo);
        metaRow.add(new JLabel("Updated Rating (0-5):"));
        metaRow.add(ratingField);

        JTextArea msgArea = new JTextArea(3, 40);
        msgArea.setFont(UiTheme.FONT_BODY);
        msgArea.setLineWrap(true);
        msgArea.setWrapStyleWord(true);
        JScrollPane msgScroll = new JScrollPane(msgArea);

        JButton addLogBtn = UiTheme.primaryButton("Add Communication Entry");
        addLogBtn.addActionListener(e -> {
            try {
                String msg = ValidationUtil.requireNonBlank(msgArea.getText(), "Log message");
                BigDecimal rating = null;
                if (!ratingField.getText().trim().isEmpty()) {
                    rating = ValidationUtil.parseNonNegativeDecimal(ratingField.getText(), "Rating");
                    if (rating.compareTo(new BigDecimal("5.00")) > 0) {
                        throw new IllegalArgumentException("Rating cannot exceed 5.00.");
                    }
                }
                supplierDAO.addLog(supplier.getId(), (String) typeCombo.getSelectedItem(),
                        msg, rating, SessionManager.getCurrentUsername());
                msgArea.setText("");
                reload.run();
                refreshData();
            } catch (Exception ex) {
                UiTheme.showError(dialog, ex.getMessage());
            }
        });

        JPanel btnWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnWrap.setOpaque(false);
        JButton closeBtn = UiTheme.secondaryButton("Close");
        closeBtn.addActionListener(e -> dialog.dispose());
        btnWrap.add(addLogBtn);
        btnWrap.add(closeBtn);

        addForm.add(metaRow, BorderLayout.NORTH);
        addForm.add(msgScroll, BorderLayout.CENTER);
        addForm.add(btnWrap, BorderLayout.SOUTH);

        JPanel topWrap = new JPanel(new BorderLayout());
        topWrap.setBorder(BorderFactory.createEmptyBorder(12, 16, 0, 16));
        topWrap.add(UiTheme.wrapTable(logTable), BorderLayout.CENTER);

        dialog.add(topWrap, BorderLayout.CENTER);
        dialog.add(addForm, BorderLayout.SOUTH);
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
