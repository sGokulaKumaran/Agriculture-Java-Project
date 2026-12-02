<div align="center">

![VayalHub — Direct Farm-to-Customer Agriculture Marketplace](docs/assets/hero-vayalhub.svg)

# VayalHub — Agriculture Product Selling System

**A full-stack direct farm-to-customer agricultural marketplace connecting verified Farmers, Customers, and Platform Administrators.**

[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4.4-6DB33F?style=flat-square&logo=springboot&logoColor=white)](docs/tech-stack-and-tools.md)
[![Java](https://img.shields.io/badge/Java-21%20Bytecode-ED8B00?style=flat-square&logo=openjdk&logoColor=white)](docs/tech-stack-and-tools.md)
[![React](https://img.shields.io/badge/React-19%20%2B%20TypeScript-61DAFB?style=flat-square&logo=react&logoColor=black)](docs/tech-stack-and-tools.md)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-18-4169E1?style=flat-square&logo=postgresql&logoColor=white)](docs/architecture.md)
[![Tailwind CSS](https://img.shields.io/badge/Tailwind%20CSS-v4-06B6D4?style=flat-square&logo=tailwindcss&logoColor=white)](docs/frontend-flow.md)

[Architecture & DB Schema](docs/architecture.md) · [Interactive HTML Explorer](docs/interactive-explorer.html) · [Fork & Step-by-Step Setup](docs/fork-and-setup-guide.md) · [File & Function Guide](docs/folder-and-file-guide.md)

</div>

---

## What VayalHub Does (At a Glance — Zero Jargon)

Think of **VayalHub** as a direct-from-farm digital harvest market where **middlemen are removed**:

1. **Farmers (`Farmer Studio`)** publish freshly harvested crops with `₹` pricing, agricultural units (`kg`, `g`, `quintal`, `litre`, `dozen`, `pack`), stock quantity, and live photo previews—then confirm, ship, and deliver incoming customer orders.
2. **Customers (`Storefront`)** search crops in real time, filter by category or in-stock status, check farm origin details, add items up to available stock limits, and pay via **Cash on Delivery (`COD`)** or **Simulated UPI/Card (`ONLINE_SIMULATED`)**. Even if one basket contains produce from multiple farms, checkout splits it automatically into one dedicated order per farmer while sharing one batch receipt ID.
3. **Administrators (`Admin Console`)** monitor platform revenue & order analytics, enable/disable user accounts safely, manage crop categories, moderate product visibility, and oversee every order across the marketplace.

> **Interactive Architecture & Call-Graph Explorer:** Want to click through any workflow step-by-step and watch exactly which React component calls which Axios API and Spring Boot controller/service method? Open **[`docs/interactive-explorer.html`](docs/interactive-explorer.html)** *(clone locally & open in your browser)*!

---

## Live Application Walkthroughs (Captured from Chrome)

| Customer Flow: Search → Cart → Multi-Farmer Checkout → Orders | Farmer & Admin Flow: Listings → Order Ship → Platform Oversight |
| :---: | :---: |
| ![VayalHub Customer Walkthrough Demo](docs/assets/demo-customer-flow.gif) | ![VayalHub Farmer & Admin Walkthrough Demo](docs/assets/demo-farmer-admin-flow.gif) |

---

## Interactive Quick Peek (Expand Any Section)

<details>
<summary><strong>1. Built-In Demo Accounts (Seeded Automatically on First Run)</strong></summary>

| Role | Email | Password | Landing Workspace |
| :--- | :--- | :--- | :--- |
| **Customer** | `customer@vayalhub.com` | `Customer@123` | `/` — Browse, Cart, Checkout, Order History |
| **Farmer** | `farmer@vayalhub.com` | `Farmer@123` | `/farmer` — Farmer Studio & Incoming Orders |
| **Admin** | `admin@vayalhub.com` | `Admin@123` | `/admin` — Stats, Users, Categories, Products, Orders |

*(Public registration at `/register` permits `CUSTOMER` and `FARMER` signups only; `ADMIN` signup is blocked server-side for security.)*

</details>

<details>
<summary><strong>2. 60-Second Local Launch Commands (PostgreSQL + Spring Boot + React)</strong></summary>

*New to setting up Java, Node.js, IntelliJ IDEA, VS Code, or pgAdmin 4? Follow the beginner-friendly walkthrough with screenshots in **[`docs/fork-and-setup-guide.md`](docs/fork-and-setup-guide.md)**.*

```powershell
# 1. Create database once in PostgreSQL / pgAdmin 4:
#    CREATE DATABASE vayalhub_db;

# 2. Start Backend (http://localhost:8080 · Swagger UI: /swagger-ui.html)
cd backend
$env:DB_PASSWORD="your_postgres_password"   # optional if password is "postgres" or in backend/.env
.\mvnw.cmd spring-boot:run

# 3. Install & Start Frontend in a second terminal (http://localhost:5173)
cd ..\frontend
npm install
npm run dev
```

</details>

<details>
<summary><strong>3. Role Tour & Core Engineering Highlights</strong></summary>

- **Stateless JWT + BCrypt Auth:** Every login issues a signed 24-hour HS256 JWT; Axios injects `Authorization: Bearer` automatically and clears stale sessions cleanly on `401`.
- **Anti-Oversell Row Locking (`PESSIMISTIC_WRITE`):** Checkout sorts cart item IDs ascending to prevent deadlocks, acquires PostgreSQL `SELECT ... FOR UPDATE` locks via `ProductRepository.findByIdForUpdate`, and calls `EntityManager.refresh()` before deducting stock.
- **Price & Name Snapshotting:** `order_items` captures `product_name`, `unit`, and `unit_price` at checkout so future farmer price edits never alter historical invoices.
- **Cancel Stock Restoration:** Cancelling a `PLACED` (customer) or `PLACED`/`CONFIRMED` (farmer/admin) order restores exact inventory quantities and re-enables product visibility automatically.

</details>

---

## Complete Documentation Guides (`docs/`)

Every concept requested—architecture, mechanisms, functionalities, folder structure, file & function use-cases, backend/frontend execution flows, and local setup—has its own clean guide:

| Guide | What You Will Learn Inside | Best For |
| :--- | :--- | :--- |
| **[Architecture & Database Schema](docs/architecture.md)** | 3-tier system diagram, animated [`architecture-flow.svg`](docs/assets/architecture-flow.svg), PostgreSQL 7-table ER schema, Role Permission Matrix | Understanding the big picture in 2 minutes |
| **[Folder Structure, Every File & Function Guide](docs/folder-and-file-guide.md)** | Full project tree + **all 72 backend main files, 5 test suites & 41 frontend files** with roles, functions & use-cases | Knowing what every single file in this repo does |
| **[Backend Execution Flow](docs/backend-flow.md)** | Package-by-package Spring Boot trace (`config` → `security` → `controller` → `service/impl` → `repository`) with exact method call chains | Tracing Java functions from endpoint to SQL |
| **[Frontend Execution Flow](docs/frontend-flow.md)** | React routing, `ProtectedRoute`, Context race guards (`sessionEpochRef`, `requestSeqRef`), hooks & UI-to-API call map | Understanding every React page, modal & state hook |
| **[End-to-End Request Lifecycle](docs/request-lifecycle.md)** | Concrete 8-step request round trip + all 4 traffic directions & error short-circuits with [`request-lifecycle.svg`](docs/assets/request-lifecycle.svg) | Tracking a single HTTP click in both directions |
| **[Mechanisms & Workflows](docs/mechanisms-and-workflows.md)** | Deep dive into JWT security, `PESSIMISTIC_WRITE` locks, multi-farmer splitting, `COD` vs Online Pay & [`order-lifecycle.svg`](docs/assets/order-lifecycle.svg) | Understanding *why* backend/frontend safeguards work |
| **[Tech Stack & Tools Inventory](docs/tech-stack-and-tools.md)** | Exact verified versions for Spring Boot `3.4.4`, Java `21`, React `19`, Vite `8`, Tailwind `4`, PostgreSQL `18`, Lombok, JJWT, Springdoc | Evaluating libraries, versions & ports |
| **[Fork & Step-by-Step Local Setup Guide](docs/fork-and-setup-guide.md)** | Download links (`Node/npm`, `VS Code`, `IntelliJ IDEA`, `PostgreSQL/pgAdmin`), **IntelliJ Env Variable & pgAdmin UI screenshots**, table creation & troubleshooting | Setting up a fresh fork on a new laptop without errors |
| **[REST API & Testing Reference](docs/api-and-setup.md)** | Complete 33-endpoint API matrix, environment variable table, Swagger UI steps, Maven (`.\mvnw.cmd test`) & Vite (`npm run lint`, `build`) checks | Integrating, testing & verifying builds |
| **[Interactive HTML Flow Explorer](docs/interactive-explorer.html)** | Clickable browser tool letting you step through Customer, Farmer, Admin & Auth workflows layer-by-layer | Visual learners exploring callers, callees & JSON |

---

## Automated Verification Commands

```powershell
# Run Backend Integration Tests (11 tests across 5 suites using H2 PostgreSQL mode)
Push-Location backend; .\mvnw.cmd -B test; Pop-Location

# Run Frontend ESLint, TypeScript check & Vite Production Build
Push-Location frontend; npm run lint; if ($LASTEXITCODE -eq 0) { npm run build }; Pop-Location
```
