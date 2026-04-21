package smartparking.ui;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.sql.*;
import smartparking.db.DBConnection;

/**
 * Login Screen — authenticates admin and operator users.
 */
public class LoginFrame extends JFrame {

    private static final Color BG          = new Color(0xF4F6F9);
    private static final Color CARD_BG     = Color.WHITE;
    private static final Color PRIMARY     = new Color(0x1A56DB);
    private static final Color PRIMARY_HOV = new Color(0x1246C0);
    private static final Color TEXT_MAIN   = new Color(0x111928);
    private static final Color TEXT_MUTED  = new Color(0x6B7280);
    private static final Color BORDER_COL  = new Color(0xD1D5DB);
    private static final Color ERROR_BG    = new Color(0xFEF2F2);
    private static final Color ERROR_TEXT  = new Color(0x991B1B);
    private static final Color SUCCESS_BG  = new Color(0xF0FDF4);
    private static final Color SUCCESS_TXT = new Color(0x166534);

    private static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD,  22);
    private static final Font FONT_SUB   = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font FONT_LABEL = new Font("Segoe UI", Font.BOLD,  13);
    private static final Font FONT_INPUT = new Font("Segoe UI", Font.PLAIN, 14);
    private static final Font FONT_BTN   = new Font("Segoe UI", Font.BOLD,  14);
    private static final Font FONT_SMALL = new Font("Segoe UI", Font.PLAIN, 12);

    private JTextField        usernameField;
    private JPasswordField    passwordField;
    private JCheckBox         showPasswordCheck;
    private JComboBox<String> roleCombo;
    private JLabel            statusLabel;
    private JButton           loginButton;

    public LoginFrame() {
        setTitle("Smart Parking System — Login");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(460, 570);
        setLocationRelativeTo(null);
        setResizable(false);
        initComponents();
        setVisible(true);
    }

    private void initComponents() {
        JPanel root = new JPanel(new GridBagLayout());
        root.setBackground(BG);
        root.setBorder(BorderFactory.createEmptyBorder(30, 30, 30, 30));
        setContentPane(root);

        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
            new RoundedBorder(12, BORDER_COL),
            BorderFactory.createEmptyBorder(36, 36, 36, 36)
        ));

        JLabel iconLabel = new JLabel(buildParkingIcon(), SwingConstants.CENTER);
        iconLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(iconLabel);
        card.add(Box.createVerticalStrut(16));

        JLabel titleLabel = new JLabel("Smart Parking", SwingConstants.CENTER);
        titleLabel.setFont(FONT_TITLE);
        titleLabel.setForeground(TEXT_MAIN);
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(titleLabel);

        JLabel subLabel = new JLabel("Sign in to your account to continue", SwingConstants.CENTER);
        subLabel.setFont(FONT_SUB);
        subLabel.setForeground(TEXT_MUTED);
        subLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(subLabel);

        card.add(Box.createVerticalStrut(28));

        card.add(makeLabel("Sign in as"));
        card.add(Box.createVerticalStrut(6));
        roleCombo = new JComboBox<>(new String[]{"Operator", "Admin"});
        styleCombo(roleCombo);
        card.add(roleCombo);
        card.add(Box.createVerticalStrut(16));

        card.add(makeLabel("Username"));
        card.add(Box.createVerticalStrut(6));
        usernameField = new JTextField();
        styleTextField(usernameField, "Enter your username");
        card.add(usernameField);
        card.add(Box.createVerticalStrut(16));

        card.add(makeLabel("Password"));
        card.add(Box.createVerticalStrut(6));
        passwordField = new JPasswordField();
        styleTextField(passwordField, "Enter your password");
        card.add(passwordField);
        card.add(Box.createVerticalStrut(8));

        showPasswordCheck = new JCheckBox("Show password");
        showPasswordCheck.setFont(FONT_SMALL);
        showPasswordCheck.setForeground(TEXT_MUTED);
        showPasswordCheck.setBackground(CARD_BG);
        showPasswordCheck.setFocusPainted(false);
        showPasswordCheck.addActionListener(e -> togglePasswordVisibility());
        card.add(showPasswordCheck);
        card.add(Box.createVerticalStrut(20));

        statusLabel = new JLabel(" ", SwingConstants.CENTER);
        statusLabel.setFont(FONT_SMALL);
        statusLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        statusLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        statusLabel.setOpaque(true);
        statusLabel.setBackground(CARD_BG);
        statusLabel.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
        card.add(statusLabel);
        card.add(Box.createVerticalStrut(12));

        loginButton = new JButton("Sign in") {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isRollover() ? PRIMARY_HOV : PRIMARY);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 8, 8));
                g2.setColor(Color.WHITE);
                g2.setFont(FONT_BTN);
                FontMetrics fm = g2.getFontMetrics();
                int x = (getWidth() - fm.stringWidth(getText())) / 2;
                int y = (getHeight() + fm.getAscent() - fm.getDescent()) / 2;
                g2.drawString(getText(), x, y);
                g2.dispose();
            }
        };
        loginButton.setPreferredSize(new Dimension(Integer.MAX_VALUE, 44));
        loginButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        loginButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        loginButton.setContentAreaFilled(false);
        loginButton.setBorderPainted(false);
        loginButton.setFocusPainted(false);
        loginButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        loginButton.addActionListener(e -> handleLogin());
        card.add(loginButton);
        card.add(Box.createVerticalStrut(16));

        JLabel footer = new JLabel("Contact your administrator if you have trouble signing in.", SwingConstants.CENTER);
        footer.setFont(FONT_SMALL);
        footer.setForeground(TEXT_MUTED);
        footer.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(footer);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weightx = 1; gbc.weighty = 1;
        root.add(card, gbc);
        getRootPane().setDefaultButton(loginButton);
    }

    private void handleLogin() {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword()).trim();
        String role     = (String) roleCombo.getSelectedItem();

        if (username.isEmpty() || password.isEmpty()) {
            showStatus("Please enter both username and password.", false);
            return;
        }
        loginButton.setEnabled(false);
        loginButton.setText("Signing in…");

        SwingWorker<Boolean, Void> worker = new SwingWorker<>() {
            @Override protected Boolean doInBackground() {
                return authenticateUser(username, password, role);
            }
            @Override protected void done() {
                try {
                    if (get()) {
                        showStatus("Login successful! Opening dashboard…", true);
                        new Timer(800, e -> {
                            dispose();
                            new DashboardFrame(username, role);
                        }) {{ setRepeats(false); start(); }};
                    } else {
                        showStatus("Invalid username or password.", false);
                        loginButton.setEnabled(true);
                        loginButton.setText("Sign in");
                    }
                } catch (Exception ex) {
                    showStatus("Connection error: " + ex.getMessage(), false);
                    loginButton.setEnabled(true);
                    loginButton.setText("Sign in");
                }
            }
        };
        worker.execute();
    }

    private boolean authenticateUser(String username, String password, String role) {
        String sql = "SELECT password_hash, role FROM users WHERE username = ? AND LOWER(role) = LOWER(?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, role);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                String storedHash = rs.getString("password_hash");
                // Replace with BCrypt.checkpw(password, storedHash) if using BCrypt
                return storedHash.equals(password);
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        // Demo fallback
        if (username.equals("admin")    && password.equals("admin123") && role.equals("Admin"))    return true;
        if (username.equals("operator") && password.equals("op123")    && role.equals("Operator")) return true;
        return false;
    }

    private void showStatus(String msg, boolean success) {
        statusLabel.setText(msg);
        statusLabel.setForeground(success ? SUCCESS_TXT : ERROR_TEXT);
        statusLabel.setBackground(success ? SUCCESS_BG  : ERROR_BG);
        statusLabel.setBorder(BorderFactory.createCompoundBorder(
            new RoundedBorder(6, success ? new Color(0xBBF7D0) : new Color(0xFECACA)),
            BorderFactory.createEmptyBorder(6, 12, 6, 12)
        ));
        statusLabel.revalidate(); statusLabel.repaint();
    }

    private void togglePasswordVisibility() {
        passwordField.setEchoChar(showPasswordCheck.isSelected() ? (char) 0 : '\u2022');
    }

    private JLabel makeLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(FONT_LABEL);
        lbl.setForeground(TEXT_MAIN);
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        return lbl;
    }

    private void styleTextField(JTextField field, String placeholder) {
        field.setFont(FONT_INPUT);
        field.setForeground(TEXT_MAIN);
        field.setBackground(Color.WHITE);
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setBorder(BorderFactory.createCompoundBorder(
            new RoundedBorder(8, BORDER_COL),
            BorderFactory.createEmptyBorder(8, 12, 8, 12)
        ));
        field.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) {
                field.setBorder(BorderFactory.createCompoundBorder(new RoundedBorder(8, PRIMARY), BorderFactory.createEmptyBorder(8, 12, 8, 12)));
            }
            @Override public void focusLost(FocusEvent e) {
                field.setBorder(BorderFactory.createCompoundBorder(new RoundedBorder(8, BORDER_COL), BorderFactory.createEmptyBorder(8, 12, 8, 12)));
            }
        });
    }

    private void styleCombo(JComboBox<String> combo) {
        combo.setFont(FONT_INPUT);
        combo.setBackground(Color.WHITE);
        combo.setForeground(TEXT_MAIN);
        combo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        combo.setAlignmentX(Component.LEFT_ALIGNMENT);
    }

    private ImageIcon buildParkingIcon() {
        int size = 52;
        java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(size, size, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(PRIMARY);
        g2.fill(new RoundRectangle2D.Float(0, 0, size, size, 14, 14));
        g2.setColor(Color.WHITE);
        g2.setFont(new Font("Segoe UI", Font.BOLD, 28));
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString("P", (size - fm.stringWidth("P")) / 2, (size + fm.getAscent() - fm.getDescent()) / 2);
        g2.dispose();
        return new ImageIcon(img);
    }

    static class RoundedBorder extends AbstractBorder {
        private final int radius; private final Color color;
        RoundedBorder(int radius, Color color) { this.radius = radius; this.color = color; }
        @Override public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.draw(new RoundRectangle2D.Float(x+0.5f, y+0.5f, w-1, h-1, radius, radius));
            g2.dispose();
        }
        @Override public Insets getBorderInsets(Component c) { return new Insets(radius/2,radius/2,radius/2,radius/2); }
        @Override public Insets getBorderInsets(Component c, Insets i) { i.left=i.right=i.top=i.bottom=radius/2; return i; }
    }

    public static void main(String[] args) {
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception ignored) {}
        SwingUtilities.invokeLater(LoginFrame::new);
    }
}
