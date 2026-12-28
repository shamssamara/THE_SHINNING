# ✨ THE SHINNING v2.0 · Android Kotlin + Room + FastAPI + PostgreSQL

**CREATED BY SHAMS SAMARA**

هذا مشروع Android Studio + خادم Python FastAPI + PostgreSQL داخل Docker. احتفظت النسخة الجديدة بتصميم THE SHINNING السابق، شعارها الملون، التحميل والأنيميشن وإضافة المنتج الاحتفالية، وشاشة اختيار اللغة **العربية / الإنجليزية** (RTL/LTR)، وواجهات **Customer / Seller / Admin**.

> **نطاق النسخة:** مشروع تجريبي متكامل لتدفق البيانات بين أجهزة مختلفة، وليس نظام تجارة إلكترونية جاهزاً لإطلاق عام. لا توجد مدفوعات حقيقية ولا شركة شحن؛ COD/BANK/CARD_DEMO خيارات محاكاة. الحماية الأساسية صارت في الخادم، لكن ما زالت تنقص حماية الإنتاج (MFA، حدود المعدل، بريد موثّق، بوابة دفع رسمية، HTTPS، اختبارات وتدقيق شامل).

## قاعدة البيانات المستقلة وكيفية ربطها

- الملف المستقل: **`backend/database.sql`** (7 جداول وفهارسها)، مطابق لتعريفات `backend/app/models.py`.
- مربوط في `backend/compose.yaml` كملف للتهيئة الأولى لقاعدة PostgreSQL فقط. **لا يحذف ولا يعيد ضبط البيانات القديمة.**
- في Windows، افتح pgAdmin أو DBeaver واستخدم Host `127.0.0.1`، المنفذ `5438`، Database `shinning`، Username `shinning`، وكلمة المرور `DB_PASSWORD` من `backend/.env`.
- في المحاكي Android، التطبيق يتصل بـ FastAPI على `http://10.0.2.2:8000` (لا يتصل بقاعدة البيانات مباشرة).
- لعرض الجداول من Terminal داخل `backend`: `docker compose exec db psql -U shinning -d shinning -c "\dt"`.
- التعليمات التفصيلية في **`backend/DATABASE_SETUP.md`**.

## 1. تشغيل الخادم أولاً (Windows + Docker Desktop)

1. شغّل **Docker Desktop** وتأكد أن Linux Containers تعمل.
2. فك ضغط ZIP، افتح PowerShell في مجلد `THE_SHINNING_FULLSTACK/backend`.
3. نفّذ:

```powershell
.\Start-Backend.ps1
```

إذا كان PowerShell يمنع تشغيل السكربت، استخدم `powershell -ExecutionPolicy Bypass -File .\Start-Backend.ps1` من داخل مجلد backend (للجلسة الحالية). السكربت يُنشئ `backend/.env` بكلمات مرور عشوائية محلية (إذا لم يكن موجوداً)، ثم يبني الصورة ويشغّل PostgreSQL وFastAPI.

4. افتح **http://localhost:8000/health**. المتوقع `status: ok`، ثم **http://localhost:8000/docs** لمراجعة REST API.
5. لحفظ بياناتك وإيقاف الخدمات: `docker compose down` (لا تستخدم `-v` إلا إذا أردت حذف البيانات نهائياً).

**حسابات اختبار فقط** (تُنشأ مرة عند أول تشغيل لقاعدة فارغة إذا `SEED_DEMO=true`):

| الدور | البريد | كلمة المرور |
|---|---|---|
| Admin | `admin@shinning.demo` | `Admin@123` |
| Seller | `seller@shinning.demo` | `Seller@123` |
| Seller | `fashion@shinning.demo` | `Seller@123` |
| Customer | `customer@shinning.demo` | `Customer@123` |

⚠️ لا تفتح منفذ 8000 على الإنترنت العام ولا تستخدم هذه الحسابات في الإنتاج؛ السيرفر التجريبي يستخدم HTTP بدون TLS.

## 2. فتح التطبيق في Android Studio

1. اختر **File → Open** وافتح **مجلد الجذر** الذي يحتوي على `settings.gradle.kts`، وليس مجلد `app` أو `backend` وحدهما.
2. اسمح لـ Gradle Sync بتحميل المكتبات (Kotlin 2.1.20، Compose، Room 2.7.2، KSP 2.1.20-1.0.31، OkHttp، Coil). يتطلب إنترنت وAndroid SDK 35 وJDK 17.
3. اختر محاكي Android (API 35 أو API 37) واضغط **Run**.
4. **عنوان API الافتراضي للمحاكي:** `http://10.0.2.2:8000`، وهو عنوان Windows host من Android emulator. افتح الخادم أولاً وإلا سيظهر خطأ اتصال عند تسجيل الدخول. للمحاكي **لا تستخدم localhost** في الـ API URL.
5. **الهاتف الحقيقي:** اجعل الهاتف والكمبيوتر على نفس Wi‑Fi، واحصل على IPv4 الكمبيوتر بواسطة `ipconfig`، ثم أضف في ملف `gradle.properties` (أو إعداد Run configuration) السطر:

```properties
SHINNING_API_BASE_URL=http://192.168.1.100:8000
```

**استبدل** `192.168.1.100` بعنوان الكمبيوتر الفعلي. اسمح لويندوز Firewall باتصالات الشبكة المحلية إلى منفذ 8000 فقط إذا كان ذلك مناسباً لشبكتك. لا تعرّض الخادم للشبكة العامة.

6. لأجل نسخة محلية سابقة بلا خادم إن احتجتها لتصميم الواجهة فقط، استخدم `SHINNING_CLOUD_MODE=false` في `gradle.properties`. **الافتراضي true** حتى تتصل بالأجهزة عن طريق PostgreSQL. وضع offline لا يمنح أي صلاحيات على الخادم ولا يرسل أي معاملات إليه.

### ما المختلف عن النسخة المحلية؟

- **PostgreSQL هو المصدر الرسمي** للحسابات، المنتجات، حالة المراجعة، التعليقات، العناوين، السلة، الطلبات والمخزون.
- **FastAPI** يراجع JWT والدور وصاحب الإعلان/الطلب عند كل إجراء؛ تغيير دور المستخدم في APK لا يمنح صلاحيات الخادم.
- **Room** على هاتف كل مستخدم يحفظ نسخة من البيانات التي يحق له رؤيتها فقط حسب معرف حسابه. إذا انقطع الخادم، يستطيع رؤية البيانات المخزنة مسبقاً ولكن **لا يستطيع إجراء عملية شراء أو إدارة منتج أو موافقة دون رد ناجح من الخادم**.
- تحديث دوري كل ~7.5 ثوانٍ في الخلفية أثناء فتح التطبيق لمزامنة الشاشات بين المستخدمين، ومزامنة أخرى بعد كل عملية ناجحة. رفع الإعلان وتسجيل الدخول والشراء وإضافة السلة تستخدم عمليات غير متزامنة لإبقاء حركة الواجهة مستجيبة.
- الصور تُرفع للـ API بعد اختيارها، ويُعاد حفظها على الخادم بتنسيق WebP؛ يتم تحميلها وعرضها داخل التطبيق.
- الإدارة: `PENDING` عند نشر أو تعديل البائع، `APPROVED` عند الموافقة، `REJECTED` مع حفظ السبب ليشاهده البائع. البائع لا يستطيع موافقة إعلان نفسه، والزبون لا يرى الإعلان قبل اعتماده.
- الدفع **محاكاة فقط**، والمخزون يحسم داخل معاملة قاعدة البيانات مع `SELECT FOR UPDATE` في PostgreSQL لمنع بيع عدد أكبر من المتاح عند التزاحم.

## 3. جرّب سير العمل من جهازين

1. شغّل `backend` على الكمبيوتر، ثم افتح التطبيق على جهاز أول كـ Seller (`seller@shinning.demo`).
2. اضغط **إضافة منتج**، اختر الصورة والسعر والفئة والمخزون وطرق الدفع التجريبية، ثم حفظ. بعد نجاح الحفظ تظهر حركة احتفال ورسالة «أُرسل للمراجعة».
3. افتح التطبيق على جهاز ثانٍ وسجّل دخول Admin (`admin@shinning.demo`). بعد المزامنة سيظهر الإعلان في **المنتجات** بحالة `PENDING`.
4. اختَر «رفض» وأدخل سبباً من 5 أحرف أو أكثر. راجع جهاز البائع؛ سيظهر السبب، ويمكن تعديل المنتج ثم إعادة إرساله.
5. وافق Admin على الإعلان، وادخل كـ Customer لرؤية المنتج في الكتالوج.
6. أضفه للسلة، احفظ عنواناً افتراضياً، اختر COD أو وسيلة دفع تجريبية مقبولة، وأنشئ الطلب.
7. ادخل كـ Seller وشاهد طلب متجرك، وحوّل حالته إلى تجهيز ثم شحن ثم تسليم؛ راقب ظهورها عند الزبون.

**تنبيه:** إذا استخدمت جهاز Android واحداً، يمكنك التبديل بين الحسابات عبر تسجيل الخروج/الدخول، لكن ميزة المزامنة بين الأجهزة تظهر بوضوح عند استخدام جهازين متصلين بنفس API.

## 4. تنظيم الملفات

```text
THE_SHINNING_FULLSTACK/
├── app/src/main/java/com/theshinning/market/
│   ├── MainActivity.kt
│   ├── data/MarketRepository.kt         (واجهات عمليات السوق)
│   ├── data/Models.kt                   (نماذج Kotlin)
│   ├── data/cloud/CloudTransport.kt     (REST + JWT + رفع الصور)
│   ├── data/cloud/CacheDatabase.kt      (Room: SQLite cache)
│   ├── ui/Locale.kt                    (AR / EN)
│   ├── ui/Animations.kt                (حركات الانتقال والإضافة)
│   ├── ui/Design.kt                    (تصميم Material 3)
│   └── ui/screens/                     (الشاشات الثلاث)
├── backend/
│   ├── app/main.py                     (FastAPI Routes + RBAC)
│   ├── app/models.py                   (SQLAlchemy Models)
│   ├── app/security.py                 (JWT + PBKDF2)
│   ├── app/db.py
│   ├── database.sql                  (PostgreSQL schema standalone)
│   ├── DATABASE_SETUP.md            (الاتصال وإدارة قاعدة البيانات)
│   ├── tests/test_api.py               (اختبار سير العمل والصلاحيات)
│   ├── compose.yaml                    (PostgreSQL + API)
│   ├── Dockerfile
│   ├── Start-Backend.ps1
│   └── Stop-Backend.ps1
├── settings.gradle.kts
└── gradlew.bat
```

## 5. ملاحظات أمان وعملية مهمة

- استخدام HTTP مفعّل **لـ Debug build فقط** على Android لغرض التجربة داخل الشبكة المحلية. إعداد Release لا يسمح بمرور HTTP غير مشفّر؛ قبل النشر يجب تركيب **HTTPS حقيقي** وتغيير `SHINNING_API_BASE_URL`.
- JWT صالح 12 ساعة، ومخزّن حالياً في Preferences للتجربة؛ في نظام إنتاجي استخدم Android Keystore/Encrypted Storage وتصميم جلسات قابلة للإلغاء والتجديد.
- قاعدة البيانات على Docker محفوظة في Volume منفصل. **نسخة JSON السابقة المحلية لا تُنقل تلقائياً إلى PostgreSQL**، لأن ذلك قد ينقل مستخدمين/كلمات مرور تجريبية دون موافقة.
- لا توجد وظائف دفع حقيقية أو حفظ بطاقات؛ لا تضع بيانات بطاقات مصرفية فعلية داخل التطبيق.
- الاختبار الآلي لـ FastAPI يعمل باستخدام SQLite مؤقتة، ولا يحاكي بالضرورة السلوك الدقيق للتوازي في PostgreSQL. 
- تم فحص Python وتشغيل اختبار API، والتحقق من ملفات Android إجرائياً؛ **لم يتوفر Android SDK أو Docker للتأكد من بناء APK أو تشغيل التطبيق فعلياً داخل بيئة الإنشاء**.

## 6. إذا ظهر الخطأ القديم Locale.kt

تم إصلاح تعارض JVM بين `var language` و`setLanguage()` بإعادة تسمية الدالة إلى `updateLanguage()` وتحديث أماكن استدعائها، مع الحفاظ على اختيار اللغة المحفوظ.

---

**THE SHINNING · AR / EN · CREATED BY SHAMS SAMARA**
