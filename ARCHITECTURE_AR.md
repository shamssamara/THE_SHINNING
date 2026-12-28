# THE SHINNING — التصميم المعماري v2.0

**CREATED BY SHAMS SAMARA**

## طبقات المشروع

- **Android Kotlin / Compose Material 3:** ثلاث واجهات مستقلة للزبون والبائع والمدير، واختيار لغة AR/EN مع دعم RTL/LTR، وحركات Jetpack Compose عند التنقل، إضافة الإعلان، وإضافة المنتج إلى السلة.
- **MarketRepository:** واجهة عمليات موحّدة تستدعي REST وتحوّل JSON إلى بيانات Compose State؛ لا يُعتمد على منع الضغط على أزرار Admin لتأمين الـ API.
- **CloudTransport (OkHttp):** HTTP API + Bearer JWT + multipart image upload. العنوان الافتراضي للمحاكي `10.0.2.2:8000`، ويمكن تخصيصه عبر Gradle property.
- **Room SQLite Cache:** جدول محلي `cached_records(scope, kind, remoteId, json)`. يحتفظ بالبيانات المسموحة **للجلسة الحالية فقط**، ويفصل البيانات بحسب معرف صاحب الحساب. يستخدم للاطلاع عند تعذر الاتصال، لا لتمرير طلبات بيع أو إدارة وهمية.
- **FastAPI:** مصادقة PBKDF2/JWT، فحص دور المستخدم وسجل الملكية عند كل API، ضبط البيانات بأطر Pydantic، استقبال الصور وتحويلها WebP.
- **PostgreSQL:** SQLAlchemy models للبيانات الحقيقية، والمعاملات المتزامنة في الشراء والقفل على صفوف المخزون أثناء checkout.

## تدفق مراجعة الإعلان

```text
Seller presses Save → POST /api/v1/products → PENDING
Admin's GET /sync → AdminProducts → APPROVED / REJECTED (mandatory reason)
Seller's GET /sync → rejectionReason visible, can edit and resubmit → PENDING
Customer's GET /sync → only APPROVED items from active sellers (available stock)
```

## الجداول

- users: id, name, email, role, passhash, active
- products: id, seller_id, title, description, category, price, old_price, stock, emoji, image_path, payments, state, rejection_reason
- reviews: id, product_id, user_id, stars, comment (unique product/user)
- cart_items: id, user_id, product_id, qty (unique user/product)
- addresses: id, user_id, label, value, is_default
- orders: id, user_id, seller_id, total, payment, address, status, timestamp
- order_lines: id, order_id, product_id, name, price, qty

## صلاحيات الخادم

| الطلب | CUSTOMER | SELLER | ADMIN |
|---|---|---|---|
| مشاهدة المنشور | ✓ | منتجاته | الكل |
| إضافة/تعديل الإعلان | ✗ | ملكه + PENDING | ✓ + APPROVED |
| رفض الإعلان مع السبب | ✗ | ✗ | ✓ |
| سلة/checkout | ✓ | ✗ | ✗ |
| كتابة تعليق | ✓ | ✗ | ✗ |
| إلغاء/تحديث الطلب | ✗ | طلبات متجـره | الكل |
| إدارة الحسابات | ✗ | ✗ | ✓ |
| عناوين محفوظة | عناوينه فقط | ✗ | ✗ |

- إيقاف حساب بائع يمنع وصوله إلى الخادم ويزيل منتجاته من الكتالوج.
- لا يستطيع العميل فرض حالة نشر عبر API، حتى لو عدّل العميل APK، لأن FastAPI يفرض الصلاحيات.
- لا يمكن الإنفاق ببطاقات فعلية: وسائل الدفع COD/BANK/CARD_DEMO كلها **تجريبية**.

## حدود النظام

- لم يتم إجراء بناء APK داخل بيئة الإنشاء لغياب Android SDK وDocker، بينما اختبارات FastAPI على SQLite تعمل.
- يلزم استكمال HTTPS، تشفير بيانات الجلسة محلياً، MFA للإدارة، throttling، إدارة سرية قوية، سجل تدقيق، migrations، وعمليات دفع حقيقية عند التحضير لإطلاق تجاري.


## ملف SQL مستقل

`backend/database.sql` يحتوي على مخطط PostgreSQL المستخرج من SQLAlchemy models، و`backend/compose.yaml` يحمّله تلقائياً عند إنشاء Volume قاعدة بيانات جديدة. لا يُستخدم بدلاً من Alembic migrations عند تغيير بنية قاعدة موجودة.
