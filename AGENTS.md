# VayalHub Agent Navigation

- **Build & Ticket Ledger:** `TICKETS.md` (`T-001`–`T-009`)
- **Backend (`backend/pom.xml`):** Spring Boot `3.4.4`, Java `21` bytecode, PostgreSQL `18`, H2 `test` profile (`backend/src/test/resources/application-test.properties`). Entry: `AgrivenApplication.java`; critical checkout locking: `OrderLifecycleHelper.java`.
- **Frontend (`frontend/package.json`):** React `19`, Vite `8`, Tailwind v4, Axios (`frontend/src/api/client.ts`), Contexts (`AuthContext.tsx`, `CartContext.tsx`).
- **Complete File Map & Docs:** `docs/folder-and-file-guide.md`, `docs/fork-and-setup-guide.md`
- **Review Rules:** `CODING_STANDARDS.md`

## Verify Commands
- **Backend:** `cd backend; .\mvnw.cmd -B test` (`./mvnw -B test` on Unix)
- **Frontend:** `cd frontend; npm run lint; if ($LASTEXITCODE -eq 0) { npm run build }`
- **Repo Docs:** Use relative paths (`../backend/...`) in `README.md` and `docs/*.md`; reserve `file:///` links strictly for chat replies.
- **CLI Hygiene:** Pass `$env:PGPASSWORD` before `psql` and `--max-time` on `curl.exe` so scripts never hang waiting for prompts.
- **Windows Local Stack:** Omit `-k ''` on `pg_ctl` or run `postgres.exe` directly; check `Get-NetTCPConnection -LocalPort 8080,5173` before starting local dev servers.
