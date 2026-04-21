package smartparking.model;

/**
 * Model representing a vehicle row from the `vehicles` table.
 */
public class Vehicle {

    public enum Type { CAR, BIKE, TRUCK }

    private int    vehicleId;
    private String plateNumber;
    private Type   vehicleType;
    private String ownerName;
    private String contact;

    public Vehicle() {}

    public Vehicle(int vehicleId, String plateNumber, Type vehicleType,
                   String ownerName, String contact) {
        this.vehicleId   = vehicleId;
        this.plateNumber = plateNumber;
        this.vehicleType = vehicleType;
        this.ownerName   = ownerName;
        this.contact     = contact;
    }

    // ── Getters & Setters ──────────────────────────────────────────────────
    public int    getVehicleId()               { return vehicleId; }
    public void   setVehicleId(int vehicleId)  { this.vehicleId = vehicleId; }

    public String getPlateNumber()             { return plateNumber; }
    public void   setPlateNumber(String p)     { this.plateNumber = p; }

    public Type   getVehicleType()             { return vehicleType; }
    public void   setVehicleType(Type t)       { this.vehicleType = t; }

    public String getOwnerName()               { return ownerName; }
    public void   setOwnerName(String n)       { this.ownerName = n; }

    public String getContact()                 { return contact; }
    public void   setContact(String c)         { this.contact = c; }

    @Override
    public String toString() {
        return plateNumber + " (" + vehicleType + ") — " + ownerName;
    }
}
