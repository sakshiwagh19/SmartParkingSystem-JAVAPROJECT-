package smartparking.ui;

import smartparking.db.DBConnection;
import smartparking.model.ParkingSlot;
import smartparking.model.Vehicle;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.sql.*;
import java.time.LocalDateTime;

/**
 * VehicleEntryPanel — form to record a new vehicle entry.
 * Inserts/finds a vehicle record, assigns a free slot, starts a session.
 */
public class VehicleEntryPanel extends JPanel {

    private static final Color BG      = new Color(0xF4F6F9);
    private static final Color CARD_BG = Color.WHITE;
    private static final Color PRIMARY = new Color(0x1A56DB);
    private static final Color BORDER  = new Color(0xD1D5DB);
    private static final Color TEXT    = new Color(0x111928);
    private static final Color MUTED   = new Color(0x6B7280);

    private final DashboardFrame dashboard;

    private JTextField plateField, ownerField, contactField;
    private JComboBox<String> vehicleTypeCombo;
    private JLabel assignedSlotLabel, statusLabel;
    private JButton submitBtn;

    public VehicleEntryPanel(DashboardFrame dashboard) {
        this.dashboard = dashboard;
        setLayout(new BorderLayout());
        setBackground(BG);
        initComponents();
    }

    private void initComponents() {
        JPanel card = new JPanel(new GridBagLayout());
        card.setBackground(CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER, 1, true),
            BorderFactory.createEmptyBorder(32, 36, 32, 36)
        ));

        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(8, 0, 8, 0);
        g.fill   = GridBagConstraints.HORIZONTAL;
        g.weightx = 1;

        int row = 0;

        // Plate number
        g.gridy = row++; card.add(label("Plate Number *"), g);
        g.gridy = row++;
        plateField = textField("e.g. MH12AB1234");
        card.add(plateField, g);

        // Vehicle type
        g.gridy = row++; card.add(label("Vehicle Type *"), g);
        g.gridy = row++;
        vehicleTypeCombo = new JComboBox<>(new String[]{"CAR", "BIKE", "TRUCK"});
        vehicleTypeCombo.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        vehicleTypeCombo.setBackground(CARD_BG);
        card.add(vehicleTypeCombo, g);

        // Owner name
        g.gridy = row++; card.add(label("Owner Name"), g);
        g.gridy = row++;
        ownerField = textField("Optional");
        card.add(ownerField, g);

        // Contact
        g.gridy = row++; card.add(label("Contact Number"), g);
        g.gridy = row++;
        contactField = textField("Optional");
        card.add(contactField, g);

        // Assigned slot display
        g.gridy = row++;
        JPanel slotRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        slotRow.setBackground(CARD_BG);
        slotRow.add(label("Assigned Slot:  "));
        assignedSlotLabel = new JLabel("— (auto-assigned on submit)");
        assignedSlotLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        assignedSlotLabel.setForeground(PRIMARY);
        slotRow.add(assignedSlotLabel);
        card.add(slotRow, g);

        // Status
        g.gridy = row++;
        statusLabel = new JLabel(" ");
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        statusLabel.setForeground(MUTED);
        card.add(statusLabel, g);

        // Submit button
        g.gridy = row++;
        submitBtn = primaryButton("Record Entry");
        submitBtn.addActionListener(e -> handleSubmit());
        card.add(submitBtn, g);

        // Outer centering
        JPanel center = new JPanel(new GridBagLayout());
        center.setBackground(BG);
        GridBagConstraints gc = new GridBagConstraints();
        gc.fill = GridBagConstraints.NONE;
        gc.ipadx = 80;
        center.add(card, gc);
        add(center, BorderLayout.CENTER);
    }

    private void handleSubmit() {
        String plate       = plateField.getText().trim().toUpperCase();
        String vehicleType = (String) vehicleTypeCombo.getSelectedItem();
        String owner       = ownerField.getText().trim();
        String contact     = contactField.getText().trim();

        if (plate.isEmpty()) {
            setStatus("Plate number is required.", false);
            return;
        }

        submitBtn.setEnabled(false);
        submitBtn.setText("Processing…");

        SwingWorker<String, Void> worker = new SwingWorker<>() {
            @Override protected String doInBackground() throws Exception {
                try (Connection conn = DBConnection.getConnection()) {

                    // 1. Check for active session with same plate
                    PreparedStatement check = conn.prepareStatement(
                        "SELECT s.session_id FROM parking_sessions s JOIN vehicles v ON s.vehicle_id=v.vehicle_id " +
                        "WHERE v.plate_number=? AND s.status='active'");
                    check.setString(1, plate);
                    if (check.executeQuery().next()) return "ERR:Vehicle with plate " + plate + " is already parked.";

                    // 2. Upsert vehicle
                    PreparedStatement upsert = conn.prepareStatement(
                        "INSERT INTO vehicles (plate_number,vehicle_type,owner_name,contact) VALUES(?,?,?,?) " +
                        "ON DUPLICATE KEY UPDATE vehicle_type=VALUES(vehicle_type)",
                        Statement.RETURN_GENERATED_KEYS);
                    upsert.setString(1, plate);
                    upsert.setString(2, vehicleType.toLowerCase());
                    upsert.setString(3, owner.isEmpty() ? null : owner);
                    upsert.setString(4, contact.isEmpty() ? null : contact);
                    upsert.executeUpdate();

                    int vehicleId;
                    ResultSet genKeys = upsert.getGeneratedKeys();
                    if (genKeys.next() && genKeys.getInt(1) > 0) {
                        vehicleId = genKeys.getInt(1);
                    } else {
                        PreparedStatement vid = conn.prepareStatement("SELECT vehicle_id FROM vehicles WHERE plate_number=?");
                        vid.setString(1, plate);
                        ResultSet rs2 = vid.executeQuery();
                        rs2.next();
                        vehicleId = rs2.getInt(1);
                    }

                    // 3. Find an available slot of matching type
                    PreparedStatement slotQ = conn.prepareStatement(
                        "SELECT slot_id, slot_number FROM parking_slots WHERE status='available' AND slot_type=? LIMIT 1");
                    slotQ.setString(1, vehicleType.toLowerCase());
                    ResultSet slotRs = slotQ.executeQuery();
                    if (!slotRs.next()) return "ERR:No available " + vehicleType + " slots at the moment.";
                    int slotId     = slotRs.getInt("slot_id");
                    String slotNum = slotRs.getString("slot_number");

                    // 4. Create session
                    PreparedStatement sess = conn.prepareStatement(
                        "INSERT INTO parking_sessions (vehicle_id,slot_id,entry_time,status) VALUES(?,?,NOW(),'active')");
                    sess.setInt(1, vehicleId);
                    sess.setInt(2, slotId);
                    sess.executeUpdate();

                    // 5. Mark slot occupied
                    PreparedStatement upSlot = conn.prepareStatement(
                        "UPDATE parking_slots SET status='occupied' WHERE slot_id=?");
                    upSlot.setInt(1, slotId);
                    upSlot.executeUpdate();

                    return "OK:" + slotNum;
                }
            }

            @Override protected void done() {
                try {
                    String result = get();
                    if (result.startsWith("OK:")) {
                        String slotNum = result.substring(3);
                        assignedSlotLabel.setText(slotNum);
                        setStatus("Entry recorded! Slot " + slotNum + " assigned to " + plate + ".", true);
                        clearForm();
                        if (dashboard != null) dashboard.refreshStats();
                    } else {
                        setStatus(result.substring(4), false);
                    }
                } catch (Exception ex) {
                    setStatus("Error: " + ex.getMessage(), false);
                }
                submitBtn.setEnabled(true);
                submitBtn.setText("Record Entry");
            }
        };
        worker.execute();
    }

    private void clearForm() {
        plateField.setText("");
        ownerField.setText("");
        contactField.setText("");
        vehicleTypeCombo.setSelectedIndex(0);
    }

    private void setStatus(String msg, boolean success) {
        statusLabel.setText(msg);
        statusLabel.setForeground(success ? new Color(0x166534) : new Color(0x991B1B));
    }

    // ── Helpers ────────────────────────────────────────────────────────────────
    private JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Segoe UI", Font.BOLD, 13));
        l.setForeground(TEXT);
        return l;
    }

    private JTextField textField(String placeholder) {
        JTextField f = new JTextField();
        f.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        f.setPreferredSize(new Dimension(340, 40));
        f.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER, 1, true),
            BorderFactory.createEmptyBorder(6, 10, 6, 10)
        ));
        return f;
    }

    private JButton primaryButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btn.setBackground(PRIMARY);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setPreferredSize(new Dimension(340, 44));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }
}
