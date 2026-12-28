# THE SHINNING — Database connections & standalone SQL

**CREATED BY SHAMS SAMARA**

## The standalone file

- `backend/database.sql` contains the PostgreSQL schema (7 tables and their indexes), aligned with `backend/app/models.py`.
- `backend/compose.yaml` mounts it read-only into the PostgreSQL container at `/docker-entrypoint-initdb.d/01-database.sql`.
- The official PostgreSQL container executes init SQL **only when its data directory is empty** (first creation of the named volume).
- On existing installations, `app/main.py` uses SQLAlchemy `Base.metadata.create_all` to create missing tables; neither mechanism changes existing columns. Schema changes should eventually use Alembic migrations.
- The file has no demo accounts or data. The API's `SEED_DEMO=true` option seeds demo accounts when appropriate.

## Start on Windows

1. Open Docker Desktop and switch to Linux containers.
2. Open PowerShell in the `backend` directory.
3. Run `./Start-Backend.ps1` (or `.\Start-Backend.ps1` in PowerShell). The script writes `backend/.env` with random values for `DB_PASSWORD` and `JWT_SECRET` if absent, then runs `docker compose up --build -d`.
4. Check `docker compose ps` and open `http://localhost:8000/health`, then `http://localhost:8000/docs`.
5. View tables: `docker compose exec db psql -U shinning -d shinning -c "\dt"`.
6. View products: `docker compose exec db psql -U shinning -d shinning -c "SELECT id, title, state, rejection_reason FROM products LIMIT 10;"`.

## Connecting through pgAdmin / DBeaver on your Windows PC

| Setting | Value |
| --- | --- |
| Host | `127.0.0.1` |
| Port | `5438` |
| Database | `shinning` |
| Username | `shinning` |
| Password | `DB_PASSWORD` read from `backend/.env` |

The Windows host port `5438` forwards to the PostgreSQL container's internal port `5432`. From inside the `api` service, the connection string uses hostname `db` and internal port `5432`. The Android app **does not** connect directly to PostgreSQL; it calls FastAPI (emulator: `http://10.0.2.2:8000`).

## If the Docker data volume already exists

Do **not** use `docker compose down -v` for normal updates: this permanently deletes the database and media volumes. The SQL file is still available in the project but won't automatically re-run for existing Docker volumes. If you need to re-apply the compatible baseline manually:

```powershell
cd backend
docker compose exec -T db psql -U shinning -d shinning -v ON_ERROR_STOP=1 -f /docker-entrypoint-initdb.d/01-database.sql
```

Since statements use `IF NOT EXISTS`, this does not drop tables or rows. It also does not update changed existing table definitions; use migrations for future changes. Check backup practices before any database migration.

## Keep your data

`docker compose down` stops services but keeps the volumes. `docker compose down -v` **deletes** the database and image volumes; avoid it unless intentionally resetting the demo.
