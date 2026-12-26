package supply.chain.management.ui;

import supply.chain.management.dao.DashboardDAO;
import supply.chain.management.dao.ProductDAO;
import supply.chain.management.model.DashboardMetrics;
import supply.chain.management.model.Product;
import supply.chain.management.model.User;
import supply.chain.management.model.UserRole;
import supply.chain.management.util.CsvExporter;
import supply.chain.management.util.SessionManager;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Executive KPI dashboard with live low-stock alerts and custom painted status charts.
 */
public class DashboardPanel extends JPanel implements RefreshablePanel {

    private final DashboardDAO dashboardDAO = new DashboardDAO();
    private final ProductDAO productDAO = new ProductDAO();

    private final JLabel totalProductsVal = new JLabel("0");
    private final JLabel inventoryValueVal = new JLabel("$0");
    private final JLabel lowStockVal = new JLabel("0");
    private final JLabel activeOrdersVal = new JLabel("0");
    private final JLabel inTransitVal = new JLabel("0");
    private final JLabel partnersVal = new JLabel("0");
    private final JLabel delayedAlertLabel = new JLabel(" ");

    private final BarChartPanel orderChart = new BarChartPanel("Orders by Status", UiTheme.PRIMARY);
    private final BarChartPanel shipmentChart = new BarChartPanel("Shipments by Status", UiTheme.ACCENT);

    private final DefaultTableModel alertModel = new DefaultTableModel(
            new String[]{"ID", "SKU", "Product", "Supplier", "Qty", "Reorder Level", "Status"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable alertTable = new JTable(alertModel);
    private DashboardMetrics lastMetrics = new DashboardMetrics();

    public DashboardPanel() {
        setLayout(new BorderLayout(14, 14));
        setBackground(UiTheme.BG);
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        // Top toolbar
        JPanel topBar = new JPanel(new BorderLayout(10, 0));
        topBar.setOpaque(false);
        JPanel leftTitles = new JPanel(new GridLayout(2, 1, 0, 2));
        leftTitles.setOpaque(false);
        leftTitles.add(UiTheme.sectionTitle("Operations Dashboard & Analytics"));
        delayedAlertLabel.setFont(UiTheme.FONT_SMALL);
        delayedAlertLabel.setForeground(UiTheme.DANGER);
        leftTitles.add(delayedAlertLabel);
        topBar.add(leftTitles, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton exportBtn = UiTheme.secondaryButton("Export KPI Summary CSV");
        exportBtn.addActionListener(e -> exportSummaryCsv());
        JButton refreshBtn = UiTheme.primaryButton("Refresh Dashboard");
        refreshBtn.addActionListener(e -> refreshData());
        actions.add(exportBtn);
        actions.add(refreshBtn);
        topBar.add(actions, BorderLayout.EAST);

        // KPI Grid
        JPanel kpiGrid = new JPanel(new GridLayout(2, 3, 12, 12));
        kpiGrid.setOpaque(false);
        kpiGrid.add(UiTheme.kpiCard("Active SKUs", totalProductsVal, "Tracked non-archived products", UiTheme.PRIMARY));
        kpiGrid.add(UiTheme.kpiCard("Inventory Value", inventoryValueVal, "Total stock valuation (USD)", UiTheme.SUCCESS));
        kpiGrid.add(UiTheme.kpiCard("Low Stock Alerts", lowStockVal, "Products at or below reorder level", UiTheme.WARNING));
        kpiGrid.add(UiTheme.kpiCard("Active Orders", activeOrdersVal, "Pending, approved or in transit", new Color(124, 58, 237)));
        kpiGrid.add(UiTheme.kpiCard("Shipments In Transit", inTransitVal, "Dispatched & active logistics", UiTheme.ACCENT));
        kpiGrid.add(UiTheme.kpiCard("Network Partners", partnersVal, "Suppliers + Manufacturers + Retailers", new Color(71, 85, 105)));

        JPanel northStack = new JPanel(new BorderLayout(0, 12));
        northStack.setOpaque(false);
        northStack.add(topBar, BorderLayout.NORTH);
        northStack.add(kpiGrid, BorderLayout.CENTER);
        add(northStack, BorderLayout.NORTH);

        // Middle: Painted Bar Charts
        JPanel chartsRow = new JPanel(new GridLayout(1, 2, 14, 0));
        chartsRow.setOpaque(false);
        chartsRow.add(orderChart);
        chartsRow.add(shipmentChart);
        chartsRow.setPreferredSize(new Dimension(0, 220));

        // Bottom: Low Stock Alerts Table
        JPanel alertsCard = UiTheme.card();
        JLabel alertHeader = UiTheme.sectionTitle("Low Stock & Replenishment Alerts");
        alertHeader.setHorizontalAlignment(SwingConstants.LEFT);
        alertsCard.add(alertHeader, BorderLayout.NORTH);
        UiTheme.styleTable(alertTable);
        alertsCard.add(UiTheme.wrapTable(alertTable), BorderLayout.CENTER);

        JPanel centerSplit = new JPanel(new BorderLayout(0, 14));
        centerSplit.setOpaque(false);
        centerSplit.add(chartsRow, BorderLayout.NORTH);
        centerSplit.add(alertsCard, BorderLayout.CENTER);
        add(centerSplit, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        try {
            lastMetrics = dashboardDAO.loadMetrics();
            totalProductsVal.setText(String.valueOf(lastMetrics.getTotalProducts()));
            inventoryValueVal.setText(UiTheme.CURRENCY.format(lastMetrics.getTotalInventoryValue()));
            lowStockVal.setText(String.valueOf(lastMetrics.getLowStockCount()));
            activeOrdersVal.setText(String.valueOf(lastMetrics.getActiveOrderCount()));
            inTransitVal.setText(String.valueOf(lastMetrics.getInTransitShipmentCount()));
            int totalPartners = lastMetrics.getSupplierCount()
                    + lastMetrics.getManufacturerCount()
                    + lastMetrics.getRetailerCount();
            partnersVal.setText(String.valueOf(totalPartners));

            if (lastMetrics.getDelayedShipmentCount() > 0) {
                delayedAlertLabel.setText("⚠ Alert: " + lastMetrics.getDelayedShipmentCount()
                        + " shipment(s) currently delayed — review Shipments tab.");
            } else if (lastMetrics.getLowStockCount() > 0) {
                delayedAlertLabel.setText("⚠ Notice: " + lastMetrics.getLowStockCount()
                        + " product(s) need replenishment.");
            } else {
                delayedAlertLabel.setText("✓ All supply chain metrics healthy.");
                delayedAlertLabel.setForeground(UiTheme.SUCCESS);
            }
            if (lastMetrics.getDelayedShipmentCount() > 0 || lastMetrics.getLowStockCount() > 0) {
                delayedAlertLabel.setForeground(lastMetrics.getDelayedShipmentCount() > 0 ? UiTheme.DANGER : UiTheme.WARNING);
            }

            orderChart.setData(lastMetrics.getOrdersByStatus());
            shipmentChart.setData(lastMetrics.getShipmentsByStatus());

            // Role-scoped low stock alerts
            User u = SessionManager.getCurrentUser();
            Integer supFilter = (u != null && u.getRole() == UserRole.SUPPLIER) ? u.getSupplierId() : null;
            List<Product> lowStock = productDAO.findLowStock(supFilter);
            alertModel.setRowCount(0);
            for (Product p : lowStock) {
                alertModel.addRow(new Object[]{
                        p.getProductId(), p.getSku(), p.getProductName(),
                        p.getSupplierName(), p.getQuantity(), p.getReorderLevel(), p.getStockStatus()
                });
            }
        } catch (Exception ex) {
            UiTheme.showError(this, "Failed to refresh dashboard: " + ex.getMessage());
        }
    }

    private void exportSummaryCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("scm_analytics_summary.csv"));
        chooser.setFileFilter(new FileNameExtensionFilter("CSV Files (*.csv)", "csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith(".csv")) {
            file = new File(file.getParentFile(), file.getName() + ".csv");
        }
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"Active Products", String.valueOf(lastMetrics.getTotalProducts())});
        rows.add(new String[]{"Total Units In Stock", String.valueOf(lastMetrics.getTotalUnitsInStock())});
        rows.add(new String[]{"Total Inventory Value (USD)", lastMetrics.getTotalInventoryValue().toPlainString()});
        rows.add(new String[]{"Low Stock Alerts", String.valueOf(lastMetrics.getLowStockCount())});
        rows.add(new String[]{"Suppliers", String.valueOf(lastMetrics.getSupplierCount())});
        rows.add(new String[]{"Manufacturers", String.valueOf(lastMetrics.getManufacturerCount())});
        rows.add(new String[]{"Retailers", String.valueOf(lastMetrics.getRetailerCount())});
        rows.add(new String[]{"Active Orders", String.valueOf(lastMetrics.getActiveOrderCount())});
        rows.add(new String[]{"Total Order Value (USD)", lastMetrics.getTotalOrderValue().toPlainString()});
        rows.add(new String[]{"Shipments In Transit", String.valueOf(lastMetrics.getInTransitShipmentCount())});
        rows.add(new String[]{"Delayed Shipments", String.valueOf(lastMetrics.getDelayedShipmentCount())});
        for (Map.Entry<String, Integer> e : lastMetrics.getOrdersByStatus().entrySet()) {
            rows.add(new String[]{"Orders - " + e.getKey(), String.valueOf(e.getValue())});
        }
        for (Map.Entry<String, Integer> e : lastMetrics.getShipmentsByStatus().entrySet()) {
            rows.add(new String[]{"Shipments - " + e.getKey(), String.valueOf(e.getValue())});
        }
        try {
            CsvExporter.exportRows(List.of("Metric", "Value"), rows, file);
            UiTheme.showInfo(this, "Analytics summary exported to:\n" + file.getAbsolutePath());
        } catch (IOException ex) {
            UiTheme.showError(this, "Export failed: " + ex.getMessage());
        }
    }

    /**
     * Lightweight painted bar chart panel using Java2D (zero external chart dependencies).
     */
    private static class BarChartPanel extends JPanel {
        private final String title;
        private final Color barColor;
        private Map<String, Integer> data = new LinkedHashMap<>();

        BarChartPanel(String title, Color barColor) {
            this.title = title;
            this.barColor = barColor;
            setBackground(Color.WHITE);
            setBorder(UiTheme.cardBorder());
        }

        void setData(Map<String, Integer> data) {
            this.data = data == null ? new LinkedHashMap<>() : new LinkedHashMap<>(data);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            g2.setFont(UiTheme.FONT_SUBTITLE);
            g2.setColor(UiTheme.TEXT_PRIMARY);
            g2.drawString(title, 18, 28);

            if (data.isEmpty()) {
                g2.setFont(UiTheme.FONT_BODY);
                g2.setColor(UiTheme.TEXT_MUTED);
                g2.drawString("No records yet", 18, 70);
                g2.dispose();
                return;
            }

            int maxVal = data.values().stream().mapToInt(Integer::intValue).max().orElse(1);
            if (maxVal <= 0) maxVal = 1;

            int top = 46;
            int left = 118;
            int rightPad = 52;
            int barAreaWidth = Math.max(80, getWidth() - left - rightPad);
            int rowHeight = Math.min(28, Math.max(18, (getHeight() - top - 16) / data.size()));

            FontMetrics fm = g2.getFontMetrics(UiTheme.FONT_SMALL);
            int i = 0;
            for (Map.Entry<String, Integer> entry : data.entrySet()) {
                int y = top + i * rowHeight;
                String label = entry.getKey();
                int count = entry.getValue();

                g2.setFont(UiTheme.FONT_SMALL);
                g2.setColor(UiTheme.TEXT_MUTED);
                g2.drawString(label, 18, y + rowHeight / 2 + fm.getAscent() / 2 - 2);

                int barW = (int) Math.round((count / (double) maxVal) * barAreaWidth);
                g2.setColor(new Color(226, 232, 240));
                g2.fillRoundRect(left, y + 4, barAreaWidth, rowHeight - 10, 6, 6);

                g2.setColor("DELAYED".equals(label) ? UiTheme.DANGER : barColor);
                g2.fillRoundRect(left, y + 4, Math.max(6, barW), rowHeight - 10, 6, 6);

                g2.setColor(UiTheme.TEXT_PRIMARY);
                g2.setFont(UiTheme.FONT_BOLD);
                g2.drawString(String.valueOf(count), left + barAreaWidth + 10,
                        y + rowHeight / 2 + fm.getAscent() / 2 - 2);
                i++;
            }
            g2.dispose();
        }
    }
}
