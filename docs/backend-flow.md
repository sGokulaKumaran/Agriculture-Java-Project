# Backend Flow — Controllers, Services, Function Call Chains & DB Rules

> **At a Glance (For Total Beginners):**  
> When React sends a request to `http://localhost:8080`, the backend passes it through an organized relay team:
> 1. **Security Guard (`config/` + `security/`)** checks CORS origin, reads the digital JWT pass, and verifies user role.
> 2. **Receptionist (`controller/` + `dto/request/`)** reads the URL, converts JSON into a typed Java request object, and checks required fields (`@Valid`).
> 3. **Operations Manager (`service/impl/`)** enforces ownership, calculates totals, locks stock rows, and updates status inside `@Transactional`.
> 4. **Archivist (`repository/` + `entity/`)** runs SQL against PostgreSQL `vayalhub_db` and returns saved entities.
> 5. **Safety Net (`exception/GlobalExceptionHandler`)** catches any error anywhere and sends back crisp JSON instead of a server crash page.

---

## 1. Startup Sequence (Runs Once When Backend Boots)

1. [`AgrivenApplication.main()`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/AgrivenApplication.java) boots Spring Boot 3.4.4 & Embedded Tomcat (`:8080`).
2. `application.properties` loads defaults (`vayalhub_db`, `:8080`, `.env` optional import).
3. `Hibernate` validates/creates all 7 tables (`spring.jpa.hibernate.ddl-auto=update`).
4. Spring registers `@Configuration` beans: `CorsConfig`, `JwtConfig`, `SecurityConfig` (creates `BCryptPasswordEncoder` + SecurityFilterChain), and `SwaggerConfig`.
5. [`DataInitializer.run()`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/config/DataInitializer.java) executes inside `@Transactional`:
   - Ensures default admin (`admin@vayalhub.com`), 7 categories (`Vegetables`, `Fruits`, `Grains`, `Pulses`, `Spices`, `Seeds`, `Others`), demo farmer (`farmer@vayalhub.com` / `"Kaveri Natural Farms"`), and demo customer (`customer@vayalhub.com`) exist.
   - If `productRepository.count() == 0`, seeds 8 starter products linked to the demo farmer & categories.

---

## 2. Exact Per-Feature Caller → Callee Function Chains

### Workflow A: User Registration & Login (`AuthController` → `AuthServiceImpl`)
```text
POST /api/auth/register
  └─ AuthController.register(@Valid RegisterRequest)
       └─ AuthServiceImpl.register(request)
            ├─ Checks role != ADMIN (throws BadRequestException otherwise)
            ├─ TextUtils.trimToNull(email/name/phone/address/farmName)
            ├─ UserRepository.existsByEmailIgnoreCase(email)
            ├─ PasswordEncoder.encode(rawPassword)  [BCrypt]
            ├─ UserRepository.save(User)
            ├─ JwtUtil.generateToken(user.getEmail(), user.getRole().name())
            └─ Returns ApiResponse.ok(..., JwtResponse(token, "Bearer", UserResponse.from(user)))

POST /api/auth/login
  └─ AuthController.login(@Valid LoginRequest)
       └─ AuthServiceImpl.login(request)
            ├─ AuthenticationManager.authenticate(UsernamePasswordAuthenticationToken)
            │    └─ Calls UserDetailsServiceImpl.loadUserByUsername(email)
            │         └─ UserRepository.findByEmailIgnoreCase(email) + checks user.isActive()
            ├─ PasswordEncoder.matches(...) [Spring Security verifies BCrypt hash]
            ├─ UserRepository.findByEmailIgnoreCase(email)
            ├─ JwtUtil.generateToken(email, role)
            └─ Returns ApiResponse.ok("Login successful", JwtResponse)
```

---

### Workflow B: Public Storefront Browse & Farmer Product Management (`ProductController` → `ProductServiceImpl`)
```text
GET /api/products?search=&categoryId=&inStockOnly=true
  └─ ProductController.browseProducts(...)
       └─ ProductServiceImpl.searchCatalog(search, categoryId, availableOnly)
            ├─ Escapes SQL LIKE wildcards (!, %, _)
            ├─ ProductRepository.searchCatalog(searchPattern, categoryId, availableOnly)  [@EntityGraph]
            └─ Maps each Product → ProductResponse.from(p)

POST /api/farmer/products  [Requires ROLE_FARMER]
  └─ ProductController.createProduct(auth, @Valid ProductRequest)
       └─ ProductServiceImpl.createProduct(auth.getName(), request)
            ├─ UserRepository.findByEmailIgnoreCase(farmerEmail)
            ├─ CategoryRepository.findById(request.getCategoryId())
            ├─ TextUtils.trimToNull(name, unit, description, imageUrl)
            ├─ Sets available = availableQuantity > 0 && Boolean.TRUE.equals(request.getAvailable())
            ├─ ProductRepository.save(product)
            └─ Returns 201 Created ApiResponse<ProductResponse>

PUT /api/farmer/products/{id}  &  DELETE /api/farmer/products/{id}
  └─ ProductServiceImpl.updateProduct / deleteProduct
       ├─ Verifies product.getFarmer().getId().equals(farmer.getId())  [Ownership check!]
       └─ On delete: blocks with BadRequestException if isReferencedInOrders(id) or isReferencedInCarts(id)
```

---

### Workflow C: Shopping Cart (`CartController` → `CartServiceImpl`)
```text
POST /api/cart/items  [Requires ROLE_CUSTOMER]
  └─ CartController.addItem(auth, @Valid CartItemRequest)
       └─ CartServiceImpl.addItem(customerEmail, request)
            ├─ UserRepository.findByEmailIgnoreCase(customerEmail)
            ├─ ProductRepository.findWithDetailsById(productId)
            ├─ Verifies product.isAvailable() && requestedTotalQty <= product.getAvailableQuantity()
            ├─ CartRepository.findWithItemsByCustomerId(customerId)  [creates Cart if absent]
            ├─ Merges quantity if product already exists in CartItem list
            └─ CartRepository.save(cart) → Returns CartResponse.from(cart)
```

---

### Workflow D: Transactional Multi-Farmer Checkout (`OrderController` → `OrderServiceImpl` → `OrderLifecycleHelper`)
```text
POST /api/orders/checkout  [Requires ROLE_CUSTOMER, @Transactional]
  └─ OrderController.checkout(auth, @Valid OrderRequest)
       └─ OrderServiceImpl.checkout(customerEmail, request)
            ├─ Loads customer + Cart (findWithItemsByCustomerId); rejects empty cart
            ├─ Sorts CartItems by productId ASC (deadlock prevention!)
            ├─ For each CartItem:
            │    ├─ OrderLifecycleHelper.lockAndRefreshProduct(productId)
            │    │    ├─ ProductRepository.findByIdForUpdate(id)  [PostgreSQL SELECT ... FOR UPDATE]
            │    │    └─ EntityManager.refresh(product)  [guarantees fresh stock inside persistence context]
            │    └─ Throws BadRequestException if unavailable or availableQuantity < qty (full DB rollback!)
            ├─ Groups CartItems by product.getFarmer().getId() (preserving deterministic farmer order)
            ├─ Generates shared checkoutBatchId ("BATCH-...")
            ├─ For each Farmer group:
            │    ├─ Creates Order ("VH-...", status=PLACED, paymentMethod, paymentStatus=PAID if ONLINE_SIMULATED else PENDING)
            │    ├─ Creates OrderItem snapshots (productName, unit, unitPrice, quantity, lineTotal)
            │    └─ Deducts stock on locked Product (sets available=false if remaining == 0)
            ├─ OrderRepository.saveAll(createdOrders)
            ├─ Clears Cart items + CartRepository.save(cart)
            └─ Returns 201 Created ApiResponse<List<OrderResponse>>
```

---

### Workflow E: Order Status Transitions & Stock Restoration (`OrderLifecycleHelper`)
```text
PATCH /api/orders/{id}/cancel  [Customer: PLACED → CANCELLED]
PATCH /api/farmer/orders/{id}/status  [Farmer ownership checked]
PATCH /api/admin/orders/{id}/status   [Admin override]
  └─ Calls OrderLifecycleHelper.transitionStatus(order, newStatus)
       ├─ Validates ALLOWED_TRANSITIONS map:
       │    ├─ PLACED    → { CONFIRMED, CANCELLED }
       │    ├─ CONFIRMED → { SHIPPED, CANCELLED }
       │    ├─ SHIPPED   → { DELIVERED }
       │    └─ DELIVERED / CANCELLED → { } (terminal)
       ├─ If newStatus == CANCELLED → restoreStock(order):
       │    ├─ Sorts items by product.id ASC
       │    ├─ Acquires lockAndRefreshProduct(id)
       │    ├─ Adds item.quantity back to product.availableQuantity
       │    └─ Sets product.available = true if availableQuantity > 0
       └─ If newStatus == DELIVERED && paymentMethod == COD:
            └─ Auto-updates paymentStatus = PaymentStatus.PAID
```

---

### Workflow F: Admin Oversight (`AdminController` → `AdminServiceImpl`)
```text
GET /api/admin/stats  [Requires ROLE_ADMIN]
  └─ AdminServiceImpl.getDashboardStats()
       ├─ UserRepository.count(), countByRole(FARMER), countByRole(CUSTOMER)
       ├─ ProductRepository.count()
       ├─ OrderRepository.findAllByOrderByCreatedAtDesc()
       └─ Sums totalAmount where status != CANCELLED + counts orders per OrderStatus enum

DELETE /api/admin/categories/{id}
  └─ Blocks deletion with BadRequestException if productRepository.countByCategoryId(id) > 0

PATCH /api/admin/products/{id}/availability
  └─ Blocks enabling (available=true) with BadRequestException if product.getAvailableQuantity() <= 0
```

---

## 3. Global Error Handling Map (`GlobalExceptionHandler`)

| Java Exception Thrown | Triggered When | HTTP Status | Returned JSON Body Shape |
| :--- | :--- | :--- | :--- |
| `MethodArgumentNotValidException` | `@Valid` fails on Request DTO | **`400`** | `{"success":false,"message":"Validation failed","fieldErrors":{"field":"reason"}}` |
| `BadRequestException` / `IllegalArgumentException` | Duplicate email, low stock, invalid order transition, ownership fail, referenced delete | **`400`** | `{"success":false,"message":"..."}` *(plus `@Transactional` rollback)* |
| `CustomAuthException` / `BadCredentialsException` / `DisabledException` | Wrong login password, disabled account (`active=false`), expired/bad JWT | **`401`** | `{"success":false,"message":"..."}` |
| `AccessDeniedException` | Wrong role hits `@PreAuthorize` | **`403`** | `{"success":false,"message":"Access denied"}` |
| `ResourceNotFoundException` | Requested User, Category, Product, or Order ID missing | **`404`** | `{"success":false,"message":"... not found"}` |
| `DataIntegrityViolationException` | DB unique/FK constraint conflict | **`409`** | `{"success":false,"message":"Operation conflicts with existing records"}` |
| `Exception` (catch-all) | Unexpected bug | **`500`** | `{"success":false,"message":"Unexpected server error..."}` *(logged via Slf4j)* |

---

**Next Guide:** [Frontend Flow — UI, Contexts, Hooks & API Calls](frontend-flow.md)
