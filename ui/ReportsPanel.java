package smartparking.ui;

import smartparking.db.DBConnection;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.sql.*;
import java.text.SimpleDateFormat;

/**
 * ReportsPanel — searchable session history table with summary stats.
 */
public class ReportsPanel extends JPanel {

    private static final Color BG     = new Color(0xF4F6F9);
    private static final Color CARD   = Color.WHITE;
    private static final Color BORDER = new Color(0xD1D5DB);
    private static final Color TEXT   = new Color(0x111928);
    private static final Color MUTED  = new Color(0x6B7280);
    private static final Color PRIM   = new Color(0x1A56DB);

    private JTable         table;
    private DefaultTableModel tableModel;
    private JTextField     searchField;
    private JComboBox<String> filterStatus;
    private JLabel         totalRevLabel, totalSessionsLabel;

    public ReportsPanel() {
        setLayout(new BorderLayout(0, 12));
        setBackground(BG);
        initComponents();
        loadData("", "all");
    }

    private void initComponents() {
        // ── Summary bar ───────────────────────────────────────────────────────
        JPanel summary = new JPanel(new GridLayout(1, 2, 12, 0));
        summary.setBackground(BG);
        summary.setBorder(BorderFactory.createEmptyBorder(0, 0, 4, 0));
        totalSessionsLabel = summaryCard("Total Sessions Today", "—");
        totalRevLabel      = summaryCard("Total Revenue Today",  "₹ —");
        summary.add(totalSessionsLabel.getParent());
        summary.add(totalRevLabel.getParent());
        add(summary, BorderLayout.NORTH);

        // ── Toolbar ────────────────────────────────────────────────────────────
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        toolbar.setBackground(CARD);
        toolbar.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER, 1, true),
            BorderFactory.createEmptyBorder(4, 8, 4, 8)
        ));
        searchField = new JTextField(18);
        searchField.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        searchField.setPreferredSize(new Dimension(200, 32));

        JButton searchBtn = new JButton("Search");
        searchBtn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        searchBtn.setBackground(PRIM);
        searchBtn.setForeground(Color.WHITE);
        searchBtn.setFocusPainted(false);
        searchBtn.setBorderPainted(false);
        searchBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        searchBtn.addActionListener(e -> loadData(searchField.getText().trim(), (String) filterStatus.getSelectedItem()));

        filterStatus = new JComboBox<>(new String[]{"all", "active", "completed"});
        filterStatus.setFont(new Font("Segoe UI", Font.PLAIN, 13));

        JButton exportBtn = new JButton("Export CSV");
        exportBtn.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        exportBtn.addActionListener(e -> exportCSV());

        toolbar.add(new JLabel("Search plate/slot:"));
        toolbar.add(searchField);
        toolbar.add(filterStatus);
        toolbar.add(searchBtn);
        toolbar.add(Box.createHorizontalStrut(10));
        toolbar.add(exportBtn);

        // ── Table ──────────────────────────────────────────────────────────────
        String[] cols = {"Session ID", "Plate", "Slot", "Vehicle Type", "Entry Time", "Exit Time", "Duration", "Fee (₹)", "Status"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(tableModel);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setRowHeight(32);
        table.setShowHorizontalLines(true);
        table.setGridColor(new Color(0xE5E7EB));
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        table.getTableHeader().setBackground(new Color(0xF9FAFB));
        table.getTableHeader().setForeground(MUTED);
        table.setSelectionBackground(new Color(0xEFF6FF));
        table.setAutoCreateRowSorter(true);

        // Color-code status column
        table.getColumnModel().getColumn(8).setCellRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int r, int c) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(t, v, sel, foc, r, c);
                String status = v == null ? "" : v.toString();
                if (status.equalsIgnoreCase("active"))    { lbl.setForeground(new Color(0x166534)); }
                else if (status.equalsIgnoreCase("completed")) { lbl.setForeground(MUTED); }
                else { lbl.setForeground(TEXT); }
                return lbl;
            }
        });

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER));

        JPanel tableCard = new JPanel(new BorderLayout());
        tableCard.setBackground(CARD);
        tableCard.setBorder(BorderFactory.createLineBorder(BORDER, 1, true));
        tableCard.add(toolbar, BorderLayout.NORTH);
        tableCard.add(scroll, BorderLayout.CENTER);
        add(tableCard, BorderLayout.CENTER);
    }

    void loadData(String search, String statusFilter) {
        tableModel.setRowCount(0);
        StringBuilder sql = new StringBuilder(
            "SELECT s.session_id, v.plate_number, p.slot_number, v.vehicle_type, " +
            "s.entry_time, s.exit_time, s.fee_charged, s.status " +
            "FROM parking_sessions s " +
            "JOIN vehicles v ON s.vehicle_id=v.vehicle_id " +
            "JOIN parking_slots p ON s.slot_id=p.slot_id WHERE 1=1");
        if (!search.isEmpty())                    sql.append(" AND v.plate_number LIKE ?");
        if (!statusFilter.equals("all"))          sql.append(" AND s.status=?");
        sql.append(" ORDER BY s.session_id DESC LIMIT 200");

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            int idx = 1;
            if (!search.isEmpty())           ps.setString(idx++, "%" + search + "%");
            if (!statusFilter.equals("all")) ps.setString(idx, statusFilter);

            ResultSet rs = ps.executeQuery();
            SimpleDateFormat sdf = new SimpleDateFormat("dd MMM HH:mm");
            int sessions = 0; double totalRev = 0;

            while (rs.next()) {
                Timestamp entry = rs.getTimestamp("entry_time");
                Timestamp exit  = rs.getTimestamp("exit_time");
                String duration = "—";
                if (entry != null && exit != null) {
                    long mins = (exit.getTime() - entry.getTime()) / 60000;
                    duration = (mins / 60) + "h " + (mins % 60) + "m";
                }
                double fee = rs.getDouble("fee_charged");
                String status = rs.getString("status");
                tableModel.addRow(new Object[]{
                    rs.getInt("session_id"),
                    rs.getString("plate_number"),
                    rs.getString("slot_number"),
                    rs.getString("vehicle_type").toUpperCase(),
                    entry == null ? "—" : sdf.format(entry),
                    exit  == null ? "—" : sdf.format(exit),
                    duration,
                    fee > 0 ? String.format("%.2f", fee) : "—",
                    status
                });
                if ("completed".equals(status)) { sessions++; totalRev += fee; }
            }

            totalSessionsLabel.setText(String.valueOf(sessions));
            totalRevLabel.setText("₹ " + String.format("%.2f", totalRev));

        } catch (Exception e) {
            // Insert demo row if DB not connected
            tableModel.addRow(new Object[]{"—","MH12AB1234","A01","CAR","01 Jan 09:00","01 Jan 11:30","2h 30m","90.00","completed"});
            totalSessionsLabel.setText("1 (demo)");
            totalRevLabel.setText("₹ 90.00");
        }
    }

    private void exportCSV() {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new java.io.File("parking_report.csv"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try (java.io.PrintWriter pw = new java.io.PrintWriter(fc.getSelectedFile())) {
            for (int c = 0; c < tableModel.getColumnCount(); c++) {
                pw.print(tableModel.getColumnName(c));
                if (c < tableModel.getColumnCount() - 1) pw.print(",");
            }
            pw.println();
            for (int r = 0; r < tableModel.getRowCount(); r++) {
                for (int c = 0; c < tableModel.getColumnCount(); c++) {
                    Object v = tableModel.getValueAt(r, c);
                    pw.print(v == null ? "" : "\"" + v + "\"");
                    if (c < tableModel.getColumnCount() - 1) pw.print(",");
                }
                pw.println();
            }
            JOptionPane.showMessageDialog(this, "Exported successfully!", "Export", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Export failed: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private JLabel summaryCard(String title, String value) {
        JPanel card = new JPanel(new GridLayout(2, 1, 0, 4));
        card.setBackground(CARD);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER, 1, true),
            BorderFactory.createEmptyBorder(12, 18, 12, 18)
        ));
        JLabel valLbl = new JLabel(value);
        valLbl.setFont(new Font("Segoe UI", Font.BOLD, 22));
        valLbl.setForeground(PRIM);
        JLabel lblLbl = new JLabel(title);
        lblLbl.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblLbl.setForeground(MUTED);
        card.add(valLbl);
        card.add(lblLbl);
        return valLbl;
    }
}
