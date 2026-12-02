# REST API Matrix, Environment Variables & Testing Guide

> **At a Glance (For Total Beginners):**  
> Every screen in React calls one of the **REST API endpoints** below on `http://localhost:8080/api`. Every JSON reply follows the exact same wrapper format ([`ApiResponse<T>`](../backend/src/main/java/com/app/agriven/dto/response/ApiResponse.java)):
> ```json
> {
>   "success": true,
>   "message": "Human-readable status",
>   "data": { ... },
>   "timestamp": "2026-12-02T14:00:00"
> }
> ```

---

## 1. Interactive Swagger UI

When the backend is running on port `8080`:
- **Interactive UI:** `http://localhost:8080/swagger-ui.html`
- **Raw OpenAPI 3 JSON:** `http://localhost:8080/v3/api-docs`

To test protected endpoints in Swagger UI:
1. Call `POST /api/auth/login` (e.g. `customer@vayalhub.com` / `Customer@123`).
2. Copy the `data.token` string.
3. Click **Authorize** at top-right of Swagger UI, paste the token (Swagger automatically prefixes `Bearer `), and click **Authorize**.

---

## 2. Complete Backend REST Endpoint Matrix (34 Endpoints)

### A. Authentication & Profile (`AuthController`, `UserController`)

| Method | Path | Role | Request Body DTO | Success Status & Data |
| :--- | :--- | :--- | :--- | :--- |
| `POST` | `/api/auth/register` | Public | `RegisterRequest` (`name`, `email`, `password`, `role` [`CUSTOMER`\|`FARMER`], `phone?`, `address?`, `farmName?`) | `201` `JwtResponse` |
| `POST` | `/api/auth/login` | Public | `LoginRequest` (`email`, `password`) | `200` `JwtResponse` |
| `GET` | `/api/users/me` | Authenticated | — | `200` `UserResponse` |
| `PUT` | `/api/users/me` | Authenticated | `UpdateProfileRequest` (`name`, `phone?`, `address?`, `farmName?`) | `200` `UserResponse` |

### B. Categories & Public Catalog (`CategoryController`, `ProductController`)

| Method | Path | Role | Query / Request Params | Success Status & Data |
| :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/categories` | Public | — | `200` `List<CategoryResponse>` |
| `GET` | `/api/products` | Public | `?search=&categoryId=&availableOnly=&inStockOnly=` | `200` `List<ProductResponse>` |
| `GET` | `/api/products/{id}` | Public | Path `id` | `200` `ProductResponse` |

### C. Farmer Produce CRUD (`ProductController`)

| Method | Path | Role | Request Body DTO | Success Status & Data |
| :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/farmer/products` | `FARMER` | — | `200` `List<ProductResponse>` (own listings) |
| `POST` | `/api/farmer/products/image` | `FARMER` | `multipart/form-data` (`file`: JPG/PNG/WEBP `<= 5 MB`) | `201` `{ "imageUrl": "/uploads/products/<uuid>.<ext>" }` |
| `POST` | `/api/farmer/products` | `FARMER` | `ProductRequest` (`name`, `categoryId`, `price`, `unit`, `availableQuantity`, `description?`, `imageUrl?`, `available?`) | `201` `ProductResponse` |
| `PUT` | `/api/farmer/products/{id}` | `FARMER` (owner) | `ProductRequest` | `200` `ProductResponse` |
| `DELETE` | `/api/farmer/products/{id}` | `FARMER` (owner) | — | `200` `Void` (`400`/`409` if in carts/orders) |

### D. Shopping Cart (`CartController`)

| Method | Path | Role | Request Body DTO | Success Status & Data |
| :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/cart` | `CUSTOMER` | — | `200` `CartResponse` |
| `POST` | `/api/cart/items` | `CUSTOMER` | `CartItemRequest` (`productId`, `quantity >= 1`) | `200` `CartResponse` |
| `PUT` | `/api/cart/items/{itemId}` | `CUSTOMER` | `UpdateCartItemRequest` (`quantity >= 1`) | `200` `CartResponse` |
| `DELETE` | `/api/cart/items/{itemId}` | `CUSTOMER` | — | `200` `CartResponse` |
| `DELETE` | `/api/cart` | `CUSTOMER` | — | `200` `Void` |

### E. Checkout & Orders (`OrderController`)

| Method | Path | Role | Request Body DTO | Success Status & Data |
| :--- | :--- | :--- | :--- | :--- |
| `POST` | `/api/orders/checkout` | `CUSTOMER` | `OrderRequest` (`paymentMethod` [`COD`\|`ONLINE_SIMULATED`], `shippingAddress`, `contactPhone`) | `201` `List<OrderResponse>` (split by farmer) |
| `GET` | `/api/orders/my` | `CUSTOMER` | — | `200` `List<OrderResponse>` |
| `GET` | `/api/orders/{id}` | `CUSTOMER` / `FARMER` owner / `ADMIN` | — | `200` `OrderResponse` |
| `PATCH` | `/api/orders/{id}/cancel` | `CUSTOMER` (owner, `PLACED` only) | — | `200` `OrderResponse` (restores stock) |
| `GET` | `/api/farmer/orders` | `FARMER` | — | `200` `List<OrderResponse>` |
| `PATCH` | `/api/farmer/orders/{id}/status` | `FARMER` (owner) | `UpdateOrderStatusRequest` (`status`) | `200` `OrderResponse` |

### F. Admin Moderation & Analytics (`AdminController` — `ADMIN` only)

| Method | Path | Request Body / Params | Success Status & Data |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/admin/stats` | — | `200` `AdminStatsResponse` |
| `GET` | `/api/admin/users` | — | `200` `List<UserResponse>` |
| `PATCH` | `/api/admin/users/{id}/status` | `UpdateUserStatusRequest` (`active`) | `200` `UserResponse` |
| `POST` | `/api/admin/categories` | `CategoryRequest` (`name`, `description?`) | `201` `CategoryResponse` |
| `PUT` | `/api/admin/categories/{id}` | `CategoryRequest` (`name`, `description?`) | `200` `CategoryResponse` |
| `DELETE` | `/api/admin/categories/{id}` | — | `200` `Void` (`400` if category has products) |
| `GET` | `/api/admin/products` | — | `200` `List<ProductResponse>` |
| `PATCH` | `/api/admin/products/{id}/availability` | `UpdateProductAvailabilityRequest` (`available`) | `200` `ProductResponse` (`400` if stock `<= 0`) |
| `DELETE` | `/api/admin/products/{id}` | — | `200` `Void` |
| `GET` | `/api/admin/orders` | — | `200` `List<OrderResponse>` |
| `PATCH` | `/api/admin/orders/{id}/status` | `UpdateOrderStatusRequest` (`status`) | `200` `OrderResponse` |

---

## 3. Environment Variables Reference

| Variable | Side | Default Value | Purpose |
| :--- | :--- | :--- | :--- |
| `SERVER_PORT` | Backend | `8080` | Embedded Tomcat HTTP port |
| `DB_URL` | Backend | `jdbc:postgresql://localhost:5432/vayalhub_db` | PostgreSQL JDBC URL |
| `DB_USERNAME` | Backend | `postgres` | PostgreSQL login username |
| `DB_PASSWORD` | Backend | `postgres` | PostgreSQL login password (override via env / IntelliJ / `backend/.env`) |
| `JWT_SECRET` | Backend | Dev default key (>= 256-bit) | HMAC-SHA256 signing secret — **override in production** |
| `JWT_EXPIRATION_MS` | Backend | `86400000` (24 hours) | JWT token validity duration in milliseconds |
| `CORS_ALLOWED_ORIGINS` | Backend | `http://localhost:5173` | Allowed browser origin(s) for CORS |
| `UPLOAD_DIR` | Backend | `uploads` | Filesystem folder where farmer-uploaded product photos are persisted |
| `VITE_API_BASE_URL` | Frontend | `http://localhost:8080/api` | Target Spring Boot base API URL |

---

## 4. Automated Test & Build Verification Commands

```powershell
# Backend integration tests (runs 12 tests across 5 suites on H2 PostgreSQL mode)
cd backend
.\mvnw.cmd -B test

# Frontend lint & strict TypeScript + Vite production bundle
cd ..\frontend
npm run lint
npm run build
```

---

**Back to Hub:** [README.md](../README.md) · [Fork & Setup Guide](fork-and-setup-guide.md)
