package smartparking.ui;

import smartparking.db.DBConnection;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.sql.*;

/**
 * SlotManagementPanel (Admin only) — add, enable, disable parking slots.
 */
public class SlotManagementPanel extends JPanel {

    private static final Color BG     = new Color(0xF4F6F9);
    private static final Color CARD   = Color.WHITE;
    private static final Color BORDER = new Color(0xD1D5DB);
    private static final Color TEXT   = new Color(0x111928);
    private static final Color MUTED  = new Color(0x6B7280);
    private static final Color PRIM   = new Color(0x1A56DB);
    private static final Color DANGER = new Color(0xDC2626);

    private final DashboardFrame dashboard;
    private JTable            table;
    private DefaultTableModel tableModel;
    private JTextField        slotNumField;
    private JComboBox<String> slotTypeCombo;
    private JComboBox<String> floorCombo;
    private JLabel            statusLabel;

    public SlotManagementPanel(DashboardFrame dashboard) {
        this.dashboard = dashboard;
        setLayout(new BorderLayout(12, 0));
        setBackground(BG);
        initComponents();
        loadSlots();
    }

    private void initComponents() {
        // ── Left: Add slot form ────────────────────────────────────────────────
        JPanel formCard = new JPanel(new GridBagLayout());
        formCard.setBackground(CARD);
        formCard.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER, 1, true),
            BorderFactory.createEmptyBorder(24, 24, 24, 24)
        ));
        formCard.setPreferredSize(new Dimension(260, 0));

        GridBagConstraints g = new GridBagConstraints();
        g.insets  = new Insets(6, 0, 6, 0);
        g.fill    = GridBagConstraints.HORIZONTAL;
        g.weightx = 1;

        int row = 0;

        JLabel heading = new JLabel("Add New Slot");
        heading.setFont(new Font("Segoe UI", Font.BOLD, 15));
        heading.setForeground(TEXT);
        g.gridy = row++; formCard.add(heading, g);
        g.gridy = row++; formCard.add(new JSeparator(), g);

        g.gridy = row++; formCard.add(formLabel("Slot Number *"), g);
        g.gridy = row++;
        slotNumField = formTextField("e.g. B01");
        formCard.add(slotNumField, g);

        g.gridy = row++; formCard.add(formLabel("Vehicle Type *"), g);
        g.gridy = row++;
        slotTypeCombo = new JComboBox<>(new String[]{"car","bike","truck"});
        slotTypeCombo.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        formCard.add(slotTypeCombo, g);

        g.gridy = row++; formCard.add(formLabel("Floor"), g);
        g.gridy = row++;
        floorCombo = new JComboBox<>(new String[]{"1","2","3","4"});
        floorCombo.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        formCard.add(floorCombo, g);

        g.gridy = row++;
        statusLabel = new JLabel(" ");
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        statusLabel.setForeground(MUTED);
        formCard.add(statusLabel, g);

        g.gridy = row++;
        JButton addBtn = primaryBtn("Add Slot");
        addBtn.addActionListener(e -> addSlot());
        formCard.add(addBtn, g);

        // filler
        g.gridy = row++;
        g.weighty = 1;
        formCard.add(new JLabel(), g);

        add(formCard, BorderLayout.WEST);

        // ── Right: Table ──────────────────────────────────────────────────────
        String[] cols = {"ID","Slot Number","Type","Status","Floor","Action"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return c == 5; }
        };
        table = new JTable(tableModel);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setRowHeight(32);
        table.setGridColor(new Color(0xE5E7EB));
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        table.getTableHeader().setBackground(new Color(0xF9FAFB));
        table.getTableHeader().setForeground(MUTED);

        // Button renderer for action column
        table.getColumnModel().getColumn(5).setCellRenderer(new ButtonRenderer());
        table.getColumnModel().getColumn(5).setCellEditor(new ButtonEditor(new JCheckBox(), this));
        table.getColumnModel().getColumn(5).setPreferredWidth(120);

        JPanel tableCard = new JPanel(new BorderLayout());
        tableCard.setBackground(CARD);
        tableCard.setBorder(BorderFactory.createLineBorder(BORDER, 1, true));

        JPanel tableHeader = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 10));
        tableHeader.setBackground(CARD);
        JLabel tbl = new JLabel("All Parking Slots");
        tbl.setFont(new Font("Segoe UI", Font.BOLD, 14));
        tbl.setForeground(TEXT);
        JButton refreshBtn = new JButton("Refresh");
        refreshBtn.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        refreshBtn.addActionListener(e -> loadSlots());
        tableHeader.add(tbl);
        tableHeader.add(refreshBtn);

        tableCard.add(tableHeader, BorderLayout.NORTH);
        tableCard.add(new JScrollPane(table), BorderLayout.CENTER);
        add(tableCard, BorderLayout.CENTER);
    }

    void loadSlots() {
        tableModel.setRowCount(0);
        String sql = "SELECT slot_id, slot_number, slot_type, status, floor FROM parking_slots ORDER BY slot_number";
        try (Connection conn = DBConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                tableModel.addRow(new Object[]{
                    rs.getInt("slot_id"),
                    rs.getString("slot_number"),
                    rs.getString("slot_type").toUpperCase(),
                    rs.getString("status"),
                    rs.getInt("floor"),
                    rs.getString("status").equals("available") ? "Disable" : "Enable"
                });
            }
        } catch (Exception e) {
            // Demo row
            tableModel.addRow(new Object[]{1,"A01","CAR","available",1,"Disable"});
            tableModel.addRow(new Object[]{2,"A02","BIKE","occupied",1,"Enable"});
        }
    }

    private void addSlot() {
        String num  = slotNumField.getText().trim().toUpperCase();
        String type = (String) slotTypeCombo.getSelectedItem();
        int floor   = Integer.parseInt((String) floorCombo.getSelectedItem());

        if (num.isEmpty()) { setStatus("Slot number is required.", false); return; }

        String sql = "INSERT INTO parking_slots (slot_number, slot_type, status, floor) VALUES(?,?,'available',?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, num);
            ps.setString(2, type);
            ps.setInt(3, floor);
            ps.executeUpdate();
            setStatus("Slot " + num + " added!", true);
            slotNumField.setText("");
            loadSlots();
            if (dashboard != null) dashboard.refreshStats();
        } catch (SQLIntegrityConstraintViolationException e) {
            setStatus("Slot number already exists.", false);
        } catch (Exception e) {
            setStatus("Error: " + e.getMessage(), false);
        }
    }

    void toggleSlotStatus(int rowIndex) {
        int slotId    = (int) tableModel.getValueAt(rowIndex, 0);
        String status = (String) tableModel.getValueAt(rowIndex, 3);
        if (status.equals("occupied")) {
            JOptionPane.showMessageDialog(this,"Cannot change status — slot is currently occupied.","Warning",JOptionPane.WARNING_MESSAGE);
            return;
        }
        String newStatus = status.equals("available") ? "reserved" : "available";
        String label     = status.equals("available") ? "Disable" : "Enable";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement("UPDATE parking_slots SET status=? WHERE slot_id=?")) {
            ps.setString(1, newStatus);
            ps.setInt(2, slotId);
            ps.executeUpdate();
            loadSlots();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,"Error: " + e.getMessage(),"Error",JOptionPane.ERROR_MESSAGE);
        }
    }

    private void setStatus(String msg, boolean success) {
        statusLabel.setText(msg);
        statusLabel.setForeground(success ? new Color(0x166534) : DANGER);
    }

    private JLabel formLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Segoe UI", Font.BOLD, 12));
        l.setForeground(TEXT);
        return l;
    }

    private JTextField formTextField(String hint) {
        JTextField f = new JTextField();
        f.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        f.setPreferredSize(new Dimension(200, 34));
        f.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER, 1, true),
            BorderFactory.createEmptyBorder(5, 8, 5, 8)
        ));
        return f;
    }

    private JButton primaryBtn(String text) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btn.setBackground(PRIM);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setPreferredSize(new Dimension(200, 38));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    // ── Table button renderer & editor ─────────────────────────────────────────
    static class ButtonRenderer extends JButton implements TableCellRenderer {
        ButtonRenderer() { setOpaque(true); setFont(new Font("Segoe UI", Font.PLAIN, 12)); }
        @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int r, int c) {
            String label = v == null ? "" : v.toString();
            setText(label);
            setBackground(label.equals("Disable") ? new Color(0xFEE2E2) : new Color(0xDCFCE7));
            setForeground(label.equals("Disable") ? new Color(0x991B1B) : new Color(0x166534));
            setBorder(BorderFactory.createLineBorder(label.equals("Disable") ? new Color(0xFCA5A5) : new Color(0x86EFAC), 1, true));
            return this;
        }
    }

    static class ButtonEditor extends DefaultCellEditor {
        private final SlotManagementPanel panel;
        private int row;
        ButtonEditor(JCheckBox cb, SlotManagementPanel panel) { super(cb); this.panel = panel; }
        @Override public Component getTableCellEditorComponent(JTable t, Object v, boolean sel, int r, int c) {
            row = r;
            JButton btn = new JButton(v == null ? "" : v.toString());
            btn.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            btn.addActionListener(e -> { fireEditingStopped(); panel.toggleSlotStatus(row); });
            return btn;
        }
        @Override public Object getCellEditorValue() { return ""; }
    }
}
