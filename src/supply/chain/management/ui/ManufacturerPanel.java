package supply.chain.management.ui;

import supply.chain.management.dao.ManufacturerDAO;
import supply.chain.management.model.Manufacturer;

import javax.swing.BorderFactory;
import javax.swing.JButton;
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
import java.util.List;

public class ManufacturerPanel extends JPanel implements RefreshablePanel {

    private final ManufacturerDAO dao = new ManufacturerDAO();
    private final Runnable onDataChanged;
    private final JTextField searchField = UiTheme.textField(20);
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"ID", "Manufacturer Name", "Contact Person", "Phone", "Email", "Factory Location"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private List<Manufacturer> currentList = List.of();

    public ManufacturerPanel(Runnable onDataChanged) {
        this.onDataChanged = onDataChanged;
        setLayout(new BorderLayout(10, 12));
        setBackground(UiTheme.BG);
        setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        JPanel top = new JPanel(new BorderLayout(8, 8));
        top.setOpaque(false);
        top.add(UiTheme.sectionTitle("Manufacturer Management"), BorderLayout.NORTH);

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
        JButton addBtn = UiTheme.primaryButton("+ Add Manufacturer");
        addBtn.addActionListener(e -> openDialog(null));
        JButton editBtn = UiTheme.secondaryButton("Edit Selected");
        editBtn.addActionListener(e -> {
            Manufacturer m = getSelected();
            if (m != null) openDialog(m);
        });
        JButton deleteBtn = UiTheme.dangerButton("Delete");
        deleteBtn.addActionListener(e -> deleteSelected());
        JButton exportBtn = UiTheme.secondaryButton("Export CSV");
        exportBtn.addActionListener(e -> UiTheme.exportTableWithDialog(this, table, "manufacturers_report.csv"));

        actions.add(addBtn);
        actions.add(editBtn);
        actions.add(deleteBtn);
        actions.add(exportBtn);
        add(actions, BorderLayout.SOUTH);
    }

    @Override
    public void refreshData() {
        try {
            String kw = searchField.getText().trim();
            currentList = kw.isEmpty() ? dao.findAll() : dao.search(kw);
            model.setRowCount(0);
            for (Manufacturer m : currentList) {
                model.addRow(new Object[]{
                        m.getId(), m.getName(), m.getContactPerson(),
                        m.getPhone(), m.getEmail(), m.getLocation()
                });
            }
        } catch (Exception ex) {
            UiTheme.showError(this, "Unable to load manufacturers: " + ex.getMessage());
        }
    }

    private Manufacturer getSelected() {
        int r = table.getSelectedRow();
        if (r < 0) {
            UiTheme.showInfo(this, "Please select a manufacturer row first.");
            return null;
        }
        return currentList.get(table.convertRowIndexToModel(r));
    }

    private void deleteSelected() {
        Manufacturer m = getSelected();
        if (m == null) return;
        if (UiTheme.confirm(this, "Delete manufacturer '" + m.getName() + "'? Linked products will also be removed.")) {
            try {
                dao.delete(m.getId());
                refreshData();
                if (onDataChanged != null) onDataChanged.run();
            } catch (Exception ex) {
                UiTheme.showError(this, ex.getMessage());
            }
        }
    }

    private void openDialog(Manufacturer existing) {
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this),
                existing == null ? "Add Manufacturer" : "Edit Manufacturer",
                JDialog.ModalityType.APPLICATION_MODAL);
        dialog.setSize(440, 320);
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

        if (existing != null) {
            nameField.setText(existing.getName());
            contactField.setText(existing.getContactPerson());
            phoneField.setText(existing.getPhone());
            emailField.setText(existing.getEmail());
            locField.setText(existing.getLocation());
        }

        int r = 0;
        addRow(form, gc, r++, "Manufacturer Name *:", nameField);
        addRow(form, gc, r++, "Contact Person:", contactField);
        addRow(form, gc, r++, "Phone:", phoneField);
        addRow(form, gc, r++, "Email:", emailField);
        addRow(form, gc, r, "Factory Location:", locField);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        footer.setBackground(UiTheme.BG);
        JButton cancel = UiTheme.secondaryButton("Cancel");
        cancel.addActionListener(e -> dialog.dispose());
        JButton save = UiTheme.primaryButton(existing == null ? "Save Manufacturer" : "Update Manufacturer");
        save.addActionListener(e -> {
            try {
                Manufacturer m = existing == null ? new Manufacturer() : existing;
                m.setName(nameField.getText());
                m.setContactPerson(contactField.getText());
                m.setPhone(phoneField.getText());
                m.setEmail(emailField.getText());
                m.setLocation(locField.getText());
                if (existing == null) {
                    dao.insert(m);
                } else {
                    dao.update(m);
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

    private void addRow(JPanel form, GridBagConstraints gc, int row, String label, java.awt.Component comp) {
        gc.gridx = 0; gc.gridy = row; gc.weightx = 0;
        JLabel l = new JLabel(label);
        l.setFont(UiTheme.FONT_BOLD);
        form.add(l, gc);
        gc.gridx = 1; gc.weightx = 1;
        form.add(comp, gc);
    }
}
