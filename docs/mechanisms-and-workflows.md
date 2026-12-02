# Mechanisms & Workflows (How VayalHub Works Under the Hood)

> **At a Glance (For Total Beginners):**  
> Building a real online marketplace takes more than screens and buttons—you must stop two shoppers from buying the last bag of rice at the exact same millisecond, split one cart fairly across multiple farmers, and keep logins tamper-proof. This guide explains VayalHub's core engineering mechanisms in plain English alongside exact source references.

![VayalHub Order & Payment Lifecycle](assets/order-lifecycle.svg)

---

## 1. Live Captured App Walkthroughs

### Customer Storefront, Multi-Farmer Checkout & Order Tracking
![VayalHub Customer Walkthrough Demo](assets/demo-customer-flow.gif)

### Farmer Studio, Order Fulfillment & Admin Platform Oversight
![VayalHub Farmer and Admin Walkthrough Demo](assets/demo-farmer-admin-flow.gif)

---

## 2. Mechanism 1: Stateless JWT Auth & Role Security

**Analogy:** Think of logging in like receiving a **tamper-proof foil festival wristband**. You show your ID once at the gate (`POST /api/auth/login`), Spring Security verifies your BCrypt-hashed password, and `JwtUtil` signs a 24-hour token containing your email + role (`CUSTOMER` / `FARMER` / `ADMIN`). After that, the server doesn't need to keep session memory—Axios attaches the wristband on every request (`Authorization: Bearer <token>`), and `JwtAuthFilter` verifies the HMAC-SHA256 seal cleanly before any controller runs.

- **Public signup safety:** [`AuthServiceImpl.register()`](../backend/src/main/java/com/app/agriven/service/impl/AuthServiceImpl.java) explicitly rejects `UserRole.ADMIN` registration requests (`400 Bad Request`).
- **Disabled account protection:** [`UserDetailsServiceImpl`](../backend/src/main/java/com/app/agriven/security/UserDetailsServiceImpl.java) and [`JwtAuthFilter`](../backend/src/main/java/com/app/agriven/security/JwtAuthFilter.java) block requests immediately if an Admin disables an account (`user.active = false`).
- **Frontend race-condition safety:** [`AuthContext.tsx`](../frontend/src/context/AuthContext.tsx) increments `sessionEpochRef` on every login/logout/profile update so slow responses never overwrite a newer login, while [`client.ts`](../frontend/src/api/client.ts) broadcasts `UNAUTHORIZED_EVENT` if a `401` expires the session.

---

## 3. Mechanism 2: Concurrent Oversell Prevention (`PESSIMISTIC_WRITE`)

**The Bug Every Student Project Hits:** Two customers look at the last `5 kg` of tomatoes at the same moment and both click **Checkout**. Without locking, both read `5 kg`, subtract their order, and oversell negative inventory!

**How VayalHub Prevents It:**
1. Inside `@Transactional` [`OrderServiceImpl.checkout()`](../backend/src/main/java/com/app/agriven/service/impl/OrderServiceImpl.java), items are first **sorted ascending by `productId`** (so two concurrent multi-item checkouts always lock rows in the exact same order, avoiding database deadlocks!).
2. Each product passes through [`OrderLifecycleHelper.lockAndRefreshProduct()`](../backend/src/main/java/com/app/agriven/service/impl/OrderLifecycleHelper.java):
   - Calls [`ProductRepository.findByIdForUpdate()`](../backend/src/main/java/com/app/agriven/repository/ProductRepository.java) (`@Lock(LockModeType.PESSIMISTIC_WRITE)` → PostgreSQL `SELECT ... FOR UPDATE`).
   - Calls `entityManager.refresh(product)` so Hibernate drops any earlier cached snapshot (loaded via the cart `@EntityGraph`) and reads the **live post-lock stock count**.
3. If `product.available == false` or `availableQuantity < requestedQty`, checkout throws `BadRequestException` and rolls back the entire transaction—neither stock nor cart changes partially.

---

## 4. Mechanism 3: Multi-Farmer Cart Auto-Split Checkout

A shopper might add **Tomatoes from Farm A** and **Honey from Farm B** in a single shopping cart. Farm A shouldn't mark Farm B's honey as shipped!

**How VayalHub Splits Automatically:**
- **Visual preview before paying:** [`CheckoutPage.tsx`](../frontend/src/pages/CheckoutPage.tsx) groups items by `farmerId` and alerts shoppers if multiple farm orders will be created.
- **Transactional split on checkout:** `OrderServiceImpl.checkout()` groups validated cart items in insertion order using `new LinkedHashMap<Long, List<CartItem>>()` and `itemsByFarmer.computeIfAbsent(product.getFarmer().getId(), k -> new ArrayList<>()).add(cartItem)`.
- All created `Order` records share one **`checkoutBatchId`** (`BATCH-...`), while each farmer receives an independent **`orderNumber`** (`VH-...`) containing only their produce and revenue total.
- Line details inside `order_items` store price/name/unit snapshots so future farmer edits never rewrite historical receipts.

---

## 5. Mechanism 4: Payment & Order Status Lifecycle + Stock Restoration

| Transition / Payment Event | Allowed Role(s) | Automated Side Effects |
| :--- | :--- | :--- |
| Checkout with **`COD`** | `CUSTOMER` | Order created `PLACED`, payment set to **`PENDING`** |
| Checkout with **`ONLINE_SIMULATED`** | `CUSTOMER` | [`SimulatedPaymentModal`](../frontend/src/components/checkout/SimulatedPaymentModal.tsx) confirms UPI/Card → order created `PLACED`, payment set to **`PAID`** |
| **`PLACED → CONFIRMED`** | `FARMER` / `ADMIN` | Customer self-cancel is now closed |
| **`CONFIRMED → SHIPPED`** | `FARMER` / `ADMIN` | Buyer timeline advances in `CustomerOrdersPage` |
| **`SHIPPED → DELIVERED`** | `FARMER` / `ADMIN` | If `paymentMethod == COD`, [`OrderLifecycleHelper`](../backend/src/main/java/com/app/agriven/service/impl/OrderLifecycleHelper.java) automatically marks payment **`PAID`** |
| **`PLACED` → `CANCELLED`** | `CUSTOMER` / `FARMER` / `ADMIN` | `restoreStock()` acquires row locks in `productId` order, adds quantities back to `availableQuantity`, and re-enables `available = true` when stock `> 0` |
| **`CONFIRMED` → `CANCELLED`** | `FARMER` / `ADMIN` | Same lock-protected stock & visibility restoration |

Frontend dashboards share one transition table in [`orderTransitions.ts`](../frontend/src/utils/orderTransitions.ts) (`ORDER_NEXT_STATUSES`), preventing UI drift from server rules.

---

## 6. Mechanism 5: Delete Integrity Guards & Frontend Stock Safeguards

- **Category Deletion Protection:** [`AdminServiceImpl.deleteCategory()`](../backend/src/main/java/com/app/agriven/service/impl/AdminServiceImpl.java) refuses deleting categories with products (`countByCategoryId > 0`).
- **Product Deletion Protection:** Both `ProductServiceImpl.deleteProduct()` and `AdminServiceImpl.deleteProduct()` check `isReferencedInOrders` and `isReferencedInCarts` (plus `DataIntegrityViolationException` → `409 Conflict` fallback in [`GlobalExceptionHandler`](../backend/src/main/java/com/app/agriven/exception/GlobalExceptionHandler.java)) so historical order receipts never lose product foreign keys.
- **Zero-Stock Visibility Guards:**
  - [`ProductFormModal.tsx`](../frontend/src/components/farmer/ProductFormModal.tsx) disables & unchecks `"Mark product as available"` when stock is `0`.
  - [`AdminDashboardPage.tsx`](../frontend/src/pages/AdminDashboardPage.tsx) disables `Enable` on `0`-stock rows, matching `AdminServiceImpl.updateProductAvailability()`.
  - [`useCustomerCartAction.ts`](../frontend/src/hooks/useCustomerCartAction.ts) subtracts items already inside the customer's cart so shoppers cannot queue more units than remaining stock.

---

**Next Guide:** [End-to-End Request Lifecycle (All Directions)](request-lifecycle.md)
