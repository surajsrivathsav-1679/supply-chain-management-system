package supply.chain.management.ui;

import supply.chain.management.dao.UserDAO;
import supply.chain.management.exception.DataAccessException;
import supply.chain.management.model.User;
import supply.chain.management.model.UserRole;
import supply.chain.management.util.SessionManager;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Optional;

/**
 * Role-specific credential authentication screen (Report Chapters 6.4, 9.2, 9.3).
 */
public class LoginPage extends JFrame {

    private final UserRole selectedRole;
    private final UserDAO userDAO = new UserDAO();
    private final JTextField usernameField = UiTheme.textField(22);
    private final JPasswordField passwordField = new JPasswordField(22);
    private final JLabel statusLabel = new JLabel(" ");

    public LoginPage(UserRole selectedRole) {
        super(selectedRole.getDisplayName() + " Login - Supply Chain Management System");
        this.selectedRole = selectedRole;

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(470, 400);
        setMinimumSize(new Dimension(420, 360));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiTheme.BG);

        JPanel header = new JPanel(new BorderLayout(4, 4));
        header.setBackground(UiTheme.PRIMARY_DARK);
        header.setBorder(BorderFactory.createEmptyBorder(20, 26, 20, 26));
        JLabel title = new JLabel(selectedRole.getDisplayName() + " Sign In");
        title.setFont(UiTheme.FONT_TITLE);
        title.setForeground(Color.WHITE);
        JLabel sub = new JLabel("Authenticate with your supply chain credentials");
        sub.setFont(UiTheme.FONT_SMALL);
        sub.setForeground(new Color(191, 219, 254));
        header.add(title, BorderLayout.NORTH);
        header.add(sub, BorderLayout.SOUTH);
        root.add(header, BorderLayout.NORTH);

        JPanel card = new JPanel(new GridBagLayout());
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createEmptyBorder(18, 28, 10, 28),
                BorderFactory.createEmptyBorder(4, 4, 4, 4)
        ));

        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(6, 4, 6, 4);
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.gridx = 0;
        gc.weightx = 1;

        JLabel userLbl = new JLabel("Username");
        userLbl.setFont(UiTheme.FONT_BOLD);
        gc.gridy = 0;
        card.add(userLbl, gc);

        gc.gridy = 1;
        card.add(usernameField, gc);

        JLabel passLbl = new JLabel("Password");
        passLbl.setFont(UiTheme.FONT_BOLD);
        gc.gridy = 2;
        card.add(passLbl, gc);

        passwordField.setFont(UiTheme.FONT_BODY);
        passwordField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER, 1),
                BorderFactory.createEmptyBorder(5, 8, 5, 8)
        ));
        gc.gridy = 3;
        card.add(passwordField, gc);

        statusLabel.setFont(UiTheme.FONT_SMALL);
        statusLabel.setForeground(UiTheme.DANGER);
        gc.gridy = 4;
        card.add(statusLabel, gc);

        String hint = switch (selectedRole) {
            case ADMIN -> "Demo account: admin / admin123";
            case MANAGER -> "Demo account: manager / manager123";
            case SUPPLIER -> "Demo account: supplier1 / supplier123";
            case RETAILER -> "Demo account: retailer1 / retailer123";
        };
        JLabel hintLabel = new JLabel(hint);
        hintLabel.setFont(new Font("SansSerif", Font.ITALIC, 11));
        hintLabel.setForeground(UiTheme.TEXT_MUTED);
        gc.gridy = 5;
        card.add(hintLabel, gc);

        root.add(card, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        footer.setBackground(UiTheme.BG);
        footer.setBorder(BorderFactory.createEmptyBorder(0, 20, 8, 20));

        JButton backBtn = UiTheme.secondaryButton("← Back");
        backBtn.addActionListener(e -> {
            new LoginSelection().setVisible(true);
            dispose();
        });

        JButton loginBtn = UiTheme.primaryButton("Sign In");
        loginBtn.addActionListener(e -> attemptLogin());
        getRootPane().setDefaultButton(loginBtn);

        footer.add(backBtn);
        footer.add(loginBtn);
        root.add(footer, BorderLayout.SOUTH);

        setContentPane(root);
    }

    private void attemptLogin() {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());

        if (username.isEmpty() || password.isEmpty()) {
            statusLabel.setText("Please enter both username and password.");
            return;
        }

        try {
            Optional<User> opt = userDAO.authenticate(username, password, selectedRole);
            if (opt.isPresent()) {
                SessionManager.login(opt.get());
                new SupplyChainSystem().setVisible(true);
                dispose();
            } else {
                statusLabel.setText("Invalid credentials or role mismatch for '" + username + "'.");
                passwordField.setText("");
            }
        } catch (DataAccessException ex) {
            statusLabel.setText("Database error. Check MySQL connection settings.");
            UiTheme.showError(this, ex.getMessage());
        }
    }
}
