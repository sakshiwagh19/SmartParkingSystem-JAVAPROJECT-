package smartparking.ui;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;

/**
 * DashboardFrame — main application shell with sidebar navigation.
 * Hosts: Slot Grid, Vehicle Entry, Vehicle Exit, Reports, Slot Management.
 */
public class DashboardFrame extends JFrame {

    private static final Color BG_SIDEBAR  = new Color(0x1E2A3A);
    private static final Color BG_MAIN     = new Color(0xF4F6F9);
    private static final Color ACCENT      = new Color(0x1A56DB);
    private static final Color TEXT_LIGHT  = new Color(0xF9FAFB);
    private static final Color TEXT_MUTED  = new Color(0x9CA3AF);
    private static final Color NAV_HOVER   = new Color(0x2D3E52);
    private static final Color NAV_ACTIVE  = new Color(0x1A56DB);
    private static final Color HEADER_BG   = Color.WHITE;
    private static final Color BORDER_COL  = new Color(0xE5E7EB);

    private static final Font FONT_LOGO    = new Font("Segoe UI", Font.BOLD,  16);
    private static final Font FONT_NAV     = new Font("Segoe UI", Font.PLAIN, 14);
    private static final Font FONT_HEADER  = new Font("Segoe UI", Font.BOLD,  20);
    private static final Font FONT_SUB     = new Font("Segoe UI", Font.PLAIN, 13);

    private final String loggedInUser;
    private final String role;

    private JPanel     contentArea;
    private JLabel     headerTitle;
    private JLabel     headerSub;
    private ButtonGroup navGroup = new ButtonGroup();
    private String     activeNav = "Slot Overview";

    // Summary stat labels
    private JLabel statAvail, statOccupied, statRevenue, statTotal;

    public DashboardFrame(String loggedInUser, String role) {
        this.loggedInUser = loggedInUser;
        this.role         = role;
        setTitle("Smart Parking System");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1100, 680);
        setLocationRelativeTo(null);
        setMinimumSize(new Dimension(900, 580));
        initComponents();
        setVisible(true);
    }

    private void initComponents() {
        setLayout(new BorderLayout());

        // ── Sidebar ─────────────────────────────────────────────────────────
        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(BG_SIDEBAR);
        sidebar.setPreferredSize(new Dimension(220, 0));
        sidebar.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));

        // Logo area
        JPanel logoPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 20, 22));
        logoPanel.setBackground(BG_SIDEBAR);
        logoPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));

        JLabel iconLbl = new JLabel(buildPIcon(36));
        JLabel logoLbl = new JLabel("SmartPark");
        logoLbl.setFont(FONT_LOGO);
        logoLbl.setForeground(TEXT_LIGHT);
        logoPanel.add(iconLbl);
        logoPanel.add(logoLbl);
        sidebar.add(logoPanel);

        // Divider
        sidebar.add(makeSidebarDivider());

        // Nav items
        String[][] navItems = {
            {"Slot Overview",    "P"},
            {"Vehicle Entry",    "→"},
            {"Vehicle Exit",     "←"},
            {"Reports",          "≡"},
            {"Slot Management",  "✦"},
        };
        // Hide Slot Management for non-admins
        for (String[] item : navItems) {
            if (item[0].equals("Slot Management") && !role.equals("Admin")) continue;
            sidebar.add(makeNavButton(item[0], item[1]));
        }

        sidebar.add(Box.createVerticalGlue());
        sidebar.add(makeSidebarDivider());

        // User info at bottom
        JPanel userPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 14));
        userPanel.setBackground(BG_SIDEBAR);
        userPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
        JLabel avatar = new JLabel(loggedInUser.substring(0, 1).toUpperCase());
        avatar.setFont(new Font("Segoe UI", Font.BOLD, 14));
        avatar.setForeground(TEXT_LIGHT);
        avatar.setOpaque(true);
        avatar.setBackground(ACCENT);
        avatar.setPreferredSize(new Dimension(32, 32));
        avatar.setHorizontalAlignment(SwingConstants.CENTER);
        userPanel.add(avatar);
        JPanel userInfo = new JPanel(new GridLayout(2, 1));
        userInfo.setBackground(BG_SIDEBAR);
        JLabel userName = new JLabel(loggedInUser);
        userName.setFont(new Font("Segoe UI", Font.BOLD, 12));
        userName.setForeground(TEXT_LIGHT);
        JLabel userRole = new JLabel(role);
        userRole.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        userRole.setForeground(TEXT_MUTED);
        userInfo.add(userName);
        userInfo.add(userRole);
        userPanel.add(userInfo);

        // Logout button
        JButton logoutBtn = new JButton("Logout");
        logoutBtn.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        logoutBtn.setForeground(TEXT_MUTED);
        logoutBtn.setBackground(BG_SIDEBAR);
        logoutBtn.setBorderPainted(false);
        logoutBtn.setFocusPainted(false);
        logoutBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        logoutBtn.addActionListener(e -> {
            int confirm = JOptionPane.showConfirmDialog(this,
                "Are you sure you want to logout?", "Confirm Logout",
                JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                dispose();
                SwingUtilities.invokeLater(LoginFrame::new);
            }
        });
        sidebar.add(userPanel);
        sidebar.add(makeNavButtonRaw(logoutBtn));

        add(sidebar, BorderLayout.WEST);

        // ── Main area ────────────────────────────────────────────────────────
        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBackground(BG_MAIN);

        // Header bar
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(HEADER_BG);
        header.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COL),
            BorderFactory.createEmptyBorder(16, 28, 16, 28)
        ));
        headerTitle = new JLabel("Slot Overview");
        headerTitle.setFont(FONT_HEADER);
        headerTitle.setForeground(new Color(0x111928));
        headerSub = new JLabel("Live view of all parking slots");
        headerSub.setFont(FONT_SUB);
        headerSub.setForeground(new Color(0x6B7280));
        JPanel headerText = new JPanel(new GridLayout(2, 1, 0, 2));
        headerText.setBackground(HEADER_BG);
        headerText.add(headerTitle);
        headerText.add(headerSub);
        header.add(headerText, BorderLayout.WEST);

        // Clock
        JLabel clockLabel = new JLabel();
        clockLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        clockLabel.setForeground(new Color(0x6B7280));
        header.add(clockLabel, BorderLayout.EAST);
        new Timer(1000, e -> clockLabel.setText(new java.text.SimpleDateFormat("EEE, dd MMM yyyy  HH:mm:ss").format(new java.util.Date()))).start();

        mainPanel.add(header, BorderLayout.NORTH);

        // Stats strip
        JPanel statsStrip = new JPanel(new GridLayout(1, 4, 12, 0));
        statsStrip.setBackground(BG_MAIN);
        statsStrip.setBorder(BorderFactory.createEmptyBorder(18, 24, 6, 24));
        statAvail    = makeStat("Available",  "—", new Color(0x16A34A));
        statOccupied = makeStat("Occupied",   "—", new Color(0xDC2626));
        statRevenue  = makeStat("Today's Revenue", "₹ —", new Color(0x1A56DB));
        statTotal    = makeStat("Total Slots", "—", new Color(0x6B7280));
        statsStrip.add(statAvail);
        statsStrip.add(statOccupied);
        statsStrip.add(statRevenue);
        statsStrip.add(statTotal);

        // Content card
        contentArea = new JPanel(new BorderLayout());
        contentArea.setBackground(BG_MAIN);
        contentArea.setBorder(BorderFactory.createEmptyBorder(10, 24, 24, 24));

        JPanel centerPanel = new JPanel(new BorderLayout());
        centerPanel.setBackground(BG_MAIN);
        centerPanel.add(statsStrip, BorderLayout.NORTH);
        centerPanel.add(contentArea, BorderLayout.CENTER);

        mainPanel.add(centerPanel, BorderLayout.CENTER);
        add(mainPanel, BorderLayout.CENTER);

        // Load default panel
        navigateTo("Slot Overview");
    }

    // ── Navigation ────────────────────────────────────────────────────────────
    void navigateTo(String name) {
        activeNav = name;
        headerTitle.setText(name);
        contentArea.removeAll();

        switch (name) {
            case "Slot Overview"    -> { headerSub.setText("Live view of all parking slots");       contentArea.add(new SlotGridPanel(this), BorderLayout.CENTER); }
            case "Vehicle Entry"    -> { headerSub.setText("Register a new vehicle entry");         contentArea.add(new VehicleEntryPanel(this), BorderLayout.CENTER); }
            case "Vehicle Exit"     -> { headerSub.setText("Process vehicle exit and collect fee"); contentArea.add(new VehicleExitPanel(this), BorderLayout.CENTER); }
            case "Reports"          -> { headerSub.setText("Session history and revenue reports");  contentArea.add(new ReportsPanel(), BorderLayout.CENTER); }
            case "Slot Management"  -> { headerSub.setText("Add or modify parking slots");          contentArea.add(new SlotManagementPanel(this), BorderLayout.CENTER); }
        }

        contentArea.revalidate();
        contentArea.repaint();
        refreshStats();
    }

    void refreshStats() {
        String sqlAvail    = "SELECT COUNT(*) FROM parking_slots WHERE status='available'";
        String sqlOccupied = "SELECT COUNT(*) FROM parking_slots WHERE status='occupied'";
        String sqlTotal    = "SELECT COUNT(*) FROM parking_slots";
        String sqlRevenue  = "SELECT IFNULL(SUM(fee_charged),0) FROM parking_sessions WHERE DATE(exit_time)=CURDATE() AND status='completed'";
        try (var conn = smartparking.db.DBConnection.getConnection();
             var st   = conn.createStatement()) {
            statAvail.setText(String.valueOf(st.executeQuery(sqlAvail).next()    ? st.executeQuery(sqlAvail).getInt(1)    : 0));
            statOccupied.setText(String.valueOf(st.executeQuery(sqlOccupied).getInt(1)));
            statTotal.setText(String.valueOf(st.executeQuery(sqlTotal).getInt(1)));
            var rs = st.executeQuery(sqlRevenue);
            if (rs.next()) statRevenue.setText("₹ " + String.format("%.0f", rs.getDouble(1)));
        } catch (Exception e) {
            // DB not connected — leave stats as placeholders
        }
    }

    // ── Helpers ────────────────────────────────────────────────────────────────
    private JComponent makeSidebarDivider() {
        JSeparator sep = new JSeparator();
        sep.setForeground(new Color(0x2D3E52));
        sep.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        return sep;
    }

    private JComponent makeNavButton(String name, String icon) {
        JButton btn = new JButton(icon + "  " + name) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (activeNav.equals(name)) g2.setColor(NAV_ACTIVE);
                else if (getModel().isRollover()) g2.setColor(NAV_HOVER);
                else g2.setColor(BG_SIDEBAR);
                g2.fillRoundRect(8, 2, getWidth()-16, getHeight()-4, 8, 8);
                super.paintComponent(g);
                g2.dispose();
            }
        };
        btn.setFont(FONT_NAV);
        btn.setForeground(activeNav.equals(name) ? TEXT_LIGHT : TEXT_MUTED);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        btn.setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 14));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.addActionListener(e -> { navigateTo(name); });
        return btn;
    }

    private JComponent makeNavButtonRaw(JButton btn) {
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        btn.setBorder(BorderFactory.createEmptyBorder(0, 20, 14, 14));
        return btn;
    }

    private JLabel makeStat(String label, String value, Color valueColor) {
        JPanel card = new JPanel(new GridLayout(2, 1, 0, 4));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER_COL, 1, true),
            BorderFactory.createEmptyBorder(12, 16, 12, 16)
        ));
        JLabel valLbl = new JLabel(value);
        valLbl.setFont(new Font("Segoe UI", Font.BOLD, 22));
        valLbl.setForeground(valueColor);
        JLabel lblLbl = new JLabel(label);
        lblLbl.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblLbl.setForeground(new Color(0x6B7280));
        card.add(valLbl);
        card.add(lblLbl);
        // Wrap in a JPanel so we can call setText on the value later
        // Return valLbl so dashboard can update it
        // We embed the card differently: return a composite
        JPanel wrapper = new JPanel(new BorderLayout()) {
            { setBackground(BG_MAIN); add(card); }
        };
        // We need the label reference — use a trick: return the JLabel but attach the card
        valLbl.putClientProperty("card", card);
        return valLbl;
    }

    private ImageIcon buildPIcon(int size) {
        java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(size, size, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(ACCENT);
        g2.fill(new RoundRectangle2D.Float(0, 0, size, size, 10, 10));
        g2.setColor(Color.WHITE);
        g2.setFont(new Font("Segoe UI", Font.BOLD, size / 2));
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString("P", (size - fm.stringWidth("P")) / 2, (size + fm.getAscent() - fm.getDescent()) / 2);
        g2.dispose();
        return new ImageIcon(img);
    }
}
