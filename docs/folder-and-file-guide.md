# Complete Folder & File Guide (Every File, Role & Use-Case)

> **At a Glance (For Total Beginners):**  
> VayalHub separates its code into two independent folders at the project root:
> - **`backend/` (Java + Spring Boot)** — handles data rules, passwords, security tokens, inventory locking, and database storage.
> - **`frontend/` (React + TypeScript)** — draws every screen in Chrome, remembers login state, and talks to `backend/` over HTTP JSON.
> - **`docs/` (Documentation Suite)** — holds every Markdown guide, animated SVG diagram, live demo GIF, interactive HTML explorer, and setup screenshot.

---

## 1. Repository Folder Tree

```text
Agriculture-Java-Project/
├── .gitignore                        # Excludes target/, node_modules/, dist/, and secret .env files
├── .vscode/
│   └── settings.json                 # Scopes VS Code Java/Maven indexing cleanly to backend/pom.xml
├── README.md                         # Project hub with animated hero SVG, demo GIFs & doc links
├── TICKETS.md                        # Sequential T-001..T-009 project build ledger & acceptance tracker
│
├── docs/                             # Complete documentation, SVG diagrams, setup screenshots & GIFs
│   ├── architecture.md
│   ├── tech-stack-and-tools.md
│   ├── folder-and-file-guide.md
│   ├── backend-flow.md
│   ├── frontend-flow.md
│   ├── mechanisms-and-workflows.md
│   ├── request-lifecycle.md
│   ├── fork-and-setup-guide.md
│   ├── api-and-setup.md
│   ├── interactive-explorer.html     # Clickable interactive architecture & function flow explorer
│   └── assets/                       # hero-vayalhub.svg, *.svg diagrams, demo-*.gif, setup/*.png
│
├── backend/                          # Spring Boot 3.4.4 REST API + PostgreSQL ORM + JUnit tests
│   ├── pom.xml                       # Maven build config (Java 21 target, Boot 3.4.4, Lombok, JJWT, Springdoc)
│   ├── .env.example                  # Template for local DB_PASSWORD / JWT_SECRET variables
│   ├── mvnw / mvnw.cmd               # Maven Wrapper (runs Maven builds without global Maven install)
│   └── src/
│       ├── main/java/com/app/agriven/
│       │   ├── AgrivenApplication.java
│       │   ├── config/               # CORS, JWT properties, Security rules, Swagger, Data seeding
│       │   ├── security/             # JwtUtil (signing/parsing), JwtAuthFilter, UserDetailsServiceImpl
│       │   ├── controller/           # 7 REST controllers mapping HTTP URLs to services
│       │   ├── dto/request/          # 11 typed input DTOs validated with @Valid
│       │   ├── dto/response/         # 8 safe JSON output payloads + uniform ApiResponse wrapper
│       │   ├── entity/               # 7 JPA @Entity classes mapped to PostgreSQL tables
│       │   ├── enums/                # UserRole, OrderStatus, PaymentMethod, PaymentStatus
│       │   ├── exception/            # Custom exceptions + @RestControllerAdvice JSON error mapper
│       │   ├── repository/           # 5 Spring Data JPA interfaces (JPQL, @EntityGraph, locks)
│       │   ├── service/              # 7 service interfaces decoupling controllers from logic
│       │   ├── service/impl/         # 7 service implementations + OrderLifecycleHelper
│       │   └── util/                 # TextUtils string helper
│       ├── main/resources/
│       │   └── application.properties
│       └── test/                     # 5 JUnit 5 / MockMvc integration test classes + H2 profile
│
└── frontend/                         # React 19 + TypeScript + Vite 8 + Tailwind CSS v4 SPA
    ├── package.json                  # npm dependencies & dev/build/lint scripts
    ├── vite.config.ts                # Vite + React + Tailwind v4 plugin configuration
    ├── tsconfig.app.json             # Strict TypeScript compiler checks
    ├── eslint.config.js              # ESLint + React Hooks + Fast Refresh rules
    └── src/
        ├── main.tsx / App.tsx / index.css
        ├── api/                      # Axios instance (JWT + 401 handler) & 5 endpoint clients
        ├── context/                  # AuthContext, CartContext, ToastContext + hooks
        ├── hooks/                    # useCustomerCartAction stock-aware cart helper
        ├── components/               # Navbar, Footer, ProtectedRoute, ProductImage, modals, badges
        ├── pages/                    # 10 full route pages (Marketplace, Dashboards, Checkout, Auth...)
        ├── types/                    # Shared TypeScript interfaces matching backend DTOs
        └── utils/                    # INR currency/date formatters, ORDER_NEXT_STATUSES, rolePaths
```

---

## 2. Backend File-by-File Directory (72 Main + 5 Test Files)

<details>
<summary><strong>Root, Config & Security Packages (`AgrivenApplication`, `config/`, `security/`) — Click to expand all 9 files</strong></summary>

| File | Primary Use-Case | Key Classes & Functions | Calls / Called By |
| :--- | :--- | :--- | :--- |
| [AgrivenApplication.java](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/AgrivenApplication.java) | Spring Boot entry point launching Embedded Tomcat (`:8080`) | `main(String[] args)` | Starts Spring IoC container |
| [CorsConfig.java](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/config/CorsConfig.java) | Permits browser requests from React (`http://localhost:5173`) | `corsConfigurationSource()` | Wired into `SecurityConfig` filter chain |
| [JwtConfig.java](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/config/JwtConfig.java) | Binds `app.jwt.secret` & `app.jwt.expiration-ms` properties | `@ConfigurationProperties("app.jwt")` | Injected into `JwtUtil` |
| [SecurityConfig.java](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/config/SecurityConfig.java) | Configures stateless JWT security, role URL rules & JSON 401/403 handlers | `securityFilterChain()`, `passwordEncoder()`, `authenticationManager()` | Inserts `JwtAuthFilter`; uses `BCryptPasswordEncoder` |
| [SwaggerConfig.java](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/config/SwaggerConfig.java) | Publishes interactive Swagger UI with Bearer JWT support | `vayalHubOpenAPI()` | Serves `/swagger-ui.html` & `/v3/api-docs` |
| [DataInitializer.java](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/config/DataInitializer.java) | Seeds default Admin, 7 categories, demo Farmer & Customer, and 8 starter items | `run(String... args)` | Runs once after boot; uses `UserRepository`, `CategoryRepository`, `ProductRepository`, `PasswordEncoder` |
| [JwtUtil.java](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/security/JwtUtil.java) | Signs & verifies HS256 JWT tokens | `generateToken()`, `extractEmail()`, `isTokenValid()` | Called by `AuthServiceImpl` & `JwtAuthFilter` |
| [UserDetailsServiceImpl.java](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/security/UserDetailsServiceImpl.java) | Loads DB user & `ROLE_*` authority for Spring Security | `loadUserByUsername(email)` | Called by `JwtAuthFilter` & `AuthenticationManager`; reads `UserRepository` |
| [JwtAuthFilter.java](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/security/JwtAuthFilter.java) | Inspects `Authorization: Bearer <token>` on every request | `doFilterInternal(...)` | Calls `JwtUtil` & `UserDetailsServiceImpl`; sets `SecurityContextHolder` |

</details>

<details>
<summary><strong>Controllers (`controller/`) — All 7 REST entry points</strong></summary>

| File | Base Path | HTTP Endpoints | Calls Service |
| :--- | :--- | :--- | :--- |
| [AuthController.java](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/controller/AuthController.java) | `/api/auth` | `POST /register`, `POST /login` | `AuthService` |
| [UserController.java](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/controller/UserController.java) | `/api/users` | `GET /me`, `PUT /me` | `UserService` |
| [CategoryController.java](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/controller/CategoryController.java) | `/api/categories` | `GET /` (public category list) | `CategoryService` |
| [ProductController.java](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/controller/ProductController.java) | `/api` | `GET /products`, `GET /products/{id}`, `GET/POST /farmer/products`, `PUT/DELETE /farmer/products/{id}` | `ProductService` |
| [CartController.java](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/controller/CartController.java) | `/api/cart` | `GET /`, `POST /items`, `PUT /items/{itemId}`, `DELETE /items/{itemId}`, `DELETE /` | `CartService` |
| [OrderController.java](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/controller/OrderController.java) | `/api` | `POST /orders/checkout`, `GET /orders/my`, `GET /orders/{id}`, `PATCH /orders/{id}/cancel`, `GET /farmer/orders`, `PATCH /farmer/orders/{id}/status` | `OrderService` |
| [AdminController.java](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/controller/AdminController.java) | `/api/admin` | `GET /stats`, `GET /users`, `PATCH /users/{id}/status`, `POST/PUT/DELETE /categories`, `GET /products`, `PATCH /products/{id}/availability`, `DELETE /products/{id}`, `GET /orders`, `PATCH /orders/{id}/status` | `AdminService` |

</details>

<details>
<summary><strong>Services & Business Logic (`service/`, `service/impl/`, `util/`, `exception/`) — All 20 files</strong></summary>

| File | Responsibility | Key Methods |
| :--- | :--- | :--- |
| [AuthService.java](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/service/AuthService.java) / [AuthServiceImpl.java](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/service/impl/AuthServiceImpl.java) | Public signup (`CUSTOMER`/`FARMER` only) & BCrypt+JWT login | `register()`, `login()` |
| [UserService.java](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/service/UserService.java) / [UserServiceImpl.java](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/service/impl/UserServiceImpl.java) | View/update profile (`farmName` editable only for `FARMER`) | `getCurrentUserProfile()`, `updateCurrentUserProfile()` |
| [CategoryService.java](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/service/CategoryService.java) / [CategoryServiceImpl.java](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/service/impl/CategoryServiceImpl.java) | Sorted public category list | `getAllCategories()` |
| [ProductService.java](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/service/ProductService.java) / [ProductServiceImpl.java](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/service/impl/ProductServiceImpl.java) | Catalog search + Farmer CRUD with strict ownership & order/cart delete checks | `searchCatalog()`, `getProductById()`, `getFarmerProducts()`, `createProduct()`, `updateProduct()`, `deleteProduct()` |
| [CartService.java](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/service/CartService.java) / [CartServiceImpl.java](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/service/impl/CartServiceImpl.java) | Per-customer shopping cart CRUD + stock bounds check | `getCart()`, `addItem()`, `updateItem()`, `removeItem()`, `clearCart()` |
| [OrderLifecycleHelper.java](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/service/impl/OrderLifecycleHelper.java) | Shared pessimistic DB row locking, status state machine, COD payment completion & stock restoration | `lockAndRefreshProduct()`, `transitionStatus()`, `restoreStock()` |
| [OrderService.java](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/service/OrderService.java) / [OrderServiceImpl.java](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/service/impl/OrderServiceImpl.java) | Transactional checkout (split per farmer), customer cancel (`PLACED`), farmer advance | `checkout()`, `getCustomerOrders()`, `getOrderById()`, `cancelOrderByCustomer()`, `getFarmerOrders()`, `updateOrderStatusByFarmer()` |
| [AdminService.java](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/service/AdminService.java) / [AdminServiceImpl.java](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/service/impl/AdminServiceImpl.java) | KPI stats, user toggles, category CRUD, product visibility/delete guards, admin order status | `getDashboardStats()`, `getAllUsers()`, `updateUserStatus()`, `createCategory()`, `updateCategory()`, `deleteCategory()`, `getAllProducts()`, `updateProductAvailability()`, `deleteProduct()`, `getAllOrders()`, `updateOrderStatus()` |
| [TextUtils.java](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/util/TextUtils.java) | Null-safe string whitespace trimmer | `trimToNull(String)` |
| [GlobalExceptionHandler.java](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/exception/GlobalExceptionHandler.java) | Converts validation, auth, 404, 400, 409 conflict & 500 errors to clean JSON `ApiResponse` | `@ExceptionHandler` methods |
| `BadRequestException`, `ResourceNotFoundException`, `CustomAuthException` | Semantic HTTP `400` / `404` / `401` domain runtime exceptions | Extended from `RuntimeException` |

</details>

<details>
<summary><strong>DTOs, Entities, Enums & Repositories (`dto/`, `entity/`, `enums/`, `repository/`) — All 35 files</strong></summary>

- **Request DTOs (`dto/request/`, 11 files):** `RegisterRequest`, `LoginRequest`, `UpdateProfileRequest`, `CategoryRequest`, `ProductRequest`, `CartItemRequest`, `UpdateCartItemRequest`, `OrderRequest`, `UpdateOrderStatusRequest`, `UpdateProductAvailabilityRequest`, `UpdateUserStatusRequest`.
- **Response DTOs (`dto/response/`, 8 files):** `ApiResponse<T>` (uniform `{success, message, data, fieldErrors, timestamp}`), `JwtResponse`, `UserResponse`, `CategoryResponse`, `ProductResponse`, `CartResponse` (with nested `CartItemResponse`), `OrderResponse` (with nested `OrderItemResponse`), `AdminStatsResponse`.
- **Entities (`entity/`, 7 files):** `User` (`users`), `Category` (`categories`), `Product` (`products`), `Cart` (`carts`), `CartItem` (`cart_items`), `Order` (`orders`), `OrderItem` (`order_items`).
- **Enums (`enums/`, 4 files):** `UserRole` (`CUSTOMER`, `FARMER`, `ADMIN`), `OrderStatus` (`PLACED`, `CONFIRMED`, `SHIPPED`, `DELIVERED`, `CANCELLED`), `PaymentMethod` (`COD`, `ONLINE_SIMULATED`), `PaymentStatus` (`PENDING`, `PAID`, `FAILED`).
- **Repositories (`repository/`, 5 files):**
  - [UserRepository.java](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/repository/UserRepository.java): `findByEmailIgnoreCase`, `existsByEmailIgnoreCase`, `countByRole`.
  - [CategoryRepository.java](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/repository/CategoryRepository.java): `findByNameIgnoreCase`, `existsByNameIgnoreCase`.
  - [ProductRepository.java](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/repository/ProductRepository.java): `searchCatalog`, `findWithDetailsById`, `findByIdForUpdate` (`PESSIMISTIC_WRITE`), `isReferencedInOrders`, `isReferencedInCarts`, `findByFarmerIdOrderByCreatedAtDesc`, `findAllByOrderByCreatedAtDesc`, `countByCategoryId`.
  - [CartRepository.java](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/repository/CartRepository.java): `findWithItemsByCustomerId` (`@EntityGraph`).
  - [OrderRepository.java](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/repository/OrderRepository.java): `findByCustomerIdOrderByCreatedAtDesc`, `findByFarmerIdOrderByCreatedAtDesc`, `findWithDetailsById`, `findByIdForUpdate` (`PESSIMISTIC_WRITE`), `findAllByOrderByCreatedAtDesc`.

</details>

<details>
<summary><strong>Integration Tests & Resources (`backend/src/test`, `resources/`) — 7 files</strong></summary>

| File | Coverage |
| :--- | :--- |
| [application.properties](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/resources/application.properties) | Primary PostgreSQL, `.env` optional import, JPA, JWT, CORS, Swagger paths |
| [application-test.properties](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/test/resources/application-test.properties) | H2 PostgreSQL-compatibility mode for `test` profile |
| [AgrivenApplicationTests.java](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/test/java/com/app/agriven/AgrivenApplicationTests.java) | Verifies Spring context loads & startup works cleanly |
| [AuthAndUserIntegrationTest.java](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/test/java/com/app/agriven/AuthAndUserIntegrationTest.java) | Signup (`ADMIN` rejected), login, duplicate email, `/api/users/me` profile update |
| [CatalogAndProductIntegrationTest.java](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/test/java/com/app/agriven/CatalogAndProductIntegrationTest.java) | Search/category filtering, farmer ownership enforcement |
| [CartAndOrderIntegrationTest.java](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/test/java/com/app/agriven/CartAndOrderIntegrationTest.java) | Multi-farmer split checkout, `ONLINE_SIMULATED` vs `COD`, stock deduction & cancel restoration |
| [AdminIntegrationTest.java](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/test/java/com/app/agriven/AdminIntegrationTest.java) | Role enforcement, stats aggregation, user toggle, safe category/product deletion guards |

</details>

---

## 3. Frontend File-by-File Directory (41 Source Files under `frontend/src/`)

<details>
<summary><strong>Core Entry, API Clients, Contexts, Hooks & Utils (`main.tsx`, `App.tsx`, `api/`, `context/`, `hooks/`, `types/`, `utils/`) — Click to expand</strong></summary>

| File | Role / Use-Case | Key Exports & Functions |
| :--- | :--- | :--- |
| [main.tsx](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/main.tsx) | React 19 DOM root mount | Renders `<App />` inside `StrictMode` |
| [index.css](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/index.css) | Tailwind v4 theme palette (`brand-*`, `harvest-*`, `cream`) & shared button/input classes | `.vh-input`, `.vh-alert-error`, `.vh-btn-primary` |
| [App.tsx](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/App.tsx) | Provider tree + route table (`/`, `/products/:id`, `/login`, `/register`, `/profile`, `/cart`, `/checkout`, `/orders`, `/farmer`, `/admin`) | `App` |
| [types/index.ts](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/types/index.ts) | Strict TypeScript contracts mirroring backend DTOs & enums | `User`, `Product`, `Cart`, `Order`, `AdminStats`, `ApiResponse<T>` |
| [api/client.ts](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/api/client.ts) | Axios instance (`http://localhost:8080/api`), Bearer JWT injection, global `401` clearance | `apiClient`, `clearStoredAuth`, `extractErrorMessage`, `UNAUTHORIZED_EVENT` |
| [api/authApi.ts](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/api/authApi.ts) | Auth & user profile requests | `register`, `login`, `getMyProfile`, `updateMyProfile` |
| [api/catalogApi.ts](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/api/catalogApi.ts) | Public catalog + Farmer product CRUD calls | `getCategories`, `getProducts`, `getProductById`, `getFarmerProducts`, `createProduct`, `updateProduct`, `deleteProduct` |
| [api/cartApi.ts](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/api/cartApi.ts) | Customer cart endpoints | `getCart`, `addItem`, `updateItem`, `removeItem`, `clearCart` |
| [api/orderApi.ts](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/api/orderApi.ts) | Customer & Farmer order actions | `checkout`, `getMyOrders`, `getOrderById`, `cancelOrder`, `getFarmerOrders`, `updateFarmerOrderStatus` |
| [api/adminApi.ts](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/api/adminApi.ts) | Admin management API calls | `getStats`, `getUsers`, `updateUserStatus`, `create/update/deleteCategory`, `getProducts`, `updateProductAvailability`, `deleteProduct`, `getOrders`, `updateOrderStatus` |
| [api/index.ts](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/api/index.ts) | Barrel re-export for all API modules | All `api/*` exports |
| [AuthContext.tsx](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/context/AuthContext.tsx) & [useAuth.ts](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/context/useAuth.ts) | Session persistence, profile re-sync (`sessionEpochRef`), logout & `401` handler | `AuthProvider`, `useAuth` |
| [CartContext.tsx](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/context/CartContext.tsx) & [useCart.ts](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/context/useCart.ts) | Auto-syncs cart for `CUSTOMER` using `requestSeqRef` race-guard | `CartProvider`, `useCart` |
| [ToastContext.tsx](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/context/ToastContext.tsx) & [useToast.ts](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/context/useToast.ts) | Non-blocking notification banners (`4000ms` auto-dismiss) | `ToastProvider`, `useToast` |
| [useCustomerCartAction.ts](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/hooks/useCustomerCartAction.ts) | Validates customer role & remaining addable stock before adding to cart | `getInCartQuantity`, `getRemainingAddable`, `addProductToCart` |
| [formatters.ts](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/utils/formatters.ts) | INR currency (`₹`) formatting, safe ISO timestamps, stock check | `formatINR`, `formatDateTime`, `formatDate`, `isProductInStock` |
| [orderTransitions.ts](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/utils/orderTransitions.ts) | Single source of truth for allowed UI order transitions | `ORDER_NEXT_STATUSES` |
| [rolePaths.ts](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/utils/rolePaths.ts) | Computes post-login redirect paths matching role boundaries | `getHomePathForRole`, `resolvePostLoginPath` |

</details>

<details>
<summary><strong>Components & Pages (`components/`, `pages/`) — All 20 UI files</strong></summary>

| File | Purpose & Key Interactions |
| :--- | :--- |
| [Navbar.tsx](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/components/Navbar.tsx) | Role-based navigation links, live Cart item count pill, mobile menu, Logout |
| [Footer.tsx](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/components/Footer.tsx) | VayalHub storefront branding footer |
| [ProtectedRoute.tsx](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/components/ProtectedRoute.tsx) | Waits for session load, redirects guests to `/login`, blocks wrong roles cleanly |
| [ProductImage.tsx](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/components/ProductImage.tsx) | Displays product photo with graceful `Sprout` fallback on missing/failed URL |
| [StatusBadge.tsx](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/components/StatusBadge.tsx) | Color-coded status pills: `OrderStatusBadge`, `PaymentStatusBadge`, `RoleBadge` |
| [OrderItemsList.tsx](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/components/OrderItemsList.tsx) | Shared line-item list used across Farmer & Admin order cards |
| [AdminCategoriesTab.tsx](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/components/admin/AdminCategoriesTab.tsx) | Category CRUD table/form with length limits & confirm delete |
| [OrderConfirmationView.tsx](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/components/checkout/OrderConfirmationView.tsx) | Renders split orders + shared batch ID after checkout |
| [SimulatedPaymentModal.tsx](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/components/checkout/SimulatedPaymentModal.tsx) | Interactive sandbox payment confirmation dialog for UPI/Card |
| [ProductFormModal.tsx](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/components/farmer/ProductFormModal.tsx) | Add/edit produce modal with unit dropdown, presets, live preview & zero-stock lock |
| [MarketplacePage.tsx](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/pages/MarketplacePage.tsx) | Public storefront (`/`): debounced search, category chips, in-stock toggle, quick add |
| [ProductDetailsPage.tsx](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/pages/ProductDetailsPage.tsx) | Produce detail view (`/products/:id`), farmer info, stock-capped qty picker |
| [LoginPage.tsx](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/pages/LoginPage.tsx) | Sign-in form + one-click Demo Customer / Farmer / Admin buttons |
| [RegisterPage.tsx](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/pages/RegisterPage.tsx) | Registration for `CUSTOMER` or `FARMER` (conditional `farmName`) |
| [ProfilePage.tsx](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/pages/ProfilePage.tsx) | Authenticated profile editor (`/profile`) |
| [CartPage.tsx](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/pages/CartPage.tsx) | Cart qty steppers, out-of-stock/over-stock conflict alert, checkout entry |
| [CheckoutPage.tsx](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/pages/CheckoutPage.tsx) | Delivery form, farmer-split preview, `COD` vs `ONLINE_SIMULATED` checkout |
| [CustomerOrdersPage.tsx](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/pages/CustomerOrdersPage.tsx) | Buyer order tracker (`PLACED -> CONFIRMED -> SHIPPED -> DELIVERED`) & cancel |
| [FarmerDashboardPage.tsx](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/pages/FarmerDashboardPage.tsx) | Farmer Studio KPIs, Listings CRUD, incoming order status progression |
| [AdminDashboardPage.tsx](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/pages/AdminDashboardPage.tsx) | Admin Analytics + Users, Categories, Products & Orders tabs |

</details>

---

**Next Guides:** [Backend Flow](backend-flow.md) · [Frontend Flow](frontend-flow.md) · [Fork & Setup Guide](fork-and-setup-guide.md)
