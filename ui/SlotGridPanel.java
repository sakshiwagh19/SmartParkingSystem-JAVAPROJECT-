package smartparking.ui;

import smartparking.db.DBConnection;
import smartparking.model.ParkingSlot;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * SlotGridPanel — displays all parking slots as a colour-coded grid.
 *  Green  = Available
 *  Red    = Occupied
 *  Amber  = Reserved
 */
public class SlotGridPanel extends JPanel {

    private static final Color AVAIL_BG    = new Color(0xDCFCE7);
    private static final Color AVAIL_BORD  = new Color(0x16A34A);
    private static final Color AVAIL_TEXT  = new Color(0x166534);
    private static final Color OCC_BG      = new Color(0xFEE2E2);
    private static final Color OCC_BORD    = new Color(0xDC2626);
    private static final Color OCC_TEXT    = new Color(0x991B1B);
    private static final Color RES_BG      = new Color(0xFEF3C7);
    private static final Color RES_BORD    = new Color(0xD97706);
    private static final Color RES_TEXT    = new Color(0x92400E);
    private static final Color PANEL_BG    = new Color(0xF4F6F9);

    private final DashboardFrame dashboard;
    private JPanel gridPanel;
    private JComboBox<String> filterCombo;
    private JLabel legendAvail, legendOcc, legendRes;

    public SlotGridPanel(DashboardFrame dashboard) {
        this.dashboard = dashboard;
        setLayout(new BorderLayout(0, 12));
        setBackground(PANEL_BG);
        initComponents();
        loadSlots("All");
    }

    private void initComponents() {
        // ── Toolbar ──────────────────────────────────────────────────────────
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        toolbar.setBackground(PANEL_BG);
        toolbar.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));

        toolbar.add(new JLabel("Filter: ") {{ setFont(new Font("Segoe UI", Font.PLAIN, 13)); }});
        filterCombo = new JComboBox<>(new String[]{"All", "Available", "Occupied", "Reserved"});
        filterCombo.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        filterCombo.addActionListener(e -> loadSlots((String) filterCombo.getSelectedItem()));
        toolbar.add(filterCombo);

        JButton refresh = new JButton("Refresh");
        refresh.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        refresh.addActionListener(e -> loadSlots((String) filterCombo.getSelectedItem()));
        toolbar.add(refresh);

        // Legend
        toolbar.add(Box.createHorizontalStrut(20));
        toolbar.add(makeLegend(AVAIL_BG, AVAIL_BORD, "Available"));
        toolbar.add(Box.createHorizontalStrut(8));
        toolbar.add(makeLegend(OCC_BG,   OCC_BORD,   "Occupied"));
        toolbar.add(Box.createHorizontalStrut(8));
        toolbar.add(makeLegend(RES_BG,   RES_BORD,   "Reserved"));

        add(toolbar, BorderLayout.NORTH);

        // ── Grid (scrollable) ─────────────────────────────────────────────────
        gridPanel = new JPanel(new WrapLayout(FlowLayout.LEFT, 10, 10));
        gridPanel.setBackground(PANEL_BG);
        JScrollPane scroll = new JScrollPane(gridPanel);
        scroll.setBackground(PANEL_BG);
        scroll.getViewport().setBackground(PANEL_BG);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(0xE5E7EB)));
        add(scroll, BorderLayout.CENTER);
    }

    void loadSlots(String filter) {
        gridPanel.removeAll();
        List<ParkingSlot> slots = fetchSlots(filter);
        for (ParkingSlot slot : slots) {
            gridPanel.add(makeSlotCard(slot));
        }
        if (slots.isEmpty()) {
            JLabel empty = new JLabel("No slots found.");
            empty.setFont(new Font("Segoe UI", Font.PLAIN, 14));
            empty.setForeground(new Color(0x6B7280));
            gridPanel.add(empty);
        }
        gridPanel.revalidate();
        gridPanel.repaint();
    }

    private JPanel makeSlotCard(ParkingSlot slot) {
        Color bg, border, fg;
        switch (slot.getStatus()) {
            case OCCUPIED  -> { bg = OCC_BG;   border = OCC_BORD;  fg = OCC_TEXT;  }
            case RESERVED  -> { bg = RES_BG;   border = RES_BORD;  fg = RES_TEXT;  }
            default        -> { bg = AVAIL_BG; border = AVAIL_BORD; fg = AVAIL_TEXT; }
        }

        JPanel card = new JPanel(new GridLayout(3, 1, 0, 2)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(bg);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 10, 10));
                g2.setColor(border);
                g2.setStroke(new BasicStroke(1.5f));
                g2.draw(new RoundRectangle2D.Float(1, 1, getWidth()-2, getHeight()-2, 10, 10));
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setPreferredSize(new Dimension(100, 80));
        card.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JLabel numLbl  = new JLabel(slot.getSlotNumber(), SwingConstants.CENTER);
        numLbl.setFont(new Font("Segoe UI", Font.BOLD, 16));
        numLbl.setForeground(fg);

        JLabel typeLbl = new JLabel(slot.getSlotType().name(), SwingConstants.CENTER);
        typeLbl.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        typeLbl.setForeground(fg);

        JLabel statusLbl = new JLabel(slot.getStatus().name(), SwingConstants.CENTER);
        statusLbl.setFont(new Font("Segoe UI", Font.BOLD, 10));
        statusLbl.setForeground(fg);

        card.add(numLbl);
        card.add(typeLbl);
        card.add(statusLbl);

        // Click to go to entry or exit
        card.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                if (slot.getStatus() == ParkingSlot.Status.AVAILABLE) {
                    int r = JOptionPane.showConfirmDialog(SlotGridPanel.this,
                        "Assign slot " + slot.getSlotNumber() + " via Vehicle Entry?",
                        "Assign Slot", JOptionPane.YES_NO_OPTION);
                    if (r == JOptionPane.YES_OPTION && dashboard != null) dashboard.navigateTo("Vehicle Entry");
                } else if (slot.getStatus() == ParkingSlot.Status.OCCUPIED) {
                    if (dashboard != null) dashboard.navigateTo("Vehicle Exit");
                }
            }
        });
        return card;
    }

    private List<ParkingSlot> fetchSlots(String filter) {
        List<ParkingSlot> list = new ArrayList<>();
        String sql = "SELECT * FROM parking_slots" +
            (filter.equals("All") ? "" : " WHERE status = ?") +
            " ORDER BY slot_number";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (!filter.equals("All")) ps.setString(1, filter.toLowerCase());
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                ParkingSlot s = new ParkingSlot();
                s.setSlotId(rs.getInt("slot_id"));
                s.setSlotNumber(rs.getString("slot_number"));
                s.setSlotType(ParkingSlot.Type.valueOf(rs.getString("slot_type").toUpperCase()));
                s.setStatus(ParkingSlot.Status.valueOf(rs.getString("status").toUpperCase()));
                s.setFloor(rs.getInt("floor"));
                list.add(s);
            }
        } catch (Exception e) {
            // Demo data if DB not connected
            list.addAll(getDemoSlots());
        }
        return list;
    }

    private List<ParkingSlot> getDemoSlots() {
        List<ParkingSlot> demo = new ArrayList<>();
        String[] statuses = {"AVAILABLE","AVAILABLE","OCCUPIED","AVAILABLE","RESERVED","OCCUPIED","AVAILABLE","AVAILABLE","OCCUPIED","AVAILABLE","AVAILABLE","OCCUPIED"};
        String[] types    = {"CAR","CAR","CAR","BIKE","CAR","TRUCK","CAR","BIKE","CAR","CAR","TRUCK","CAR"};
        for (int i = 0; i < statuses.length; i++) {
            ParkingSlot s = new ParkingSlot();
            s.setSlotNumber("A" + String.format("%02d", i+1));
            s.setSlotType(ParkingSlot.Type.valueOf(types[i]));
            s.setStatus(ParkingSlot.Status.valueOf(statuses[i]));
            s.setFloor(1);
            demo.add(s);
        }
        return demo;
    }

    private JPanel makeLegend(Color bg, Color border, String label) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        p.setBackground(PANEL_BG);
        JPanel dot = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(bg); g2.fillOval(0,0,12,12);
                g2.setColor(border); g2.drawOval(0,0,11,11);
                g2.dispose();
            }
        };
        dot.setPreferredSize(new Dimension(12, 12));
        dot.setOpaque(false);
        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lbl.setForeground(new Color(0x374151));
        p.add(dot); p.add(lbl);
        return p;
    }

    /** Simple wrapping layout for the grid */
    static class WrapLayout extends FlowLayout {
        WrapLayout(int align, int hgap, int vgap) { super(align, hgap, vgap); }
        @Override public Dimension preferredLayoutSize(Container target) {
            return layoutSize(target, true);
        }
        @Override public Dimension minimumLayoutSize(Container target) {
            return layoutSize(target, false);
        }
        private Dimension layoutSize(Container target, boolean preferred) {
            synchronized (target.getTreeLock()) {
                int targetWidth = target.getSize().width;
                if (targetWidth == 0) targetWidth = Integer.MAX_VALUE;
                int hgap = getHgap(), vgap = getVgap();
                Insets insets = target.getInsets();
                int maxWidth = targetWidth - (insets.left + insets.right + hgap * 2);
                Dimension dim = new Dimension(0, 0);
                int rowWidth = 0, rowHeight = 0;
                for (Component m : target.getComponents()) {
                    if (m.isVisible()) {
                        Dimension d = preferred ? m.getPreferredSize() : m.getMinimumSize();
                        if (rowWidth + d.width > maxWidth) {
                            dim.width  = Math.max(dim.width, rowWidth);
                            dim.height += rowHeight + vgap;
                            rowWidth = 0; rowHeight = 0;
                        }
                        rowWidth  += d.width + hgap;
                        rowHeight  = Math.max(rowHeight, d.height);
                    }
                }
                dim.width  = Math.max(dim.width, rowWidth);
                dim.height += rowHeight + insets.top + insets.bottom + vgap * 2;
                return dim;
            }
        }
    }
}
