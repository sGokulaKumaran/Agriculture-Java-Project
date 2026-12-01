# VayalHub — Request Flow in All Directions

This guide explains **exactly when, where, and why** each backend folder and file runs during an HTTP request in **VayalHub** — from the moment the React frontend (`http://localhost:5173`) sends an API request to Spring Boot (`http://localhost:8080`), down to PostgreSQL (`vayalhub_db`), and back to React.

---

## 1. High-Level Request Lifecycle Graph

```mermaid
flowchart TD
    UI["React Frontend (:5173)\nSends HTTP Request + JSON + Bearer JWT"] --> Tomcat["1. Embedded Tomcat (:8080)\nParses raw HTTP into HttpServletRequest / Response"]

    Tomcat --> Cors["2a. config/CorsConfig\nChecks Origin (localhost:5173), Methods & Headers"]
    Cors -- "Blocked Origin" --> CorsErr["CORS Rejected\n(Browser blocks response)"]
    Cors -- "Allowed" --> JwtFilter["2b. security/JwtAuthFilter\nReads Authorization: Bearer <token>"]

    JwtFilter -- "Valid Token" --> JwtUtil["security/JwtUtil + UserDetailsServiceImpl\nVerifies signature, loads User & ROLE_*"]
    JwtUtil --> SecRules["2c. config/SecurityConfig\nChecks URL role rules (/api/admin/**, /api/farmer/**, etc.)"]
    JwtFilter -- "No Token" --> SecRules

    SecRules -- "401 / 403" --> SecErr["SecurityConfig JSON Handler\nReturns dto/response/ApiResponse.error(...)"]
    SecRules -- "Authorized" --> Ctrl["3. controller/* (@RestController)\nMatches URL + parses dto/request/* + runs @Valid"]

    Ctrl -- "@Valid Failed" --> ExHandler["exception/GlobalExceptionHandler\nReturns 400 with fieldErrors"]
    Ctrl -- "Valid" --> SvcIf["4. service/* (Interface Contract)"]
    SvcIf --> SvcImpl["5. service/impl/* (@Service / @Transactional)\nBusiness Rules, util/TextUtils, enums/*"]

    SvcImpl -- "Business / Not-Found Error\n(BadRequest / ResourceNotFound)" --> ExHandler
    SvcImpl --> Repo["6. repository/* (Spring Data JPA)\nTranslates entity/* ↔ SQL"]
    Repo --> DB[("7. PostgreSQL (vayalhub_db)\nTables: users, categories, products, carts, orders...")]

    DB -- "Saved entity/*" --> SvcImpl
    SvcImpl -- "Maps entity/* → dto/response/*" --> Ctrl
    Ctrl -- "Wraps in ApiResponse.ok(...)" --> Out["8. Jackson → JSON → Tomcat → React UI Updates"]
```

---

## 2. Startup vs. Per-Request Execution

Before any request arrives, Spring Boot runs `config/` setup **once at startup**:

| Timing | Folder / Files | What Happens |
| :--- | :--- | :--- |
| **At App Startup (Once)** | `config/JwtConfig`, `config/CorsConfig`, `config/SecurityConfig`, `config/SwaggerConfig` | Reads `application.properties`, builds CORS rules, constructs the Spring Security Filter Chain, registers BCrypt password hashing, and builds Swagger docs at `/swagger-ui.html`. |
| **Right After Startup (Once)** | `config/DataInitializer` | Seeds default admin (`admin@vayalhub.com`), 7 agricultural categories, and starter demo data if tables are empty. |
| **On Every HTTP Request** | Tomcat → `CorsConfig` → `security/` → `SecurityConfig` → `controller/` → `service/` → `repository/` → PostgreSQL | Processes the request, enforces auth/validation/business logic, talks to PostgreSQL, and returns JSON. |

---

## 3. Exact Chronological Journey (Happy Path)

Using **`POST /api/admin/categories`** (creating a new category from the Admin Dashboard) as a concrete trace:

1. **React Frontend (`http://localhost:5173`)**
   Sends an HTTP `POST` to `http://localhost:8080/api/admin/categories` with:
   - Header: `Origin: http://localhost:5173`
   - Header: `Authorization: Bearer <jwt-token>`
   - JSON body: `{"name": "Organic Honey", "description": "Raw forest honey"}`

2. **Embedded Tomcat (`http://localhost:8080`)**
   Receives the TCP/HTTP bytes and creates Java `HttpServletRequest` and `HttpServletResponse` objects, then passes them into Spring's Filter Chain.

3. **`config/` + `security/` (Runs *Before* Any Controller)**
   - [`CorsConfig.java`](backend/src/main/java/com/app/agriven/config/CorsConfig.java): Verifies `Origin: http://localhost:5173` is in `app.cors.allowed-origins` and checks allowed methods (`GET`, `POST`, `PUT`, `PATCH`, `DELETE`, `OPTIONS`) and headers (`Authorization`, `Content-Type`). *(Also handles browser `OPTIONS` preflight requests and caches them for `3600L` seconds.)*
   - [`JwtAuthFilter.java`](backend/src/main/java/com/app/agriven/security/JwtAuthFilter.java): Reads the `Bearer ` token from `Authorization`.
   - [`JwtUtil.java`](backend/src/main/java/com/app/agriven/security/JwtUtil.java): Validates the HMAC-SHA256 signature and expiration time, then extracts the user's email.
   - [`UserDetailsServiceImpl.java`](backend/src/main/java/com/app/agriven/security/UserDetailsServiceImpl.java): Calls `UserRepository` to load the `User` entity, checks `user.isActive()`, and loads `ROLE_ADMIN` into Spring Security's `SecurityContextHolder`.
   - [`SecurityConfig.java`](backend/src/main/java/com/app/agriven/config/SecurityConfig.java): Verifies the URL rule `/api/admin/**` → `hasRole("ADMIN")`.

4. **`controller/` + `dto/request/` (Entry Point & Input Validation)**
   - Spring's `DispatcherServlet` routes `/api/admin/categories` (`POST`) to [`AdminController.createCategory(...)`](backend/src/main/java/com/app/agriven/controller/AdminController.java#L44-L48) (guarded by `@RequestMapping("/api/admin")` and `@PreAuthorize("hasRole('ADMIN')")`).
   - Jackson converts the incoming JSON body into [`CategoryRequest`](backend/src/main/java/com/app/agriven/dto/request/CategoryRequest.java).
   - `@Valid` runs Jakarta Bean Validation (`@NotBlank`, `@Size`).

5. **`service/` (Interface) → `service/impl/` (Business Logic)**
   - `AdminController` calls `adminService.createCategory(request)` through the [`AdminService`](backend/src/main/java/com/app/agriven/service/AdminService.java) interface so the controller never depends on concrete implementation details.
   - Spring injects [`AdminServiceImpl`](backend/src/main/java/com/app/agriven/service/impl/AdminServiceImpl.java#L88-L100) (`@Service`, `@Transactional`).
   - Inside `AdminServiceImpl`:
     - Calls [`TextUtils.trimToNull(...)`](backend/src/main/java/com/app/agriven/util/TextUtils.java) from `util/` to clean text.
     - Checks `categoryRepository.existsByNameIgnoreCase(name)` to prevent duplicates.
     - Creates a new [`Category`](backend/src/main/java/com/app/agriven/entity/Category.java) object from `entity/`.

6. **`repository/` + `entity/` + `enums/` → PostgreSQL**
   - `AdminServiceImpl` calls `categoryRepository.save(category)` on [`CategoryRepository`](backend/src/main/java/com/app/agriven/repository/CategoryRepository.java).
   - Spring Data JPA + Hibernate map the `Category` `@Entity` (and any `enums/` stored as strings) into SQL (`INSERT INTO categories ...`) and run it against PostgreSQL `vayalhub_db`.
   - `@PrePersist` populates `createdAt`, PostgreSQL generates `id`, and Hibernate returns the saved `Category` entity.

7. **`dto/response/` → Jackson → React Frontend**
   - `AdminServiceImpl` converts the saved `Category` entity into [`CategoryResponse`](backend/src/main/java/com/app/agriven/dto/response/CategoryResponse.java) (`CategoryResponse.from(category)`), exposing only safe API fields.
   - `AdminController` wraps it inside [`ApiResponse.ok("Category created", ...)`](backend/src/main/java/com/app/agriven/dto/response/ApiResponse.java) with HTTP `201 Created`.
   - Jackson serializes `ApiResponse<CategoryResponse>` back to JSON, Tomcat writes the HTTP response, and React updates the UI.

---

## 4. Request Flows in All Directions (4 Scenarios)

### Direction A: Public Read Flow (No Login Required)
*Example:* `GET /api/products?search=tomato&categoryId=1`
- **Security:** `SecurityConfig` marks `GET /api/products/**` and `GET /api/categories/**` as `permitAll()`. `JwtAuthFilter` sees no `Bearer` header and lets the request pass straight through.
- **Controller:** [`ProductController.browseProducts(...)`](backend/src/main/java/com/app/agriven/controller/ProductController.java#L23-L35) reads `@RequestParam` filters (no `dto/request/` needed for simple query params).
- **Service → Repository → DB:** `ProductServiceImpl` queries `ProductRepository`, maps `Product` entities → `List<ProductResponse>`, and wraps them in `ApiResponse.ok(...)`.

### Direction B: Protected Multi-Table Transaction (Customer Checkout)
*Example:* `POST /api/orders/checkout`
- **Security:** `JwtAuthFilter` authenticates the customer (`ROLE_CUSTOMER`), and `OrderController.checkout(...)` enforces `@PreAuthorize("hasRole('CUSTOMER')")` while reading the user identity from `Authentication.getName()`.
- **Request DTO:** `OrderRequest` validates `paymentMethod`, `shippingAddress`, and `contactPhone`.
- **Service & Helpers:** [`OrderServiceImpl.checkout(...)`](backend/src/main/java/com/app/agriven/service/impl/OrderServiceImpl.java#L35-L95) runs inside `@Transactional`:
  - Loads the customer's `Cart` + `CartItem`s via `CartRepository`.
  - Locks `Product` rows (`productRepository.findByIdForUpdate(...)`) to prevent concurrent overselling.
  - Validates `product.isAvailable()` and stock; if insufficient, throws `BadRequestException` and rolls back everything.
  - Splits cart items **per Farmer** into separate `Order` + `OrderItem` entities using `OrderStatus.PLACED`, `PaymentMethod` (`COD` vs `ONLINE_SIMULATED`), and `PaymentStatus` (`PENDING` vs `PAID`).
  - Deducts product stock, clears the cart, and returns `List<OrderResponse>`.

### Direction C: Role-Restricted Dashboard & Status Transition (Admin / Farmer)
*Example:* `GET /api/admin/stats` or `PATCH /api/farmer/orders/{id}/status`
- **Security:** `SecurityConfig` checks `/api/admin/**` (`ADMIN`) or `/api/farmer/**` (`FARMER`).
- **Service & Enums:**
  - `AdminServiceImpl.getDashboardStats()` aggregates counts across `UserRepository`, `ProductRepository`, and `OrderRepository`, using `UserRole` (`FARMER`, `CUSTOMER`) and `OrderStatus` (`CANCELLED` excluded from `totalSales`) to build `AdminStatsResponse`.
  - `OrderServiceImpl` + [`OrderLifecycleHelper`](backend/src/main/java/com/app/agriven/service/impl/OrderLifecycleHelper.java) enforce valid state transitions (`PLACED → CONFIRMED → SHIPPED → DELIVERED`, or `CANCELLED` restoring stock).

### Direction D: Error & Rejection Flows (Short-Circuit Paths)

```text
  Failure Point                  Who Handles It                         HTTP Status & Response
  ─────────────────────────────  ─────────────────────────────────────  ────────────────────────────────────────
  Disallowed Origin header       config/CorsConfig                      Blocked by browser / 403 CORS rejection
  Missing or expired JWT         SecurityConfig AuthenticationEntryPoint  401 {"success":false,"message":"Authentication required"}
  Wrong role (e.g. CUSTOMER)     SecurityConfig AccessDeniedHandler      403 {"success":false,"message":"Access denied"}
  @Valid field error             exception/GlobalExceptionHandler        400 {"success":false,"fieldErrors":{...}}
  Missing ID in DB               ResourceNotFoundException → Handler     404 {"success":false,"message":"... not found"}
  Duplicate / low stock / rule   BadRequestException → Handler           400 {"success":false,"message":"..."} (+ DB rollback)
  Unexpected server crash        GlobalExceptionHandler (Exception)      500 {"success":false,"message":"Unexpected server error..."}
```

---

## 5. Folder-by-Folder Purpose Summary

| Folder (`backend/src/main/java/com/app/agriven/...`) | Purpose | Key Examples |
| :--- | :--- | :--- |
| **`config/`** | Application setup, CORS, security chain, Swagger, startup seeding | `CorsConfig`, `SecurityConfig`, `JwtConfig`, `SwaggerConfig`, `DataInitializer` |
| **`security/`** | JWT creation/verification and loading Spring Security user roles | `JwtUtil`, `JwtAuthFilter`, `UserDetailsServiceImpl` |
| **`controller/`** | HTTP endpoints, URL mapping, request validation, response status | `AuthController`, `ProductController`, `CartController`, `OrderController`, `AdminController` |
| **`dto/request/`** | Typed input contracts validated with `@Valid` | `RegisterRequest`, `LoginRequest`, `ProductRequest`, `OrderRequest`, `CategoryRequest` |
| **`dto/response/`** | Safe output shapes + uniform `ApiResponse<T>` envelope | `ApiResponse`, `JwtResponse`, `UserResponse`, `ProductResponse`, `OrderResponse`, `AdminStatsResponse` |
| **`service/`** | Interfaces defining business capabilities (decouples controller from impl) | `AuthService`, `ProductService`, `CartService`, `OrderService`, `AdminService` |
| **`service/impl/`** | `@Service` / `@Transactional` business logic and entity↔DTO mapping | `AuthServiceImpl`, `ProductServiceImpl`, `OrderServiceImpl`, `OrderLifecycleHelper`, `AdminServiceImpl` |
| **`repository/`** | Spring Data JPA interfaces executing SQL on PostgreSQL | `UserRepository`, `CategoryRepository`, `ProductRepository`, `CartRepository`, `OrderRepository` |
| **`entity/`** | `@Entity` Java classes mapped 1-to-1 with PostgreSQL tables | `User`, `Category`, `Product`, `Cart`, `CartItem`, `Order`, `OrderItem` |
| **`enums/`** | Fixed type-safe domain constants | `UserRole`, `OrderStatus`, `PaymentMethod`, `PaymentStatus` |
| **`exception/`** | Custom exceptions + global JSON error handler (`@RestControllerAdvice`) | `GlobalExceptionHandler`, `BadRequestException`, `ResourceNotFoundException`, `CustomAuthException` |
| **`util/`** | Pure reusable helper functions | `TextUtils` |
