package supply.chain.management.ui;

import supply.chain.management.config.DatabaseConfig;
import supply.chain.management.model.UserRole;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;

/**
 * Role selection landing screen (referenced in Report Chapter 6.4 & 9.1).
 */
public class LoginSelection extends JFrame {

    private JLabel dbStatusLabel;

    public LoginSelection() {
        super("Supply Chain Management System - Role Selection");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(860, 560);
        setMinimumSize(new Dimension(760, 500));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout(0, 0));
        root.setBackground(UiTheme.BG);

        // Top hero header
        JPanel header = new JPanel(new BorderLayout(8, 6));
        header.setBackground(UiTheme.PRIMARY_DARK);
        header.setBorder(BorderFactory.createEmptyBorder(26, 36, 26, 36));

        JLabel title = new JLabel("Supply Chain Management System");
        title.setFont(new Font("SansSerif", Font.BOLD, 28));
        title.setForeground(Color.WHITE);

        JLabel subtitle = new JLabel("Centralized Inventory, Partner Coordination, Orders & Logistics Platform");
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 14));
        subtitle.setForeground(new Color(191, 219, 254));

        JPanel titleStack = new JPanel(new GridLayout(2, 1, 0, 4));
        titleStack.setOpaque(false);
        titleStack.add(title);
        titleStack.add(subtitle);
        header.add(titleStack, BorderLayout.CENTER);

        JLabel deptTag = new JLabel("Java Swing + MySQL (JDBC)");
        deptTag.setFont(UiTheme.FONT_SMALL);
        deptTag.setForeground(new Color(147, 197, 253));
        deptTag.setHorizontalAlignment(SwingConstants.RIGHT);
        header.add(deptTag, BorderLayout.EAST);

        root.add(header, BorderLayout.NORTH);

        // Center role cards
        JPanel center = new JPanel(new BorderLayout(12, 16));
        center.setOpaque(false);
        center.setBorder(BorderFactory.createEmptyBorder(26, 36, 18, 36));

        JLabel prompt = new JLabel("Select your role to sign in");
        prompt.setFont(new Font("SansSerif", Font.BOLD, 17));
        prompt.setForeground(UiTheme.TEXT_PRIMARY);
        center.add(prompt, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridLayout(2, 2, 18, 18));
        grid.setOpaque(false);
        grid.add(buildRoleCard(UserRole.ADMIN, UiTheme.PRIMARY));
        grid.add(buildRoleCard(UserRole.MANAGER, UiTheme.ACCENT));
        grid.add(buildRoleCard(UserRole.SUPPLIER, new Color(124, 58, 237)));
        grid.add(buildRoleCard(UserRole.RETAILER, UiTheme.WARNING));
        center.add(grid, BorderLayout.CENTER);

        root.add(center, BorderLayout.CENTER);

        // Footer with DB connection status & config button
        JPanel footer = new JPanel(new BorderLayout(12, 0));
        footer.setBackground(Color.WHITE);
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UiTheme.BORDER),
                BorderFactory.createEmptyBorder(10, 36, 10, 36)
        ));

        dbStatusLabel = new JLabel();
        dbStatusLabel.setFont(UiTheme.FONT_SMALL);
        footer.add(dbStatusLabel, BorderLayout.WEST);

        JPanel rightBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightBtns.setOpaque(false);
        JButton dbConfigBtn = UiTheme.secondaryButton("Database Settings");
        dbConfigBtn.addActionListener(e -> openDbSettingsDialog());
        JButton recheckBtn = UiTheme.secondaryButton("Test DB Connection");
        recheckBtn.addActionListener(e -> refreshDbStatus());
        rightBtns.add(recheckBtn);
        rightBtns.add(dbConfigBtn);
        footer.add(rightBtns, BorderLayout.EAST);

        root.add(footer, BorderLayout.SOUTH);
        setContentPane(root);
        refreshDbStatus();
    }

    private JPanel buildRoleCard(UserRole role, Color accent) {
        JPanel card = new JPanel(new BorderLayout(8, 8));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 5, 0, 0, accent),
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(UiTheme.BORDER, 1),
                        BorderFactory.createEmptyBorder(18, 20, 18, 20)
                )
        ));

        JLabel name = new JLabel(role.getDisplayName() + " Login");
        name.setFont(new Font("SansSerif", Font.BOLD, 16));
        name.setForeground(UiTheme.TEXT_PRIMARY);

        JLabel desc = new JLabel("<html><body style='width:240px'>" + role.getDescription() + "</body></html>");
        desc.setFont(UiTheme.FONT_BODY);
        desc.setForeground(UiTheme.TEXT_MUTED);

        JButton enterBtn = UiTheme.styledButton("Continue as " + role.getDisplayName(), accent, Color.WHITE);
        enterBtn.addActionListener(e -> {
            new LoginPage(role).setVisible(true);
            dispose();
        });

        JPanel textWrap = new JPanel(new BorderLayout(4, 6));
        textWrap.setOpaque(false);
        textWrap.add(name, BorderLayout.NORTH);
        textWrap.add(desc, BorderLayout.CENTER);

        card.add(textWrap, BorderLayout.CENTER);
        card.add(enterBtn, BorderLayout.SOUTH);
        return card;
    }

    private void refreshDbStatus() {
        StringBuilder err = new StringBuilder();
        boolean ok = DatabaseConfig.testConnection(err);
        if (ok) {
            dbStatusLabel.setText("● MySQL Connected: " + DatabaseConfig.getDbUrl());
            dbStatusLabel.setForeground(UiTheme.SUCCESS);
        } else {
            dbStatusLabel.setText("● MySQL Disconnected — Check Database Settings (" +
                    DatabaseConfig.getDbUser() + "@localhost:3306)");
            dbStatusLabel.setForeground(UiTheme.DANGER);
            dbStatusLabel.setToolTipText(err.toString());
        }
    }

    private void openDbSettingsDialog() {
        JDialog dialog = new JDialog(this, "MySQL Database Settings", true);
        dialog.setSize(480, 260);
        dialog.setLocationRelativeTo(this);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(18, 22, 12, 22));
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(6, 6, 6, 6);
        gc.fill = GridBagConstraints.HORIZONTAL;

        JTextField urlField = UiTheme.textField(28);
        urlField.setText(DatabaseConfig.getDbUrl());
        JTextField userField = UiTheme.textField(20);
        userField.setText(DatabaseConfig.getDbUser());
        JPasswordField passField = new JPasswordField(20);
        passField.setFont(UiTheme.FONT_BODY);
        passField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER, 1),
                BorderFactory.createEmptyBorder(5, 8, 5, 8)
        ));

        gc.gridx = 0; gc.gridy = 0; gc.weightx = 0;
        form.add(new JLabel("JDBC URL:"), gc);
        gc.gridx = 1; gc.weightx = 1;
        form.add(urlField, gc);

        gc.gridx = 0; gc.gridy = 1; gc.weightx = 0;
        form.add(new JLabel("Username:"), gc);
        gc.gridx = 1; gc.weightx = 1;
        form.add(userField, gc);

        gc.gridx = 0; gc.gridy = 2; gc.weightx = 0;
        form.add(new JLabel("Password:"), gc);
        gc.gridx = 1; gc.weightx = 1;
        form.add(passField, gc);

        JLabel note = new JLabel("Note: Edit config/db.properties to persist credentials across restarts.");
        note.setFont(UiTheme.FONT_SMALL);
        note.setForeground(UiTheme.TEXT_MUTED);
        gc.gridx = 0; gc.gridy = 3; gc.gridwidth = 2;
        form.add(note, gc);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        buttons.setBackground(UiTheme.BG);
        JButton cancel = UiTheme.secondaryButton("Cancel");
        cancel.addActionListener(e -> dialog.dispose());
        JButton apply = UiTheme.primaryButton("Apply & Test");
        apply.addActionListener(e -> {
            DatabaseConfig.overrideCredentials(
                    urlField.getText().trim(),
                    userField.getText().trim(),
                    new String(passField.getPassword())
            );
            StringBuilder err = new StringBuilder();
            if (DatabaseConfig.testConnection(err)) {
                UiTheme.showInfo(dialog, "Successfully connected to MySQL!");
                refreshDbStatus();
                dialog.dispose();
            } else {
                UiTheme.showError(dialog, "Connection failed:\n" + err);
                refreshDbStatus();
            }
        });
        buttons.add(cancel);
        buttons.add(apply);

        dialog.setLayout(new BorderLayout());
        dialog.add(form, BorderLayout.CENTER);
        dialog.add(buttons, BorderLayout.SOUTH);
        dialog.setVisible(true);
    }
}
