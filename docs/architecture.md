# VayalHub System Architecture

> **At a Glance (For Total Beginners):**  
> Imagine VayalHub as a busy direct-to-consumer farm marketplace:
> - **Browser (React SPA):** The storefront window, farmer stall counter, and manager desk where users click buttons.
> - **Backend (Spring Boot API):** The central dispatch office that verifies who you are, checks rules, locks crop inventory so two buyers don't purchase the same last bag, and splits multi-farm baskets into separate farm orders.
> - **Database (PostgreSQL):** Seven connected ledgers keeping users, categories, products, carts, and orders permanently synchronized.

![VayalHub Layered System Architecture](assets/architecture-flow.svg)

> Want to click through each layer and inspect live caller/callee functions? Open [docs/interactive-explorer.html](interactive-explorer.html) in any browser.

---

## 1. Three-Tier Architecture & Module Boundaries

```mermaid
flowchart LR
    subgraph Client["1. Browser SPA — React 19 + Vite (:5173)"]
        Pages["Pages\nMarketplace / Details / Cart / Checkout / Orders\nFarmerDashboard / AdminDashboard / Auth / Profile"]
        Guards["ProtectedRoute & Contexts\nAuthContext · CartContext · ToastContext"]
        Axios["Axios Client (src/api/*)\nInjects Authorization: Bearer <JWT>"]
        Pages --> Guards --> Axios
    end

    subgraph Server["2. REST API — Spring Boot 3.4 / Embedded Tomcat (:8080)"]
        Sec["Security Filter Chain\nCorsConfig → JwtAuthFilter → SecurityConfig"]
        Ctrl["Controllers + @Valid DTOs\nAuth · User · Category · Product · Cart · Order · Admin"]
        Svc["@Transactional Services\nBusiness Rules + OrderLifecycleHelper"]
        Repo["Spring Data JPA\nHibernate ORM + PESSIMISTIC_WRITE Locks"]
        Sec --> Ctrl --> Svc --> Repo
    end

    subgraph DB["3. Relational Storage — PostgreSQL 18 (:5432)"]
        PG[("vayalhub_db\nusers · categories · products\ncarts · cart_items · orders · order_items")]
    end

    Axios -- "HTTP JSON + JWT" --> Sec
    Repo -- "JDBC / SQL" --> PG
```

### Why This Separation Matters
1. **Zero HTML Coupling:** Backend controllers never generate HTML pages; every endpoint returns a uniform [`ApiResponse<T>`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/dto/response/ApiResponse.java) JSON envelope, so web, mobile, or Swagger clients can all consume the exact same API.
2. **Stateless Security:** The server stores **no HTTP session state**. Every protected API call carries a signed HS256 JWT validated by [`JwtAuthFilter`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/security/JwtAuthFilter.java).
3. **Strict Layer Responsibilities:**
   - **Controllers** parse/validate `@Valid` input DTOs and wrap responses.
   - **Services (`service/impl/*`)** own authorization ownership checks, transactions (`@Transactional`), multi-farmer checkout splitting, stock math, and state transitions.
   - **Repositories** run JPQL/derived SQL with `@EntityGraph` (preventing N+1 query explosions) and `@Lock(PESSIMISTIC_WRITE)` (preventing concurrent stock races).

---

## 2. Database Schema & Relationships (7 PostgreSQL Tables)

```mermaid
erDiagram
    USERS ||--o{ PRODUCTS : "lists as farmer (farmer_id)"
    CATEGORIES ||--o{ PRODUCTS : "classifies (category_id)"
    USERS ||--|| CARTS : "owns one cart (customer_id)"
    CARTS ||--o{ CART_ITEMS : "holds (cart_id)"
    PRODUCTS ||--o{ CART_ITEMS : "selected in (product_id)"
    USERS ||--o{ ORDERS : "places as buyer (customer_id)"
    USERS ||--o{ ORDERS : "fulfills as seller (farmer_id)"
    ORDERS ||--o{ ORDER_ITEMS : "contains snapshot lines (order_id)"
    PRODUCTS ||--o{ ORDER_ITEMS : "referenced product (product_id)"
```

<details>
<summary><strong>Click to expand exact PostgreSQL table columns & constraints (verified against entity/*)</strong></summary>

| Table | Entity Class | Key Columns & Constraints | Foreign Keys / Cascade |
| :--- | :--- | :--- | :--- |
| **`users`** | [`User.java`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/entity/User.java) | `id` (PK), `name` (120), `email` (**UNIQUE**, 180), `password` (BCrypt), `role` (`CUSTOMER` \| `FARMER` \| `ADMIN`), `phone` (30), `address` (500), `farm_name` (160), `active` (`boolean`, default `true`), `created_at` | Referenced by `products`, `carts`, `orders` |
| **`categories`** | [`Category.java`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/entity/Category.java) | `id` (PK), `name` (**UNIQUE**, 80), `description` (255), `created_at` | Delete blocked if `countByCategoryId > 0` |
| **`products`** | [`Product.java`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/entity/Product.java) | `id` (PK), `name` (150), `price` (`DECIMAL(10,2)`), `unit` (30), `available_quantity` (`int`), `description` (1200), `image_url` (1000), `available` (`boolean`), `created_at`, `updated_at` | `farmer_id` → `users.id`; `category_id` → `categories.id` |
| **`carts`** | [`Cart.java`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/entity/Cart.java) | `id` (PK), `updated_at` | `customer_id` (**UNIQUE** `@OneToOne`) → `users.id`; `orphanRemoval=true` on `items` |
| **`cart_items`** | [`CartItem.java`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/entity/CartItem.java) | `id` (PK), `quantity` (`int`), **UNIQUE `(cart_id, product_id)`** | `cart_id` → `carts.id`; `product_id` → `products.id` |
| **`orders`** | [`Order.java`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/entity/Order.java) | `id` (PK), `order_number` (**UNIQUE**, `VH-...`), `checkout_batch_id` (`BATCH-...`), `total_amount` (`DECIMAL(12,2)`), `status`, `payment_method`, `payment_status`, `shipping_address`, `contact_phone`, `created_at`, `updated_at` | `customer_id` → `users.id`; `farmer_id` → `users.id` |
| **`order_items`** | [`OrderItem.java`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/entity/OrderItem.java) | `id` (PK), `product_name` (snapshot), `unit` (snapshot), `quantity`, `unit_price` (`DECIMAL(10,2)` snapshot), `line_total` (`DECIMAL(12,2)`) | `order_id` → `orders.id`; `product_id` → `products.id` |

</details>

> **Why `order_items` snapshots `product_name`, `unit`, and `unit_price`:** If a farmer raises tomato prices next week or renames a crop, past customer receipts stay 100% accurate to what they actually paid.

---

## 3. Role-Based Access Matrix (`UserRole`)

| Capability | Guest | `CUSTOMER` | `FARMER` | `ADMIN` | Enforced By |
| :--- | :---: | :---: | :---: | :---: | :--- |
| Browse & search marketplace (`/`, `/products/:id`) | Yes | Yes | Yes | Yes | [`SecurityConfig`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/config/SecurityConfig.java) (`GET /api/products/**`, `/api/categories/**`) |
| Register (`CUSTOMER` / `FARMER` only) & Login | Yes | Yes | Yes | Yes | [`AuthServiceImpl`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/service/impl/AuthServiceImpl.java) (blocks `ADMIN` signup) |
| View & edit own profile (`/profile`, `/api/users/me`) | No | Yes | Yes | Yes | [`ProtectedRoute`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/components/ProtectedRoute.tsx) + [`UserController`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/controller/UserController.java) |
| Cart, Checkout & Cancel own `PLACED` order | No | **Yes** | No | No | `CartController` (`/api/cart/**`) & `@PreAuthorize("hasRole('CUSTOMER')")` |
| Farmer Studio CRUD & Incoming Order lifecycle | No | No | **Yes** | No | `/api/farmer/**` + strict `farmer.id` ownership checks |
| Admin KPIs, User activation, Category CRUD, All Orders | No | No | No | **Yes** | `/api/admin/**` + `@PreAuthorize("hasRole('ADMIN')")` |

---

**Next Guides:** [Folder & File Guide](folder-and-file-guide.md) · [Backend Flow](backend-flow.md) · [Frontend Flow](frontend-flow.md)
