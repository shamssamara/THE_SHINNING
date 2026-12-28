package com.theshinning.market.data

import android.content.Context
import android.os.Looper
import com.theshinning.market.BuildConfig
import com.theshinning.market.data.cloud.CloudTransport
import com.theshinning.market.data.cloud.RoomMarketCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import android.net.Uri
import android.util.Patterns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateListOf
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * CLOUD_MODE=true: FastAPI/PostgreSQL is authoritative. Room caches only the signed-in user's
 * permitted data. There is NO local-authorized fallback when the API is unavailable.
 * CLOUD_MODE=false: original single-device educational demo remains available.
 */
class MarketRepository(private val context: Context) {
    private val preferences = context.getSharedPreferences("theshinning_demo_v1", Context.MODE_PRIVATE)
    val cloudEnabled: Boolean = BuildConfig.CLOUD_MODE
    private val transport = if (cloudEnabled) CloudTransport(BuildConfig.API_BASE_URL) else null
    private val cache = if (cloudEnabled) RoomMarketCache(context) else null
    private var accessToken: String = preferences.getString("cloud_access_token", "").orEmpty()
    var connectionText by mutableStateOf(if (cloudEnabled) "Cloud · Connecting" else "Offline demo")
        private set
    val apiAddress: String get() = BuildConfig.API_BASE_URL
    val users = mutableStateListOf<Account>()
    val products = mutableStateListOf<Product>()
    val reviews = mutableStateListOf<Review>()
    val cart = mutableStateListOf<CartItem>()
    val orders = mutableStateListOf<Order>()
    val addresses = mutableStateListOf<SavedAddress>()
    var session by mutableStateOf<String?>(null)
        private set
    val me: Account? get() = users.firstOrNull { it.id == session && it.active }
    val published: List<Product> get() = products.filter { it.state == ListingState.APPROVED && it.stock > 0 && users.any { u -> u.id == it.sellerId && u.active } }
    private fun newId() = UUID.randomUUID().toString()
    private fun ByteArray.hex() = joinToString("") { "%02x".format(it.toInt() and 255) }
    private fun salt() = ByteArray(16).also { SecureRandom().nextBytes(it) }.hex()
    private fun hash(pass: String, salt: String): String {
        val bytes = salt.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        val spec = PBEKeySpec(pass.toCharArray(), bytes, 120000, 256)
        return try { SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded.hex() } finally { spec.clearPassword() }
    }
    private fun account(name: String, email: String, role: Role, pass: String): Account {
        val salt = salt(); return Account(newId(), name.trim(), email.trim().lowercase(), role, salt, hash(pass, salt))
    }
    init {
        if (cloudEnabled) {
            val previousId = preferences.getString("cloud_session", null)
            if (!previousId.isNullOrBlank() && accessToken.isNotBlank()) {
                runCatching {
                    val snapshot = runBlocking(Dispatchers.IO) { requireNotNull(cache).read(previousId) }
                    decodeRoot(snapshot)
                    session = previousId.takeIf { id -> users.any { it.id == id && it.active } }
                }.onFailure { connectionText = "Cached data unavailable" }
            }
        } else {
            if (!preferences.contains("store")) seed() else runCatching { load() }.onFailure { seed() }
            session = preferences.getString("session", null)?.takeIf { id -> users.any { it.id == id && it.active } }
        }
    }

    private fun api(method: String, path: String, data: JSONObject? = null) =
        runBlocking(Dispatchers.IO) { requireNotNull(transport).request(method, path, accessToken, data) }

    private fun resultError(detail: String) = ResultMessage(false, detail.ifBlank { "تعذر الاتصال بالخادم" })

    private fun onUiThread(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) block()
        else runBlocking(Dispatchers.Main.immediate) { block() }
    }

    private fun remoteAction(method: String, path: String, data: JSONObject? = null, success: String): ResultMessage {
        val response = api(method, path, data)
        if (!response.ok) {
            connectionText = if (response.code == 0) "Offline · Read-only cache" else "API error ${response.code}"
            if (response.code == 401) signOut()
            return resultError(response.detail)
        }
        val syncResult = refreshCloud()
        // The write was acknowledged by FastAPI. A later cache refresh failure must not
        // cause customers to retry an already-completed checkout or duplicate a listing.
        return if (syncResult.ok) ResultMessage(true, success)
        else ResultMessage(true, "$success · تمت العملية على الخادم لكن المزامنة مؤجلة")
    }

    /** Pull the authoritative per-role view; called after writes and when app resumes. */
    fun refreshCloud(): ResultMessage {
        if (!cloudEnabled || session == null || accessToken.isBlank()) return ResultMessage(false, "Not signed in")
        val response = api("GET", "/sync")
        if (!response.ok) {
            connectionText = if (response.code == 0) "Offline · Read-only cache" else "API error ${response.code}"
            if (response.code == 401) signOut()
            return resultError(response.detail)
        }
        return try {
            onUiThread { decodeRoot(response.json) }
            runBlocking(Dispatchers.IO) { requireNotNull(cache).write(requireNotNull(session), response.json) }
            connectionText = "Cloud · Synced"
            ResultMessage(true, "Synced")
        } catch (e: Exception) {
            resultError("Cache sync failed: ${e.message}")
        }
    }

    /** Non-blocking periodic refresh for multi-device updates. */
    suspend fun refreshCloudAsync() {
        if (!cloudEnabled || session == null || accessToken.isBlank()) return
        val response = withContext(Dispatchers.IO) { requireNotNull(transport).request("GET", "/sync", accessToken) }
        if (response.ok && session != null) {
            decodeRoot(response.json)
            withContext(Dispatchers.IO) { requireNotNull(cache).write(requireNotNull(session), response.json) }
            connectionText = "Cloud · Synced"
        } else {
            connectionText = if (response.code == 0) "Offline · Read-only cache" else "API error ${response.code}"
            if (response.code == 401) signOut()
        }
    }
    private fun allow(vararg roles: Role) = me?.takeIf { it.role in roles }
    private fun denied() = ResultMessage(false, "غير مسموح لك بتنفيذ هذا الإجراء")
    fun displayName(id: String) = users.firstOrNull { it.id == id }?.name ?: "مستخدم"
    fun productReviews(id: String) = reviews.filter { it.productId == id }
    fun rating(id: String) = productReviews(id).let { r -> if (r.isEmpty()) 0.0 else r.map { it.stars }.average() }
    fun myCart(): List<CartItem> = cart.filter { it.userId == session }
    fun cartTotal() = myCart().sumOf { c -> (products.firstOrNull { it.id == c.productId }?.price ?: 0.0) * c.qty }
    fun myOrders() = orders.filter { it.userId == session }.sortedByDescending { it.timestamp }
    fun merchantOrders() = orders.filter { it.sellerId == session }.sortedByDescending { it.timestamp }
    fun myAddresses(): List<SavedAddress> = addresses.filter { it.userId == session }.sortedWith(compareByDescending<SavedAddress> { it.isDefault }.thenBy { it.label })
    fun defaultAddress(): SavedAddress? = myAddresses().firstOrNull()
    fun saveAddress(label: String, value: String, makeDefault: Boolean = true): ResultMessage {
        if (cloudEnabled) return remoteAction("POST", "/addresses", JSONObject().put("label", label).put("value", value).put("makeDefault", makeDefault), "تم حفظ العنوان بنجاح")
        val customer = allow(Role.CUSTOMER) ?: return denied()
        val clean = value.trim()
        if (label.trim().length < 2 || clean.length < 10) return ResultMessage(false, "أدخل اسماً وعنواناً تفصيلياً صحيحاً")
        val duplicate = addresses.indexOfFirst { it.userId == customer.id && it.value.equals(clean, true) }
        val shouldDefault = makeDefault || myAddresses().isEmpty()
        if (shouldDefault) for (i in addresses.indices) if (addresses[i].userId == customer.id) addresses[i] = addresses[i].copy(isDefault = false)
        if (duplicate >= 0) addresses[duplicate] = addresses[duplicate].copy(label = label.trim(), value = clean, isDefault = shouldDefault || addresses[duplicate].isDefault)
        else addresses.add(SavedAddress(newId(), customer.id, label.trim(), clean, shouldDefault))
        save(); return ResultMessage(true, "تم حفظ العنوان بنجاح")
    }
    fun selectDefaultAddress(id: String): ResultMessage {
        if (cloudEnabled) return remoteAction("PATCH", "/addresses/$id/default", success = "تم تحديد العنوان الافتراضي")
        val customer = allow(Role.CUSTOMER) ?: return denied()
        if (addresses.none { it.id == id && it.userId == customer.id }) return denied()
        for (i in addresses.indices) if (addresses[i].userId == customer.id) addresses[i] = addresses[i].copy(isDefault = addresses[i].id == id)
        save(); return ResultMessage(true, "تم تحديد العنوان الافتراضي")
    }
    fun deleteAddress(id: String): ResultMessage {
        if (cloudEnabled) return remoteAction("DELETE", "/addresses/$id", success = "تم حذف العنوان")
        val customer = allow(Role.CUSTOMER) ?: return denied()
        val entry = addresses.firstOrNull { it.id == id && it.userId == customer.id } ?: return denied()
        addresses.remove(entry)
        if (entry.isDefault) {
            val next = addresses.indexOfFirst { it.userId == customer.id }
            if (next >= 0) addresses[next] = addresses[next].copy(isDefault = true)
        }
        save(); return ResultMessage(true, "تم حذف العنوان")
    }

    fun signIn(role: Role, email: String, password: String): ResultMessage {
        if (cloudEnabled) return cloudSignIn("/auth/login", role, email, password)
        val user = users.firstOrNull { it.role == role && it.email == email.trim().lowercase() } ?: return ResultMessage(false, "بيانات الدخول غير صحيحة")
        if (!user.active) return ResultMessage(false, "الحساب موقوف")
        if (!MessageDigest.isEqual(hash(password, user.salt).toByteArray(), user.hash.toByteArray())) return ResultMessage(false, "بيانات الدخول غير صحيحة")
        session = user.id; preferences.edit().putString("session", user.id).apply()
        return ResultMessage(true, "أهلاً ${user.name}")
    }
    fun signUp(role: Role, name: String, email: String, password: String): ResultMessage {
        if (cloudEnabled) return cloudSignIn("/auth/register", role, email, password, name)
        if (role == Role.ADMIN) return denied()
        if (name.trim().length < 3) return ResultMessage(false, "الاسم قصير جداً")
        if (!Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) return ResultMessage(false, "البريد غير صالح")
        if (password.length < 8) return ResultMessage(false, "كلمة المرور 8 أحرف على الأقل")
        if (users.any { it.email == email.trim().lowercase() }) return ResultMessage(false, "البريد مستخدم")
        val user = account(name, email, role, password); users.add(user); session = user.id; save()
        return ResultMessage(true, "تم إنشاء الحساب")
    }
    private fun cloudSignIn(path: String, role: Role, email: String, password: String, name: String = ""): ResultMessage {
        val payload = JSONObject().put("role", role.name).put("email", email.trim()).put("password", password)
        if (path.endsWith("register")) payload.put("name", name)
        val response = api("POST", path, payload)
        if (!response.ok) return resultError(response.detail)
        accessToken = response.json.optString("access_token")
        val current = response.json.optJSONObject("user") ?: return resultError("Invalid login response")
        val id = current.optString("id")
        if (id.isBlank() || accessToken.isBlank()) return resultError("Invalid session")
        onUiThread { session = id }
        preferences.edit().putString("cloud_access_token", accessToken).putString("cloud_session", id).apply()
        val sync = refreshCloud()
        if (!sync.ok) { signOut(); return sync }
        return ResultMessage(true, if (path.endsWith("register")) "تم إنشاء الحساب" else "أهلاً ${me?.name ?: ""}")
    }
    fun signOut() {
        onUiThread {
            session = null
            if (cloudEnabled) {
                accessToken = ""
                users.clear(); products.clear(); reviews.clear(); cart.clear(); orders.clear(); addresses.clear()
                preferences.edit().remove("cloud_access_token").remove("cloud_session").apply()
            } else preferences.edit().remove("session").apply()
        }
    }

    fun addToCart(id: String): ResultMessage {
        if (cloudEnabled) return remoteAction("POST", "/cart/$id/add", success = "أُضيف إلى السلة")
        val buyer = allow(Role.CUSTOMER) ?: return denied()
        val p = published.firstOrNull { it.id == id } ?: return ResultMessage(false, "المنتج غير متاح")
        val index = cart.indexOfFirst { it.userId == buyer.id && it.productId == id }
        val quantity = if (index >= 0) cart[index].qty else 0
        if (quantity >= p.stock) return ResultMessage(false, "الكمية المتاحة غير كافية")
        if (index >= 0) cart[index] = cart[index].copy(qty = quantity + 1) else cart.add(CartItem(buyer.id, id, 1))
        save(); return ResultMessage(true, "أُضيف إلى السلة")
    }
    fun updateQty(id: String, delta: Int): ResultMessage {
        if (cloudEnabled) return remoteAction("POST", "/cart/$id/delta", JSONObject().put("delta", delta), "تم تحديث السلة")
        val buyer = allow(Role.CUSTOMER) ?: return denied()
        val index = cart.indexOfFirst { it.userId == buyer.id && it.productId == id }
        if (index < 0) return ResultMessage(false, "المنتج غير موجود بالسلة")
        val next = cart[index].qty + delta
        if (next <= 0) cart.removeAt(index) else {
            val stock = published.firstOrNull { it.id == id }?.stock ?: return ResultMessage(false, "المنتج غير متاح")
            if (next > stock) return ResultMessage(false, "لا توجد كمية كافية")
            cart[index] = cart[index].copy(qty = next)
        }
        save(); return ResultMessage(true, "تم تحديث السلة")
    }
    fun checkout(address: String, payment: PayMethod): ResultMessage {
        if (cloudEnabled) return remoteAction("POST", "/orders/checkout", JSONObject().put("address", address).put("payment", payment.name), "تم تسجيل الطلب التجريبي بنجاح؛ لم تتم أي عملية دفع فعلية")
        val buyer = allow(Role.CUSTOMER) ?: return denied()
        if (address.trim().length < 10) return ResultMessage(false, "أدخل عنواناً تفصيلياً 10 أحرف على الأقل")
        val lines = myCart()
        if (lines.isEmpty()) return ResultMessage(false, "السلة فارغة")
        val resolved = lines.map { c -> c to published.firstOrNull { it.id == c.productId } }
        if (resolved.any { (c, p) -> p == null || c.qty > p.stock }) return ResultMessage(false, "بعض المنتجات أو الكميات لم تعد متاحة")
        if (resolved.any { (_, p) -> p == null || payment !in p.payments }) return ResultMessage(false, "طريقة الدفع لا يدعمها جميع البائعين")
        val valid = resolved.map { it.first to requireNotNull(it.second) }
        valid.forEach { (c, p) -> val index = products.indexOfFirst { it.id == p.id }; products[index] = p.copy(stock = p.stock - c.qty) }
        valid.groupBy { it.second.sellerId }.forEach { (seller, values) ->
            val items = values.map { (c, p) -> OrderItem(p.id, p.title, p.price, c.qty) }
            orders.add(Order(newId(), buyer.id, seller, items, items.sumOf { it.price * it.qty }, payment, address.trim()))
        }
        cart.removeAll { it.userId == buyer.id }; save()
        return ResultMessage(true, "تم تسجيل الطلب التجريبي بنجاح؛ لم تتم أي عملية دفع فعلية")
    }
    fun rateProduct(id: String, stars: Int, comment: String): ResultMessage {
        if (cloudEnabled) return remoteAction("PUT", "/reviews/$id", JSONObject().put("stars", stars).put("comment", comment), "تم نشر تقييمك")
        val buyer = allow(Role.CUSTOMER) ?: return denied()
        if (products.none { it.id == id && it.state == ListingState.APPROVED }) return denied()
        if (stars !in 1..5 || comment.trim().length < 3) return ResultMessage(false, "أدخل تقييمك وتعليقاً واضحاً")
        val index = reviews.indexOfFirst { it.productId == id && it.userId == buyer.id }
        val r = Review(if (index >= 0) reviews[index].id else newId(), id, buyer.id, stars, comment.trim())
        if (index >= 0) reviews[index] = r else reviews.add(r)
        save(); return ResultMessage(true, "تم نشر تقييمك")
    }
    fun removeReview(id: String): ResultMessage {
        if (cloudEnabled) return remoteAction("DELETE", "/reviews/$id", success = "تم حذف التعليق")
        val actor = allow(Role.ADMIN, Role.CUSTOMER) ?: return denied()
        val review = reviews.firstOrNull { it.id == id } ?: return ResultMessage(false, "غير موجود")
        if (actor.role != Role.ADMIN && review.userId != actor.id) return denied()
        reviews.remove(review); save(); return ResultMessage(true, "تم حذف التعليق")
    }
    fun saveProduct(originalId: String?, title: String, desc: String, category: String, price: Double, old: Double, stock: Int, emoji: String, photo: String, payments: List<PayMethod>): ResultMessage {
        if (cloudEnabled) {
            var image = photo
            if (photo.isNotBlank() && !photo.startsWith("/media/")) {
                val file = File(photo)
                if (!file.isFile || file.length() > 6_000_000) return resultError("تعذر قراءة الصورة أو أنها أكبر من 6MB")
                val upload = runBlocking(Dispatchers.IO) { requireNotNull(transport).upload(accessToken, file) }
                if (!upload.ok) return resultError(upload.detail)
                image = upload.json.optString("imagePath")
            }
            val payload = JSONObject()
                .put("title", title).put("description", desc).put("category", category)
                .put("price", price).put("oldPrice", old).put("stock", stock)
                .put("emoji", emoji).put("imagePath", image)
                .put("payments", JSONArray(payments.map { it.name }))
            val method = if (originalId == null) "POST" else "PUT"
            val path = if (originalId == null) "/products" else "/products/$originalId"
            return remoteAction(method, path, payload,
                if (me?.role == Role.ADMIN) "تم نشر إعلان المدير" else "تم إرسال الإعلان لمراجعة المدير")
        }
        val seller = allow(Role.SELLER, Role.ADMIN) ?: return denied()
        if (title.trim().length < 3 || desc.trim().length < 10) return ResultMessage(false, "العنوان والوصف غير كافيين")
        if (price <= 0 || old < 0 || stock < 0 || payments.isEmpty()) return ResultMessage(false, "راجع السعر والمخزون وطرق الدفع")
        val existing = originalId?.let { id -> products.firstOrNull { it.id == id } }
        if (originalId != null && (existing == null || (existing.sellerId != seller.id && seller.role != Role.ADMIN))) return denied()
        val p = Product(existing?.id ?: newId(), existing?.sellerId ?: seller.id, title.trim(), desc.trim(), category, price, old, stock, emoji, photo, payments, if (seller.role == Role.ADMIN) ListingState.APPROVED else ListingState.PENDING, "")
        if (existing != null) products[products.indexOf(existing)] = p else products.add(p)
        save(); return ResultMessage(true, if (seller.role == Role.ADMIN) "تم نشر إعلان المدير" else "تم إرسال الإعلان لمراجعة المدير")
    }
    fun deleteProduct(id: String): ResultMessage {
        if (cloudEnabled) return remoteAction("DELETE", "/products/$id", success = "تم حذف الإعلان")
        val actor = allow(Role.ADMIN, Role.SELLER) ?: return denied()
        val p = products.firstOrNull { it.id == id } ?: return ResultMessage(false, "غير موجود")
        if (actor.role != Role.ADMIN && actor.id != p.sellerId) return denied()
        products.remove(p); reviews.removeAll { it.productId == id }; cart.removeAll { it.productId == id }; save()
        return ResultMessage(true, "تم حذف الإعلان")
    }
    /** Admin-only publication decision. Rejection requires a reason; seller edits always go back to PENDING. */
    fun moderate(id: String, status: ListingState, reason: String = ""): ResultMessage {
        if (cloudEnabled) return remoteAction("POST", "/products/$id/moderate", JSONObject().put("status", status.name).put("reason", reason),
            if (status == ListingState.APPROVED) "تمت الموافقة على الإعلان ونشره" else "تم رفض الإعلان وإبلاغ البائع بالسبب")
        allow(Role.ADMIN) ?: return denied()
        if (status !in listOf(ListingState.APPROVED, ListingState.REJECTED)) return denied()
        if (status == ListingState.REJECTED && reason.trim().length < 5) return ResultMessage(false, "يجب كتابة سبب رفض واضح (5 أحرف على الأقل)")
        val index = products.indexOfFirst { it.id == id }
        if (index < 0) return ResultMessage(false, "غير موجود")
        products[index] = products[index].copy(state = status, rejectionReason = if (status == ListingState.REJECTED) reason.trim() else "")
        if (status != ListingState.APPROVED) cart.removeAll { it.productId == id }
        save(); return ResultMessage(true, if (status == ListingState.APPROVED) "تمت الموافقة على الإعلان ونشره" else "تم رفض الإعلان وإبلاغ البائع بالسبب")
    }
    fun setUserActive(id: String, active: Boolean): ResultMessage {
        if (cloudEnabled) return remoteAction("PATCH", "/users/$id/active", JSONObject().put("active", active),
            if (active) "تم تفعيل المستخدم" else "تم إيقاف المستخدم")
        allow(Role.ADMIN) ?: return denied()
        val index = users.indexOfFirst { it.id == id }
        if (index < 0 || users[index].role == Role.ADMIN) return denied()
        users[index] = users[index].copy(active = active); save()
        return ResultMessage(true, if (active) "تم تفعيل المستخدم" else "تم إيقاف المستخدم")
    }
    fun changeOrder(id: String, next: DeliveryState): ResultMessage {
        if (cloudEnabled) return remoteAction("PATCH", "/orders/$id/status", JSONObject().put("status", next.name), "تم تغيير حالة الطلب")
        val actor = allow(Role.ADMIN, Role.SELLER) ?: return denied()
        val index = orders.indexOfFirst { it.id == id }
        if (index < 0) return ResultMessage(false, "الطلب غير موجود")
        val old = orders[index]
        if (actor.role == Role.SELLER && old.sellerId != actor.id) return denied()
        val possible = when (old.status) {
            DeliveryState.NEW -> listOf(DeliveryState.PROCESSING, DeliveryState.CANCELLED)
            DeliveryState.PROCESSING -> listOf(DeliveryState.SHIPPED, DeliveryState.CANCELLED)
            DeliveryState.SHIPPED -> listOf(DeliveryState.DELIVERED)
            else -> emptyList()
        }
        if (next !in possible) return ResultMessage(false, "انتقال حالة الطلب غير مسموح")
        if (next == DeliveryState.CANCELLED) old.items.forEach { line ->
            val i = products.indexOfFirst { it.id == line.productId }
            if (i >= 0) products[i] = products[i].copy(stock = products[i].stock + line.qty)
        }
        orders[index] = old.copy(status = next); save(); return ResultMessage(true, "تم تغيير حالة الطلب")
    }
    fun savePhoto(uri: Uri): String? = runCatching {
        val folder = File(context.filesDir, "photos").apply { mkdirs() }
        val target = File(folder, "${newId()}.img")
        val input = context.contentResolver.openInputStream(uri) ?: error("Cannot open image")
        input.use { src -> target.outputStream().use { out ->
            val buffer = ByteArray(16384); var total = 0
            while (true) { val n = src.read(buffer); if (n < 0) break
                total += n; if (total > 6_000_000) error("Image too large")
                out.write(buffer, 0, n)
            }
        } }
        target.absolutePath
    }.getOrNull()

    private fun seed() {
        users.clear(); products.clear(); reviews.clear(); cart.clear(); orders.clear(); addresses.clear()
        val admin = account("THE SHINNING Admin", "admin@shinning.demo", Role.ADMIN, "Admin@123")
        val seller = account("Tech Galaxy", "seller@shinning.demo", Role.SELLER, "Seller@123")
        val fashion = account("Shine Fashion", "fashion@shinning.demo", Role.SELLER, "Seller@123")
        val customer = account("Demo Customer", "customer@shinning.demo", Role.CUSTOMER, "Customer@123")
        users.addAll(listOf(admin, seller, fashion, customer))
        val samples = listOf(
            Triple("سماعات لاسلكية برو", "🎧", "إلكترونيات"), Triple("ساعة ذكية ألترا", "⌚", "إلكترونيات"),
            Triple("حقيبة يومية راقية", "👜", "أزياء"), Triple("حذاء رياضي عصري", "👟", "أزياء"),
            Triple("كاميرا تصوير احترافية", "📸", "إلكترونيات"), Triple("عناية بالبشرة", "🧴", "جمال"),
            Triple("مصباح مكتب LED", "💡", "منزل"), Triple("كرسي مكتب أنيق", "🪑", "منزل"),
            Triple("لوحة مفاتيح ميكانيكية", "⌨️", "إلكترونيات"), Triple("حقيبة سفر خفيفة", "🧳", "أزياء"),
            Triple("زجاجة حرارية", "🥤", "رياضة"), Triple("سجادة يوغا", "🧘", "رياضة")
        )
        val prices = listOf(24.99,49.95,33.50,29.0,149.99,18.75,14.99,89.0,39.90,55.0,12.50,19.99)
        samples.forEachIndexed { index, triple ->
            products.add(Product(newId(), if (triple.third in listOf("أزياء", "جمال")) fashion.id else seller.id,
                triple.first, "${triple.first} بتصميم فريد وجودة عالية، مناسب للاستخدام اليومي. تفاصيل واضحة وسعر تنافسي.",
                triple.third, prices[index], prices[index] * 1.35, 12 + index * 3, triple.second,
                payments = PayMethod.entries.toList(), state = ListingState.APPROVED))
        }
        products.take(5).forEachIndexed { index, p -> reviews.add(Review(newId(), p.id, customer.id, 4 + index % 2, "خامة ممتازة وتجربة استخدام جميلة")) }
        session = null; save(); preferences.edit().remove("session").apply()
    }
    private fun JSONArray.asObjects(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }
    private fun save() {
        val root = JSONObject()
        root.put("users", JSONArray().apply { users.forEach { u -> put(JSONObject().apply {
            put("id",u.id); put("name",u.name); put("email",u.email); put("role",u.role.name); put("salt",u.salt); put("hash",u.hash); put("active",u.active)
        }) } })
        root.put("products", JSONArray().apply { products.forEach { p -> put(JSONObject().apply {
            put("id",p.id); put("seller",p.sellerId); put("title",p.title); put("desc",p.description); put("cat",p.category)
            put("price",p.price); put("old",p.oldPrice); put("stock",p.stock); put("emoji",p.emoji); put("image",p.imagePath)
            put("payments", JSONArray(p.payments.map { it.name })); put("state",p.state.name); put("reason",p.rejectionReason)
        }) } })
        root.put("reviews", JSONArray().apply { reviews.forEach { r -> put(JSONObject().apply {
            put("id",r.id); put("product",r.productId); put("user",r.userId); put("stars",r.stars); put("comment",r.comment)
        }) } })
        root.put("cart", JSONArray().apply { cart.forEach { c -> put(JSONObject().apply {
            put("user",c.userId); put("product",c.productId); put("qty",c.qty)
        }) } })
        root.put("addresses", JSONArray().apply { addresses.forEach { a -> put(JSONObject().apply {
            put("id", a.id); put("user", a.userId); put("label", a.label); put("value", a.value); put("default", a.isDefault)
        }) } })
        root.put("orders", JSONArray().apply { orders.forEach { o -> put(JSONObject().apply {
            put("id",o.id);put("user",o.userId);put("seller",o.sellerId);put("total",o.total);put("payment",o.payment.name)
            put("address",o.address);put("state",o.status.name);put("time",o.timestamp)
            put("items",JSONArray().apply { o.items.forEach { i -> put(JSONObject().apply {
                put("product",i.productId);put("name",i.name);put("price",i.price);put("qty",i.qty)
            }) } })
        }) } })
        preferences.edit().putString("store", root.toString()).apply()
    }
    private fun load() {
        decodeRoot(JSONObject(preferences.getString("store", "{}") ?: "{}"))
    }
    private fun decodeRoot(root: JSONObject) {
        users.clear(); products.clear(); reviews.clear(); cart.clear(); orders.clear(); addresses.clear()
        users.addAll(root.getJSONArray("users").asObjects().map { j -> Account(j.getString("id"),j.getString("name"),j.getString("email"),Role.valueOf(j.getString("role")),j.getString("salt"),j.getString("hash"),j.getBoolean("active")) })
        products.addAll(root.getJSONArray("products").asObjects().map { j -> Product(
            j.getString("id"),j.getString("seller"),j.getString("title"),j.getString("desc"),j.getString("cat"),
            j.getDouble("price"),j.getDouble("old"),j.getInt("stock"),j.getString("emoji"),j.optString("image",""),
            j.getJSONArray("payments").let { a -> (0 until a.length()).map { PayMethod.valueOf(a.getString(it)) } },ListingState.valueOf(j.getString("state")), j.optString("reason", "")
        ) })
        reviews.addAll(root.getJSONArray("reviews").asObjects().map { j -> Review(j.getString("id"),j.getString("product"),j.getString("user"),j.getInt("stars"),j.getString("comment")) })
        cart.addAll(root.getJSONArray("cart").asObjects().map { j -> CartItem(j.getString("user"),j.getString("product"),j.getInt("qty")) })
        root.optJSONArray("addresses")?.asObjects()?.forEach { j -> addresses.add(SavedAddress(
            j.getString("id"), j.getString("user"), j.optString("label", "المنزل"), j.getString("value"), j.optBoolean("default", false)
        )) }
        orders.addAll(root.getJSONArray("orders").asObjects().map { j -> Order(
            j.getString("id"),j.getString("user"),j.getString("seller"),
            j.getJSONArray("items").asObjects().map { i -> OrderItem(i.getString("product"),i.getString("name"),i.getDouble("price"),i.getInt("qty")) },
            j.getDouble("total"),PayMethod.valueOf(j.getString("payment")),j.getString("address"),DeliveryState.valueOf(j.getString("state")),j.getLong("time")
        ) })
    }
}
