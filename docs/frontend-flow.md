# Frontend Flow — Pages, Contexts, Hooks, API Calls & UI State

> **At a Glance (For Total Beginners):**  
> Open any page in Chrome (`http://localhost:5173`) and React builds your screen using four cooperating teams:
> 1. **Router & Guard ([`App.tsx`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/App.tsx) + [`ProtectedRoute.tsx`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/components/ProtectedRoute.tsx))** decides which page matches the URL and whether your role is allowed in.
> 2. **Global Memory (`AuthContext`, `CartContext`, `ToastContext`)** remembers who is logged in, keeps your cart counter updated, and flashes success/error alerts.
> 3. **Axios Messenger ([`src/api/client.ts`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/api/client.ts) + `*Api.ts`)** automatically stamps your JWT token on outgoing API requests and logs you out cleanly if a token expires (`401`).
> 4. **Pages & Modals (`src/pages/*`, `src/components/*`)** turn server JSON into cards, badges, forms, and live previews.

---

## 1. Component & Provider Tree

```mermaid
flowchart TD
    Main["main.tsx (StrictMode)"] --> App["App.tsx"]
    App --> BR["BrowserRouter"]
    BR --> Toast["ToastProvider (Global Alerts)"]
    Toast --> Auth["AuthProvider (JWT + User + 401 Listener)"]
    Auth --> Cart["CartProvider (Syncs /api/cart for CUSTOMER)"]
    Cart --> Nav["Navbar (Role Links + Cart Count + Logout)"]
    Cart --> Routes["Routes Table"]
    Cart --> Footer["Footer"]

    Routes --> Pub["Public Routes\n/ → MarketplacePage\n/products/:id → ProductDetailsPage\n/login · /register"]
    Routes --> Prot["ProtectedRoute Guards\n/profile (Any logged user)\n/cart · /checkout · /orders (CUSTOMER)\n/farmer (FARMER)\n/admin (ADMIN)"]
```

---

## 2. How Global Contexts & Interceptors Work Together

### A. Axios Token & Expiry Interceptor ([`api/client.ts`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/api/client.ts))
- **Before every request:** Reads `localStorage.getItem('vayalhub_token')` and injects `Authorization: Bearer <token>` automatically.
- **After a `401 Unauthorized` response:** Ignoring `/auth/login` & `/auth/register`, if an active token was present, clears `localStorage` via `clearStoredAuth()` and fires `window.dispatchEvent(new CustomEvent('vayalhub:unauthorized'))`.
- **Error helper:** `extractErrorMessage(error, fallback)` extracts validation `fieldErrors` or `ApiResponse.message` so every page displays human-friendly errors.

### B. `AuthContext` (`sessionEpochRef` Safety) ([`AuthContext.tsx`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/context/AuthContext.tsx))
- On page load, hydrates cached token/user from `localStorage`, then calls `authApi.getMyProfile()` (`GET /api/users/me`) to confirm the account is still valid/active.
- Uses `sessionEpochRef` so if the user logs out or switches accounts while an old `/users/me` request is still in flight, the slow response is safely ignored instead of overwriting the new user.

### C. `CartContext` (`requestSeqRef` Safety) ([`CartContext.tsx`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/context/CartContext.tsx))
- Watches `user?.id`, `user?.role`, and `isAuthenticated` from `useAuth()`.
- Automatically calls `cartApi.getCart()` **only** when `user.role === 'CUSTOMER'`. For guests, farmers, or admins, resets state cleanly to `EMPTY_CART`.
- Uses `requestSeqRef` so rapid quantity clicks (`+` / `-`) never suffer out-of-order UI flickers.

### D. `useCustomerCartAction` Hook ([`useCustomerCartAction.ts`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/hooks/useCustomerCartAction.ts))
- Centralizes stock-aware Add-to-Cart behavior shared by `MarketplacePage` & `ProductDetailsPage`:
  - Guest? Redirects to `/login` preserving `state: { from: location }` so login sends them right back (`resolvePostLoginPath`).
  - Farmer or Admin clicking Add to Cart? Shows a friendly info toast (`"Please use a Customer account to shop"`).
  - Customer? Computes `remainingAddable = product.availableQuantity - getInCartQuantity(product.id)`, rejects exceeding remaining stock, calls `addToCart()`, and flashes confirmation toast.

---

## 3. Page-by-Page Action & Function Call Flows

| Page / Component | User Action | Functions & Hooks Triggered | Backend API Called | UI Result |
| :--- | :--- | :--- | :--- | :--- |
| **[`LoginPage`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/pages/LoginPage.tsx)** | Submit credentials or click Demo Customer/Farmer/Admin | `handleSubmit` / `handleDemoLogin` → `useAuth().login()` → `resolvePostLoginPath(role, from)` | `POST /api/auth/login` | Saves JWT & User, syncs Cart if Customer, navigates to `/`, `/farmer`, or `/admin` |
| **[`RegisterPage`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/pages/RegisterPage.tsx)** | Register as Customer or Farmer (requires `farmName` for Farmer) | `handleSubmit` → `useAuth().register()` → `getHomePathForRole(role)` | `POST /api/auth/register` | Logs new account in immediately and opens role workspace |
| **[`MarketplacePage`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/pages/MarketplacePage.tsx)** | Type search, tap category chip, toggle `In stock only` | 250ms debounce effect → `catalogApi.getCategories()`, `catalogApi.getProducts(...)` | `GET /api/categories`, `GET /api/products` | Filters product cards with `₹{price} / {unit}` & stock pills |
| **[`MarketplacePage`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/pages/MarketplacePage.tsx)** & **[`ProductDetailsPage`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/pages/ProductDetailsPage.tsx)** | Click `Add to Cart` or `Buy Now` | `addProductToCart(product, qty, { redirectToCart })` | `POST /api/cart/items` | Increments Navbar `Cart N` badge or jumps straight to `/cart` |
| **[`CartPage`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/pages/CartPage.tsx)** | Adjust item quantity (`+` / `-`), remove item, clear cart | `updateQuantity()`, `removeItem()`, `clearCart()` | `PUT/DELETE /api/cart/items/{id}` | Disables Checkout if any item became unavailable or over-stock |
| **[`CheckoutPage`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/pages/CheckoutPage.tsx)** | Enter address/phone, pick `COD` or `ONLINE_SIMULATED`, confirm pay | `handleSubmit()` → [`SimulatedPaymentModal`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/components/checkout/SimulatedPaymentModal.tsx) → `executeCheckout()` → `orderApi.checkout()` → `refreshCart()` | `POST /api/orders/checkout` + `GET /api/cart` | Shows [`OrderConfirmationView`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/components/checkout/OrderConfirmationView.tsx) with per-farmer split orders |
| **[`CustomerOrdersPage`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/pages/CustomerOrdersPage.tsx)** | View order timeline & click `Cancel Order` (when `PLACED`) | `orderApi.getMyOrders()`, `handleCancel(id)` → `orderApi.cancelOrder(id)` | `GET /api/orders/my`, `PATCH /api/orders/{id}/cancel` | Updates status badge to `CANCELLED` (backend restores product stock) |
| **[`FarmerDashboardPage`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/pages/FarmerDashboardPage.tsx)** + **[`ProductFormModal`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/components/farmer/ProductFormModal.tsx)** | Add/Edit produce, test quick image preset & stock=0 lock, delete item | `handleSubmit()` → `catalogApi.createProduct` / `updateProduct` → `handleSavedProduct()`; `handleDeleteProduct()` | `GET/POST/PUT/DELETE /api/farmer/products` | Updates KPIs (`activeListings`, `lowStock`, `openOrders`, `revenue`) & listings immediately |
| **[`FarmerDashboardPage`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/pages/FarmerDashboardPage.tsx)** | Click `Confirm Order`, `Mark Shipped`, `Mark Delivered`, or `Cancel` | Iterates shared [`ORDER_NEXT_STATUSES`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/utils/orderTransitions.ts) → `handleStatusUpdate()` | `PATCH /api/farmer/orders/{id}/status` | Updates order card & re-fetches products if `CANCELLED` |
| **[`AdminDashboardPage`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/pages/AdminDashboardPage.tsx)** + **[`AdminCategoriesTab`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/components/admin/AdminCategoriesTab.tsx)** | Toggle user active state, CRUD categories, hide/enable/delete products, update orders | Uses typed `AdminBusyTarget`, disables `Enable` on `0`-stock items, triggers `onCategoryUpdated` & `refreshStats()` | `GET/POST/PUT/PATCH/DELETE /api/admin/**` | Keeps stats cards, categories, products, and filtered orders in sync |

---

**Next Guide:** [Mechanisms & Workflows (Locks, Splitting & State Machines)](mechanisms-and-workflows.md)
