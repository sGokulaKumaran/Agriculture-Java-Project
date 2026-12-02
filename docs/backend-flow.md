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

1. [`AgrivenApplication.main()`](../backend/src/main/java/com/app/agriven/AgrivenApplication.java) boots Spring Boot 3.4.4 & Embedded Tomcat (`:8080`).
2. `application.properties` loads defaults (`vayalhub_db`, `:8080`, `.env` optional import).
3. `Hibernate` validates/creates all 7 tables (`spring.jpa.hibernate.ddl-auto=update`).
4. Spring registers `@Configuration` beans: `CorsConfig`, `JwtConfig`, `SecurityConfig` (creates `BCryptPasswordEncoder` + SecurityFilterChain permitting `GET /uploads/**`), `WebMvcConfig` (mounts `${app.upload.dir:uploads}`), and `SwaggerConfig`.
5. [`DataInitializer.run()`](../backend/src/main/java/com/app/agriven/config/DataInitializer.java) executes inside `@Transactional`:
   - Ensures default admin (`admin@vayalhub.com`), 7 categories (`Vegetables`, `Fruits`, `Grains`, `Pulses`, `Spices`, `Seeds`, `Others`), two demo farmers (`farmer@vayalhub.com` / `"Kaveri Natural Farms"` and `anitha.farm@vayalhub.com` / `"Nilgiri Orchard Collective"`), and demo customer (`customer@vayalhub.com`) exist.
   - Idempotently upserts 22 curated harvest products linked to `/images/products/*.jpg` across both farms (and upgrades older Unsplash starter URLs if present).

---

## 2. Exact Per-Feature Caller → Callee Function Chains

### Workflow A: User Registration & Login (`AuthController` → `AuthServiceImpl`)
```text
POST /api/auth/register
  └─ AuthController.register(@Valid RegisterRequest)
       └─ AuthServiceImpl.register(request)
            ├─ Checks role != ADMIN (throws BadRequestException otherwise)
            ├─ Trims email/name (.trim()) and optional phone/address/farmName (TextUtils.trimToNull)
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

POST /api/farmer/products/image  [Requires ROLE_FARMER, multipart/form-data]
  └─ ProductController.uploadProductImage(@RequestParam("file") MultipartFile)
       └─ ImageStorageServiceImpl.storeProductImage(file)
            ├─ Verifies file non-empty & size <= 5 MB
            ├─ Detects JPG / PNG / WEBP magic bytes
            ├─ Writes UUID file to ${app.upload.dir}/products/
            └─ Returns 201 Created { "imageUrl": "/uploads/products/<uuid>.<ext>" }

POST /api/farmer/products  [Requires ROLE_FARMER]
  └─ ProductController.createProduct(auth, @Valid ProductRequest)
       └─ ProductServiceImpl.createProduct(auth.getName(), request)
            ├─ UserRepository.findByEmailIgnoreCase(farmerEmail)
            ├─ CategoryRepository.findById(request.getCategoryId())
            ├─ Trims name & unit (.trim()) and optional description/imageUrl (TextUtils.trimToNull)
            ├─ Sets available = (request.getAvailable() != null ? request.getAvailable() : qty > 0) && qty > 0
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
            │    ├─ Deducts stock on locked Product (sets available=false if remaining == 0)
            │    └─ Persists via OrderRepository.save(order)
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
       ├─ OrderRepository.findAll()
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
| `BadRequestException` / `IllegalArgumentException` / `MissingServletRequestPartException` | Duplicate email, low stock, invalid order transition, referenced delete, missing upload `file` part | **`400`** | `{"success":false,"message":"..."}` *(plus `@Transactional` rollback)* |
| `MaxUploadSizeExceededException` | Uploaded produce image exceeds `5 MB` multipart limit | **`413`** | `{"success":false,"message":"Image file must be 5 MB or smaller"}` |
| `CustomAuthException` / `BadCredentialsException` / `DisabledException` | Wrong login password, disabled account (`active=false`), expired/bad JWT | **`401`** | `{"success":false,"message":"..."}` |
| `AccessDeniedException` | Wrong role (`@PreAuthorize`) or ownership check failure | **`403`** | `{"success":false,"message":"You do not have permission to perform this action"}` *(filter-chain denials in `SecurityConfig` return `"Access denied"`)* |
| `ResourceNotFoundException` | Requested User, Category, Product, or Order ID missing | **`404`** | `{"success":false,"message":"... not found"}` |
| `DataIntegrityViolationException` | DB unique/FK constraint conflict | **`409`** | `{"success":false,"message":"Operation conflicts with existing records"}` |
| `Exception` (catch-all) | Unexpected bug | **`500`** | `{"success":false,"message":"Unexpected server error..."}` *(logged via Slf4j)* |

---

**Next Guide:** [Frontend Flow — UI, Contexts, Hooks & API Calls](frontend-flow.md)
