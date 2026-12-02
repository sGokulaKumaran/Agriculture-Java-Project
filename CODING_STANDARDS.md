# VayalHub Coding & Review Standards

> Tooling (`eslint.config.js`, `tsconfig.app.json`, `javac`) enforces syntax, unused symbols, and React hook rules. Use this file for cross-file consistency and judgement calls during review.

1. **Single Source of Truth for State Machines & Constraints**
   - Mirror backend Jakarta validation bounds (`@Size`, `@Min`, `@DecimalMin` in `dto/request/*`) in frontend form inputs (`maxLength`, `min`).
   - Share `OrderStatus` transitions via `frontend/src/utils/orderTransitions.ts` (`ORDER_NEXT_STATUSES`) instead of duplicating transition tables per dashboard.

2. **Typed Action Busy State**
   - Use discriminated object unions (`BusyTarget` / `AdminBusyTarget`) for per-item loading state rather than string-encoded prefix keys (`prod-1`, `order-1`).

3. **Zero-Stock & Ownership Guards**
   - Keep frontend visibility controls aligned with `AdminServiceImpl` / `ProductServiceImpl` (disable marketplace visibility toggles when `availableQuantity <= 0`).
   - Always resolve authenticated identity from Spring Security `Authentication.getName()` on the backend, never trusting client-supplied user/farmer IDs.

4. **Portable Documentation Links**
   - Committed `README.md` and `docs/*.md` files must use repository-relative links (`docs/...`, `../backend/...`) rather than local `file:///` paths, and HTML templates must escape interpolated strings before assigning `innerHTML`.
