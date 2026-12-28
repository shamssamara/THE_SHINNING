# إصلاح تعطل FastAPI عند Seed Demo

**المشكلة:** `ForeignKeyViolation: products_seller_id_fkey` أثناء تشغيل `seed_demo()`.

**السبب:** تمت إضافة سجلات `User` و`Product` إلى SQLAlchemy Session دون ترتيب إدخال صريح؛ يمكن لـ SQLAlchemy إرسال INSERT للمنتجات قبل البائعين عند عدم تعريف علاقة ORM بينهم.

**الحل:** إضافة `db.flush()` بعد إنشاء حسابات Admin/Seller/Customer، وقبل توليد المنتجات. ينفذ `flush` عمليات INSERT للحسابات داخل نفس المعاملة **دون commit منفصل**، فتحفظ المفاتيح المرجعية الصحيحة.

## التحديث على Windows

1. احتفظ بنسخة من مجلد المشروع الحالي وأغلق Android Studio قبل استبدال الملفات.
2. استبدل `backend/app/main.py` بالنسخة الموجودة هنا، أو أضف سطر `db.flush()` مباشرة قبل `goods = [` في الدالة `seed_demo`.
3. افتح PowerShell داخل `backend` ثم نفّذ:

```powershell
docker compose up -d --build api
docker compose ps
Invoke-RestMethod http://127.0.0.1:8000/health
```

**لا تستخدم** `docker compose down -v` ولا تحذف Volume قاعدة البيانات؛ هذا الإصلاح لا يتطلب إعادة إنشاء PostgreSQL.

إذا بقي الخادم يعيد التشغيل، اعرض الخطأ الجديد بواسطة `docker compose logs --tail=100 api`.
