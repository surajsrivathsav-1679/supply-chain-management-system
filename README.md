# Supply Chain Management System (Java Swing + MySQL)

A complete desktop **Supply Chain Management System** built with **Java Swing**, **JDBC**, and **MySQL**, implemented from the NHCE Department of CSE Mini-Project Report.

## Features Implemented

### Core Modules & Architecture
- **Three-Tier + MVC Architecture**:
  - **Presentation Layer (`ui`)**: Clean, modern Java Swing GUI organized in a role-based `JTabbedPane`.
  - **Business / Data Access Layer (`dao`, `model`, `util`)**: Generic `CrudRepository<T>`, OOP inheritance (`SupplyChainEntity` → `Supplier`, `Manufacturer`, `Retailer`), validation rules, `PreparedStatement` queries, and atomic MySQL **transactions** (`COMMIT` / `ROLLBACK` / `FOR UPDATE`).
  - **Data Layer (`sql/schema.sql`, `sql/seed.sql`)**: Normalized MySQL schema `supply_chain_db` with foreign keys, check constraints, indexes, and SQL views (`v_product_details`, `v_low_stock_products`).
- **Role-Based Access Control (RBAC)**:
  - `LoginSelection` landing page + `LoginPage` authentication with **salted SHA-256** hashed passwords.
  - Scoped views for **Admin**, **Manager**, **Supplier**, and **Retailer**.
- **Operations Dashboard & Analytics**:
  - Live KPI cards (Active SKUs, Inventory Value, Low Stock Alerts, Active Orders, Shipments In Transit, Network Partners).
  - Custom painted **Java2D bar charts** for orders and shipments by status.
  - Low-stock & replenishment alerts table + **CSV analytics export**.
- **Inventory / Products Management**:
  - Full CRUD, search by ID / SKU / Name / Supplier / Manufacturer.
  - Filter views: **Active Inventory**, **Low Stock Only**, **Old / Archived Inventory**, and **All Products**.
  - **Send / Dispatch Stock** workflow (atomic transaction: deducts stock, creates a shipment with tracking number, records audit history).
  - **Print** tables and **Export CSV** reports.
- **Supplier Relationship Management (SRM)**:
  - Full CRUD for Suppliers with ratings (`0.00–5.00`) and compliance status.
  - **Communication & Rating Logs** modal (Email / Call / Meeting / Audit / Note history).
- **Manufacturers & Retailers Management**:
  - Full CRUD, live search, and CSV export.
- **Order Lifecycle Management**:
  - Transactional order placement (locks & verifies available stock, deducts stock, calculates total, records audit trail).
  - Lifecycle transitions: `PENDING → APPROVED → DISPATCHED → IN_TRANSIT → DELIVERED / CANCELLED`.
  - Auto-creates a Shipment record on `DISPATCHED`; automatically restores reserved stock on `CANCELLED`.
- **Shipment & Logistics Tracking**:
  - Tracks carrier, origin, destination, dispatch date, ETA, actual delivery date, and status (`PREPARING`, `DISPATCHED`, `IN_TRANSIT`, `DELIVERED`, `DELAYED`).
  - Syncs linked order status on `IN_TRANSIT` and `DELIVERED`.
- **Audit History & Old Inventory Log**:
  - Complete audit log of `ADD`, `RESTOCK`, `UPDATE`, `DISPATCH`, `ORDER_DEDUCT`, `ORDER_RESTORE`, `ARCHIVE`, `RESTORE`, and `DELETE` actions.
- **User Management (Admin Only)**:
  - Create users linked to Supplier/Retailer accounts, activate/deactivate accounts, and reset passwords.

---

## Project Structure

```text
├── config/
│   ├── db.properties              # Local JDBC URL, user, password
│   └── db.properties.example      # Template config
├── lib/
│   └── mysql-connector-j-9.5.0.jar
├── scripts/
│   ├── setup-db.sh                # Loads schema.sql + seed.sql into MySQL
│   ├── build.sh                   # Compiles all Java sources to out/
│   └── run.sh                     # Launches the desktop GUI
├── sql/
│   ├── schema.sql                 # Database, tables, constraints, views
│   └── seed.sql                   # Sample data & demo user accounts
└── src/supply/chain/management/
    ├── Main.java                  # Entry point
    ├── config/DatabaseConfig.java
    ├── dao/                       # JDBC repositories & transactional DAOs
    ├── exception/                 # ValidationException, DataAccessException
    ├── model/                     # Entities, enums, DTOs
    ├── test/ProjectSelfTest.java  # Unit & optional --db integration tests
    ├── ui/                        # Swing frames, dialogs, panels, theme
    └── util/                      # PasswordUtil, ValidationUtil, CsvExporter, AppLogger, SessionManager
```

---

## Setup & Run Instructions

### 1. Start MySQL & Import the Database
Make sure MySQL Server is running (e.g., via System Settings → MySQL on macOS), then run:

```bash
chmod +x scripts/*.sh
./scripts/setup-db.sh root
```

Or run manually in **MySQL Workbench**:
1. Open and execute `sql/schema.sql`.
2. Open and execute `sql/seed.sql`.

### 2. Configure Database Credentials
Edit [config/db.properties](config/db.properties) with your MySQL username and password (or override using environment variables `SCM_DB_URL`, `SCM_DB_USER`, `SCM_DB_PASSWORD`). You can also test/override credentials from the **Database Settings** button on the login screen.

### 3. Build & Run

```bash
./scripts/build.sh
./scripts/run.sh
```

> **Note:** `scripts/build.sh` and `scripts/run.sh` automatically pick up `/Library/Java/JavaVirtualMachines/temurin-25.jdk/Contents/Home` on this machine, or `JAVA_HOME` / system `java` elsewhere.

### 4. Demo Login Accounts

| Role | Username | Password | Scope |
|------|----------|----------|-------|
| Admin | `admin` | `admin123` | Full access including User Management |
| Manager | `manager` | `manager123` | All operations except User Management |
| Supplier | `supplier1` | `supplier123` | Scoped to *Global Supplies Inc.* |
| Retailer | `retailer1` | `retailer123` | Scoped to *City Retailers* |

---

## Running Tests

Offline unit tests (validation, password hashes, models, CSV escaping):
```bash
java -cp "out:lib/*" supply.chain.management.test.ProjectSelfTest
```

Include live MySQL integration tests (requires running MySQL + loaded `schema.sql` & `seed.sql`):
```bash
java -cp "out:lib/*" supply.chain.management.test.ProjectSelfTest --db
```

---

## Database Schema Highlights
Includes the exact tables and columns from Chapters 5, 6.2 & 7.1 of the project report (`suppliers`, `manufacturers`, `products`, `retailers`) extended cleanly with `users`, `orders`, `shipments`, `inventory_history`, and `supplier_logs`, plus two SQL reporting views (`v_product_details`, `v_low_stock_products`).
