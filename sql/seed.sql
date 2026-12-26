-- ============================================================
-- Supply Chain Management System - Sample Seed Data
-- Includes exact sample rows from Report Chapters 5 & 7.1
-- ============================================================

USE supply_chain_db;

-- Suppliers
INSERT INTO suppliers (supplier_name, contact_person, phone, email, location, rating, compliance_status) VALUES
('Global Supplies Inc.', 'John Doe', '123-456-7890', 'john@globalsupplies.com', 'New York', 4.80, 'COMPLIANT'),
('Alpha Traders', 'Jane Smith', '321-654-0987', 'jane@alphatraders.com', 'Los Angeles', 4.50, 'COMPLIANT'),
('ABC Materials', 'Raj Sharma', '9876543210', 'raj@abc.com', 'Hyderabad', 4.20, 'COMPLIANT');

-- Manufacturers
INSERT INTO manufacturers (manufacturer_name, contact_person, phone, email, factory_location) VALUES
('TechMakers Ltd.', 'Alice Brown', '555-234-5678', 'alice@techmakers.com', 'San Francisco'),
('Industrial Corp.', 'Bob White', '555-876-5432', 'bob@industrialcorp.com', 'Chicago'),
('Apex Dynamics', 'Vikram Rao', '555-332-9910', 'vikram@apexdynamics.com', 'Bangalore');

-- Products (includes Smartphone Model X, Wireless Headphones, Electric Motor, and low-stock demo rows)
INSERT INTO products (sku, product_name, category, supplier_id, manufacturer_id, cost, quantity, reorder_level, dispatch_date, archived) VALUES
('SKU-1001', 'Smartphone Model X', 'Electronics', 1, 1, 450.00, 1500, 100, '2025-06-01', FALSE),
('SKU-1002', 'Wireless Headphones', 'Audio', 2, 2, 120.00, 3000, 200, '2025-06-10', FALSE),
('SKU-1003', 'Electric Motor', 'Industrial', 2, 1, 5000.00, 100, 25, '2025-06-15', FALSE),
('SKU-1004', 'Smartwatch Pro', 'Wearables', 1, 1, 220.00, 18, 50, '2025-06-18', FALSE),
('SKU-1005', 'USB-C Power Adapter', 'Accessories', 3, 3, 25.00, 12, 40, '2025-06-20', FALSE),
('SKU-1006', 'Old Circuit Board', 'Legacy', 3, 2, 15.00, 50, 10, '2024-11-10', TRUE);

-- Retailers
INSERT INTO retailers (retailer_name, contact_person, phone, email, store_location) VALUES
('City Retailers', 'Mark Green', '444-555-6666', 'mark@cityretailers.com', 'Miami'),
('Mall Traders', 'Laura Blue', '777-888-9999', 'laura@malltraders.com', 'Houston'),
('Metro Electronics', 'Priya Nair', '888-444-1212', 'priya@metroelec.com', 'Bengaluru');

-- Users (salted SHA-256: sha256(salt + ":" + password))
-- Demo credentials:
--   admin / admin123
--   manager / manager123
--   supplier1 / supplier123 (linked to Global Supplies Inc.)
--   retailer1 / retailer123 (linked to City Retailers)
INSERT INTO users (username, password_hash, salt, full_name, email, role, supplier_id, retailer_id, active) VALUES
('admin', '7138df12dde72e53d0692f962f4a3c10799dbff98ead2d735000f8681dece40c', 'scm_salt_admin_01', 'System Administrator', 'admin@scm.local', 'ADMIN', NULL, NULL, TRUE),
('manager', '3ce6c1ac241ac2b619ebfc9d3640a4b3ac8c18e726222f48a30926d74f1a3220', 'scm_salt_mgr_02', 'Supply Chain Manager', 'manager@scm.local', 'MANAGER', NULL, NULL, TRUE),
('supplier1', '335ca02ccc2caf92f9609c353c85757ca402b970f3fe6aa358338d6f5f7ef868', 'scm_salt_sup_03', 'John Doe (Global Supplies)', 'john@globalsupplies.com', 'SUPPLIER', 1, NULL, TRUE),
('retailer1', '607941b10b3797b93d0793213e98f4f668b8204738c097f2982b50dd37310a85', 'scm_salt_ret_04', 'Mark Green (City Retailers)', 'mark@cityretailers.com', 'RETAILER', NULL, 1, TRUE);

-- Sample Orders
INSERT INTO orders (order_code, product_id, retailer_id, supplier_id, quantity, unit_price, total_amount, status, order_date, expected_delivery, notes, created_by) VALUES
('ORD-2026-001', 1, 1, 1, 50, 450.00, 22500.00, 'DELIVERED', '2026-11-12', '2026-11-18', 'Quarterly flagship restock', 'retailer1'),
('ORD-2026-002', 2, 2, 2, 120, 120.00, 14400.00, 'IN_TRANSIT', '2026-12-18', '2026-12-28', 'Holiday retail promotion', 'manager'),
('ORD-2026-003', 3, 3, 2, 10, 5000.00, 50000.00, 'APPROVED', '2026-12-22', '2027-01-03', 'Industrial unit order', 'admin'),
('ORD-2026-004', 4, 1, 1, 8, 220.00, 1760.00, 'PENDING', '2026-12-25', '2027-01-05', 'Priority restock requested', 'retailer1');

-- Sample Shipments
INSERT INTO shipments (tracking_number, order_id, product_id, quantity, origin, destination, carrier, status, dispatch_date, estimated_arrival, actual_arrival, remarks) VALUES
('TRK-900101', 1, 1, 50, 'New York Warehouse', 'Miami Store', 'BlueDart Logistics', 'DELIVERED', '2026-11-13', '2026-11-18', '2026-11-17', 'Delivered ahead of schedule'),
('TRK-900102', 2, 2, 120, 'Los Angeles Hub', 'Houston Store', 'DHL Freight', 'IN_TRANSIT', '2026-12-19', '2026-12-28', NULL, 'In transit via Dallas sorting center'),
('TRK-900103', 3, 3, 10, 'Chicago Factory', 'Bengaluru Depot', 'FedEx Cargo', 'DELAYED', '2026-12-23', '2026-12-29', NULL, 'Customs clearance hold');

-- Sample Inventory History / Audit Log
INSERT INTO inventory_history (product_id, product_name, company, action_type, quantity_change, previous_qty, new_qty, remarks, performed_by) VALUES
(1, 'Smartphone Model X', 'Global Supplies Inc.', 'ADD', 1550, 0, 1550, 'Initial stock intake', 'admin'),
(1, 'Smartphone Model X', 'Global Supplies Inc.', 'ORDER_DEDUCT', -50, 1550, 1500, 'Deducted for order ORD-2026-001', 'retailer1'),
(2, 'Wireless Headphones', 'Alpha Traders', 'ADD', 3120, 0, 3120, 'Initial batch received', 'manager'),
(2, 'Wireless Headphones', 'Alpha Traders', 'ORDER_DEDUCT', -120, 3120, 3000, 'Deducted for order ORD-2026-002', 'manager'),
(6, 'Old Circuit Board', 'ABC Materials', 'ARCHIVE', 0, 50, 50, 'Moved legacy SKU to Old Inventory', 'admin');

-- Sample Supplier Communication Logs
INSERT INTO supplier_logs (supplier_id, log_type, message, rating, logged_by) VALUES
(1, 'AUDIT', 'Annual ISO quality & compliance audit passed with zero defects.', 4.80, 'admin'),
(1, 'EMAIL', 'Confirmed Q1 2027 allocation for Smartphone Model X.', 4.80, 'manager'),
(2, 'CALL', 'Discussed expedited shipping SLA for Electric Motor orders.', 4.50, 'manager'),
(3, 'MEETING', 'Reviewed replenishment schedule for USB-C Power Adapters.', 4.20, 'admin');
