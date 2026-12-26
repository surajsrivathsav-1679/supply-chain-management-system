package supply.chain.management.ui;

import supply.chain.management.model.User;
import supply.chain.management.model.UserRole;
import supply.chain.management.util.SessionManager;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.ArrayList;
import java.util.List;

/**
 * Central application frame organizing supply chain modules inside a role-based JTabbedPane
 * (referenced in Report Chapters 6.4, 7.2, 7.3 & 9.4).
 */
public class SupplyChainSystem extends JFrame {

    private final List<RefreshablePanel> panels = new ArrayList<>();

    public SupplyChainSystem() {
        super("Supply Chain Management System");
        User user = SessionManager.getCurrentUser();
        UserRole role = user == null ? UserRole.ADMIN : user.getRole();

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1220, 760);
        setMinimumSize(new Dimension(980, 620));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiTheme.BG);

        // Top Navigation / Session Header Bar
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setBackground(UiTheme.PRIMARY_DARK);
        header.setBorder(BorderFactory.createEmptyBorder(12, 20, 12, 20));

        JLabel title = new JLabel("Supply Chain Management System");
        title.setFont(new Font("SansSerif", Font.BOLD, 19));
        title.setForeground(Color.WHITE);
        header.add(title, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        right.setOpaque(false);

        String displayUser = user == null ? "Guest" : user.getFullName();
        JLabel userBadge = new JLabel(displayUser + "  [" + role.getDisplayName().toUpperCase() + "]");
        userBadge.setFont(UiTheme.FONT_BOLD);
        userBadge.setForeground(new Color(219, 234, 254));
        right.add(userBadge);

        JButton refreshAllBtn = UiTheme.styledButton("Refresh All", UiTheme.ACCENT, Color.WHITE);
        refreshAllBtn.addActionListener(e -> refreshAllPanels());
        right.add(refreshAllBtn);

        JButton logoutBtn = UiTheme.styledButton("Logout", new Color(71, 85, 105), Color.WHITE);
        logoutBtn.addActionListener(e -> {
            if (UiTheme.confirm(this, "Sign out and return to role selection?")) {
                SessionManager.logout();
                new LoginSelection().setVisible(true);
                dispose();
            }
        });
        right.add(logoutBtn);
        header.add(right, BorderLayout.EAST);

        root.add(header, BorderLayout.NORTH);

        // Role-based JTabbedPane
        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(UiTheme.FONT_BOLD);
        tabs.setBackground(Color.WHITE);

        Runnable onChange = this::refreshAllPanels;

        DashboardPanel dashboardPanel = new DashboardPanel();
        addTab(tabs, "Dashboard", dashboardPanel);

        ProductPanel productPanel = new ProductPanel(onChange);
        addTab(tabs, "Inventory / Products", productPanel);

        if (role == UserRole.ADMIN || role == UserRole.MANAGER) {
            addTab(tabs, "Suppliers (SRM)", new SupplierPanel(onChange));
            addTab(tabs, "Manufacturers", new ManufacturerPanel(onChange));
            addTab(tabs, "Retailers", new RetailerPanel(onChange));
        }

        addTab(tabs, "Orders", new OrderPanel(onChange));
        addTab(tabs, "Shipments & Logistics", new ShipmentPanel(onChange));

        if (role != UserRole.RETAILER) {
            addTab(tabs, "Audit & History", new HistoryPanel());
        }

        if (role == UserRole.ADMIN) {
            addTab(tabs, "Users (RBAC)", new UserManagementPanel());
        }

        tabs.addChangeListener(e -> {
            if (tabs.getSelectedComponent() instanceof RefreshablePanel rp) {
                rp.refreshData();
            }
        });

        root.add(tabs, BorderLayout.CENTER);

        // Status footer
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 5));
        footer.setBackground(Color.WHITE);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, UiTheme.BORDER));
        JLabel footLbl = new JLabel("Role-Based Access Active  •  PreparedStatement SQL Injection Protection  •  " +
                "Transactional Order & Dispatch Engine  •  Database: supply_chain_db");
        footLbl.setFont(UiTheme.FONT_SMALL);
        footLbl.setForeground(UiTheme.TEXT_MUTED);
        footer.add(footLbl);
        root.add(footer, BorderLayout.SOUTH);

        setContentPane(root);
        refreshAllPanels();
    }

    private void addTab(JTabbedPane tabs, String title, JPanel panel) {
        tabs.addTab(title, panel);
        if (panel instanceof RefreshablePanel rp) {
            panels.add(rp);
        }
    }

    public void refreshAllPanels() {
        for (RefreshablePanel rp : panels) {
            rp.refreshData();
        }
    }
}
