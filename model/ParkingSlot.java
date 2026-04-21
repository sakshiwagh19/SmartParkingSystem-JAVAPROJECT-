package smartparking.model;

/**
 * Model representing a parking slot row from the `parking_slots` table.
 */
public class ParkingSlot {

    public enum Status { AVAILABLE, OCCUPIED, RESERVED }
    public enum Type   { CAR, BIKE, TRUCK }

    private int    slotId;
    private String slotNumber;
    private Type   slotType;
    private Status status;
    private int    floor;

    public ParkingSlot() {}

    public ParkingSlot(int slotId, String slotNumber, Type slotType, Status status, int floor) {
        this.slotId     = slotId;
        this.slotNumber = slotNumber;
        this.slotType   = slotType;
        this.status     = status;
        this.floor      = floor;
    }

    // ── Getters & Setters ──────────────────────────────────────────────────
    public int    getSlotId()     { return slotId; }
    public void   setSlotId(int slotId) { this.slotId = slotId; }

    public String getSlotNumber() { return slotNumber; }
    public void   setSlotNumber(String slotNumber) { this.slotNumber = slotNumber; }

    public Type   getSlotType()   { return slotType; }
    public void   setSlotType(Type slotType) { this.slotType = slotType; }

    public Status getStatus()     { return status; }
    public void   setStatus(Status status) { this.status = status; }

    public int    getFloor()      { return floor; }
    public void   setFloor(int floor) { this.floor = floor; }

    @Override
    public String toString() {
        return slotNumber + " [" + slotType + "] — " + status;
    }
}
