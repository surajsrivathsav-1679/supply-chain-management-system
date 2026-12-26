-- ============================================================
-- Supply Chain Management System - Database Schema
-- Based on NHCE CSE Mini-Project Report (Chapters 5, 6, 7, 9)
-- Database: supply_chain_db
-- ============================================================

CREATE DATABASE IF NOT EXISTS supply_chain_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE supply_chain_db;

-- 1. Suppliers Table (exact columns from report + SRM fields)
CREATE TABLE IF NOT EXISTS suppliers (
    supplier_id INT PRIMARY KEY AUTO_INCREMENT,
    supplier_name VARCHAR(100) NOT NULL,
    contact_person VARCHAR(100),
    phone VARCHAR(20),
    email VARCHAR(100),
    location VARCHAR(100),
    rating DECIMAL(3,2) DEFAULT 4.00,
    compliance_status ENUM('COMPLIANT', 'PENDING_REVIEW', 'NON_COMPLIANT') DEFAULT 'COMPLIANT',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_supplier_rating CHECK (rating >= 0.00 AND rating <= 5.00),
    INDEX idx_supplier_name (supplier_name)
) ENGINE=InnoDB;

-- 2. Manufacturers Table (exact columns from report)
CREATE TABLE IF NOT EXISTS manufacturers (
    manufacturer_id INT PRIMARY KEY AUTO_INCREMENT,
    manufacturer_name VARCHAR(100) NOT NULL,
    contact_person VARCHAR(100),
    phone VARCHAR(20),
    email VARCHAR(100),
    factory_location VARCHAR(100),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_manufacturer_name (manufacturer_name)
) ENGINE=InnoDB;

-- 3. Products / Inventory Table (exact columns from report + SKU/category/reorder)
CREATE TABLE IF NOT EXISTS products (
    product_id INT PRIMARY KEY AUTO_INCREMENT,
    sku VARCHAR(40) UNIQUE,
    product_name VARCHAR(100) NOT NULL,
    category VARCHAR(60) DEFAULT 'General',
    supplier_id INT NOT NULL,
    manufacturer_id INT NOT NULL,
    cost DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    quantity INT NOT NULL DEFAULT 0,
    reorder_level INT NOT NULL DEFAULT 25,
    dispatch_date DATE,
    archived BOOLEAN NOT NULL DEFAULT FALSE,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT chk_product_cost CHECK (cost >= 0),
    CONSTRAINT chk_product_qty CHECK (quantity >= 0),
    CONSTRAINT chk_product_reorder CHECK (reorder_level >= 0),
    FOREIGN KEY (supplier_id) REFERENCES suppliers(supplier_id) ON DELETE CASCADE,
    FOREIGN KEY (manufacturer_id) REFERENCES manufacturers(manufacturer_id) ON DELETE CASCADE,
    INDEX idx_product_name (product_name),
    INDEX idx_product_supplier (supplier_id),
    INDEX idx_product_manufacturer (manufacturer_id),
    INDEX idx_product_archived (archived)
) ENGINE=InnoDB;

-- 4. Retailers Table (exact columns from report)
CREATE TABLE IF NOT EXISTS retailers (
    retailer_id INT PRIMARY KEY AUTO_INCREMENT,
    retailer_name VARCHAR(100) NOT NULL,
    contact_person VARCHAR(100),
    phone VARCHAR(20),
    email VARCHAR(100),
    store_location VARCHAR(100),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_retailer_name (retailer_name)
) ENGINE=InnoDB;

-- 5. Users Table (Role-based authentication)
CREATE TABLE IF NOT EXISTS users (
    user_id INT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) NOT NULL UNIQUE,
    password_hash CHAR(64) NOT NULL,
    salt VARCHAR(40) NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(100),
    role ENUM('ADMIN', 'MANAGER', 'SUPPLIER', 'RETAILER') NOT NULL,
    supplier_id INT NULL,
    retailer_id INT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (supplier_id) REFERENCES suppliers(supplier_id) ON DELETE SET NULL,
    FOREIGN KEY (retailer_id) REFERENCES retailers(retailer_id) ON DELETE SET NULL,
    INDEX idx_users_role (role)
) ENGINE=InnoDB;

-- 6. Orders Table (End-to-end order lifecycle management)
CREATE TABLE IF NOT EXISTS orders (
    order_id INT PRIMARY KEY AUTO_INCREMENT,
    order_code VARCHAR(30) NOT NULL UNIQUE,
    product_id INT NOT NULL,
    retailer_id INT NOT NULL,
    supplier_id INT NOT NULL,
    quantity INT NOT NULL,
    unit_price DECIMAL(10,2) NOT NULL,
    total_amount DECIMAL(12,2) NOT NULL,
    status ENUM('PENDING', 'APPROVED', 'DISPATCHED', 'IN_TRANSIT', 'DELIVERED', 'CANCELLED') NOT NULL DEFAULT 'PENDING',
    order_date DATE NOT NULL,
    expected_delivery DATE,
    notes VARCHAR(255),
    created_by VARCHAR(50),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_order_qty CHECK (quantity > 0),
    FOREIGN KEY (product_id) REFERENCES products(product_id) ON DELETE CASCADE,
    FOREIGN KEY (retailer_id) REFERENCES retailers(retailer_id) ON DELETE CASCADE,
    FOREIGN KEY (supplier_id) REFERENCES suppliers(supplier_id) ON DELETE CASCADE,
    INDEX idx_order_status (status),
    INDEX idx_order_date (order_date)
) ENGINE=InnoDB;

-- 7. Shipments & Logistics Tracking Table
CREATE TABLE IF NOT EXISTS shipments (
    shipment_id INT PRIMARY KEY AUTO_INCREMENT,
    tracking_number VARCHAR(40) NOT NULL UNIQUE,
    order_id INT NULL,
    product_id INT NOT NULL,
    quantity INT NOT NULL,
    origin VARCHAR(120) NOT NULL,
    destination VARCHAR(120) NOT NULL,
    carrier VARCHAR(80) NOT NULL DEFAULT 'Express Freight',
    status ENUM('PREPARING', 'DISPATCHED', 'IN_TRANSIT', 'DELIVERED', 'DELAYED') NOT NULL DEFAULT 'PREPARING',
    dispatch_date DATE NOT NULL,
    estimated_arrival DATE,
    actual_arrival DATE NULL,
    remarks VARCHAR(255),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_shipment_qty CHECK (quantity > 0),
    FOREIGN KEY (order_id) REFERENCES orders(order_id) ON DELETE SET NULL,
    FOREIGN KEY (product_id) REFERENCES products(product_id) ON DELETE CASCADE,
    INDEX idx_shipment_status (status),
    INDEX idx_shipment_tracking (tracking_number)
) ENGINE=InnoDB;

-- 8. Inventory History / Old Inventory Audit Table
CREATE TABLE IF NOT EXISTS inventory_history (
    history_id INT PRIMARY KEY AUTO_INCREMENT,
    product_id INT NULL,
    product_name VARCHAR(100) NOT NULL,
    company VARCHAR(100),
    action_type ENUM('ADD', 'UPDATE', 'DISPATCH', 'ORDER_DEDUCT', 'ORDER_RESTORE', 'RESTOCK', 'ARCHIVE', 'RESTORE', 'DELETE') NOT NULL,
    quantity_change INT NOT NULL DEFAULT 0,
    previous_qty INT NOT NULL DEFAULT 0,
    new_qty INT NOT NULL DEFAULT 0,
    remarks VARCHAR(255),
    performed_by VARCHAR(50),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (product_id) REFERENCES products(product_id) ON DELETE SET NULL,
    INDEX idx_history_action (action_type),
    INDEX idx_history_created (created_at)
) ENGINE=InnoDB;

-- 9. Supplier Communication & Rating Log Table (SRM)
CREATE TABLE IF NOT EXISTS supplier_logs (
    log_id INT PRIMARY KEY AUTO_INCREMENT,
    supplier_id INT NOT NULL,
    log_type ENUM('EMAIL', 'CALL', 'MEETING', 'AUDIT', 'NOTE') NOT NULL DEFAULT 'NOTE',
    message TEXT NOT NULL,
    rating DECIMAL(3,2) NULL,
    logged_by VARCHAR(50),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (supplier_id) REFERENCES suppliers(supplier_id) ON DELETE CASCADE,
    INDEX idx_supplier_log_supplier (supplier_id)
) ENGINE=InnoDB;

-- Helpful SQL Views (Chapter 4.4 External Schema / View Level)
CREATE OR REPLACE VIEW v_product_details AS
SELECT
    p.product_id,
    p.sku,
    p.product_name,
    p.category,
    p.supplier_id,
    s.supplier_name,
    p.manufacturer_id,
    m.manufacturer_name,
    p.cost,
    p.quantity,
    p.reorder_level,
    (p.cost * p.quantity) AS inventory_value,
    p.dispatch_date,
    p.archived,
    CASE
        WHEN p.quantity = 0 THEN 'OUT_OF_STOCK'
        WHEN p.quantity <= p.reorder_level THEN 'LOW_STOCK'
        ELSE 'IN_STOCK'
    END AS stock_status
FROM products p
JOIN suppliers s ON p.supplier_id = s.supplier_id
JOIN manufacturers m ON p.manufacturer_id = m.manufacturer_id;

CREATE OR REPLACE VIEW v_low_stock_products AS
SELECT *
FROM v_product_details
WHERE archived = FALSE AND quantity <= reorder_level;
