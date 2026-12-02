# VayalHub — End-to-End Request Lifecycle (All Directions)

> **At a Glance (For Total Beginners):**  
> Every click in VayalHub takes a strict, predictable **6-stop round trip**:  
> **React Browser (`:5173`) → Axios Messenger → Security Filters → REST Controller → Service & Stock Locks → PostgreSQL (`vayalhub_db`) → Back to React UI**.  
> This guide replaces the original `REQUEST_FLOW.md` note and traces both successful paths and every error short-circuit.

![VayalHub Request Lifecycle Animation](assets/request-lifecycle.svg)

---

## 1. High-Level Request Lifecycle Graph

```mermaid
flowchart TD
    UI["1. React Frontend (:5173)\nButton click / Form submit + Bearer JWT"] --> Tomcat["2. Embedded Tomcat (:8080)\nParses raw HTTP bytes"]

    Tomcat --> Cors["3a. config/CorsConfig\nChecks Origin (localhost:5173), Methods & Headers"]
    Cors -- "Disallowed Origin" --> CorsErr["Browser CORS Block"]
    Cors -- "Allowed" --> JwtFilter["3b. security/JwtAuthFilter\nReads Authorization: Bearer &lt;token&gt;"]

    JwtFilter -- "Valid Signature & Active User" --> JwtUtil["JwtUtil + UserDetailsServiceImpl\nLoads ROLE_* into SecurityContextHolder"]
    JwtUtil --> SecRules["3c. config/SecurityConfig\nChecks URL role matcher (/api/admin/**, /api/farmer/**, /api/cart/**)"]
    JwtFilter -- "No Token" --> SecRules

    SecRules -- "401 / 403" --> SecErr["SecurityConfig JSON Handler\nReturns ApiResponse.error(...)"]
    SecRules -- "Authorized" --> Ctrl["4. controller/* (@RestController)\nJackson parses dto/request/* &amp; runs @Valid"]

    Ctrl -- "@Valid Failed" --> ExHandler["exception/GlobalExceptionHandler\nReturns 400 with fieldErrors"]
    Ctrl -- "Valid" --> SvcIf["5. service/* (Interface) → service/impl/* (@Transactional)\nBusiness Rules, Ownership, TextUtils, OrderLifecycleHelper"]

    SvcImpl -- "BadRequest / NotFound / 409" --> ExHandler
    SvcImpl --> Repo["6. repository/* (Spring Data JPA)\n@EntityGraph joins + PESSIMISTIC_WRITE locks"]
    Repo --> DB[("7. PostgreSQL 18 (vayalhub_db)\nCOMMIT or Full Rollback")]

    DB -- "Persisted entity/*" --> SvcImpl
    SvcImpl -- "Maps to dto/response/*" --> Ctrl
    Ctrl -- "Wraps in ApiResponse.ok(...)" --> Out["8. JSON → Axios → React Context/State → Toast &amp; Re-render"]
```

---

## 2. Exact Chronological Trace (Concrete Example)

Suppose the Admin creates category `"Organic Honey"` from [`AdminCategoriesTab.tsx`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/components/admin/AdminCategoriesTab.tsx):

1. **React Form → API Module (`:5173`)**
   - `AdminCategoriesTab.handleSubmit()` calls `adminApi.createCategory({ name: "Organic Honey", description: "..." })`.
   - [`client.ts`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/api/client.ts) intercepts the outgoing `POST /api/admin/categories` and adds `Authorization: Bearer <admin-jwt>`.

2. **Embedded Tomcat (`:8080`)**
   - Receives HTTP request headers (`Origin: http://localhost:5173`, `Authorization`, `Content-Type: application/json`) and enters the Spring Security Filter Chain.

3. **Security Pipeline (`config/` + `security/` — Runs Before Any Controller)**
   - [`CorsConfig.java`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/config/CorsConfig.java): Approves `Origin: http://localhost:5173` and preflight `OPTIONS` caching (`3600L` seconds).
   - [`JwtAuthFilter.java`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/security/JwtAuthFilter.java): Extracts the token after `"Bearer "`, validates HMAC-SHA256 signature & expiration via [`JwtUtil.isTokenValid()`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/security/JwtUtil.java), then calls [`UserDetailsServiceImpl.loadUserByUsername()`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/security/UserDetailsServiceImpl.java) to verify `user.isActive()` and attach `ROLE_ADMIN`.
   - [`SecurityConfig.java`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/config/SecurityConfig.java): Verifies `/api/admin/**` → `hasRole("ADMIN")`.

4. **Controller & DTO Input Validation**
   - Spring routes to [`AdminController.createCategory(...)`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/controller/AdminController.java) (guarded by `@PreAuthorize("hasRole('ADMIN')")`).
   - Jackson binds JSON to [`CategoryRequest`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/dto/request/CategoryRequest.java) (`@NotBlank`, `@Size(min=2, max=80)`).

5. **Service Business Rules & JPA Persistence**
   - `AdminController` delegates through [`AdminService`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/service/AdminService.java) → [`AdminServiceImpl.createCategory()`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/service/impl/AdminServiceImpl.java) (`@Transactional`).
   - Calls `TextUtils.trimToNull(...)`, checks `categoryRepository.existsByNameIgnoreCase(name)` for duplicates, saves [`Category`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/entity/Category.java) via [`CategoryRepository.save()`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/repository/CategoryRepository.java).
   - PostgreSQL executes `INSERT INTO categories ...` and `@PrePersist` sets `createdAt`.

6. **Response Mapping & React State Update**
   - `AdminServiceImpl` returns [`CategoryResponse.from(category)`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/dto/response/CategoryResponse.java).
   - `AdminController` returns `HTTP 201` wrapped inside [`ApiResponse.ok(...)`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/dto/response/ApiResponse.java).
   - `AdminCategoriesTab` appends the new category via functional `onCategoriesChange(prev => [...prev, created])`, clears the form, and triggers `showToast(...)`.

---

## 3. All Four Request Directions Compared

| Direction | Example Call | Security Behaviour | Database Behaviour | Return Shape |
| :--- | :--- | :--- | :--- | :--- |
| **A. Public Catalog Read** | `GET /api/products?search=tomato&categoryId=1&inStockOnly=true` | Permitted without JWT (`permitAll()`); `JwtAuthFilter` passes through | `@Transactional(readOnly=true)` JPQL escape query + `@EntityGraph` fetch | `200 OK` `ApiResponse<List<ProductResponse>>` |
| **B. Multi-Table Transaction** | `POST /api/orders/checkout` | Requires `ROLE_CUSTOMER` + matches `auth.getName()` | Sorts IDs → `PESSIMISTIC_WRITE` row locks + `EntityManager.refresh()` → creates per-farmer `Order` & `OrderItem` rows → deducts stock → empties cart | `201 Created` `ApiResponse<List<OrderResponse>>` |
| **C. Role Dashboard Action** | `PATCH /api/farmer/orders/{id}/status` or `GET /api/admin/stats` | URL role check + `@PreAuthorize` + service ownership verification | Updates order status (`OrderLifecycleHelper`) or aggregates multi-repository KPI totals | `200 OK` `ApiResponse<OrderResponse \| AdminStatsResponse>` |
| **D. Error Short-Circuit** | Expired JWT, wrong role, `@Valid` empty field, insufficient stock, FK delete | Intercepted early by `SecurityConfig` or [`GlobalExceptionHandler`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/exception/GlobalExceptionHandler.java) | `@Transactional` rolls back partial writes cleanly on runtime exceptions | `400` / `401` / `403` / `404` / `409` / `500` `ApiResponse.error(...)` |

---

**Next Guide:** [Fork & Complete Local Setup Guide (Node, VS Code, IntelliJ, pgAdmin)](fork-and-setup-guide.md)
