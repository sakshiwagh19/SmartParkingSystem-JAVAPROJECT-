package smartparking.model;

import java.time.LocalDateTime;

/**
 * Model representing a row from the `parking_sessions` table.
 */
public class ParkingSession {

    public enum Status { ACTIVE, COMPLETED }

    private int           sessionId;
    private int           vehicleId;
    private int           slotId;
    private LocalDateTime entryTime;
    private LocalDateTime exitTime;
    private double        feeCharged;
    private Status        status;

    // For display convenience (joined from other tables)
    private String plateNumber;
    private String slotNumber;

    public ParkingSession() {}

    // ── Getters & Setters ──────────────────────────────────────────────────
    public int           getSessionId()                  { return sessionId; }
    public void          setSessionId(int id)            { this.sessionId = id; }

    public int           getVehicleId()                  { return vehicleId; }
    public void          setVehicleId(int id)            { this.vehicleId = id; }

    public int           getSlotId()                     { return slotId; }
    public void          setSlotId(int id)               { this.slotId = id; }

    public LocalDateTime getEntryTime()                  { return entryTime; }
    public void          setEntryTime(LocalDateTime t)   { this.entryTime = t; }

    public LocalDateTime getExitTime()                   { return exitTime; }
    public void          setExitTime(LocalDateTime t)    { this.exitTime = t; }

    public double        getFeeCharged()                 { return feeCharged; }
    public void          setFeeCharged(double f)         { this.feeCharged = f; }

    public Status        getStatus()                     { return status; }
    public void          setStatus(Status s)             { this.status = s; }

    public String        getPlateNumber()                { return plateNumber; }
    public void          setPlateNumber(String p)        { this.plateNumber = p; }

    public String        getSlotNumber()                 { return slotNumber; }
    public void          setSlotNumber(String s)         { this.slotNumber = s; }
}
