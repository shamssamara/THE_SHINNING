# ✨ THE SHINNING

### A bilingual Android e-commerce marketplace built with Kotlin, Jetpack Compose, FastAPI, and PostgreSQL

**Created by Shams Samara**  
**Copyright © 2026 Shams Samara. All rights reserved.**

![THE SHINNING logo](app/src/main/res/drawable-nodpi/brand_logo.webp)

THE SHINNING is a full-stack **educational marketplace prototype** that demonstrates an Android shopping experience for customers, sellers, and administrators. It combines a colorful mobile interface, a REST API, database-backed workflows, and an administrative approval system for product listings.

> **Project status:** Academic / development demonstration. Orders and payments are simulated. This project has not been independently audited and is **not ready for public commercial deployment**.

## ✨ Main features

### 👤 Customer
- Browse and search products, view details and available stock.
- Add products to the shopping cart and place **demo-only** orders.
- Save delivery addresses for later use.
- View order history and submit ratings/reviews.

### 🏪 Seller
- Create and edit product listings, including images, prices, and stock quantities.
- Submit new or revised listings for administrator review.
- See approval/rejection outcomes and the administrator's rejection reason.
- Track orders relevant to their products.

### 🛡️ Administrator
- Review pending product listings.
- Approve listings or reject them with a reason.
- Manage marketplace content and user account status.
- Access administrative views of relevant orders and reviews.

### 🎨 User experience
- **Arabic (AR) and English (EN)** interface with RTL/LTR support.
- Neon-inspired branding, gradient surfaces, loading states, and navigation animations.
- Custom THE SHINNING logo and **CREATED BY SHAMS SAMARA** credit.
- Room-based local cache for supported data, with server-backed operations for multi-device use.

## 🧰 Technology stack

| Component | Technology |
| --- | --- |
| Android app | Kotlin, Jetpack Compose, Material 3 |
| Local storage | Room |
| Networking & images | OkHttp, Coil |
| API | Python, FastAPI |
| ORM & database | SQLAlchemy, PostgreSQL 17 |
| Authentication & authorization | JWT, server-side role/ownership checks |
| Local infrastructure | Docker Compose |
| Automated backend tests | pytest, temporary SQLite test database |

## 🏗️ Architecture

```mermaid
flowchart TD
    A[Android App — Kotlin / Compose] --> B[FastAPI REST API]
    A --> C[(Room Local Cache)]
    B --> D[(PostgreSQL)]
    B --> E[Product Image Storage]
    S[Seller submits product] --> P[Pending review]
    P --> M{Admin decision}
    M -->|Approve| V[Visible to customers]
    M -->|Reject with reason| R[Seller can revise and resubmit]
```

**Important:** Android communicates with FastAPI, not directly with PostgreSQL. Access decisions for protected operations are checked on the backend; the Android UI alone is not a security boundary.

## 🔄 Product approval workflow

1. A seller submits a new or updated product.
2. The server marks the listing **`PENDING`**.
3. A customer cannot browse the pending listing.
4. An administrator chooses **`APPROVED`** or **`REJECTED`**.
5. A rejected listing retains a reason for the seller; the seller can revise and resubmit.

## 📂 Project structure

```text
THE_SHINNING/
├── app/
│   ├── src/main/java/com/theshinning/market/
│   │   ├── MainActivity.kt
│   │   ├── data/                  # Models, repository, Room/API integration
│   │   └── ui/                    # Compose screens, design and animation
│   └── build.gradle.kts
├── backend/
│   ├── app/                       # FastAPI, models, database, security
│   ├── tests/                     # Backend tests
│   ├── database.sql               # Standalone PostgreSQL schema
│   ├── compose.yaml               # Database and API services
│   ├── Dockerfile
│   ├── .env.example                # Configuration example, no live secrets
│   ├── requirements.txt
│   └── Start-Backend.ps1
├── gradle/
├── README_AR.md
├── ARCHITECTURE_AR.md
├── QA_TEST_PLAN_AR.md
├── gradlew / gradlew.bat
├── settings.gradle.kts
└── README.md
```

## 🚀 Getting started (local development)

### Requirements

- Android Studio and a supported Android SDK (the project targets the Android SDK configured in Gradle).
- JDK 17 or a version compatible with the checked-in Gradle/Android Gradle Plugin settings.
- Docker Desktop with Linux containers enabled.
- Internet access initially to download dependencies and container images. Once downloaded, the local emulator + backend can be demonstrated without Internet access.

### 1. Clone the project

```bash
git clone https://github.com/shamssamara/THE_SHINNING.git
cd THE_SHINNING
```

### 2. Configure the backend

From the `backend` folder in PowerShell:

```powershell
cd backend
Copy-Item .env.example .env
```

Edit **`backend/.env`** to set strong, private values for `DB_PASSWORD` and `JWT_SECRET`. `SEED_DEMO=true` may be used **only for a local demonstration**. Do not commit `.env` to Git.

```powershell
docker compose up -d --build
docker compose ps
curl.exe http://127.0.0.1:8000/health
```

A healthy backend responds with JSON similar to:

```json
{"status":"ok","app":"THE SHINNING","payments":"DEMO ONLY"}
```

Interactive API documentation (while running locally): **http://127.0.0.1:8000/docs**

> **Existing databases:** PostgreSQL stores data in a persistent Docker volume. The SQL initialization file is used only for a newly created database volume. Changing `DB_PASSWORD` in `.env` does not automatically change a password already stored in PostgreSQL. Never use `docker compose down -v` unless intentionally deleting the database and media volumes.

### 3. Run the Android application

1. Open the repository root (the folder with `settings.gradle.kts`) in Android Studio.
2. Let Gradle Sync complete.
3. Start an Android Emulator and run the `app` configuration.
4. For the standard Android Emulator, the host computer is reachable at **`http://10.0.2.2:8000`**.

`localhost` inside the Android Emulator refers to the emulator itself, **not** the Windows host. If running on a physical phone, the API address and network access must be configured for that device.

### 4. Local demo accounts and sample products

The backend supports synthetic sample accounts and products for a local demonstration. With a clean database and demo seeding enabled, use the development credentials documented in [`backend/README.md`](backend/README.md). If a database already contains records, additional demo data may require the separate demo-data restoration script.

**Never enable public access to an instance containing demo accounts.**

### 5. Run backend tests

```powershell
python -m pip install -r backend/requirements-dev.txt
python -m pytest -q backend/tests
```

These tests use temporary SQLite storage for API behavior; they do not replace testing with Docker/PostgreSQL or on physical Android devices.

## 🔌 Selected REST API endpoints

| Method | Endpoint | Purpose |
| --- | --- | --- |
| `POST` | `/api/v1/auth/register` | Register an account |
| `POST` | `/api/v1/auth/login` | Authenticate |
| `GET` | `/api/v1/auth/me` | Retrieve current user |
| `GET` | `/api/v1/sync` | Fetch authorized account data |
| `POST` | `/api/v1/products` | Submit product listing |
| `PUT` | `/api/v1/products/{id}` | Update product listing |
| `POST` | `/api/v1/products/{id}/moderate` | Admin product moderation |
| `POST` | `/api/v1/orders/checkout` | Demo checkout |
| `PUT` | `/api/v1/reviews/{product_id}` | Create/update review |
| `POST` | `/api/v1/addresses` | Save delivery address |
| `POST` | `/api/v1/media/upload` | Upload product image |

For the complete API contract, use FastAPI Swagger UI at `/docs` when the backend is running.

## 🔒 Security considerations

THE SHINNING is an educational project, **not a security-certified product**. The backend includes JWT-based authentication and role checks, but a production deployment would additionally require:

- HTTPS/TLS, secure transport configuration and proper secret management.
- Consistent user-friendly validation errors without returning passwords or internal exception details.
- Rate limiting, robust session/token handling, and administrator MFA.
- Safe audit logging, account recovery, and data privacy controls.
- Database migration, backup, and restoration procedures.
- Production review of image uploads, storage, access policies and dependencies.
- Integration with a real payment processor **only after** appropriate security and regulatory work.

**No real money is charged. Do not enter real payment credentials.**

## 🗂️ Documentation

- [`README_AR.md`](README_AR.md) — Arabic setup and usage guide.
- [`ARCHITECTURE_AR.md`](ARCHITECTURE_AR.md) — System design and role workflows.
- [`QA_TEST_PLAN_AR.md`](QA_TEST_PLAN_AR.md) — Manual QA scenarios.
- [`backend/DATABASE_SETUP.md`](backend/DATABASE_SETUP.md) — PostgreSQL setup and `database.sql` notes.

## 👨‍💻 Author

**Shams Samara**  
GitHub: [@shamssamara](https://github.com/shamssamara)  
Project: [THE_SHINNING](https://github.com/shamssamara/THE_SHINNING)

**CREATED BY SHAMS SAMARA**

## © Copyright and usage permissions

**Copyright © 2026 Shams Samara. All rights reserved.**

The original project source code, documentation, branding, and other original materials are presented under an **all-rights-reserved** notice. **No open-source license is granted** by this repository. Except as permitted by applicable law or GitHub's Terms of Service, permission is required from the copyright holder before copying, modifying, redistributing, sublicensing, or using the original material in another project.

Viewing the public repository does **not** mean the project is licensed for unrestricted reuse. If you would like permission to reuse part of the project, contact the author through the GitHub profile above.

Third-party libraries, tools, fonts, and other externally licensed components remain subject to **their respective licenses and ownership**; this notice does not supersede those licenses. Trademarks and third-party assets, if any, remain the property of their respective owners.

---

<p align="center"><strong>THE SHINNING</strong><br/>Designed and created by <strong>Shams Samara</strong><br/>© 2026 Shams Samara — All Rights Reserved.</p>
