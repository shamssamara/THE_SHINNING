package com.theshinning.market.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theshinning.market.data.*
import com.theshinning.market.ui.*
import com.theshinning.market.ui.Text

@Composable fun CustomerArea(repo: MarketRepository, user: Account, onLogout: () -> Unit) {
    var tab by remember { mutableIntStateOf(0) }
    var productId by remember { mutableStateOf<String?>(null) }
    val toast = notice()
    NightBackground {
        Scaffold(containerColor = Color.Transparent, contentWindowInsets = WindowInsets(0, 0, 0, 0), bottomBar = {
            NavigationBar(containerColor = Night) {
                listOf("اكتشف", "السلة", "طلباتي", "حسابي").forEachIndexed { index, name ->
                    val icons = listOf(Icons.Rounded.Home, Icons.Rounded.ShoppingCart, Icons.Rounded.ReceiptLong, Icons.Rounded.Person)
                    NavigationBarItem(
                        selected = tab == index && productId == null,
                        onClick = { tab = index; productId = null },
                        icon = { Icon(icons[index], name) }, label = { Text(name, fontSize = 10.sp) }, alwaysShowLabel = true
                    )
                }
            }
        }) { inner ->
            Box(Modifier.fillMaxSize().padding(inner)) {
                NavigationLoading("customer:$tab:${productId ?: "grid"}") {
                if (productId != null) {
                    val p = repo.products.firstOrNull { it.id == productId && it in repo.published }
                    if (p == null) { LaunchedEffect(productId) { productId = null } }
                    else ProductDetails(p, repo, onBack = { productId = null }, onGoCart = { productId = null; tab = 1 })
                } else when (tab) {
                    0 -> ShopHome(repo, user, onLogout, onProduct = { productId = it }, onCart = {
                        val result = if (repo.cloudEnabled) withContext(Dispatchers.IO) { repo.addToCart(it) } else repo.addToCart(it)
                        toast(result); result.ok
                    })
                    1 -> BasketScreen(repo, onContinue = { tab = 0 }, onOrders = { tab = 2 })
                    2 -> OrderListScreen(repo.myOrders(), repo, "طلباتي", canEdit = false)
                    else -> AccountScreen(user, repo, onLogout)
                }
                }
            }
        }
    }
}

@Composable private fun ShopHome(repo: MarketRepository, user: Account, onLogout: () -> Unit, onProduct: (String) -> Unit, onCart: suspend (String) -> Boolean) {
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("الكل") }
    var sort by remember { mutableStateOf(false) }
    val categories = listOf("الكل", "إلكترونيات", "أزياء", "منزل", "جمال", "رياضة")
    val filtered = repo.published.filter { p ->
        (category == "الكل" || p.category == category) &&
        (query.isBlank() || p.title.contains(query.trim(), true) || p.description.contains(query.trim(), true))
    }.let { if (sort) it.sortedBy { p -> p.price } else it }
    LazyVerticalGrid(
        columns = GridCells.Fixed(2), contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(11.dp), verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        item(span = { GridItemSpan(2) }) {
            Column {
                AccountStrip(user.name, "CUSTOMER", onLogout)
                Spacer(Modifier.height(13.dp))
                GlassCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("✦", color = Gold, fontSize = 23.sp)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("The Shinning Collections", fontWeight = FontWeight.Black, color = Gold, fontSize = 16.sp)
                            Text("تألّق في كل اختيار ✨", color = Muted, fontSize = 12.sp)
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Box(Modifier.fillMaxWidth().background(heroGradient, RoundedCornerShape(24.dp)).padding(20.dp)) {
                    Column {
                        Pill("⚡ SUPER DEALS", Gold)
                        Spacer(Modifier.height(13.dp))
                        Text("عروض تلمع\nبكل التفاصيل!", fontSize = 27.sp, lineHeight = 31.sp, fontWeight = FontWeight.Black)
                        Spacer(Modifier.height(7.dp))
                        Text("أحدث المنتجات، أفضل الاختيارات، تجربة واحدة.", fontSize = 12.sp, color = Color.White.copy(alpha = .9f))
                        Spacer(Modifier.height(10.dp))
                        Text("🛍️  تسوّق الآن", fontWeight = FontWeight.Black, color = Gold)
                    }
                }
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("ابحث عن شيء مميز...") }, singleLine = true,
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    trailingIcon = { IconButton(onClick = { sort = !sort }) { Icon(Icons.Rounded.Sort, "ترتيب حسب السعر", tint = if (sort) Cyan else Muted) } },
                    shape = RoundedCornerShape(18.dp)
                )
                Spacer(Modifier.height(11.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categories) { c -> FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) }) }
                }
                Spacer(Modifier.height(14.dp))
                Headline("منتجات تستحق التألق", "${filtered.size} منتج · أسعار بالدينار الأردني")
            }
        }
        if (filtered.isEmpty()) item(span = { GridItemSpan(2) }) { EmptyState("🔎", "لم نعثر على نتائج", "جرّب كلمة أخرى أو غيّر القسم") }
        items(filtered, key = { it.id }) { product ->
            ProductTile(product, repo.rating(product.id), onOpen = { onProduct(product.id) }, onCart = { onCart(product.id) })
        }
        item(span = { GridItemSpan(2) }) { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable private fun ProductDetails(product: Product, repo: MarketRepository, onBack: () -> Unit, onGoCart: () -> Unit) {
    val toast = notice()
    var stars by remember(product.id) { mutableIntStateOf(5) }
    var comment by remember(product.id) { mutableStateOf("") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowForward, "رجوع") }
            Text("تفاصيل المنتج", fontWeight = FontWeight.ExtraBold, fontSize = 19.sp)
        }
        ProductVisual(product, Modifier.fillMaxWidth().height(255.dp))
        Spacer(Modifier.height(18.dp))
        Pill(product.category, Cyan)
        Spacer(Modifier.height(10.dp))
        Text(product.title, fontSize = 26.sp, fontWeight = FontWeight.Black)
        Text("يباع بواسطة ${repo.displayName(product.sellerId)}", color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(9.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(money(product.price), fontSize = 24.sp, color = Cyan, fontWeight = FontWeight.Black)
            Spacer(Modifier.width(10.dp))
            Text("★ ${String.format("%.1f", repo.rating(product.id))}", color = Gold, fontWeight = FontWeight.Bold)
        }
        Text("المتوفر: ${product.stock} قطعة", color = Success, fontSize = 12.sp)
        Spacer(Modifier.height(15.dp))
        AnimatedCartWideButton("🛒 أضف إلى سلة التسوّق", {
            val result = if (repo.cloudEnabled) withContext(Dispatchers.IO) { repo.addToCart(product.id) } else repo.addToCart(product.id)
            toast(result); result.ok
        }, Modifier.fillMaxWidth())
        TextButton(onClick = onGoCart, modifier = Modifier.fillMaxWidth()) { Text("الذهاب إلى السلة") }
        Spacer(Modifier.height(12.dp))
        GlassCard(Modifier.fillMaxWidth()) {
            Text("تفاصيل المنتج", fontWeight = FontWeight.Black)
            Spacer(Modifier.height(6.dp))
            Text(product.description, color = Muted, fontSize = 13.sp)
            Spacer(Modifier.height(10.dp))
            Text("طرق الدفع المتاحة", fontWeight = FontWeight.Bold)
            product.payments.forEach { Text("✓ ${it.label}", fontSize = 11.sp, color = Cyan, modifier = Modifier.padding(vertical = 2.dp)) }
        }
        Spacer(Modifier.height(15.dp))
        Headline("تقييمات الزبائن", "آراؤكم تصنع الفرق")
        Spacer(Modifier.height(8.dp))
        GlassCard(Modifier.fillMaxWidth()) {
            Text("اكتب تقييمك", fontWeight = FontWeight.Bold)
            Row {
                (1..5).forEach { i -> IconButton(onClick = { stars = i }) {
                    Icon(if (i <= stars) Icons.Rounded.Star else Icons.Rounded.StarBorder, "نجمة $i", tint = Gold)
                } }
            }
            OutlinedTextField(comment, { comment = it }, label = { Text("رأيك في المنتج") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
            Spacer(Modifier.height(8.dp))
            ShineButton("نشر التقييم", { val result = repo.rateProduct(product.id, stars, comment); toast(result); if (result.ok) comment = "" }, Modifier.fillMaxWidth())
        }
        Spacer(Modifier.height(10.dp))
        val allReviews = repo.productReviews(product.id)
        if (allReviews.isEmpty()) EmptyState("💬", "كن أول من يقيّم المنتج")
        allReviews.forEach { r ->
            Spacer(Modifier.height(8.dp))
            GlassCard(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(repo.displayName(r.userId), fontWeight = FontWeight.Bold)
                        Text("★".repeat(r.stars), color = Gold)
                    }
                    if (r.userId == repo.session) TextButton(onClick = { toast(repo.removeReview(r.id)) }) { Text("حذف", color = Pink) }
                }
                Text(r.comment, color = Muted, fontSize = 13.sp)
            }
        }
        Spacer(Modifier.height(25.dp))
    }
}

@Composable private fun BasketScreen(repo: MarketRepository, onContinue: () -> Unit, onOrders: () -> Unit) {
    val toast = notice()
    val scope = rememberCoroutineScope()
    var sending by remember { mutableStateOf(false) }
    var checkout by remember { mutableStateOf(false) }
    var address by remember { mutableStateOf(repo.defaultAddress()?.value ?: "") }
    var addressLabel by remember { mutableStateOf(repo.defaultAddress()?.label ?: "المنزل") }
    var saveAddressForLater by remember { mutableStateOf(true) }
    var payment by remember { mutableStateOf(PayMethod.COD) }
    val items = repo.myCart()
    val available = items.mapNotNull { item -> repo.published.firstOrNull { it.id == item.productId }?.payments }
        .let { lists -> if (lists.isEmpty()) emptyList() else lists.reduce { a, b -> a.intersect(b.toSet()).toList() } }
    LaunchedEffect(available) { if (payment !in available && available.isNotEmpty()) payment = available.first() }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Headline("سلة التسوق 🛒", "${items.sumOf { it.qty }} قطعة بانتظارك") }
        if (items.isEmpty()) item {
            EmptyState("🧺", "سلّتك فارغة", "أضف بعض المنتجات المميزة")
            ShineButton("اكتشف المنتجات", onContinue, Modifier.fillMaxWidth())
        }
        items(items, key = { "cart_${it.productId}" }) { item ->
            val p = repo.products.firstOrNull { it.id == item.productId }
            GlassCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (p != null) ProductVisual(p, Modifier.size(90.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(p?.title ?: "منتج محذوف", fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(money((p?.price ?: 0.0) * item.qty), color = Cyan, fontWeight = FontWeight.Black)
                        if (p == null || repo.published.none { it.id == p.id }) Text("المنتج غير متاح", color = Pink, fontSize = 11.sp)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { toast(repo.updateQty(item.productId, -1)) }) { Icon(Icons.Rounded.RemoveCircleOutline, "ناقص", tint = Pink) }
                            Text("${item.qty}", fontWeight = FontWeight.Bold)
                            IconButton(onClick = { toast(repo.updateQty(item.productId, 1)) }) { Icon(Icons.Rounded.AddCircleOutline, "زائد", tint = Cyan) }
                        }
                    }
                }
            }
        }
        if (items.isNotEmpty()) item {
            GlassCard(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("المجموع", fontWeight = FontWeight.Bold)
                    Text(money(repo.cartTotal()), fontWeight = FontWeight.Black, color = Gold, fontSize = 20.sp)
                }
                Spacer(Modifier.height(12.dp))
                ShineButton(if (checkout) "إخفاء إتمام الطلب" else "متابعة إتمام الطلب", { checkout = !checkout }, Modifier.fillMaxWidth())
                if (checkout) {
                    Spacer(Modifier.height(14.dp))
                    Text("عنوان التوصيل", fontWeight = FontWeight.Bold)
                    val saved = repo.myAddresses()
                    if (saved.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text("العناوين المحفوظة", color = Muted, fontSize = 11.sp)
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            saved.forEach { item ->
                                FilterChip(selected = address == item.value, onClick = {
                                    address = item.value; addressLabel = item.label
                                }, label = { Text("${item.label} ${if (item.isDefault) "★" else ""}") })
                            }
                        }
                    }
                    OutlinedTextField(address, { address = it }, label = { Text("المدينة، المنطقة، الشارع، رقم الهاتف") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = saveAddressForLater, onCheckedChange = { saveAddressForLater = it })
                        Text("حفظ هذا العنوان للاستخدام لاحقاً", fontSize = 11.sp)
                    }
                    if (saveAddressForLater) {
                        OutlinedTextField(addressLabel, { addressLabel = it }, label = { Text("اسم العنوان") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("اختر وسيلة الدفع (تجريبية)", fontWeight = FontWeight.Bold)
                    if (available.isEmpty()) Text("لا توجد طريقة دفع مشتركة لكل المنتجات؛ غيّر محتوى السلة", color = Pink, fontSize = 12.sp)
                    available.forEach { option ->
                        Row(Modifier.fillMaxWidth().clickable { payment = option }, verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = payment == option, onClick = { payment = option })
                            Text(option.label, fontSize = 12.sp)
                        }
                    }
                    Text("تنبيه: لا يتم تحصيل أي مبالغ أو إرسال الطلب إلى متجر حقيقي.", color = Gold, fontSize = 11.sp)
                    Spacer(Modifier.height(11.dp))
                    ShineButton(if (sending) "⏳ جاري تسجيل الطلب..." else "تأكيد الطلب التجريبي ✓", onClick = {
                        if (!sending) {
                            sending = true
                            scope.launch {
                                val result = if (repo.cloudEnabled) withContext(Dispatchers.IO) { repo.checkout(address, payment) } else repo.checkout(address, payment)
                                toast(result)
                                if (result.ok) {
                                    if (saveAddressForLater) {
                                        val addressResult = if (repo.cloudEnabled) withContext(Dispatchers.IO) { repo.saveAddress(addressLabel, address, makeDefault = true) } else repo.saveAddress(addressLabel, address, makeDefault = true)
                                        if (!addressResult.ok) toast(addressResult)
                                    }
                                    checkout = false; onOrders()
                                }
                                sending = false
                            }
                        }
                    }, modifier = Modifier.fillMaxWidth(), enabled = available.isNotEmpty() && !sending)
                }
            }
        }
    }
}

@Composable fun OrderListScreen(list: List<Order>, repo: MarketRepository, title: String, canEdit: Boolean) {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
        item { Headline(title, "تتبّع حالات الطلبات من مكان واحد") }
        if (list.isEmpty()) item { EmptyState("📦", "لا توجد طلبات بعد") }
        items(list, key = { it.id }) { order -> OrderCard(order, repo, canEdit, Modifier.fillMaxWidth()) }
    }
}

@Composable private fun AccountScreen(user: Account, repo: MarketRepository, onLogout: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        AccountStrip(user.name, "CUSTOMER", onLogout)
        Spacer(Modifier.height(20.dp))
        BrandLogo(Modifier.size(130.dp).align(Alignment.CenterHorizontally))
        Spacer(Modifier.height(17.dp))
        Headline("ملفي الشخصي", "عضو في عالم THE SHINNING")
        Spacer(Modifier.height(12.dp))
        GlassCard(Modifier.fillMaxWidth()) {
            Text("الاسم: ${user.name}", fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(9.dp))
            Text("البريد: ${user.email}", color = Muted)
            Spacer(Modifier.height(9.dp))
            Text("الصلاحية: ${user.role.label}", color = Cyan)
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Metric("طلباتي", "${repo.myOrders().size}", "📦", Modifier.weight(1f))
            Metric("التقييمات", "${repo.reviews.count { it.userId == user.id }}", "⭐", Modifier.weight(1f), Gold)
        }
        Spacer(Modifier.height(17.dp))
        SavedAddressesPanel(repo)
        Spacer(Modifier.height(18.dp))
        GlassCard(Modifier.fillMaxWidth()) {
            Text("حول التطبيق", fontWeight = FontWeight.Bold, color = Cyan)
            Spacer(Modifier.height(10.dp))
            CreatorSignature(Modifier.align(Alignment.CenterHorizontally))
        }
        Spacer(Modifier.height(20.dp))
        ShineButton("تسجيل الخروج", onLogout, Modifier.fillMaxWidth())
    }
}


/** Delivery addresses belong to the signed-in customer and persist across app restarts. */
@Composable private fun SavedAddressesPanel(repo: MarketRepository) {
    val toast = notice()
    var label by remember { mutableStateOf("المنزل") }
    var address by remember { mutableStateOf("") }
    GlassCard(Modifier.fillMaxWidth()) {
        Headline("العناوين المحفوظة", "إدارة عناوين التوصيل")
        Spacer(Modifier.height(12.dp))
        val list = repo.myAddresses()
        if (list.isEmpty()) Text("لا توجد عناوين محفوظة بعد", color = Muted, fontSize = 12.sp)
        list.forEach { item ->
            Column(Modifier.fillMaxWidth().padding(vertical = 7.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("📍  ${item.label}", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    if (item.isDefault) Pill("العنوان الافتراضي", Success)
                }
                Spacer(Modifier.height(4.dp))
                Text(item.value, color = Muted, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    if (!item.isDefault) TextButton(onClick = { toast(repo.selectDefaultAddress(item.id)) }) { Text("جعله افتراضياً") }
                    TextButton(onClick = { toast(repo.deleteAddress(item.id)) }) { Text("حذف", color = Pink) }
                }
                HorizontalDivider(color = Color.White.copy(alpha = .1f))
            }
        }
        Spacer(Modifier.height(9.dp))
        Text("إضافة عنوان محفوظ", fontWeight = FontWeight.Bold)
        OutlinedTextField(label, { label = it }, label = { Text("اسم العنوان") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(address, { address = it }, label = { Text("المدينة، المنطقة، الشارع، رقم الهاتف") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
        Spacer(Modifier.height(10.dp))
        ShineButton("حفظ العنوان", onClick = {
            val result = repo.saveAddress(label, address, makeDefault = true)
            toast(result)
            if (result.ok) address = ""
        }, modifier = Modifier.fillMaxWidth())
    }
}
