# THE SHINNING · FastAPI + PostgreSQL (development backend)

The Android Studio project is at the repository root. The server is in `backend/app`, and uses **real server-side JWT authorization**. It is not a real payment processing system.

**Standalone SQL schema:** [`database.sql`](database.sql) (also documented in [`DATABASE_SETUP.md`](DATABASE_SETUP.md)). The Compose file mounts this SQL read-only for first-time PostgreSQL initialization; it never resets an existing database.

## Start on Windows with Docker Desktop

```powershell
cd backend
.\Start-Backend.ps1
# or manually create .env with JWT_SECRET, DB_PASSWORD, SEED_DEMO=true:
# docker compose up --build -d
```

Endpoints: **http://localhost:8000/health** and **http://localhost:8000/docs**. PostgreSQL persists in a named Docker volume; uploads persist in a separate volume. Set `SEED_DEMO=false` for a non-demo database after creating an admin by a protected provisioning process.

### Demo accounts (only on an empty DB with SEED_DEMO=true)

| Role | Email | Password |
| --- | --- | --- |
| ADMIN | admin@shinning.demo | Admin@123 |
| SELLER | seller@shinning.demo | Seller@123 |
| SELLER | fashion@shinning.demo | Seller@123 |
| CUSTOMER | customer@shinning.demo | Customer@123 |

Do **not** expose the demo users and passwords, or the HTTP API, to the public internet. `docker compose down` preserves data; `docker compose down -v` **deletes database and uploaded image volumes**.

## API URLs

- `POST /api/v1/auth/login`, `POST /api/v1/auth/register`, `GET /api/v1/auth/me`
- `GET /api/v1/sync`: per-role, per-user filtered snapshot
- `POST /api/v1/products`, `PUT /api/v1/products/{id}`, `DELETE /api/v1/products/{id}`
- `POST /api/v1/products/{id}/moderate` ADMIN only (status APPROVED or REJECTED, rejection reason required)
- `PATCH /api/v1/users/{id}/active` ADMIN only
- `POST /api/v1/media/upload` SELLER or ADMIN (image sanitized and re-encoded as WebP)
- `POST /api/v1/cart/{id}/add`, `POST /api/v1/cart/{id}/delta` CUSTOMER only
- `POST /api/v1/orders/checkout` CUSTOMER only; PostgreSQL row locking and DB transaction
- `PATCH /api/v1/orders/{id}/status` relevant SELLER or ADMIN
- `PUT /api/v1/reviews/{product_id}`, `DELETE /api/v1/reviews/{id}`
- `POST /api/v1/addresses`, `PATCH /api/v1/addresses/{id}/default`, `DELETE /api/v1/addresses/{id}`

All private endpoints use `Authorization: Bearer <access_token>`. All cards and bank transfers are **simulations**. Product images are retrievable via `/media/{file}.webp`.

## Test without Docker/PostgreSQL (unit/integration flow using SQLite)

Create a Python 3.12 virtual environment and install `requirements-dev.txt`, then run:

```sh
python -m pytest -q backend/tests
```

The tests use ephemeral SQLite to verify the actual authorization and API workflows; the default deployment uses PostgreSQL. The tests are not a substitute for Docker integration tests under concurrent load.

## Production gaps

Before production: HTTPS reverse proxy, stronger auth/refresh-token revocation, admin MFA, rate limiting, email verification and password reset, audit logs, migrations (Alembic), S3-compatible image storage, quotas/moderation, anti-fraud, backups, a licensed PSP and verified webhooks, privacy/retention and legal review. JWT is currently 12 hours, stored client-side in demo preferences. Dev demo seeded credentials must be disabled in production.
