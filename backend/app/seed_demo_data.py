"""One-time, repeatable LOCAL-DEV demo data restore for THE SHINNING.

Run inside the existing FastAPI Docker image:
    python -m app.seed_demo_data

This is deliberately NOT a public HTTP endpoint. Existing non-demo accounts,
orders, carts, and addresses are left untouched. The four well-known demo
accounts get their expected passwords and roles restored (development only).
"""
from decimal import Decimal
from uuid import uuid4

from sqlalchemy import select
from sqlalchemy.orm import Session

from .db import Base, SessionLocal, engine
from .models import Product, User
from .security import password_hash, password_ok

DEMO_ACCOUNTS = (
    ("THE SHINNING Admin", "admin@shinning.demo", "ADMIN", "Admin@123"),
    ("Tech Galaxy", "seller@shinning.demo", "SELLER", "Seller@123"),
    ("Shine Fashion", "fashion@shinning.demo", "SELLER", "Seller@123"),
    ("Demo Customer", "customer@shinning.demo", "CUSTOMER", "Customer@123"),
)

DEMO_PRODUCTS = (
    ("سماعات لاسلكية برو", "🎧", "إلكترونيات", "24.99"),
    ("ساعة ذكية ألترا", "⌚", "إلكترونيات", "49.95"),
    ("حقيبة يومية راقية", "👜", "أزياء", "33.50"),
    ("حذاء رياضي عصري", "👟", "أزياء", "29.00"),
    ("كاميرا تصوير احترافية", "📸", "إلكترونيات", "149.99"),
    ("عناية بالبشرة", "🧴", "جمال", "18.75"),
    ("مصباح مكتب LED", "💡", "منزل", "14.99"),
    ("كرسي مكتب أنيق", "🪑", "منزل", "89.00"),
    ("لوحة مفاتيح ميكانيكية", "⌨️", "إلكترونيات", "39.90"),
    ("حقيبة سفر خفيفة", "🧳", "أزياء", "55.00"),
    ("زجاجة حرارية", "🥤", "رياضة", "12.50"),
    ("سجادة يوغا", "🧘", "رياضة", "19.99"),
)


def restore_demo_data(db: Session) -> dict[str, int]:
    """Idempotently repair demo users and insert missing approved demo products."""
    added_users = 0
    repaired_users = 0
    added_products = 0
    accounts: dict[str, User] = {}

    try:
        # Insert users and flush BEFORE products, satisfying products.seller_id FK.
        for name, email, role, password in DEMO_ACCOUNTS:
            user = db.scalar(select(User).where(User.email == email))
            if user is None:
                user = User(
                    id=str(uuid4()), name=name, email=email, role=role,
                    passhash=password_hash(password), active=True,
                )
                db.add(user)
                added_users += 1
            else:
                needs_update = (
                    user.role != role or not user.active
                    or not password_ok(password, user.passhash)
                )
                if needs_update:
                    user.role = role
                    user.active = True
                    user.passhash = password_hash(password)
                    repaired_users += 1
            accounts[email] = user

        db.flush()

        for index, (title, emoji, category, price_text) in enumerate(DEMO_PRODUCTS):
            seller = accounts[
                "fashion@shinning.demo" if category in ("أزياء", "جمال")
                else "seller@shinning.demo"
            ]
            existing = db.scalar(
                select(Product).where(
                    Product.seller_id == seller.id,
                    Product.title == title,
                )
            )
            if existing is not None:
                # Do not rewrite user-edited stock, price, or moderation status.
                continue
            price = Decimal(price_text)
            old_price = (price * Decimal("1.35")).quantize(Decimal("0.01"))
            db.add(Product(
                id=str(uuid4()), seller_id=seller.id, title=title,
                description=f"{title} بجودة عالية وتصميم أنيق. منتج تجريبي قابل للطلب.",
                category=category, price=price, old_price=old_price,
                stock=12 + index * 3, emoji=emoji, image_path="",
                payments="COD,BANK,CARD_DEMO", state="APPROVED", rejection_reason="",
            ))
            added_products += 1

        db.commit()
        return {
            "demo_users_added": added_users,
            "demo_users_repaired": repaired_users,
            "demo_products_added": added_products,
        }
    except Exception:
        db.rollback()
        raise


def main() -> None:
    Base.metadata.create_all(bind=engine)
    with SessionLocal() as session:
        result = restore_demo_data(session)
    print("THE SHINNING demo restore complete:")
    for key, value in result.items():
        print(f"  {key}: {value}")
    print("  demo accounts: 4 (ADMIN, 2 SELLER, CUSTOMER)")
    print("  expected catalog entries: 12")
    print("  WARNING: demo credentials are for LOCAL DEVELOPMENT ONLY")


if __name__ == "__main__":
    main()
