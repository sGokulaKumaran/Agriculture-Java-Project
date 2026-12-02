# VayalHub Tech Stack & Tools Inventory

> **At a Glance (For Total Beginners):**  
> Think of VayalHub like a modern digital farmers' market built in **three clean layers**:
> 1. **Storefront (Frontend):** React + Vite + Tailwind CSS builds the web pages customers, farmers, and admins click in Chrome.
> 2. **Kitchen & Security Desk (Backend):** Java 21 + Spring Boot 3.4.4 validates every request, checks digital passes (JWT), calculates totals, and protects stock counts.
> 3. **Permanent Ledger (Database):** PostgreSQL 18 safely stores every user, crop listing, cart, and order on disk.

---

## 1. Runtime & Build Tools

| Tool | Version in Use | Port / Role | Why VayalHub Uses It |
| :--- | :--- | :--- | :--- |
| **Java JDK / Language Level** | Compiles to **Java 21** bytecode (`<java.version>21</java.version>`, tested on JDK 25) | Backend runtime | Long-term support Java syntax (records/pattern-friendly, modern switch expressions, virtual-thread-ready JVM) |
| **Maven Wrapper** | `mvnw.cmd` / `mvnw` ([backend/pom.xml](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/pom.xml)) | Dependency & build runner | Downloads all Java libraries and builds/tests the backend without requiring a separate global Maven install |
| **Node.js & npm** | Node.js LTS + npm | Frontend package manager & runner | Required to install React, Vite, Tailwind, TypeScript, and ESLint into `frontend/node_modules/` and run `dev`/`build`/`lint` scripts |
| **PostgreSQL + pgAdmin 4** | PostgreSQL **18** (`localhost:5432`) | Relational database (`vayalhub_db`) | ACID-compliant transactional storage supporting row-level `FOR UPDATE` locking (`PESSIMISTIC_WRITE`) |
| **IntelliJ IDEA / VS Code** | Latest Community/Ultimate & VS Code | Development IDEs | IntelliJ runs/debugs Spring Boot & Maven Run Configs; VS Code provides TypeScript/React editing and workspace tooling |

---

## 2. Backend Libraries (`backend/pom.xml`)

Parent POM: **`org.springframework.boot:spring-boot-starter-parent:3.4.4`** (`groupId: com.app`, `artifactId: agriven`, `name: VayalHub`).

| Dependency / Property | Exact Version | Purpose in VayalHub | Plain-English Role |
| :--- | :--- | :--- | :--- |
| `spring-boot-starter-web` | Spring Boot `3.4.4` (Embedded Tomcat) | REST controllers (`@RestController`) & Jackson JSON serialization | Listens on `:8080`, routes URLs to Java methods, converts Java ↔ JSON |
| `spring-boot-starter-data-jpa` | Spring Boot `3.4.4` (Hibernate ORM) | JPA `@Entity` mapping, `@EntityGraph` joins, `@Lock(PESSIMISTIC_WRITE)` | Automatically turns Java classes into PostgreSQL tables & SQL queries |
| `spring-boot-starter-security` | Spring Boot `3.4.4` | Filter chain, stateless session policy, `@PreAuthorize`, `BCryptPasswordEncoder` | Guards endpoints by role (`CUSTOMER`, `FARMER`, `ADMIN`) & hashes passwords |
| `spring-boot-starter-validation` | Spring Boot `3.4.4` (Jakarta Validation) | `@NotBlank`, `@Email`, `@Size`, `@DecimalMin`, `@Min` on Request DTOs | Rejects malformed form inputs cleanly with `400` field-by-field errors |
| `org.postgresql:postgresql` | Managed by Boot `3.4.4` (`runtime`) | PostgreSQL JDBC driver | Connects Hibernate/HikariCP to PostgreSQL over TCP |
| `io.jsonwebtoken:jjwt-*` (`api`, `impl`, `jackson`) | **`0.11.5`** | HS256 JWT token signing & parsing inside [`JwtUtil`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/security/JwtUtil.java) | Issues and verifies tamper-proof login passes |
| `org.springdoc:springdoc-openapi-starter-webmvc-ui` | **`2.8.5`** | Auto-generated OpenAPI 3 docs (`/v3/api-docs`) & Swagger UI (`/swagger-ui.html`) | Lets anyone test backend endpoints interactively in the browser |
| `org.projectlombok:lombok` | **`1.18.46`** | `@Data`, `@Builder`, `@Getter`, `@Setter`, `@RequiredArgsConstructor`, `@Slf4j` | Eliminates repetitive getters/setters/constructors at compile time |
| `spring-boot-devtools` | Managed by Boot `3.4.4` (`optional`) | Fast hot restarts during local backend development | Automatically restarts Tomcat on Java class changes |
| `spring-boot-starter-test`, `spring-security-test`, `com.h2database:h2` | Boot `3.4.4` (`test` scope) | Integration tests (`@SpringBootTest`, `MockMvc`) running against H2 PostgreSQL mode | Runs all 5 test suites cleanly without touching live PostgreSQL data |

---

## 3. Frontend Libraries (`frontend/package.json`)

Module type: `"type": "module"` (`frontend`).

### Runtime Dependencies
| Package | Version Range | Used For | Where Used |
| :--- | :--- | :--- | :--- |
| **`react` & `react-dom`** | **`^19.3.1`** | Component UI, state hooks, context providers | Entire `frontend/src/` SPA |
| **`react-router-dom`** | **`^7.18.7`** | Client-side routes, URL params (`:id`), navigation & route guards | [`App.tsx`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/App.tsx), [`ProtectedRoute.tsx`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/components/ProtectedRoute.tsx) |
| **`axios`** | **`^1.21.1`** | HTTP client, JWT Authorization interceptor, `401` expiry listener | [`src/api/client.ts`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/api/client.ts) + `src/api/*Api.ts` |
| **`lucide-react`** | **`^1.85.0`** | Clean SVG icons across Navbar, cards, modals, and dashboards | Navbar, Pages, Modals, Status Badges |

### Build, Styling & Quality DevDependencies
| Package | Version Range | Role |
| :--- | :--- | :--- |
| **`vite` & `@vitejs/plugin-react`** | `^8.4.0` / `^6.3.0` | Ultra-fast local dev server (`http://localhost:5173`) and optimized ES bundle builder (`dist/`) |
| **`tailwindcss` & `@tailwindcss/vite`** | `^4.3.5` | Utility-first Tailwind CSS v4 with custom VayalHub forest-green (`brand-*`), `harvest-*`, and `cream` theme tokens in [`src/index.css`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/src/index.css) |
| **`typescript`** | `~6.0.3` | Strict compile-time type safety (`verbatimModuleSyntax`, `noUnusedLocals`, `noUnusedParameters`, `erasableSyntaxOnly`) in [`tsconfig.app.json`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/frontend/tsconfig.app.json) |
| **`eslint` & `typescript-eslint` + React plugins** | `^10.15.0` / `^8.73.0` | Enforces Hooks rules, React Fast Refresh rules, and clean JS/TS patterns (`npm run lint`) |

---

## 4. Network Ports & Service Map

| Component | Default Address | Configurable Via |
| :--- | :--- | :--- |
| **React + Vite Dev Server** | `http://localhost:5173` | Vite CLI / `CORS_ALLOWED_ORIGINS` |
| **Spring Boot REST API** | `http://localhost:8080/api` | `SERVER_PORT` & frontend `VITE_API_BASE_URL` |
| **Swagger UI & OpenAPI Spec** | `http://localhost:8080/swagger-ui.html` · `/v3/api-docs` | [`SwaggerConfig.java`](file:///e:/My%20projects/Agriculture%20College%20Project/Agriculture-Java-Project/backend/src/main/java/com/app/agriven/config/SwaggerConfig.java) |
| **PostgreSQL Server** | `localhost:5432` (`vayalhub_db`) | `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` |

---

**Next Guide:** Read [System Architecture](architecture.md) or explore the [Complete Folder & File Guide](folder-and-file-guide.md).
