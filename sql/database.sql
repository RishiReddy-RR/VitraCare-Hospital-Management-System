CREATE DATABASE IF NOT EXISTS hospital_management
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE hospital_management;

CREATE TABLE IF NOT EXISTS admins (
    admin_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(150) NOT NULL,
    role VARCHAR(100) NOT NULL DEFAULT 'Administrator',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
)
ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS patients (
    patient_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    full_name VARCHAR(150) NOT NULL,
    date_of_birth DATE NULL,
    gender VARCHAR(30) NULL,
    phone VARCHAR(40) NULL,
    email VARCHAR(254) NULL,
    address VARCHAR(500) NULL,
    blood_group VARCHAR(10) NULL,
    emergency_contact VARCHAR(100) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_patients_name (full_name),
    INDEX idx_patients_phone (phone)
)
ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS doctors (
    doctor_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    full_name VARCHAR(150) NOT NULL,
    gender VARCHAR(30) NULL,
    specialization VARCHAR(120) NOT NULL,
    qualification VARCHAR(160) NULL,
    experience_years SMALLINT UNSIGNED NOT NULL DEFAULT 0,
    phone VARCHAR(40) NULL,
    email VARCHAR(254) NULL,
    consultation_fee DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    available BOOLEAN NOT NULL DEFAULT TRUE,
    department VARCHAR(120) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT chk_doctors_experience CHECK (experience_years <= 80),
    CONSTRAINT chk_doctors_consultation_fee CHECK (consultation_fee >= 0),
    INDEX idx_doctors_name (full_name),
    INDEX idx_doctors_specialization (specialization),
    INDEX idx_doctors_availability (available)
)
ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS appointments (
    appointment_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    patient_id BIGINT NOT NULL,
    doctor_id BIGINT NOT NULL,
    appointment_date DATE NOT NULL,
    appointment_time TIME NOT NULL,
    duration_minutes SMALLINT UNSIGNED NOT NULL DEFAULT 30,
    reason VARCHAR(1000) NULL,
    status ENUM('Scheduled', 'Completed', 'Cancelled', 'Pending') NOT NULL DEFAULT 'Scheduled',
    active_appointment_date DATE GENERATED ALWAYS AS (
        CASE WHEN status <> 'Cancelled' THEN appointment_date ELSE NULL END
    ) STORED,
    active_appointment_time TIME GENERATED ALWAYS AS (
        CASE WHEN status <> 'Cancelled' THEN appointment_time ELSE NULL END
    ) STORED,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_appointments_patient FOREIGN KEY (patient_id)
        REFERENCES patients(patient_id) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_appointments_doctor FOREIGN KEY (doctor_id)
        REFERENCES doctors(doctor_id) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT chk_appointments_duration CHECK (duration_minutes BETWEEN 10 AND 480),
    CONSTRAINT uq_appointments_active_slot
        UNIQUE (doctor_id, active_appointment_date, active_appointment_time),
    INDEX idx_appointments_patient_date (patient_id, appointment_date),
    INDEX idx_appointments_doctor_date (doctor_id, appointment_date),
    INDEX idx_appointments_status (status)
)
ENGINE = InnoDB;

DELIMITER //
DROP PROCEDURE IF EXISTS migrate_appointment_active_slot //
CREATE PROCEDURE migrate_appointment_active_slot()
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE() AND table_name = 'appointments'
          AND column_name = 'active_appointment_date'
    ) THEN
        ALTER TABLE appointments ADD COLUMN active_appointment_date DATE
            GENERATED ALWAYS AS (
                CASE WHEN status <> 'Cancelled' THEN appointment_date ELSE NULL END
            ) STORED;
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE() AND table_name = 'appointments'
          AND column_name = 'active_appointment_time'
    ) THEN
        ALTER TABLE appointments ADD COLUMN active_appointment_time TIME
            GENERATED ALWAYS AS (
                CASE WHEN status <> 'Cancelled' THEN appointment_time ELSE NULL END
            ) STORED;
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM information_schema.statistics
        WHERE table_schema = DATABASE() AND table_name = 'appointments'
          AND index_name = 'uq_appointments_active_slot'
    ) THEN
        ALTER TABLE appointments ADD UNIQUE INDEX uq_appointments_active_slot
            (doctor_id, active_appointment_date, active_appointment_time);
    END IF;

    IF EXISTS (
        SELECT 1 FROM information_schema.statistics
        WHERE table_schema = DATABASE() AND table_name = 'appointments'
          AND index_name = 'uq_appointments_doctor_slot'
    ) THEN
        ALTER TABLE appointments DROP INDEX uq_appointments_doctor_slot;
    END IF;
END //
CALL migrate_appointment_active_slot() //
DROP PROCEDURE migrate_appointment_active_slot //
DELIMITER ;

CREATE TABLE IF NOT EXISTS medical_records (
    record_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    patient_id BIGINT NOT NULL,
    appointment_id BIGINT NULL,
    doctor_id BIGINT NOT NULL,
    diagnosis VARCHAR(1000) NOT NULL,
    symptoms TEXT NULL,
    treatment_details TEXT NULL,
    prescription TEXT NULL,
    medical_notes TEXT NULL,
    record_date DATE NOT NULL,
    follow_up_date DATE NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_records_patient FOREIGN KEY (patient_id)
        REFERENCES patients(patient_id) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_records_appointment FOREIGN KEY (appointment_id)
        REFERENCES appointments(appointment_id) ON UPDATE CASCADE ON DELETE SET NULL,
    CONSTRAINT fk_records_doctor FOREIGN KEY (doctor_id)
        REFERENCES doctors(doctor_id) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT chk_record_follow_up CHECK (follow_up_date IS NULL OR follow_up_date >= record_date),
    INDEX idx_records_patient_date (patient_id, record_date),
    INDEX idx_records_doctor_date (doctor_id, record_date)
)
ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS bills (
    bill_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    patient_id BIGINT NOT NULL,
    appointment_id BIGINT NULL,
    consultation_charges DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    additional_charges DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    discount DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    tax DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    total_amount DECIMAL(10, 2) NOT NULL,
    payment_status ENUM('Paid', 'Pending', 'Partially Paid', 'Cancelled')
        NOT NULL DEFAULT 'Pending',
    bill_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_bills_patient FOREIGN KEY (patient_id)
        REFERENCES patients(patient_id) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_bills_appointment FOREIGN KEY (appointment_id)
        REFERENCES appointments(appointment_id) ON UPDATE CASCADE ON DELETE SET NULL,
    CONSTRAINT chk_bills_amounts CHECK (
        consultation_charges >= 0 AND additional_charges >= 0 AND discount >= 0
        AND tax >= 0 AND total_amount > 0
    ),
    CONSTRAINT uq_bills_appointment UNIQUE (appointment_id),
    INDEX idx_bills_patient_date (patient_id, bill_date),
    INDEX idx_bills_status (payment_status)
)
ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS payments (
    payment_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    bill_id BIGINT NOT NULL,
    amount DECIMAL(10, 2) NOT NULL,
    payment_method VARCHAR(50) NOT NULL,
    reference_number VARCHAR(120) NULL,
    paid_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_payments_bill FOREIGN KEY (bill_id)
        REFERENCES bills(bill_id) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT chk_payments_amount CHECK (amount > 0),
    INDEX idx_payments_bill_date (bill_id, paid_at)
)
ENGINE = InnoDB;

-- Bootstrap the first administrator from an interactive terminal. The password
-- is read with terminal echo disabled, and insertion is refused unless admins is empty:
-- mvn -q -Dexec.mainClass=com.hospital.hms.service.FirstAdminBootstrap exec:java
