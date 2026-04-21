<<<<<<< HEAD
# Smart Parking System
### Java Swing + MySQL

---

## Project Structure

```
smartparking/
├── db/
│   └── DBConnection.java          ← JDBC singleton connection
├── model/
│   ├── ParkingSlot.java
│   ├── Vehicle.java
│   └── ParkingSession.java
├── ui/
│   ├── LoginFrame.java            ← Entry point / login screen
│   ├── DashboardFrame.java        ← Main shell with sidebar navigation
│   ├── SlotGridPanel.java         ← Visual slot grid (green/red/amber)
│   ├── VehicleEntryPanel.java     ← Record vehicle entry
│   ├── VehicleExitPanel.java      ← Process exit + fee
│   ├── ReportsPanel.java          ← Session history + CSV export
│   └── SlotManagementPanel.java   ← Admin: add/disable slots
├── util/
│   └── FeeCalculator.java         ← Fee computation logic
└── smart_parking_schema.sql       ← Full MySQL setup script
```

---

## Setup Instructions

### 1. MySQL database

```sql
-- Open MySQL Workbench or CLI and run:
source smart_parking_schema.sql;
```

This creates the `smart_parking` database, all 5 tables, and seeds demo data.

### 2. Configure DB credentials

Open `db/DBConnection.java` and update:

```java
private static final String DB_URL  = "jdbc:mysql://localhost:3306/smart_parking?useSSL=false&serverTimezone=UTC";
private static final String DB_USER = "root";
private static final String DB_PASS = "your_password_here";   // ← change this
```

### 3. Add MySQL JDBC driver

Download `mysql-connector-j-8.x.xx.jar` from:
https://dev.mysql.com/downloads/connector/j/

**IntelliJ IDEA:**
- File → Project Structure → Modules → Dependencies → + → JARs

**Eclipse:**
- Right-click project → Build Path → Configure Build Path → Add External JARs

**VS Code:**
- Add the JAR to your `.classpath` or `lib/` folder and reference it

**Command line (javac + java):**
```bash
javac -cp ".;mysql-connector-j-8.x.xx.jar" smartparking/ui/LoginFrame.java
java  -cp ".;mysql-connector-j-8.x.xx.jar" smartparking.ui.LoginFrame
```

### 4. Run the application

Set `smartparking.ui.LoginFrame` as the main class and run.

---

## Demo Login Credentials

| Username   | Password   | Role     |
|------------|------------|----------|
| `admin`    | `admin123` | Admin    |
| `operator` | `op123`    | Operator |

> **Production note:** Store passwords as BCrypt hashes, not plaintext.
> Add the `bcrypt` library and replace the password comparison in `LoginFrame.authenticateUser()`.

---

## Features

| Screen              | Description                                          |
|---------------------|------------------------------------------------------|
| Login               | Role-based auth (Admin / Operator)                   |
| Slot Grid           | Live colour-coded slot overview, click to navigate   |
| Vehicle Entry       | Register entry, auto-assign slot, start session      |
| Vehicle Exit        | Search by plate, calculate fee, free slot            |
| Reports             | Filterable history table, CSV export                 |
| Slot Management     | Admin-only: add slots, enable/disable                |

---

## Fee Rates (configurable in `fee_rates` table)

| Vehicle | Rate/hour | Minimum |
|---------|-----------|---------|
| Car     | ₹ 30      | ₹ 20    |
| Bike    | ₹ 15      | ₹ 10    |
| Truck   | ₹ 50      | ₹ 30    |
=======
# SmartParkingSystem-JAVAPROJECT-
MY GIT REPO WITH ECLIPS
>>>>>>> 22c1dc06177ea7a29bd03042842531d5a1cd4738
