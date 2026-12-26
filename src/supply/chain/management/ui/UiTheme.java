package supply.chain.management.ui;

import supply.chain.management.util.CsvExporter;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.Border;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.io.File;
import java.io.IOException;
import java.text.NumberFormat;
import java.util.Locale;

/**
 * Shared visual design tokens and Swing helper builders for a clean, modern desktop UI.
 */
public final class UiTheme {

    public static final Color PRIMARY = new Color(30, 64, 175);      // Indigo/Blue 800
    public static final Color PRIMARY_DARK = new Color(23, 37, 84);  // Navy 950
    public static final Color PRIMARY_LIGHT = new Color(219, 234, 254);
    public static final Color ACCENT = new Color(13, 148, 136);      // Teal 600
    public static final Color SUCCESS = new Color(22, 163, 74);      // Green 600
    public static final Color WARNING = new Color(217, 119, 6);      // Amber 600
    public static final Color DANGER = new Color(220, 38, 38);       // Red 600
    public static final Color BG = new Color(241, 245, 249);         // Slate 100
    public static final Color CARD_BG = Color.WHITE;
    public static final Color BORDER = new Color(203, 213, 225);     // Slate 300
    public static final Color TEXT_PRIMARY = new Color(15, 23, 42);  // Slate 900
    public static final Color TEXT_MUTED = new Color(100, 116, 139); // Slate 500
    public static final Color ROW_ALT = new Color(248, 250, 252);
    public static final Color ROW_LOW_STOCK = new Color(254, 243, 199);
    public static final Color ROW_OUT_OF_STOCK = new Color(254, 226, 226);

    public static final Font FONT_TITLE = new Font("SansSerif", Font.BOLD, 22);
    public static final Font FONT_SUBTITLE = new Font("SansSerif", Font.BOLD, 15);
    public static final Font FONT_BODY = new Font("SansSerif", Font.PLAIN, 13);
    public static final Font FONT_BOLD = new Font("SansSerif", Font.BOLD, 13);
    public static final Font FONT_SMALL = new Font("SansSerif", Font.PLAIN, 11);
    public static final Font FONT_KPI = new Font("SansSerif", Font.BOLD, 24);

    public static final NumberFormat CURRENCY = NumberFormat.getCurrencyInstance(Locale.US);

    private UiTheme() {
    }

    public static JButton primaryButton(String text) {
        return styledButton(text, PRIMARY, Color.WHITE);
    }

    public static JButton accentButton(String text) {
        return styledButton(text, ACCENT, Color.WHITE);
    }

    public static JButton dangerButton(String text) {
        return styledButton(text, DANGER, Color.WHITE);
    }

    public static JButton warningButton(String text) {
        return styledButton(text, WARNING, Color.WHITE);
    }

    public static JButton secondaryButton(String text) {
        JButton btn = styledButton(text, Color.WHITE, TEXT_PRIMARY);
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1, true),
                BorderFactory.createEmptyBorder(7, 14, 7, 14)
        ));
        return btn;
    }

    public static JButton styledButton(String text, Color bg, Color fg) {
        JButton btn = new JButton(text);
        btn.setFont(FONT_BOLD);
        btn.setBackground(bg);
        btn.setForeground(fg);
        btn.setFocusPainted(false);
        btn.setOpaque(true);
        btn.setContentAreaFilled(true);
        btn.setBorderPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(BorderFactory.createEmptyBorder(8, 15, 8, 15));
        return btn;
    }

    public static JTextField textField(int columns) {
        JTextField tf = new JTextField(columns);
        tf.setFont(FONT_BODY);
        tf.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1),
                BorderFactory.createEmptyBorder(5, 8, 5, 8)
        ));
        return tf;
    }

    public static JPanel card() {
        JPanel p = new JPanel(new BorderLayout(8, 8));
        p.setBackground(CARD_BG);
        p.setBorder(cardBorder());
        return p;
    }

    public static Border cardBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1),
                BorderFactory.createEmptyBorder(14, 16, 14, 16)
        );
    }

    public static JPanel kpiCard(String title, JLabel valueLabel, String subtitle, Color accentColor) {
        JPanel card = new JPanel(new BorderLayout(4, 4));
        card.setBackground(CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(4, 0, 0, 0, accentColor),
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(BORDER, 1),
                        BorderFactory.createEmptyBorder(12, 14, 12, 14)
                )
        ));
        JLabel t = new JLabel(title.toUpperCase());
        t.setFont(new Font("SansSerif", Font.BOLD, 11));
        t.setForeground(TEXT_MUTED);

        valueLabel.setFont(FONT_KPI);
        valueLabel.setForeground(TEXT_PRIMARY);

        JLabel sub = new JLabel(subtitle);
        sub.setFont(FONT_SMALL);
        sub.setForeground(TEXT_MUTED);

        card.add(t, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        card.add(sub, BorderLayout.SOUTH);
        return card;
    }

    public static void styleTable(JTable table) {
        table.setFont(FONT_BODY);
        table.setRowHeight(28);
        table.setGridColor(new Color(226, 232, 240));
        table.setShowVerticalLines(false);
        table.setSelectionBackground(PRIMARY_LIGHT);
        table.setSelectionForeground(TEXT_PRIMARY);
        table.setFillsViewportHeight(true);
        table.setAutoCreateRowSorter(true);

        JTableHeader header = table.getTableHeader();
        header.setFont(FONT_BOLD);
        header.setBackground(new Color(241, 245, 249));
        header.setForeground(TEXT_PRIMARY);
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 34));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 2, 0, BORDER));

        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object val, boolean selected,
                                                           boolean focused, int row, int col) {
                Component c = super.getTableCellRendererComponent(tbl, val, selected, focused, row, col);
                if (!selected) {
                    c.setBackground(row % 2 == 0 ? Color.WHITE : ROW_ALT);
                    c.setForeground(TEXT_PRIMARY);
                }
                if (c instanceof JLabel lbl) {
                    lbl.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                    String text = val == null ? "" : val.toString();
                    if (val instanceof Number) {
                        lbl.setHorizontalAlignment(SwingConstants.RIGHT);
                    } else {
                        lbl.setHorizontalAlignment(SwingConstants.LEFT);
                    }
                    // Subtle semantic status coloring
                    if (!selected && ("LOW_STOCK".equals(text) || "DELAYED".equals(text) || "PENDING".equals(text) || "PENDING_REVIEW".equals(text))) {
                        lbl.setForeground(WARNING);
                        lbl.setFont(FONT_BOLD);
                    } else if (!selected && ("OUT_OF_STOCK".equals(text) || "CANCELLED".equals(text) || "NON_COMPLIANT".equals(text))) {
                        lbl.setForeground(DANGER);
                        lbl.setFont(FONT_BOLD);
                    } else if (!selected && ("IN_STOCK".equals(text) || "DELIVERED".equals(text) || "COMPLIANT".equals(text) || "APPROVED".equals(text))) {
                        lbl.setForeground(SUCCESS);
                        lbl.setFont(FONT_BOLD);
                    } else if (!selected && ("IN_TRANSIT".equals(text) || "DISPATCHED".equals(text))) {
                        lbl.setForeground(PRIMARY);
                        lbl.setFont(FONT_BOLD);
                    } else {
                        lbl.setFont(FONT_BODY);
                    }
                }
                return c;
            }
        });
    }

    public static JScrollPane wrapTable(JTable table) {
        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(BorderFactory.createLineBorder(BORDER, 1));
        sp.getViewport().setBackground(Color.WHITE);
        return sp;
    }

    public static void exportTableWithDialog(Component parent, JTable table, String defaultFileName) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Export CSV Report");
        chooser.setSelectedFile(new File(defaultFileName));
        chooser.setFileFilter(new FileNameExtensionFilter("CSV Files (*.csv)", "csv"));
        if (chooser.showSaveDialog(parent) == JFileChooser.APPROVE_OPTION) {
            File file = chooser.getSelectedFile();
            if (!file.getName().toLowerCase().endsWith(".csv")) {
                file = new File(file.getParentFile(), file.getName() + ".csv");
            }
            try {
                CsvExporter.exportTableModel(table.getModel(), file);
                showInfo(parent, "Exported successfully to:\n" + file.getAbsolutePath());
            } catch (IOException ex) {
                showError(parent, "Failed to export CSV: " + ex.getMessage());
            }
        }
    }

    public static void printTable(Component parent, JTable table, String title) {
        try {
            boolean done = table.print(JTable.PrintMode.FIT_WIDTH,
                    new java.text.MessageFormat(title),
                    new java.text.MessageFormat("Page - {0}"));
            if (!done) {
                showInfo(parent, "Print job cancelled.");
            }
        } catch (java.awt.print.PrinterException ex) {
            showError(parent, "Unable to print: " + ex.getMessage());
        }
    }

    public static void showError(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    public static void showInfo(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Information", JOptionPane.INFORMATION_MESSAGE);
    }

    public static boolean confirm(Component parent, String message) {
        return JOptionPane.showConfirmDialog(parent, message, "Confirm Action",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
    }

    public static JLabel sectionTitle(String text) {
        JLabel l = new JLabel(text);
        l.setFont(FONT_SUBTITLE);
        l.setForeground(TEXT_PRIMARY);
        return l;
    }

    public static void pad(JComponent c, int top, int left, int bottom, int right) {
        c.setBorder(BorderFactory.createEmptyBorder(top, left, bottom, right));
    }
}
