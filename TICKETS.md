# Project Tickets

- **Project Path:** `e:\My projects\Agriculture College Project\Agriculture-Java-Project`
- **Spec / Plan Source:** `C:\Users\gokul\.gemini\antigravity\brain\4bf63c66-51ac-4dec-b76f-745d78cfc1a0\implementation_plan.md` & User Project Documentation v1.0
- **Active Ticket:** `None`
- **Paused Ticket:** `None`
- **Next Up:** `T-002`

## Ticket Overview

| ID | Status | Title | Depends On |
| :--- | :--- | :--- | :--- |
| T-001 | `[x]` | Clean up legacy files and set up Spring Boot 3.4 + PostgreSQL + Vite Tailwind foundation | None |
| T-002 | `[ ]` | Implement core entities, JWT security, exception handling, and Auth/Profile APIs | T-001 |
| T-003 | `[ ]` | Implement Categories, Products CRUD, catalog search/filter, and demo seeding | T-002 |
| T-004 | `[ ]` | Implement Cart system, multi-farmer Order checkout, stock consistency, and lifecycle APIs | T-003 |
| T-005 | `[ ]` | Implement Admin analytics and User/Category/Product/Order oversight APIs | T-004 |
| T-006 | `[ ]` | Build Frontend API client, Auth/Cart contexts, protected routes, and Auth/Profile UI | T-002 |
| T-007 | `[ ]` | Build Customer Marketplace, Product Details, Cart, Checkout, and Order History UI | T-004, T-006 |
| T-008 | `[ ]` | Build Farmer Dashboard and Admin Dashboard UI | T-005, T-007 |
| T-009 | `[ ]` | Author README.md + docs/*.md suite with animated SVGs and captured app demo GIFs | T-008 |

> Status Legend: `[ ]` Pending | `[~]` In Progress | `[x]` Done | `[!]` Revision

---

## Ticket Details

### T-001: Clean up legacy files and set up Spring Boot 3.4 + PostgreSQL + Vite Tailwind foundation
- **Status:** `[x]` Done
- **Depends On:** None
- **Context Pointers:**
  - `target/`, `backend/target/`, `backend/MISSION.md`, `backend/assets/`, `backend/lessons/`, `backend/reference/`, `backend/src/main/resources/templates/`
  - `backend/pom.xml`, `backend/src/main/resources/application.properties`, `backend/src/main/java/com/app/agriven/**`
  - `frontend/package.json`, `frontend/vite.config.ts`, `frontend/index.html`, `frontend/src/index.css`
- **Functionality & Scope:**
  - Delete all approved unwanted legacy files: root `target/`, `backend/target/`, `backend/MISSION.md`, `backend/assets/`, `backend/lessons/`, `backend/reference/`, `backend/src/main/resources/templates/`, `Role.java`, `EmailUtil.java`, `FileUploadUtil.java`, `PaymentController.java`, `frontend/README.md`, `frontend/public/favicon.svg`, `frontend/public/icons.svg`, `frontend/src/assets/*`, and `frontend/src/App.css`.
  - Rebuild `backend/pom.xml` on Spring Boot `3.4.4`, Java 21 bytecode, Lombok `1.18.46`, PostgreSQL driver, Spring Security, Validation, JPA, Web, JJWT `0.11.5`, `springdoc-openapi-starter-webmvc-ui` `2.8.5`, and H2 (`test` scope).
  - Fix package headers in retained Java stubs from `com.yourcompany.asps...` to `com.app.agriven...` so compilation succeeds cleanly.
  - Configure PostgreSQL datasource (`vayalhub_db`, `spring.application.name=vayalhub`) and JWT/CORS properties in `application.properties`, plus H2 PostgreSQL-mode `src/test/resources/application-test.properties`.
  - Install `react-router-dom`, `axios`, `lucide-react`, `tailwindcss`, and `@tailwindcss/vite` in `frontend/` and configure clean VayalHub HTML/CSS starter.
- **Acceptance Criteria:**
  - All listed unwanted files are removed and no `com.yourcompany.asps` package declarations remain.
  - `.\backend\mvnw.cmd test` passes `AgrivenApplicationTests.contextLoads` under the `test` profile.
  - `npm run lint` and `npm run build` pass in `frontend/`.
- **Notes:** Completed. Branded app as **VayalHub** (`vayalhub_db` default DB). Deleted all approved legacy files and empty `util` dir; updated `backend/pom.xml` (Spring Boot 3.4.4 + Lombok 1.18.46 + PostgreSQL + H2 test), fixed package headers across all 48 retained Java stub files, added `backend/.env.example`, `backend/src/test/resources/application-test.properties`, `frontend/.env.example`, `frontend/public/vayalhub-logo.svg`, and installed frontend dependencies (`react-router-dom`, `axios`, `lucide-react`, `tailwindcss`, `@tailwindcss/vite`). Verified `mvnw.cmd test` (1/1 passed), `npm run lint` (exit 0), and `npm run build` (built cleanly in 324ms).

### T-002: Implement core entities, JWT security, exception handling, and Auth/Profile APIs
- **Status:** `[ ]` Pending
- **Depends On:** T-001
- **Context Pointers:**
  - `backend/src/main/java/com/app/agriven/entity/User.java`, `enums/UserRole.java`, `enums/OrderStatus.java`, `enums/PaymentStatus.java`
  - `backend/src/main/java/com/app/agriven/security/*`, `config/*`, `exception/*`, `controller/AuthController.java`, `controller/UserController.java`
  - Project Doc Sections 5.1, 7, 9
- **Functionality & Scope:**
  - Implement `UserRole`, `OrderStatus`, `PaymentMethod`, `PaymentStatus` enums and `User` JPA entity (`name`, `email`, `password`, `role`, `phone`, `address`, `farmName`, `active`, `createdAt`).
  - Implement `ApiResponse`, `GlobalExceptionHandler`, `CustomAuthException`, `ResourceNotFoundException`, and `BadRequestException`.
  - Implement BCrypt password encoding, stateless `JwtUtil`, `JwtAuthFilter`, `UserDetailsServiceImpl`, `CorsConfig` (`localhost:5173`), `SecurityConfig`, and `SwaggerConfig` (Bearer JWT scheme).
  - Implement `AuthController` (`POST /api/auth/register` restricted to `CUSTOMER` and `FARMER`, `POST /api/auth/login`), `UserController` (`GET /api/users/me`, `PUT /api/users/me`), and startup seeding for Admin (`admin@agriven.com`) and the 7 default categories.
- **Acceptance Criteria:**
  - Registration hashes passwords with BCrypt, prevents duplicate emails, and rejects public `ADMIN` role selection.
  - Login returns a valid JWT accepted by `/api/users/me`; unauthenticated requests to protected endpoints return `401`.
  - MockMvc integration tests verify auth, role restrictions, and profile updates.
- **Notes:** Pending.

### T-003: Implement Categories, Products CRUD, catalog search/filter, and demo seeding
- **Status:** `[ ]` Pending
- **Depends On:** T-002
- **Context Pointers:**
  - `backend/src/main/java/com/app/agriven/entity/Category.java`, `entity/Product.java`, `repository/*`, `service/*`, `controller/ProductController.java`
  - Project Doc Sections 5.2, 5.3, 5.8, 9
- **Functionality & Scope:**
  - Implement `Category` entity/repository/service and public `CategoryController` (`GET /api/categories`).
  - Implement `Product` entity (`farmer`, `category`, `name`, `price`, `unit`, `availableQuantity`, `description`, `imageUrl`, `available`, timestamps) and `ProductRepository` query methods.
  - Implement `ProductController` & `ProductService`: public `GET /api/products` (with optional `search`, `categoryId`, `inStockOnly`), `GET /api/products/{id}`, and `ROLE_FARMER` CRUD (`GET /api/farmer/products`, `POST /api/farmer/products`, `PUT /api/farmer/products/{id}`, `DELETE /api/farmer/products/{id}`) enforcing farmer ownership.
  - Seed sample demo Farmer, Customer, and starter products when `products` is empty.
- **Acceptance Criteria:**
  - Public catalog supports search by name and filter by category without login.
  - Farmers can create, update, and delete only their own products (`403`/`404` on other farmers' products).
  - Backend integration tests verify catalog search/filter and farmer ownership enforcement.
- **Notes:** Pending.

### T-004: Implement Cart system, multi-farmer Order checkout, stock consistency, and lifecycle APIs
- **Status:** `[ ]` Pending
- **Depends On:** T-003
- **Context Pointers:**
  - `backend/src/main/java/com/app/agriven/entity/Cart.java`, `CartItem.java`, `Order.java`, `OrderItem.java`
  - `backend/src/main/java/com/app/agriven/controller/CartController.java`, `OrderController.java`, `service/impl/*`
  - Project Doc Sections 5.5, 5.6, 5.7, 9
- **Functionality & Scope:**
  - Implement `Cart` and `CartItem` persistence + `CartController` (`GET /api/cart`, `POST /api/cart/items`, `PUT /api/cart/items/{itemId}`, `DELETE /api/cart/items/{itemId}`, `DELETE /api/cart`) with stock validation and computed subtotals/total.
  - Implement `Order` and `OrderItem` entities (`checkoutBatchId`, `customer`, `farmer`, `totalAmount`, `status`, `paymentMethod`, `paymentStatus`, `shippingAddress`, `contactPhone`).
  - Implement `@Transactional` `OrderService.checkout(...)`: validate non-empty cart and sufficient stock, split cart items into one `Order` per Farmer, set `COD -> PENDING` or `ONLINE_SIMULATED -> PAID`, deduct product stock, and clear cart.
  - Implement customer endpoints (`POST /api/orders/checkout`, `GET /api/orders/my`, `GET /api/orders/{id}`, `PATCH /api/orders/{id}/cancel` restoring stock when `PLACED`) and farmer endpoints (`GET /api/farmer/orders`, `PATCH /api/farmer/orders/{id}/status` enforcing `PLACED -> CONFIRMED -> SHIPPED -> DELIVERED` or `CANCELLED` with stock restoration).
- **Acceptance Criteria:**
  - Multi-farmer cart splits into separate per-farmer orders cleanly in one transaction, clears cart, and decrements product stock accurately.
  - Insufficient stock fails checkout atomically without partial writes.
  - Order cancellation restores product stock; integration tests cover all transitions and edge cases.
- **Notes:** Pending.

### T-005: Implement Admin analytics and User/Category/Product/Order oversight APIs
- **Status:** `[ ]` Pending
- **Depends On:** T-004
- **Context Pointers:**
  - `backend/src/main/java/com/app/agriven/controller/AdminController.java`, `service/AdminService.java`, `dto/response/AdminStatsResponse.java`
  - Project Doc Sections 5.4, 5.8, 7
- **Functionality & Scope:**
  - Implement `AdminController` & `AdminService` restricted to `ROLE_ADMIN`:
    - `GET /api/admin/stats` (totalUsers, totalFarmers, totalCustomers, totalProducts, totalOrders, totalSales excluding cancelled orders, ordersByStatus).
    - `GET /api/admin/users` & `PATCH /api/admin/users/{id}/status` (toggle active flag for non-admin users).
    - `POST /api/admin/categories`, `PUT /api/admin/categories/{id}`, `DELETE /api/admin/categories/{id}` (safe conflict guard if products exist).
    - `GET /api/admin/products`, `PATCH /api/admin/products/{id}/availability`, `DELETE /api/admin/products/{id}`.
    - `GET /api/admin/orders`, `PATCH /api/admin/orders/{id}/status`.
- **Acceptance Criteria:**
  - Non-admin roles receive `403 Forbidden` on `/api/admin/**`.
  - Dashboard stats match actual database counts and revenue totals; integration tests pass.
- **Notes:** Pending.

### T-006: Build Frontend API client, Auth/Cart contexts, protected routes, and Auth/Profile UI
- **Status:** `[ ]` Pending
- **Depends On:** T-002
- **Context Pointers:**
  - `frontend/src/api/*`, `frontend/src/context/*`, `frontend/src/components/*`, `frontend/src/pages/LoginPage.tsx`, `RegisterPage.tsx`, `ProfilePage.tsx`, `App.tsx`
  - Project Doc Sections 5.1, 8
- **Functionality & Scope:**
  - Build typed API client (`axios`) with JWT header attachment and 401 handling, TypeScript domain interfaces, `AuthContext`, `CartContext`, `ProtectedRoute`, `Navbar`, `Footer`, and toast/error feedback.
  - Build responsive `LoginPage` (with demo quick-fill hints), `RegisterPage` (Customer/Farmer selector with conditional `farmName`, client validation), and `ProfilePage` (edit name, phone, address, farmName).
- **Acceptance Criteria:**
  - Users can register (Customer/Farmer), log in, persist session across reloads, log out, and update their profile.
  - Role-restricted routes block unauthorized roles cleanly; `npm run lint` and `npm run build` pass.
- **Notes:** Pending.

### T-007: Build Customer Marketplace, Product Details, Cart, Checkout, and Order History UI
- **Status:** `[ ]` Pending
- **Depends On:** T-004, T-006
- **Context Pointers:**
  - `frontend/src/pages/MarketplacePage.tsx`, `ProductDetailsPage.tsx`, `CartPage.tsx`, `CheckoutPage.tsx`, `CustomerOrdersPage.tsx`
  - Project Doc Sections 5.3, 5.5, 5.6, 5.7, 8
- **Functionality & Scope:**
  - Build `MarketplacePage` with search bar, category filter chips, `₹{price} / {unit}` product cards, stock badges, and quick add-to-cart.
  - Build `ProductDetailsPage` with farm attribution, stock details, and quantity selector.
  - Build `CartPage` (increment/decrement/remove with stock checks, total summary) and `CheckoutPage` (address/phone prefilled, multi-farmer split notice, COD + interactive Simulated Online Payment form, confirmation screen).
  - Build `CustomerOrdersPage` showing order history, payment status badge, status progression bar, and cancel button for `PLACED` orders.
- **Acceptance Criteria:**
  - Full customer flow works end-to-end against live backend + PostgreSQL: browse → search/filter → cart → checkout → order history & stock decrement.
  - `npm run lint` and `npm run build` pass.
- **Notes:** Pending.

### T-008: Build Farmer Dashboard and Admin Dashboard UI
- **Status:** `[ ]` Pending
- **Depends On:** T-005, T-007
- **Context Pointers:**
  - `frontend/src/pages/FarmerDashboardPage.tsx`, `components/ProductFormModal.tsx`, `pages/AdminDashboardPage.tsx`
  - Project Doc Sections 5.2, 5.4, 5.8, 8
- **Functionality & Scope:**
  - Build `FarmerDashboardPage` with KPI cards, My Products CRUD table/grid, `ProductFormModal` (category selector, unit dropdown `kg/g/quintal/litre/dozen/pack`, Image URL input + sample preset picker + live image preview, availability toggle), and Farmer Orders tab with status transition buttons.
  - Build `AdminDashboardPage` with KPI summary cards and management tabs for Users, Categories (CRUD), Products, and Orders.
- **Acceptance Criteria:**
  - Farmer can add/edit/delete products with live image preview and advance customer order statuses.
  - Admin can view platform stats and manage users, categories, products, and orders.
  - `npm run lint`, `npm run build`, and live browser end-to-end verification pass against PostgreSQL.
- **Notes:** Pending.

### T-009: Author README.md + docs/*.md suite with animated SVGs and captured app demo GIFs
- **Status:** `[ ]` Pending
- **Depends On:** T-008
- **Context Pointers:**
  - `README.md`, `docs/tech-stack-and-tools.md`, `docs/architecture.md`, `docs/request-lifecycle.md`, `docs/mechanisms-and-workflows.md`, `docs/api-and-setup.md`
  - `docs/assets/*.svg`, `docs/assets/*.gif`
- **Functionality & Scope:**
  - Create custom animated `.svg` diagrams: `architecture-flow.svg`, `request-lifecycle.svg` (tracing React → Axios → Embedded Tomcat → `JwtAuthFilter` → Controller → Service → JPA → PostgreSQL → UI update), and `order-lifecycle.svg`.
  - Capture real running-app browser walkthrough frames (Customer flow + Farmer/Admin flow) and convert them via `ffmpeg` into clean GIFs (`demo-customer-flow.gif`, `demo-farmer-admin-flow.gif`).
  - Write root `README.md` linking clearly to the 5 modular `docs/*.md` documents covering every tool, requirement, architecture diagram, request trace, mechanism, and setup command.
- **Acceptance Criteria:**
  - All relative links, SVG files, and GIFs exist and render cleanly from root `README.md` and `docs/*.md`.
  - Final full-stack smoke test passes on PostgreSQL (`:8080`) + React (`:5173`) and documentation accurately reflects implemented code and endpoints.
- **Notes:** Pending.
