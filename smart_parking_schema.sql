-- ============================================================
--  Smart Parking System — MySQL Database Schema
--  Run this script once to set up the full database.
-- ============================================================

CREATE DATABASE IF NOT EXISTS smart_parking
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE smart_parking;

-- ── Users ──────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS users (
    user_id      INT AUTO_INCREMENT PRIMARY KEY,
    username     VARCHAR(50)  NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,   -- store BCrypt hash in production
    role         ENUM('admin','operator') NOT NULL DEFAULT 'operator',
    created_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Demo accounts (password stored as plain text — hash in production!)
INSERT IGNORE INTO users (username, password_hash, role) VALUES
    ('admin',    'admin123', 'admin'),
    ('operator', 'op123',    'operator');

-- ── Parking slots ───────────────────────────────────────────
CREATE TABLE IF NOT EXISTS parking_slots (
    slot_id     INT AUTO_INCREMENT PRIMARY KEY,
    slot_number VARCHAR(10) NOT NULL UNIQUE,
    slot_type   ENUM('car','bike','truck') NOT NULL DEFAULT 'car',
    status      ENUM('available','occupied','reserved') NOT NULL DEFAULT 'available',
    floor       INT NOT NULL DEFAULT 1
);

-- Seed 12 demo slots
INSERT IGNORE INTO parking_slots (slot_number, slot_type, floor) VALUES
    ('A01','car',1), ('A02','car',1), ('A03','car',1), ('A04','car',1),
    ('A05','bike',1), ('A06','bike',1),
    ('A07','truck',1),
    ('B01','car',2), ('B02','car',2), ('B03','car',2),
    ('B04','bike',2), ('B05','truck',2);

-- ── Vehicles ───────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS vehicles (
    vehicle_id   INT AUTO_INCREMENT PRIMARY KEY,
    plate_number VARCHAR(20)  NOT NULL UNIQUE,
    vehicle_type ENUM('car','bike','truck') NOT NULL DEFAULT 'car',
    owner_name   VARCHAR(100),
    contact      VARCHAR(20)
);

-- ── Parking sessions ────────────────────────────────────────
CREATE TABLE IF NOT EXISTS parking_sessions (
    session_id  INT AUTO_INCREMENT PRIMARY KEY,
    vehicle_id  INT NOT NULL,
    slot_id     INT NOT NULL,
    entry_time  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    exit_time   DATETIME,
    fee_charged DECIMAL(10,2) DEFAULT 0.00,
    status      ENUM('active','completed') NOT NULL DEFAULT 'active',

    FOREIGN KEY (vehicle_id) REFERENCES vehicles(vehicle_id),
    FOREIGN KEY (slot_id)    REFERENCES parking_slots(slot_id)
);

-- ── Fee rates ───────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS fee_rates (
    rate_id      INT AUTO_INCREMENT PRIMARY KEY,
    vehicle_type ENUM('car','bike','truck') NOT NULL UNIQUE,
    rate_per_hour DECIMAL(6,2) NOT NULL DEFAULT 30.00,
    min_charge   DECIMAL(6,2) NOT NULL DEFAULT 20.00
);

INSERT IGNORE INTO fee_rates (vehicle_type, rate_per_hour, min_charge) VALUES
    ('car',   30.00, 20.00),
    ('bike',  15.00, 10.00),
    ('truck', 50.00, 30.00);

-- ── Useful views ────────────────────────────────────────────
CREATE OR REPLACE VIEW active_sessions_view AS
SELECT
    s.session_id,
    v.plate_number,
    v.vehicle_type,
    p.slot_number,
    p.floor,
    s.entry_time,
    TIMESTAMPDIFF(MINUTE, s.entry_time, NOW()) AS minutes_parked
FROM parking_sessions s
JOIN vehicles     v ON s.vehicle_id = v.vehicle_id
JOIN parking_slots p ON s.slot_id   = p.slot_id
WHERE s.status = 'active';

CREATE OR REPLACE VIEW daily_revenue_view AS
SELECT
    DATE(exit_time)        AS report_date,
    COUNT(*)               AS total_sessions,
    SUM(fee_charged)       AS total_revenue,
    AVG(fee_charged)       AS avg_fee
FROM parking_sessions
WHERE status = 'completed'
GROUP BY DATE(exit_time)
ORDER BY report_date DESC;
