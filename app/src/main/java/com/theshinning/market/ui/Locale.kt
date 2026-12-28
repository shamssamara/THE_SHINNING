package com.theshinning.market.ui

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MarketSettings(context: Context) {
    private val prefs = context.getSharedPreferences("theshinning_ui_settings", Context.MODE_PRIVATE)
    var language by mutableStateOf(prefs.getString("language", "") ?: "")
        private set
    fun updateLanguage(code: String) {
        require(code == "ar" || code == "en")
        language = code
        prefs.edit().putString("language", code).apply()
    }
}

val LocalMarketSettings = staticCompositionLocalOf<MarketSettings> { error("MarketSettings is missing") }

private val englishLabels = mapOf(
    "المدير" to "Admin",
    "إدارة المنصة" to "Platform administration",
    "البائع" to "Seller",
    "إدارة متجرك" to "Manage your store",
    "الزبون" to "Customer",
    "تسوّق بلا حدود" to "Shop without limits",
    "قيد المراجعة" to "Pending review",
    "منشور" to "Published",
    "مرفوض" to "Rejected",
    "جديد" to "New",
    "قيد التجهيز" to "Processing",
    "تم الشحن" to "Shipped",
    "تم التسليم" to "Delivered",
    "ملغي" to "Cancelled",
    "الدفع عند الاستلام" to "Cash on delivery",
    "تحويل بنكي تجريبي" to "Demo bank transfer",
    "بطاقة تجريبية - دون خصم" to "Demo card — no charge",
    "غير مسموح لك بتنفيذ هذا الإجراء" to "You are not allowed to perform this action",
    "مستخدم" to "User",
    "بيانات الدخول غير صحيحة" to "Incorrect sign-in credentials",
    "الحساب موقوف" to "Account suspended",
    "الاسم قصير جداً" to "Name is too short",
    "البريد غير صالح" to "Invalid email address",
    "كلمة المرور 8 أحرف على الأقل" to "Password must contain at least 8 characters",
    "البريد مستخدم" to "Email is already in use",
    "تم إنشاء الحساب" to "Account created successfully",
    "المنتج غير متاح" to "Product unavailable",
    "الكمية المتاحة غير كافية" to "Not enough stock available",
    "أُضيف إلى السلة" to "Added to cart",
    "المنتج غير موجود بالسلة" to "Product not in cart",
    "لا توجد كمية كافية" to "Not enough stock",
    "تم تحديث السلة" to "Cart updated",
    "أدخل عنواناً تفصيلياً 10 أحرف على الأقل" to "Enter an address of at least 10 characters",
    "السلة فارغة" to "Your cart is empty",
    "بعض المنتجات أو الكميات لم تعد متاحة" to "Some products or quantities are no longer available",
    "طريقة الدفع لا يدعمها جميع البائعين" to "Payment option is not supported by all sellers",
    "تم تسجيل الطلب التجريبي بنجاح؛ لم تتم أي عملية دفع فعلية" to "Demo order placed; no real payment occurred",
    "أدخل تقييمك وتعليقاً واضحاً" to "Please provide a rating and a meaningful review",
    "تم نشر تقييمك" to "Review published",
    "غير موجود" to "Not found",
    "تم حذف التعليق" to "Review removed",
    "العنوان والوصف غير كافيين" to "Title or description is too short",
    "راجع السعر والمخزون وطرق الدفع" to "Check price, stock and payment options",
    "تم إرسال الإعلان لمراجعة المدير" to "Listing submitted for admin review",
    "لن يظهر المنتج للزبائن قبل موافقة المدير" to "Your listing stays hidden until the admin approves it",
    "أصبح الإعلان متاحاً للزبائن" to "The listing is now visible to customers",
    "✓ أُضيف إلى السلة" to "✓ Added to cart",
    "تم نشر إعلان المدير" to "Admin listing published",
    "تم حذف الإعلان" to "Listing deleted",
    "تم تحديث حالة الإعلان" to "Listing status updated",
    "تم تفعيل المستخدم" to "User activated",
    "تم إيقاف المستخدم" to "User suspended",
    "الطلب غير موجود" to "Order not found",
    "انتقال حالة الطلب غير مسموح" to "This order status change is not allowed",
    "تم تغيير حالة الطلب" to "Order status updated",
    "يجب كتابة سبب رفض واضح (5 أحرف على الأقل)" to "A rejection reason of at least 5 characters is required",
    "تمت الموافقة على الإعلان ونشره" to "Listing approved and published",
    "تم رفض الإعلان وإبلاغ البائع بالسبب" to "Listing rejected; reason saved for the seller",
    "أدخل اسماً وعنواناً تفصيلياً صحيحاً" to "Enter a label and a valid detailed address",
    "تم حفظ العنوان بنجاح" to "Address saved",
    "تم تحديد العنوان الافتراضي" to "Default address selected",
    "تم حذف العنوان" to "Address deleted",
    "إلكترونيات" to "Electronics",
    "أزياء" to "Fashion",
    "منزل" to "Home",
    "جمال" to "Beauty",
    "رياضة" to "Sports",
    "أخرى" to "Other",
    "سماعات لاسلكية برو" to "Pro Wireless Headphones",
    "ساعة ذكية ألترا" to "Ultra Smartwatch",
    "حقيبة يومية راقية" to "Elegant Daily Bag",
    "حذاء رياضي عصري" to "Modern Running Shoes",
    "كاميرا تصوير احترافية" to "Professional Camera",
    "عناية بالبشرة" to "Skin Care",
    "مصباح مكتب LED" to "LED Desk Lamp",
    "كرسي مكتب أنيق" to "Modern Office Chair",
    "لوحة مفاتيح ميكانيكية" to "Mechanical Keyboard",
    "حقيبة سفر خفيفة" to "Light Travel Bag",
    "زجاجة حرارية" to "Insulated Bottle",
    "سجادة يوغا" to "Yoga Mat",
    "خامة ممتازة وتجربة استخدام جميلة" to "Excellent build quality and a great experience",
    "إضافة للسلة" to "Add to cart",
    "خروج" to "Sign out",
    "إلغاء الطلب وإرجاع المخزون" to "Cancel order and restore stock",
    "اكتشف" to "Discover",
    "السلة" to "Cart",
    "طلباتي" to "My Orders",
    "حسابي" to "Account",
    "الكل" to "All",
    "تألّق في كل اختيار ✨" to "Shine with every choice ✨",
    "عروض تلمع\nبكل التفاصيل!" to "Deals that shine\nin every detail!",
    "أحدث المنتجات، أفضل الاختيارات، تجربة واحدة." to "New arrivals, great picks, one experience.",
    "🛍️  تسوّق الآن" to "🛍️  Shop now",
    "ابحث عن شيء مميز..." to "Search for something special...",
    "ترتيب حسب السعر" to "Sort by price",
    "منتجات تستحق التألق" to "Products worth discovering",
    "لم نعثر على نتائج" to "No matching products",
    "جرّب كلمة أخرى أو غيّر القسم" to "Try another search or category",
    "رجوع" to "Back",
    "تفاصيل المنتج" to "Product details",
    "🛒 أضف إلى سلة التسوّق" to "🛒 Add to cart",
    "الذهاب إلى السلة" to "View cart",
    "طرق الدفع المتاحة" to "Available payment methods",
    "تقييمات الزبائن" to "Customer reviews",
    "آراؤكم تصنع الفرق" to "Your opinion matters",
    "اكتب تقييمك" to "Write a review",
    "رأيك في المنتج" to "Your thoughts about the product",
    "نشر التقييم" to "Publish review",
    "كن أول من يقيّم المنتج" to "Be the first to review",
    "حذف" to "Delete",
    "سلة التسوق 🛒" to "Shopping cart 🛒",
    "سلّتك فارغة" to "Your cart is empty",
    "أضف بعض المنتجات المميزة" to "Add your favorite products",
    "اكتشف المنتجات" to "Discover products",
    "منتج محذوف" to "Deleted product",
    "ناقص" to "Decrease",
    "زائد" to "Increase",
    "المجموع" to "Total",
    "إخفاء إتمام الطلب" to "Hide checkout",
    "متابعة إتمام الطلب" to "Proceed to checkout",
    "عنوان التوصيل" to "Delivery address",
    "المدينة، المنطقة، الشارع، رقم الهاتف" to "City, area, street and phone",
    "اختر وسيلة الدفع (تجريبية)" to "Choose payment method (demo)",
    "لا توجد طريقة دفع مشتركة لكل المنتجات؛ غيّر محتوى السلة" to "No shared payment method for your cart; change your selection",
    "تنبيه: لا يتم تحصيل أي مبالغ أو إرسال الطلب إلى متجر حقيقي." to "No money is charged; this is only a demo order.",
    "تأكيد الطلب التجريبي ✓" to "Place demo order ✓",
    "تتبّع حالات الطلبات من مكان واحد" to "Track all order statuses in one place",
    "لا توجد طلبات بعد" to "No orders yet",
    "ملفي الشخصي" to "My profile",
    "عضو في عالم THE SHINNING" to "Part of THE SHINNING",
    "التقييمات" to "Reviews",
    "تسجيل الخروج" to "Sign out",
    "الإحصائيات" to "Overview",
    "المنتجات" to "Products",
    "المستخدمون" to "Users",
    "الطلبات" to "Orders",
    "التعليقات" to "Comments",
    "إدارة جميع الطلبات" to "Manage all orders",
    "قوة الإدارة\nفي مكان واحد" to "All admin controls\nin one place",
    "تابع البائعين والمنتجات والطلبات والتعليقات" to "Manage sellers, products, orders and reviews",
    "نظرة عامة على المنصة" to "Platform overview",
    "إحصائيات من قاعدة البيانات المحلية" to "Stats from this device",
    "طلبات الشراء" to "Purchases",
    "تحت المراجعة" to "Under review",
    "إجمالي قيمة الطلبات غير الملغاة" to "Total value of active orders",
    "طلبات محاكاة؛ لا تمثّل مدفوعات حقيقية" to "Demo orders, not actual payments",
    "مراجعة الإعلانات الآن" to "Review listings now",
    "حالة المنصة" to "Platform status",
    "🟢 قاعدة البيانات المحلية نشطة" to "🟢 Local database active",
    "🔒 صلاحيات واجهات وتجربة تشغيل محلية (ليست حماية خادم)" to "🔒 Local-only role rules (not server security)",
    "💳 بوابة دفع حقيقية: غير متصلة" to "💳 Real payment gateway: not connected",
    "حذف الإعلان نهائياً؟" to "Permanently delete the listing?",
    "هذه العملية ستزيل الإعلان والتعليقات المرتبطة به من المتجر التجريبي." to "This removes the listing and its reviews from the demo store.",
    "إلغاء" to "Cancel",
    "الإعلانات والمنتجات" to "Listings and products",
    "نشر، رفض، تعديل أو حذف أي إعلان" to "Approve, reject, edit or remove listings",
    "+ إضافة منتج بصلاحية المدير" to "+ Add admin product",
    "ابحث عن منتج" to "Search products",
    "لا توجد منتجات بهذا التصنيف" to "No products in this category",
    "✓ قبول" to "✓ Approve",
    "✕ رفض" to "✕ Reject",
    "✎ تعديل" to "✎ Edit",
    "إدارة المستخدمين" to "User management",
    "تحكم بتفعيل وإيقاف حسابات البائعين والزبائن" to "Enable or suspend sellers and customers",
    "عرض البائعين فقط" to "Show sellers only",
    "نشط" to "Active",
    "موقوف" to "Suspended",
    "إيقاف الحساب" to "Suspend account",
    "تفعيل الحساب" to "Enable account",
    "حذف التعليق؟" to "Delete this comment?",
    "سيتم إزالة التقييم من صفحة المنتج." to "The review will be removed from the product page.",
    "مراقبة التقييمات" to "Review moderation",
    "حذف التعليقات المسيئة أو المخالفة" to "Remove abusive or noncompliant reviews",
    "لا توجد تقييمات" to "No reviews yet",
    "حذف التقييم المخالف" to "Delete review",
    "الرئيسية" to "Home",
    "منتجاتي" to "My Products",
    "إضافة" to "Add",
    "طلبات متجري" to "Store orders",
    "متجرك، علامتك،\nنجاحك القادم" to "Your store, your brand,\nyour next success",
    "لوحة إدارة البائع" to "Seller dashboard",
    "ملخص الأداء" to "Performance summary",
    "أرقام متجرك في هذه النسخة" to "Your demo store performance",
    "منشورة" to "Published",
    "إجمالي الطلبات غير الملغاة" to "Active order total",
    "قيمة طلبات تجريبية؛ ليست إيرادات مالية محصلة" to "Demo order value, not real revenue",
    "+ أضف منتجاً جديداً" to "+ Add new product",
    "آخر طلبات المتجر" to "Latest orders",
    "لا يوجد طلبات بعد" to "No orders yet",
    "حذف الإعلان؟" to "Delete this listing?",
    "سيتم حذف الإعلان والتقييمات المتعلقة به، مع الاحتفاظ بسجل الطلبات السابقة." to "Listing and reviews will be deleted, but past orders remain.",
    "حذف نهائي" to "Delete permanently",
    "إعلانات متجري" to "My listings",
    "موافقة المدير مطلوبة على أي إعلان جديد" to "New listings require admin approval",
    "إضافة منتج ✦" to "Add product ✦",
    "لم تضف أي منتج بعد" to "You have not added any products yet",
    "تعديل" to "Edit",
    "تعذر استيراد الصورة؛ الحد الأقصى 6 ميجابايت" to "Cannot import image (maximum 6 MB)",
    "عودة" to "Back",
    "إضافة منتج جديد" to "Add new product",
    "تعديل المنتج" to "Edit product",
    "نشر بصلاحيات المدير" to "Publish as admin",
    "يرسل للمراجعة قبل النشر" to "Submitted for approval before publishing",
    "اختيار صورة من الجهاز" to "Choose photo from device",
    "تغيير صورة المنتج" to "Change product photo",
    "اسم المنتج" to "Product name",
    "الوصف والمواصفات" to "Description and specifications",
    "القسم" to "Category",
    "السعر (JOD)" to "Price (JOD)",
    "السعر قبل الخصم (JOD)" to "Original price (JOD)",
    "الكمية في المخزون" to "Stock quantity",
    "رمز توضيحي إذا لم تُرفع صورة" to "Emoji placeholder if no image",
    "طرق الدفع التي تقبلها" to "Accepted payment methods",
    "الخيارات البنكية والبطاقات محاكاة فقط، ولا تجمع بيانات بطاقات." to "Bank transfer and card payments are simulated; no card data collected.",
    "💎 حفظ الإعلان" to "💎 Save listing",
    "حساب متجري" to "My store account",
    "بيانات البائع وإحصائيات سريعة" to "Seller details and quick stats",
    "متجرك محلي تجريبي؛ لا توجد دفعات حقيقية أو مزامنة عبر الأجهزة." to "Demo store on this device; no real payments or device sync.",
    "متجر يلمع باختياراتك ✦" to "A store that shines ✦",
    "كيف تريد الدخول؟" to "How would you like to sign in?",
    "ثلاث تجارب متكاملة، منصة واحدة" to "Three roles, one marketplace",
    "دخول الزبون" to "Customer area",
    "اكتشف المنتجات والعروض وأضف للسلة" to "Explore products and add them to cart",
    "مساحة البائع" to "Seller studio",
    "انشر منتجاتك وتابع الطلبات والمبيعات" to "Manage listings, orders and sales",
    "لوحة المدير" to "Admin dashboard",
    "تحكم بالمنتجات والمستخدمين والمراجعات" to "Manage listings, users and reviews",
    "✨ تسوّق · ابتكر · تألق" to "✨ Shop · Create · Shine",
    "نسخة عرض محلية · الطلبات والمدفوعات تجريبية" to "Offline demo · orders and payments are simulated",
    "الدخول" to "Enter",
    "العودة لاختيار الحساب" to "Back to account roles",
    "تسجيل الدخول" to "Sign in",
    "إنشاء حساب" to "Create account",
    "اسم المتجر / البائع" to "Store / seller name",
    "الاسم الكامل" to "Full name",
    "البريد الإلكتروني" to "Email address",
    "كلمة المرور" to "Password",
    "إنشاء حسابي ✨" to "Create my account ✨",
    "حساب تجريبي جاهز" to "Demo account ready",
    "تعبئة بيانات التجربة" to "Fill demo credentials",
    "الأمان والإدارة على الجهاز فقط في هذه النسخة التعليمية" to "Account checks run locally in this educational build",
    "سبب الرفض" to "Rejection reason",
    "اكتب سبب رفض الإعلان حتى يتمكن البائع من تصحيحه" to "Tell the seller what needs to be corrected",
    "تأكيد الرفض" to "Confirm rejection",
    "السبب يجب أن يكون 5 أحرف على الأقل" to "Reason must contain at least 5 characters",
    "سبب الرفض من المدير:" to "Admin rejection reason:",
    "عدّل الإعلان وأعد إرساله للمراجعة" to "Edit the listing and resubmit for review",
    "قائمة انتظار المراجعة" to "Pending review queue",
    "العناوين المحفوظة" to "Saved addresses",
    "إدارة عناوين التوصيل" to "Manage delivery addresses",
    "عنوان جديد" to "New address",
    "اسم العنوان" to "Address label",
    "المنزل" to "Home",
    "العمل" to "Work",
    "حفظ العنوان" to "Save address",
    "جعله افتراضياً" to "Set as default",
    "العنوان الافتراضي" to "Default address",
    "استخدم هذا العنوان" to "Use this address",
    "حفظ هذا العنوان للاستخدام لاحقاً" to "Save this address for later",
    "إضافة عنوان محفوظ" to "Add a saved address",
    "لا توجد عناوين محفوظة بعد" to "No saved addresses yet",
    "تغيير اللغة" to "Change language",
    "جاري التحميل..." to "Loading...",
    "جاري الانتقال..." to "Switching screens...",
    "لغات التطبيق" to "App languages",
    "اختر لغة التطبيق" to "Choose your language",
    "يمكنك تغيير اللغة لاحقاً من أي لوحة" to "You can change the language later",
    "العربية" to "Arabic",
    "الإنجليزية" to "English",
    "متابعة" to "Continue",
    "ترجمة أوصاف المنتجات المدخلة من البائع غير تلقائية" to "Seller-written descriptions are not auto-translated",
    "حول التطبيق" to "About the app",
    "⏳ جاري الاتصال..." to "⏳ Connecting...",
    "⏳ جاري تحديث السلة..." to "⏳ Updating cart...",
    "⏳ جاري تسجيل الطلب..." to "⏳ Placing order...",
    "⏳ جاري رفع الصورة وحفظ الإعلان..." to "⏳ Uploading photo and saving listing...",
    "تسوق ومزامنة متعددة الأجهزة · المدفوعات تجريبية" to "Shop across devices · demo payments only",
    "بيانات متزامنة من PostgreSQL عبر FastAPI" to "Live PostgreSQL data through FastAPI",
    "تجربة تشغيل محلية" to "Local demo mode",
    "تمت العملية على الخادم لكن المزامنة مؤجلة" to "Saved on server; sync pending",
)

fun translate(input: String, language: String): String {
    if (language != "en") return input
    englishLabels[input]?.let { return it }
    val replacements = listOf(
        "مرحباً، " to "Welcome, ",
        "طلب #" to "Order #",
        "الزبون: " to "Customer: ",
        "البائع: " to "Seller: ",
        "العنوان: " to "Address: ",
        "طريقة الدفع: " to "Payment: ",
        "تغيير إلى: " to "Change to: ",
        "يباع بواسطة " to "Sold by ",
        "المتوفر: " to "Available: ",
        " قطعة" to " pcs",
        " قطع" to " items",
        " منتج · أسعار بالدينار الأردني" to " products · JOD prices",
        " إعلان بانتظار الموافقة" to " listings awaiting approval",
        "🚨 لديك " to "🚨 You have ",
        "الاسم: " to "Name: ",
        "البريد: " to "Email: ",
        "الصلاحية: " to "Role: ",
        "إنشاء حساب " to "Create ",
        "أهلاً بك في " to "Welcome to ",
        "دخول إلى " to "Sign in as ",
        "المخزون: " to "Stock: ",
        "اسم المتجر: " to "Store name: ",
        "المعرف: " to "ID: ",
        "أهلاً " to "Welcome ",
        "نجمة " to "Star ",
        " بتصميم فريد وجودة عالية، مناسب للاستخدام اليومي. تفاصيل واضحة وسعر تنافسي." to " with high quality and a unique design, ideal for everyday use. Great value and clear details.",
        "سبب الرفض من المدير: " to "Admin rejection reason: "
    )
    var answer = input
    for ((arabic, english) in replacements) answer = answer.replace(arabic, english)
    // Status and payment methods may be embedded in dynamic strings.
    for ((arabic, english) in englishLabels) answer = answer.replace(arabic, english)
    return answer
}

/** All regular screen Text uses this wrapper, so English/Arabic applies consistently. */
@Composable
fun Text(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: (TextLayoutResult) -> Unit = {},
    style: TextStyle = LocalTextStyle.current
) {
    val language = LocalMarketSettings.current.language
    androidx.compose.material3.Text(
        text = translate(text, language), modifier = modifier, color = color,
        fontSize = fontSize, fontStyle = fontStyle, fontWeight = fontWeight,
        fontFamily = fontFamily, letterSpacing = letterSpacing,
        textDecoration = textDecoration, textAlign = textAlign, lineHeight = lineHeight,
        overflow = overflow, softWrap = softWrap, maxLines = maxLines,
        minLines = minLines, onTextLayout = onTextLayout, style = style
    )
}

@Composable fun LanguageSwitcher() {
    val settings = LocalMarketSettings.current
    val current = settings.language
    TextButton(onClick = { settings.updateLanguage(if (current == "ar") "en" else "ar") }) {
        Icon(Icons.Rounded.Language, contentDescription = "Language", tint = Cyan, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(5.dp))
        Text(if (current == "ar") "EN" else "عربي", color = Gold, fontSize = 12.sp)
    }
}

@Composable fun LanguageIntro(onLanguage: (String) -> Unit) {
    NightBackground {
        Column(
            Modifier.fillMaxSize().padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            BrandLogo(Modifier.size(172.dp))
            Spacer(Modifier.height(16.dp))
            Text("THE SHINNING", color = Gold, fontWeight = FontWeight.Black, fontSize = 30.sp)
            Spacer(Modifier.height(14.dp))
            Text("اختر لغة التطبيق", fontSize = 21.sp, fontWeight = FontWeight.Bold)
            androidx.compose.material3.Text("Choose your language", fontSize = 16.sp, color = Muted)
            Spacer(Modifier.height(26.dp))
            GlassCard(Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = { onLanguage("ar") }, modifier = Modifier.fillMaxWidth().height(58.dp)) {
                    Text("🇯🇴  العربية  —  Arabic", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = { onLanguage("en") }, modifier = Modifier.fillMaxWidth().height(58.dp)) {
                    Text("🇬🇧  English  —  الإنجليزية", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(18.dp))
            Text("يمكنك تغيير اللغة لاحقاً من أي لوحة", color = Muted, fontSize = 12.sp)
            Spacer(Modifier.height(22.dp))
            CreatorSignature()
        }
    }
}
