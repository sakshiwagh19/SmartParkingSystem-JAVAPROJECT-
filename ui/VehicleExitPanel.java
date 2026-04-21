package smartparking.ui;

import smartparking.db.DBConnection;
import smartparking.model.Vehicle;
import smartparking.util.FeeCalculator;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * VehicleExitPanel — look up an active session by plate, calculate fee, process exit.
 */
public class VehicleExitPanel extends JPanel {

    private static final Color BG      = new Color(0xF4F6F9);
    private static final Color CARD_BG = Color.WHITE;
    private static final Color PRIMARY = new Color(0x1A56DB);
    private static final Color DANGER  = new Color(0xDC2626);
    private static final Color BORDER  = new Color(0xD1D5DB);
    private static final Color TEXT    = new Color(0x111928);
    private static final Color MUTED   = new Color(0x6B7280);
    private static final Color SUCCESS = new Color(0x166534);
    private static final Color SUC_BG  = new Color(0xF0FDF4);

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");

    private final DashboardFrame dashboard;

    // Search area
    private JTextField searchField;
    private JButton    searchBtn;

    // Session details card
    private JPanel     detailCard;
    private JLabel     lblPlate, lblSlot, lblEntry, lblDuration, lblFee, lblType;
    private JButton    exitBtn;
    private JLabel     statusLabel;

    // Currently found session
    private int    currentSessionId   = -1;
    private int    currentSlotId      = -1;
    private double currentFee         = 0;
    private String currentPlate       = "";

    public VehicleExitPanel(DashboardFrame dashboard) {
        this.dashboard = dashboard;
        setLayout(new BorderLayout(0, 16));
        setBackground(BG);
        initComponents();
    }

    private void initComponents() {
        // ── Search bar ────────────────────────────────────────────────────────
        JPanel searchCard = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 12));
        searchCard.setBackground(CARD_BG);
        searchCard.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER, 1, true),
            BorderFactory.createEmptyBorder(4, 12, 4, 12)
        ));
        JLabel searchLbl = new JLabel("Search by plate:");
        searchLbl.setFont(new Font("Segoe UI", Font.BOLD, 13));
        searchLbl.setForeground(TEXT);
        searchField = new JTextField(16);
        searchField.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        searchField.setPreferredSize(new Dimension(200, 36));

        searchBtn = new JButton("Find Vehicle");
        searchBtn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        searchBtn.setBackground(PRIMARY);
        searchBtn.setForeground(Color.WHITE);
        searchBtn.setFocusPainted(false);
        searchBtn.setBorderPainted(false);
        searchBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        searchBtn.setPreferredSize(new Dimension(130, 36));
        searchBtn.addActionListener(e -> searchVehicle());

        searchCard.add(searchLbl);
        searchCard.add(searchField);
        searchCard.add(searchBtn);

        // Enter key
        searchField.addActionListener(e -> searchVehicle());

        add(searchCard, BorderLayout.NORTH);

        // ── Detail card (hidden until found) ─────────────────────────────────
        detailCard = new JPanel(new GridBagLayout());
        detailCard.setBackground(CARD_BG);
        detailCard.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER, 1, true),
            BorderFactory.createEmptyBorder(28, 32, 28, 32)
        ));
        detailCard.setVisible(false);

        GridBagConstraints g = new GridBagConstraints();
        g.insets  = new Insets(8, 0, 8, 0);
        g.fill    = GridBagConstraints.HORIZONTAL;
        g.weightx = 1;

        int row = 0;

        JLabel heading = new JLabel("Session Details");
        heading.setFont(new Font("Segoe UI", Font.BOLD, 16));
        heading.setForeground(TEXT);
        g.gridy = row++; detailCard.add(heading, g);

        g.gridy = row++; detailCard.add(new JSeparator(), g);

        lblPlate    = detailRow("Plate Number",  "", g, row++, detailCard, false);
        lblSlot     = detailRow("Slot",          "", g, row++, detailCard, false);
        lblType     = detailRow("Vehicle Type",  "", g, row++, detailCard, false);
        lblEntry    = detailRow("Entry Time",    "", g, row++, detailCard, false);
        lblDuration = detailRow("Duration",      "", g, row++, detailCard, false);
        lblFee      = detailRow("Fee",           "", g, row++, detailCard, true);

        g.gridy = row++;
        statusLabel = new JLabel(" ");
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        statusLabel.setForeground(MUTED);
        detailCard.add(statusLabel, g);

        g.gridy = row++;
        exitBtn = new JButton("Confirm Exit & Collect Fee");
        exitBtn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        exitBtn.setBackground(DANGER);
        exitBtn.setForeground(Color.WHITE);
        exitBtn.setFocusPainted(false);
        exitBtn.setBorderPainted(false);
        exitBtn.setPreferredSize(new Dimension(340, 44));
        exitBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        exitBtn.addActionListener(e -> processExit());
        detailCard.add(exitBtn, g);

        JPanel centerWrap = new JPanel(new GridBagLayout());
        centerWrap.setBackground(BG);
        GridBagConstraints cg = new GridBagConstraints();
        cg.fill = GridBagConstraints.NONE;
        cg.ipadx = 80;
        centerWrap.add(detailCard, cg);
        add(centerWrap, BorderLayout.CENTER);
    }

    private void searchVehicle() {
        String plate = searchField.getText().trim().toUpperCase();
        if (plate.isEmpty()) { showMsg("Enter a plate number.", false); return; }

        searchBtn.setEnabled(false);
        searchBtn.setText("Searching…");

        SwingWorker<Object[], Void> worker = new SwingWorker<>() {
            @Override protected Object[] doInBackground() throws Exception {
                String sql =
                    "SELECT s.session_id, s.slot_id, s.entry_time, s.vehicle_id, " +
                    "v.plate_number, v.vehicle_type, p.slot_number " +
                    "FROM parking_sessions s " +
                    "JOIN vehicles v ON s.vehicle_id=v.vehicle_id " +
                    "JOIN parking_slots p ON s.slot_id=p.slot_id " +
                    "WHERE v.plate_number=? AND s.status='active' LIMIT 1";
                try (Connection conn = DBConnection.getConnection();
                     PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, plate);
                    ResultSet rs = ps.executeQuery();
                    if (rs.next()) {
                        return new Object[]{
                            rs.getInt("session_id"),
                            rs.getInt("slot_id"),
                            rs.getTimestamp("entry_time").toLocalDateTime(),
                            rs.getString("plate_number"),
                            rs.getString("slot_number"),
                            rs.getString("vehicle_type")
                        };
                    }
                }
                return null;
            }

            @Override protected void done() {
                try {
                    Object[] data = get();
                    if (data == null) {
                        showMsg("No active session found for plate: " + plate, false);
                        detailCard.setVisible(false);
                    } else {
                        currentSessionId = (int) data[0];
                        currentSlotId    = (int) data[1];
                        LocalDateTime entry = (LocalDateTime) data[2];
                        currentPlate     = (String) data[3];
                        String slotNum   = (String) data[4];
                        String vType     = (String) data[5];

                        LocalDateTime now = LocalDateTime.now();
                        Vehicle.Type vt  = Vehicle.Type.valueOf(vType.toUpperCase());
                        currentFee       = FeeCalculator.calculate(vt, entry, now);
                        String duration  = FeeCalculator.formatDuration(entry, now);

                        lblPlate.setText(currentPlate);
                        lblSlot.setText(slotNum);
                        lblType.setText(vType.toUpperCase());
                        lblEntry.setText(entry.format(FMT));
                        lblDuration.setText(duration);
                        lblFee.setText(String.format("₹ %.2f", currentFee));
                        lblFee.setForeground(DANGER);

                        statusLabel.setText(" ");
                        detailCard.setVisible(true);
                        detailCard.revalidate();
                        detailCard.repaint();
                    }
                } catch (Exception ex) {
                    showMsg("Error: " + ex.getMessage(), false);
                }
                searchBtn.setEnabled(true);
                searchBtn.setText("Find Vehicle");
            }
        };
        worker.execute();
    }

    private void processExit() {
        if (currentSessionId < 0) return;
        int confirm = JOptionPane.showConfirmDialog(this,
            String.format("Confirm exit for %s?\nFee to collect: ₹ %.2f", currentPlate, currentFee),
            "Confirm Exit", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;

        exitBtn.setEnabled(false);
        exitBtn.setText("Processing…");

        SwingWorker<Boolean, Void> worker = new SwingWorker<>() {
            @Override protected Boolean doInBackground() throws Exception {
                try (Connection conn = DBConnection.getConnection()) {
                    PreparedStatement updSess = conn.prepareStatement(
                        "UPDATE parking_sessions SET exit_time=NOW(), fee_charged=?, status='completed' WHERE session_id=?");
                    updSess.setDouble(1, currentFee);
                    updSess.setInt(2, currentSessionId);
                    updSess.executeUpdate();

                    PreparedStatement updSlot = conn.prepareStatement(
                        "UPDATE parking_slots SET status='available' WHERE slot_id=?");
                    updSlot.setInt(1, currentSlotId);
                    updSlot.executeUpdate();
                }
                return true;
            }
            @Override protected void done() {
                try {
                    get();
                    showMsg(String.format("Exit processed! ₹ %.2f collected from %s.", currentFee, currentPlate), true);
                    detailCard.setVisible(false);
                    searchField.setText("");
                    currentSessionId = -1;
                    if (dashboard != null) dashboard.refreshStats();
                } catch (Exception ex) {
                    showMsg("Error: " + ex.getMessage(), false);
                }
                exitBtn.setEnabled(true);
                exitBtn.setText("Confirm Exit & Collect Fee");
            }
        };
        worker.execute();
    }

    private JLabel detailRow(String labelText, String value,
                             GridBagConstraints g, int row,
                             JPanel parent, boolean highlight) {
        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        row1.setBackground(CARD_BG);
        JLabel key = new JLabel(labelText + ":   ");
        key.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        key.setForeground(MUTED);
        JLabel val = new JLabel(value);
        val.setFont(new Font("Segoe UI", highlight ? Font.BOLD : Font.PLAIN, highlight ? 18 : 13));
        val.setForeground(highlight ? DANGER : TEXT);
        row1.add(key);
        row1.add(val);
        g.gridy = row;
        parent.add(row1, g);
        return val;
    }

    private void showMsg(String msg, boolean success) {
        statusLabel.setText(msg);
        statusLabel.setForeground(success ? SUCCESS : DANGER);
    }
}
