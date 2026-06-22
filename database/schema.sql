-- Araç Servis Takip Sistemi
-- PATCH-01: Profesyonel veritabanı temeli
-- MySQL 8.x önerilir.
-- Bu dosya mevcut fleet_service_db içindeki uygulama tablolarını temizleyip yeniden oluşturur.

CREATE DATABASE IF NOT EXISTS fleet_service_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_turkish_ci;

USE fleet_service_db;

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS audit_logs;
DROP TABLE IF EXISTS service_order_attachments;
DROP TABLE IF EXISTS reminders;
DROP TABLE IF EXISTS payments;
DROP TABLE IF EXISTS stock_movements;
DROP TABLE IF EXISTS service_order_items;
DROP TABLE IF EXISTS service_orders;
DROP TABLE IF EXISTS appointments;
DROP TABLE IF EXISTS assignments;
DROP TABLE IF EXISTS maintenance;
DROP TABLE IF EXISTS parts;
DROP TABLE IF EXISTS drivers;
DROP TABLE IF EXISTS vehicle;
DROP TABLE IF EXISTS customers;
DROP TABLE IF EXISTS users;
DROP TABLE IF EXISTS company_settings;
DROP TABLE IF EXISTS tenants;
SET FOREIGN_KEY_CHECKS = 1;

CREATE TABLE tenants (
    tenant_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(150) NOT NULL,
    tax_no VARCHAR(50) NULL,
    phone VARCHAR(50) NULL,
    email VARCHAR(190) NULL,
    address TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE company_settings (
    tenant_id BIGINT PRIMARY KEY,
    company_name VARCHAR(150) NOT NULL,
    authorized_person VARCHAR(120) NULL,
    phone VARCHAR(50) NULL,
    email VARCHAR(190) NULL,
    tax_office VARCHAR(120) NULL,
    tax_no VARCHAR(50) NULL,
    address TEXT NULL,
    logo_path VARCHAR(500) NULL,
    invoice_prefix VARCHAR(20) NOT NULL DEFAULT 'SRV',
    currency_symbol VARCHAR(10) NOT NULL DEFAULT '₺',
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_company_settings_tenant
        FOREIGN KEY (tenant_id) REFERENCES tenants(tenant_id)
        ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE users (
    user_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    full_name VARCHAR(150) NULL,
    role ENUM('SERVICE_ADMIN', 'SERVICE_STAFF', 'TECHNICIAN', 'ACCOUNTANT', 'CUSTOMER') NOT NULL DEFAULT 'SERVICE_ADMIN',
    status ENUM('ACTIVE', 'DISABLED') NOT NULL DEFAULT 'ACTIVE',
    email VARCHAR(190) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    last_login_at DATETIME NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_users_tenant
        FOREIGN KEY (tenant_id) REFERENCES tenants(tenant_id)
        ON DELETE CASCADE,
    UNIQUE KEY uq_users_tenant_email (tenant_id, email),
    INDEX idx_users_tenant_role (tenant_id, role)
) ENGINE=InnoDB;

CREATE TABLE customers (
    customer_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    phone VARCHAR(50) NULL,
    email VARCHAR(190) NULL,
    national_id VARCHAR(50) NULL,
    tax_no VARCHAR(50) NULL,
    address TEXT NULL,
    notes TEXT NULL,
    user_id BIGINT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_customers_tenant
        FOREIGN KEY (tenant_id) REFERENCES tenants(tenant_id)
        ON DELETE CASCADE,
    CONSTRAINT fk_customers_user
        FOREIGN KEY (user_id) REFERENCES users(user_id)
        ON DELETE SET NULL,
    INDEX idx_customers_tenant_name (tenant_id, first_name, last_name),
    INDEX idx_customers_tenant_phone (tenant_id, phone)
) ENGINE=InnoDB;

-- Mevcut Java kodu bu tabloyu singular vehicle adıyla bekliyor.
CREATE TABLE vehicle (
    vehicle_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    customer_id BIGINT NULL,
    public_id VARCHAR(64) NOT NULL,
    plate_no VARCHAR(30) NOT NULL,
    vin_no VARCHAR(64) NULL,
    engine_no VARCHAR(64) NULL,
    make VARCHAR(100) NOT NULL,
    model VARCHAR(100) NOT NULL,
    model_year INT NOT NULL,
    colour VARCHAR(50) NULL,
    fuel_type ENUM('GASOLINE', 'DIESEL', 'LPG', 'HYBRID', 'ELECTRIC', 'OTHER') NULL,
    transmission ENUM('MANUAL', 'AUTOMATIC', 'SEMI_AUTOMATIC', 'OTHER') NULL,
    current_km BIGINT NOT NULL DEFAULT 0,
    status ENUM('ACTIVE', 'IN_SERVICE', 'ASSIGNED', 'INACTIVE') NOT NULL DEFAULT 'ACTIVE',
    next_maintenance_km BIGINT NULL,
    next_maintenance_date DATE NULL,
    notes TEXT NULL,
    service_entry_date DATE NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_vehicle_tenant
        FOREIGN KEY (tenant_id) REFERENCES tenants(tenant_id)
        ON DELETE CASCADE,
    CONSTRAINT fk_vehicle_customer
        FOREIGN KEY (customer_id) REFERENCES customers(customer_id)
        ON DELETE SET NULL,
    UNIQUE KEY uq_vehicle_public_id (public_id),
    UNIQUE KEY uq_vehicle_tenant_plate (tenant_id, plate_no),
    INDEX idx_vehicle_tenant_status (tenant_id, status),
    INDEX idx_vehicle_tenant_customer (tenant_id, customer_id),
    INDEX idx_vehicle_public_id (public_id)
) ENGINE=InnoDB;

CREATE TABLE drivers (
    driver_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    phone VARCHAR(50) NULL,
    email VARCHAR(190) NULL,
    license_no VARCHAR(80) NULL,
    license_class VARCHAR(30) NULL,
    status ENUM('ACTIVE', 'INACTIVE') NOT NULL DEFAULT 'ACTIVE',
    notes TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_drivers_tenant
        FOREIGN KEY (tenant_id) REFERENCES tenants(tenant_id)
        ON DELETE CASCADE,
    UNIQUE KEY uq_drivers_tenant_license (tenant_id, license_no),
    INDEX idx_drivers_tenant_name (tenant_id, first_name, last_name)
) ENGINE=InnoDB;

CREATE TABLE assignments (
    assignment_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    vehicle_id BIGINT NOT NULL,
    driver_id BIGINT NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NULL,
    status ENUM('ACTIVE', 'COMPLETED', 'CANCELLED') NOT NULL DEFAULT 'ACTIVE',
    notes TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_assignments_tenant
        FOREIGN KEY (tenant_id) REFERENCES tenants(tenant_id)
        ON DELETE CASCADE,
    CONSTRAINT fk_assignments_vehicle
        FOREIGN KEY (vehicle_id) REFERENCES vehicle(vehicle_id)
        ON DELETE CASCADE,
    CONSTRAINT fk_assignments_driver
        FOREIGN KEY (driver_id) REFERENCES drivers(driver_id)
        ON DELETE CASCADE,
    INDEX idx_assignments_tenant_status (tenant_id, status),
    INDEX idx_assignments_vehicle_status (vehicle_id, status),
    INDEX idx_assignments_driver_status (driver_id, status)
) ENGINE=InnoDB;

CREATE TABLE parts (
    part_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    part_code VARCHAR(80) NULL,
    part_name VARCHAR(180) NOT NULL,
    category VARCHAR(100) NULL,
    brand VARCHAR(100) NULL,
    unit VARCHAR(20) NOT NULL DEFAULT 'Adet',
    purchase_price DECIMAL(12,2) NOT NULL DEFAULT 0,
    sale_price DECIMAL(12,2) NOT NULL DEFAULT 0,
    stock_quantity DECIMAL(12,2) NOT NULL DEFAULT 0,
    min_stock_quantity DECIMAL(12,2) NOT NULL DEFAULT 0,
    status ENUM('ACTIVE', 'PASSIVE') NOT NULL DEFAULT 'ACTIVE',
    notes TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_parts_tenant
        FOREIGN KEY (tenant_id) REFERENCES tenants(tenant_id)
        ON DELETE CASCADE,
    UNIQUE KEY uq_parts_tenant_code (tenant_id, part_code),
    INDEX idx_parts_tenant_name (tenant_id, part_name),
    INDEX idx_parts_tenant_stock (tenant_id, stock_quantity)
) ENGINE=InnoDB;

CREATE TABLE appointments (
    appointment_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    customer_id BIGINT NOT NULL,
    vehicle_id BIGINT NOT NULL,
    appointment_at DATETIME NOT NULL,
    subject VARCHAR(160) NOT NULL,
    status ENUM('PLANNED', 'ARRIVED', 'CANCELLED', 'COMPLETED') NOT NULL DEFAULT 'PLANNED',
    reminder_sent BOOLEAN NOT NULL DEFAULT FALSE,
    notes TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_appointments_tenant
        FOREIGN KEY (tenant_id) REFERENCES tenants(tenant_id)
        ON DELETE CASCADE,
    CONSTRAINT fk_appointments_customer
        FOREIGN KEY (customer_id) REFERENCES customers(customer_id)
        ON DELETE CASCADE,
    CONSTRAINT fk_appointments_vehicle
        FOREIGN KEY (vehicle_id) REFERENCES vehicle(vehicle_id)
        ON DELETE CASCADE,
    INDEX idx_appointments_tenant_date (tenant_id, appointment_at),
    INDEX idx_appointments_tenant_status (tenant_id, status)
) ENGINE=InnoDB;

CREATE TABLE service_orders (
    service_order_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    order_no VARCHAR(40) NOT NULL,
    customer_id BIGINT NOT NULL,
    vehicle_id BIGINT NOT NULL,
    assigned_user_id BIGINT NULL,
    opened_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    promised_at DATETIME NULL,
    closed_at DATETIME NULL,
    delivered_at DATETIME NULL,
    odometer_km BIGINT NULL,
    fuel_level ENUM('EMPTY', 'QUARTER', 'HALF', 'THREE_QUARTER', 'FULL') NULL,
    priority ENUM('LOW', 'NORMAL', 'HIGH', 'URGENT') NOT NULL DEFAULT 'NORMAL',
    status ENUM('NEW', 'INSPECTION', 'REPAIR', 'WAITING_PART', 'COMPLETED', 'DELIVERED', 'CANCELLED') NOT NULL DEFAULT 'NEW',
    customer_complaint TEXT NULL,
    service_notes TEXT NULL,
    subtotal_parts DECIMAL(12,2) NOT NULL DEFAULT 0,
    subtotal_labor DECIMAL(12,2) NOT NULL DEFAULT 0,
    discount_amount DECIMAL(12,2) NOT NULL DEFAULT 0,
    tax_amount DECIMAL(12,2) NOT NULL DEFAULT 0,
    grand_total DECIMAL(12,2) NOT NULL DEFAULT 0,
    paid_amount DECIMAL(12,2) NOT NULL DEFAULT 0,
    payment_status ENUM('UNPAID', 'PARTIAL', 'PAID') NOT NULL DEFAULT 'UNPAID',
    qr_token VARCHAR(100) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_service_orders_tenant
        FOREIGN KEY (tenant_id) REFERENCES tenants(tenant_id)
        ON DELETE CASCADE,
    CONSTRAINT fk_service_orders_customer
        FOREIGN KEY (customer_id) REFERENCES customers(customer_id)
        ON DELETE RESTRICT,
    CONSTRAINT fk_service_orders_vehicle
        FOREIGN KEY (vehicle_id) REFERENCES vehicle(vehicle_id)
        ON DELETE RESTRICT,
    CONSTRAINT fk_service_orders_user
        FOREIGN KEY (assigned_user_id) REFERENCES users(user_id)
        ON DELETE SET NULL,
    UNIQUE KEY uq_service_orders_tenant_order_no (tenant_id, order_no),
    UNIQUE KEY uq_service_orders_qr_token (qr_token),
    INDEX idx_service_orders_tenant_status (tenant_id, status),
    INDEX idx_service_orders_tenant_opened (tenant_id, opened_at),
    INDEX idx_service_orders_vehicle (vehicle_id)
) ENGINE=InnoDB;

CREATE TABLE service_order_items (
    item_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    service_order_id BIGINT NOT NULL,
    line_type ENUM('PART', 'LABOR', 'SERVICE', 'OTHER') NOT NULL,
    part_id BIGINT NULL,
    description VARCHAR(255) NOT NULL,
    quantity DECIMAL(12,2) NOT NULL DEFAULT 1,
    unit_price DECIMAL(12,2) NOT NULL DEFAULT 0,
    line_total DECIMAL(12,2) NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_service_items_tenant
        FOREIGN KEY (tenant_id) REFERENCES tenants(tenant_id)
        ON DELETE CASCADE,
    CONSTRAINT fk_service_items_order
        FOREIGN KEY (service_order_id) REFERENCES service_orders(service_order_id)
        ON DELETE CASCADE,
    CONSTRAINT fk_service_items_part
        FOREIGN KEY (part_id) REFERENCES parts(part_id)
        ON DELETE SET NULL,
    INDEX idx_service_items_order (service_order_id),
    INDEX idx_service_items_tenant_type (tenant_id, line_type)
) ENGINE=InnoDB;

CREATE TABLE stock_movements (
    stock_movement_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    part_id BIGINT NOT NULL,
    service_order_id BIGINT NULL,
    movement_type ENUM('IN', 'OUT', 'ADJUSTMENT') NOT NULL,
    quantity DECIMAL(12,2) NOT NULL,
    unit_price DECIMAL(12,2) NOT NULL DEFAULT 0,
    movement_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    description VARCHAR(255) NULL,
    CONSTRAINT fk_stock_tenant
        FOREIGN KEY (tenant_id) REFERENCES tenants(tenant_id)
        ON DELETE CASCADE,
    CONSTRAINT fk_stock_part
        FOREIGN KEY (part_id) REFERENCES parts(part_id)
        ON DELETE CASCADE,
    CONSTRAINT fk_stock_order
        FOREIGN KEY (service_order_id) REFERENCES service_orders(service_order_id)
        ON DELETE SET NULL,
    INDEX idx_stock_tenant_date (tenant_id, movement_date),
    INDEX idx_stock_part (part_id)
) ENGINE=InnoDB;

CREATE TABLE payments (
    payment_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    service_order_id BIGINT NOT NULL,
    customer_id BIGINT NOT NULL,
    payment_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    amount DECIMAL(12,2) NOT NULL,
    method ENUM('CASH', 'CARD', 'TRANSFER', 'OTHER') NOT NULL DEFAULT 'CASH',
    note VARCHAR(255) NULL,
    CONSTRAINT fk_payments_tenant
        FOREIGN KEY (tenant_id) REFERENCES tenants(tenant_id)
        ON DELETE CASCADE,
    CONSTRAINT fk_payments_order
        FOREIGN KEY (service_order_id) REFERENCES service_orders(service_order_id)
        ON DELETE CASCADE,
    CONSTRAINT fk_payments_customer
        FOREIGN KEY (customer_id) REFERENCES customers(customer_id)
        ON DELETE CASCADE,
    INDEX idx_payments_tenant_date (tenant_id, payment_date),
    INDEX idx_payments_order (service_order_id)
) ENGINE=InnoDB;

-- Eski bakım ekranının çalışmaya devam etmesi için korunuyor.
-- İleride bunu service_orders ile ilişkili hale getireceğiz.
CREATE TABLE maintenance (
    maint_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    vehicle_id BIGINT NOT NULL,
    service_order_id BIGINT NULL,
    maint_date DATE NOT NULL,
    maint_type VARCHAR(120) NOT NULL,
    odometer_km INT NOT NULL,
    description TEXT NULL,
    cost DECIMAL(10,2) NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_maintenance_tenant
        FOREIGN KEY (tenant_id) REFERENCES tenants(tenant_id)
        ON DELETE CASCADE,
    CONSTRAINT fk_maintenance_vehicle
        FOREIGN KEY (vehicle_id) REFERENCES vehicle(vehicle_id)
        ON DELETE CASCADE,
    CONSTRAINT fk_maintenance_order
        FOREIGN KEY (service_order_id) REFERENCES service_orders(service_order_id)
        ON DELETE SET NULL,
    INDEX idx_maintenance_tenant_date (tenant_id, maint_date),
    INDEX idx_maintenance_vehicle (vehicle_id)
) ENGINE=InnoDB;

CREATE TABLE service_order_attachments (
    attachment_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    service_order_id BIGINT NOT NULL,
    file_type ENUM('PHOTO', 'DOCUMENT', 'PDF', 'OTHER') NOT NULL DEFAULT 'PHOTO',
    file_name VARCHAR(255) NOT NULL,
    file_path VARCHAR(700) NOT NULL,
    note VARCHAR(255) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_attachments_tenant
        FOREIGN KEY (tenant_id) REFERENCES tenants(tenant_id)
        ON DELETE CASCADE,
    CONSTRAINT fk_attachments_order
        FOREIGN KEY (service_order_id) REFERENCES service_orders(service_order_id)
        ON DELETE CASCADE,
    INDEX idx_attachments_order (service_order_id)
) ENGINE=InnoDB;

CREATE TABLE reminders (
    reminder_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    customer_id BIGINT NULL,
    vehicle_id BIGINT NULL,
    service_order_id BIGINT NULL,
    reminder_type ENUM('APPOINTMENT', 'NEXT_MAINTENANCE', 'PAYMENT', 'CUSTOM') NOT NULL,
    due_at DATETIME NOT NULL,
    status ENUM('OPEN', 'DONE', 'CANCELLED') NOT NULL DEFAULT 'OPEN',
    message VARCHAR(500) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_reminders_tenant
        FOREIGN KEY (tenant_id) REFERENCES tenants(tenant_id)
        ON DELETE CASCADE,
    CONSTRAINT fk_reminders_customer
        FOREIGN KEY (customer_id) REFERENCES customers(customer_id)
        ON DELETE SET NULL,
    CONSTRAINT fk_reminders_vehicle
        FOREIGN KEY (vehicle_id) REFERENCES vehicle(vehicle_id)
        ON DELETE SET NULL,
    CONSTRAINT fk_reminders_order
        FOREIGN KEY (service_order_id) REFERENCES service_orders(service_order_id)
        ON DELETE SET NULL,
    INDEX idx_reminders_tenant_due (tenant_id, due_at),
    INDEX idx_reminders_tenant_status (tenant_id, status)
) ENGINE=InnoDB;

CREATE TABLE audit_logs (
    audit_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    user_id BIGINT NULL,
    entity_type VARCHAR(80) NOT NULL,
    entity_id BIGINT NULL,
    action VARCHAR(80) NOT NULL,
    message VARCHAR(700) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_audit_tenant
        FOREIGN KEY (tenant_id) REFERENCES tenants(tenant_id)
        ON DELETE CASCADE,
    CONSTRAINT fk_audit_user
        FOREIGN KEY (user_id) REFERENCES users(user_id)
        ON DELETE SET NULL,
    INDEX idx_audit_tenant_date (tenant_id, created_at)
) ENGINE=InnoDB;
