# THE SHINNING 2.0 — Delivery Notes

- Android: Kotlin-only UI (Jetpack Compose, Material 3), 3 roles, AR/EN, animations, seller listing approval, saved addresses and THE SHINNING branding with `CREATED BY SHAMS SAMARA`.
- Backend: Python FastAPI with real role/ownership checks, password hashes + JWT, PostgreSQL SQLAlchemy models, product moderation with reason, per-account catalog/cart/orders/addresses/reviews, and demo payments only.
- Caching: Room SQLite cache scoped by authenticated user, with background sync and offline read-only behavior.
- Image pipeline: local picker -> authenticated upload -> server WebP -> Coil Compose display.
- Backend tests: passed on local SQLite TestClient, including the key approval and checkout flows.
- Static checks: Kotlin parser run (compiler cannot resolve Android libraries without Android SDK); Android XML parsed successfully; no APK or Docker-based PostgreSQL runtime test was possible here.
- Startup: `backend/Start-Backend.ps1` on Windows (Docker Desktop required), then open the ZIP root in Android Studio and run on emulator. Default API address `http://10.0.2.2:8000`.
- For a real public release: HTTPS, production-only credentials, user-verification/recovery, admin MFA, rate limits, migrations, secure token storage, auditing, a payment provider, privacy policies and device/DB concurrency testing remain necessary.
