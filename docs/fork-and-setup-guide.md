# Fork & Complete Local Setup Guide (Step-by-Step)

> **At a Glance (For Total Beginners):**  
> Running VayalHub on a brand-new computer after **Forking** or **Cloning** the repository requires **4 free tools**:
> 1. **Java JDK (21 or 25)** + **IntelliJ IDEA** → runs the Spring Boot backend (`:8080`).
> 2. **PostgreSQL + pgAdmin 4** → holds your `vayalhub_db` database (`:5432`).
> 3. **Node.js & npm** → downloads all React, Vite, Axios, and Tailwind CSS libraries (`frontend/node_modules/`).
> 4. **Visual Studio Code (VS Code)** → best workspace editor for the React frontend (`:5173`) and overall project folder.

---

## Step 1: Install Required Tools (Official Download Links)

Install these tools in order before opening the code:

| Tool | Official Download Link | Why This Project Needs It | Verify in Terminal |
| :--- | :--- | :--- | :--- |
| **Git** | [git-scm.com/downloads](https://git-scm.com/downloads) | Clones your fork of the repository to your PC | `git --version` |
| **Java JDK 21+** (JDK 21 LTS or 25) | [adoptium.net (Temurin 21 LTS)](https://adoptium.net/) or [oracle.com/java/technologies/downloads](https://www.oracle.com/java/technologies/downloads/) | Compiles & runs Spring Boot (`backend/` targets Java 21 bytecode via included `./mvnw`) | `java -version` |
| **Node.js (LTS) + npm** | [nodejs.org/en/download](https://nodejs.org/en/download/) | **Required for React:** `npm` installs `react`, `react-router-dom`, `axios`, `lucide-react`, `vite`, and `tailwindcss` defined in `frontend/package.json` | `node -v` and `npm -v` |
| **Visual Studio Code** | [code.visualstudio.com](https://code.visualstudio.com/) | Lightweight IDE for browsing the full repository and developing the React + TypeScript UI (`frontend/`) | `code --version` |
| **IntelliJ IDEA** (Free Community or Ultimate) | [jetbrains.com/idea/download](https://www.jetbrains.com/idea/download/) | Best Java/Spring Boot IDE for opening `backend/pom.xml`, configuring environment variables, and running `AgrivenApplication` | Open from Start Menu |
| **PostgreSQL + pgAdmin 4** | [postgresql.org/download](https://www.postgresql.org/download/) · [pgadmin.org/download](https://www.pgadmin.org/download/) | Installs PostgreSQL 18 database engine (`5432`) and pgAdmin 4 GUI (Windows PostgreSQL installer bundles pgAdmin 4 automatically!) | `psql --version` |

> **Why Node.js & `npm` Are Mandatory:**  
> Git repositories do **not** store the `node_modules/` folder (thousands of third-party React/Vite files). Running `npm install` reads [`frontend/package.json`](../frontend/package.json) and installs every library React needs to render pages and compile TypeScript.

---

## Step 2: Fork & Clone the Repository

1. On GitHub, click **Fork** in the top-right corner of the repository to create your own copy.
2. Clone **your** fork locally:
   ```bash
   git clone https://github.com/<your-username>/Agriculture-Java-Project.git
   cd Agriculture-Java-Project
   ```
3. You will open **two focused IDE views** (or VS Code for overall/frontend + IntelliJ for backend):
   - **VS Code:** `File → Open Folder...` → select the **root** `Agriculture-Java-Project/` folder (already pre-configured by [`.vscode/settings.json`](../.vscode/settings.json)).
   - **IntelliJ IDEA:** `File → Open...` → select **`backend/pom.xml`** (or the `backend/` subfolder) and choose **Open as Project** so Maven downloads all Spring Boot dependencies automatically.

---

## Step 3: Set Up PostgreSQL & Create `vayalhub_db` in pgAdmin 4

During PostgreSQL installation, remember the **superuser password** you typed for the `postgres` user (for example, `postgres` or your own custom password).

### 3.1 Open pgAdmin 4 & Connect to PostgreSQL Server
If your local PostgreSQL server isn't already listed under **Servers** in pgAdmin 4:
1. Right-click **Servers → Register → Server...**.
2. In the **General** tab, give it a clear name such as **`PostgreSQL 18`**.

![pgAdmin 4 Register Server General Tab](assets/setup/pgadmin-server-general.png)

3. Switch to the **Connection** tab:
   - **Host name/address:** `localhost`
   - **Port:** `5432`
   - **Maintenance database:** `postgres`
   - **Username:** `postgres`
   - **Password:** *(enter the PostgreSQL password you chose during installation)* → toggle **Save password?** on if desired → click **Save**.

![pgAdmin 4 Register Server Connection Tab](assets/setup/pgadmin-server-connection.png)

---

### 3.2 Create the Database (`vayalhub_db`)
1. Expand **Servers → PostgreSQL 18** in the left tree.
2. Right-click **Databases → Create → Database...**.
3. On the **General** tab:
   - **Database:** `vayalhub_db` *(exact spelling matching [`application.properties`](../backend/src/main/resources/application.properties#L5))*
   - **Owner:** `postgres`
4. Click **Save**.

![pgAdmin 4 Create Database Dialog](assets/setup/pgadmin-database-general.png)

---

### 3.3 How Tables Are Created (And How to Inspect Them in pgAdmin 4)

> **Important Beginner Question: "Do I need to run manual `CREATE TABLE` SQL in pgAdmin?"**  
> **No!** [`application.properties`](../backend/src/main/resources/application.properties#L11) sets `spring.jpa.hibernate.ddl-auto=update`. The very first time you start Spring Boot (in Step 4 below), **Hibernate automatically creates all 7 PostgreSQL tables** (`users`, `categories`, `products`, `carts`, `cart_items`, `orders`, `order_items`) and [`DataInitializer.java`](../backend/src/main/java/com/app/agriven/config/DataInitializer.java) seeds the default admin, 7 crop categories, two demo farmers, demo customer, and 22 starter items!

Once you start the backend in Step 4, verify the created tables & rows in pgAdmin:
1. Right-click **`vayalhub_db`** → **Query Tool**.
2. Paste and click the **Execute (▶)** button:
   ```sql
   SELECT table_name
   FROM information_schema.tables
   WHERE table_schema = 'public'
   ORDER BY table_name;

   SELECT id, name, email, role, active FROM users;
   SELECT id, name, price, unit, available_quantity FROM products;
   ```

![pgAdmin 4 Query Tool Window](assets/setup/pgadmin-query-tool.png)

<details>
<summary><strong>Click to inspect the reference PostgreSQL DDL schema for all 7 Hibernate-managed tables (`vayalhub_db`)</strong></summary>

*(You do **not** need to run this manually—Spring Boot `ddl-auto=update` creates these tables automatically when starting against empty `vayalhub_db`. This DDL is provided as an exact PostgreSQL reference matching `entity/*.java`.)*

```sql
CREATE TABLE users (
    id         BIGSERIAL PRIMARY KEY,
    name       VARCHAR(120) NOT NULL,
    email      VARCHAR(180) NOT NULL UNIQUE,
    password   VARCHAR(255) NOT NULL,
    role       VARCHAR(30)  NOT NULL,
    phone      VARCHAR(30),
    address    VARCHAR(500),
    farm_name  VARCHAR(160),
    active     BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP    NOT NULL
);

CREATE TABLE categories (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(80) NOT NULL UNIQUE,
    description VARCHAR(255),
    created_at  TIMESTAMP   NOT NULL
);

CREATE TABLE products (
    id                 BIGSERIAL PRIMARY KEY,
    farmer_id          BIGINT        NOT NULL REFERENCES users (id),
    category_id        BIGINT        NOT NULL REFERENCES categories (id),
    name               VARCHAR(150)  NOT NULL,
    price              NUMERIC(10,2) NOT NULL,
    unit               VARCHAR(30)   NOT NULL,
    available_quantity INTEGER       NOT NULL,
    description        VARCHAR(1200),
    image_url          VARCHAR(1000),
    available          BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at         TIMESTAMP     NOT NULL,
    updated_at         TIMESTAMP     NOT NULL
);

CREATE TABLE carts (
    id          BIGSERIAL PRIMARY KEY,
    customer_id BIGINT    NOT NULL UNIQUE REFERENCES users (id),
    updated_at  TIMESTAMP NOT NULL
);

CREATE TABLE cart_items (
    id         BIGSERIAL PRIMARY KEY,
    cart_id    BIGINT  NOT NULL REFERENCES carts (id),
    product_id BIGINT  NOT NULL REFERENCES products (id),
    quantity   INTEGER NOT NULL,
    CONSTRAINT uk_cart_item_product UNIQUE (cart_id, product_id)
);

CREATE TABLE orders (
    id                BIGSERIAL PRIMARY KEY,
    order_number      VARCHAR(40)   NOT NULL UNIQUE,
    checkout_batch_id VARCHAR(40)   NOT NULL,
    customer_id       BIGINT        NOT NULL REFERENCES users (id),
    farmer_id         BIGINT        NOT NULL REFERENCES users (id),
    total_amount      NUMERIC(12,2) NOT NULL,
    status            VARCHAR(30)   NOT NULL,
    payment_method    VARCHAR(30)   NOT NULL,
    payment_status    VARCHAR(30)   NOT NULL,
    shipping_address  VARCHAR(500)  NOT NULL,
    contact_phone     VARCHAR(30)   NOT NULL,
    created_at        TIMESTAMP     NOT NULL,
    updated_at        TIMESTAMP     NOT NULL
);

CREATE TABLE order_items (
    id           BIGSERIAL PRIMARY KEY,
    order_id     BIGINT        NOT NULL REFERENCES orders (id),
    product_id   BIGINT        NOT NULL REFERENCES products (id),
    product_name VARCHAR(150)  NOT NULL,
    unit         VARCHAR(30)   NOT NULL,
    quantity     INTEGER       NOT NULL,
    unit_price   NUMERIC(10,2) NOT NULL,
    line_total   NUMERIC(12,2) NOT NULL
);
```

</details>

---

## Step 4: Configure & Run the Backend in IntelliJ IDEA

When [`AgrivenApplication.java`](../backend/src/main/java/com/app/agriven/AgrivenApplication.java) starts, Spring Boot needs your PostgreSQL password (`DB_PASSWORD`). If your PostgreSQL password is `postgres`, it already works by default—otherwise set it safely in **either** IntelliJ Run Configuration OR a local gitignored `backend/.env` file.

### Option A (Recommended IDE Way): Set Environment Variables in IntelliJ IDEA
1. Open `backend/` in IntelliJ IDEA and let Maven finish syncing dependencies (check the bottom progress bar).
2. Open [`AgrivenApplication.java`](../backend/src/main/java/com/app/agriven/AgrivenApplication.java), click the green ▶ gutter icon once (or click **Run → Edit Configurations...** from the top menu).
3. Select **AgrivenApplication**. If the **Environment variables** input field is hidden, click **Modify options** (or press `Alt+M` / `Cmd+M`) and tick **Environment variables**:

![IntelliJ IDEA Modify Options -> Environment Variables](assets/setup/intellij-modify-options.png)

4. Inside **Environment variables**, paste your database keys separated by semicolons (`;`)—or click the folder/browse icon to enter key/value rows:
   ```text
   DB_URL=jdbc:postgresql://localhost:5432/vayalhub_db;DB_USERNAME=postgres;DB_PASSWORD=YOUR_PG_PASSWORD
   ```

![IntelliJ IDEA Run/Debug Configuration Environment Variables Field](assets/setup/intellij-run-config.png)

5. Click **Apply** → **OK** → **Run (▶)**.  
   Look for this line in the Run console confirming success:
   `Started AgrivenApplication in ... seconds` (`Tomcat started on port 8080`).

---

### Option B (Quick `.env` File Shortcut — Works Everywhere)
Because [`application.properties`](../backend/src/main/resources/application.properties#L3) includes:
```properties
spring.config.import=optional:file:.env[.properties],optional:file:backend/.env[.properties]
```
you can simply copy [`backend/.env.example`](../backend/.env.example) to **`backend/.env`** and put your local PostgreSQL password inside:
```properties
SERVER_PORT=8080
DB_URL=jdbc:postgresql://localhost:5432/vayalhub_db
DB_USERNAME=postgres
DB_PASSWORD=YOUR_PG_PASSWORD
JWT_SECRET=VayalHubSuperSecretKeyForJwtSigningMustBeAtLeast256BitsLong2026
CORS_ALLOWED_ORIGINS=http://localhost:5173
```
*(`.gitignore` already ignores `.env` and `backend/.env` so your personal password is never pushed to GitHub! Do **not** wrap values in quotes—write `DB_PASSWORD=mypassword`, not `"mypassword"`, because Spring `.properties` import preserves literal quotes.)*

---

### Option C (Run Backend Without IntelliJ via Terminal)
```powershell
cd backend
$env:DB_PASSWORD="YOUR_PG_PASSWORD"
.\mvnw.cmd spring-boot:run
```
*(On macOS/Linux, run `DB_PASSWORD="YOUR_PG_PASSWORD" ./mvnw spring-boot:run`.)*

---

## Step 5: Install Frontend Libraries & Run in VS Code

1. Open the **root** `Agriculture-Java-Project/` folder in **VS Code** (`code .`).
2. Open the integrated terminal (<kbd>Ctrl</kbd> + <kbd>&#96;</kbd>) and install React/Vite packages:
   ```bash
   cd frontend
   npm install
   ```
3. Start the Vite React development server:
   ```bash
   npm run dev
   ```
4. Wait for:
   ```text
   VITE v8.4.0 ready
   ➜ Local: http://localhost:5173/
   ```

> **VS Code Java Workspace Tip:**  
> If you also installed VS Code's Java Extension Pack and see old cached red badges on `backend/pom.xml` or `src/test`, press `Ctrl + Shift + P` → run **`Java: Clean Java Language Server Workspace`** → **Restart and delete**. [`.vscode/settings.json`](../.vscode/settings.json) keeps `frontend/` and `target/` cleanly excluded.

---

## Step 6: Open in Browser & Verify Everything Works

With **PostgreSQL running (`5432`)**, **Backend running (`8080`)**, and **Frontend running (`5173`)**:

1. Open the app: **`http://localhost:5173`**
2. Open API docs (optional): **`http://localhost:8080/swagger-ui.html`**
3. Log in on `/login` using the one-click demo buttons or seeded credentials:

| Role | Email | Password | Lands On |
| :--- | :--- | :--- | :--- |
| **Customer** | `customer@vayalhub.com` | `Customer@123` | `/` (Marketplace, Cart, Checkout, My Orders) |
| **Farmer (1)** | `farmer@vayalhub.com` | `Farmer@123` | `/farmer` (*Kaveri Natural Farms* — Farmer Studio & Orders) |
| **Farmer (2)** | `anitha.farm@vayalhub.com` | `Farmer@123` | `/farmer` (*Nilgiri Orchard Collective* — Multi-Farmer Orders Demo) |
| **Admin** | `admin@vayalhub.com` | `Admin@123` | `/admin` (Analytics, Users, Categories, Products, Orders) |

---

## Common Setup Issues & Quick Fixes

| Symptom | Exact Cause | Fix |
| :--- | :--- | :--- |
| `FATAL: password authentication failed for user "postgres"` | PostgreSQL password differs from `:postgres` default | Set `DB_PASSWORD` in IntelliJ Run Configuration (Step 4A) or `backend/.env` (Step 4B) |
| `FATAL: database "vayalhub_db" does not exist` | Forgot to create database in pgAdmin 4 | Create empty `vayalhub_db` in pgAdmin 4 (Step 3.2) and re-run backend |
| `Web server failed to start. Port 8080 was already in use` | Another Java/Tomcat process is still running on `8080` | Stop the older run in IntelliJ or set `SERVER_PORT=8081` + `VITE_API_BASE_URL=http://localhost:8081/api` |
| Frontend loads blank/network error calling backend | Backend isn't running or CORS origin doesn't match | Confirm `AgrivenApplication` started on `:8080` and `CORS_ALLOWED_ORIGINS` matches `http://localhost:5173` |
| `npm` command not found in VS Code terminal | Node.js wasn't installed or terminal opened before install | Install Node.js LTS ([nodejs.org](https://nodejs.org/en/download/)) and restart VS Code |

---

**Next Guide:** [Full REST API & Testing Reference](api-and-setup.md)
