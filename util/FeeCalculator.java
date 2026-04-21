package smartparking.util;

import smartparking.db.DBConnection;
import smartparking.model.Vehicle;

import java.sql.*;
import java.time.Duration;
import java.time.LocalDateTime;

/**
 * FeeCalculator — computes parking fees based on duration and vehicle type.
 *
 * Rates are read from the `fee_rates` table.
 * Falls back to hardcoded defaults if the DB is unavailable.
 */
public class FeeCalculator {

    // Fallback rates (per hour) if DB rates are unavailable
    private static final double DEFAULT_RATE_CAR   = 30.0;
    private static final double DEFAULT_RATE_BIKE  = 15.0;
    private static final double DEFAULT_RATE_TRUCK = 50.0;
    private static final double DEFAULT_MIN_CHARGE = 20.0;

    /**
     * Calculate fee for a completed session.
     *
     * @param vehicleType  type of vehicle
     * @param entryTime    when the vehicle entered
     * @param exitTime     when the vehicle is exiting
     * @return             fee amount in currency units
     */
    public static double calculate(Vehicle.Type vehicleType,
                                   LocalDateTime entryTime,
                                   LocalDateTime exitTime) {
        long totalMinutes = Duration.between(entryTime, exitTime).toMinutes();
        if (totalMinutes < 1) totalMinutes = 1;

        double hours      = Math.ceil(totalMinutes / 60.0); // round up to next hour
        double ratePerHr  = getRateFromDB(vehicleType);
        double minCharge  = getMinChargeFromDB(vehicleType);
        double fee        = hours * ratePerHr;

        return Math.max(fee, minCharge);
    }

    /** Human-readable duration string, e.g. "2h 15m" */
    public static String formatDuration(LocalDateTime entryTime, LocalDateTime exitTime) {
        long totalMinutes = Duration.between(entryTime, exitTime).toMinutes();
        long hours   = totalMinutes / 60;
        long minutes = totalMinutes % 60;
        if (hours > 0) return hours + "h " + minutes + "m";
        return minutes + "m";
    }

    private static double getRateFromDB(Vehicle.Type type) {
        String sql = "SELECT rate_per_hour FROM fee_rates WHERE vehicle_type = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, type.name().toLowerCase());
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getDouble("rate_per_hour");
        } catch (Exception e) {
            System.err.println("FeeCalculator: DB rate lookup failed, using defaults.");
        }
        return switch (type) {
            case CAR   -> DEFAULT_RATE_CAR;
            case BIKE  -> DEFAULT_RATE_BIKE;
            case TRUCK -> DEFAULT_RATE_TRUCK;
        };
    }

    private static double getMinChargeFromDB(Vehicle.Type type) {
        String sql = "SELECT min_charge FROM fee_rates WHERE vehicle_type = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, type.name().toLowerCase());
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getDouble("min_charge");
        } catch (Exception e) {
            // silent fallback
        }
        return DEFAULT_MIN_CHARGE;
    }
}
