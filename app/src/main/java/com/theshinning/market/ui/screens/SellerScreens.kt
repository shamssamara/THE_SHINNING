package com.theshinning.market.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import com.theshinning.market.data.*
import com.theshinning.market.ui.*
import com.theshinning.market.ui.Text

@Composable fun SellerArea(repo: MarketRepository, user: Account, onLogout: () -> Unit) {
    var tab by remember { mutableIntStateOf(0) }
    var editing by remember { mutableStateOf<Product?>(null) }
    var editorKey by remember { mutableIntStateOf(0) }
    val myProducts = repo.products.filter { it.sellerId == user.id }
    NightBackground {
        Scaffold(containerColor = Color.Transparent, contentWindowInsets = WindowInsets(0, 0, 0, 0), bottomBar = {
            NavigationBar(containerColor = Night) {
                val tabs = listOf("الرئيسية", "منتجاتي", "إضافة", "الطلبات", "حسابي")
                val icons = listOf(Icons.Rounded.Dashboard, Icons.Rounded.Inventory2, Icons.Rounded.AddCircle, Icons.Rounded.LocalShipping, Icons.Rounded.Person)
                tabs.forEachIndexed { index, name -> NavigationBarItem(selected = tab == index, onClick = {
                    tab = index; if (index == 2) { editing = null; editorKey++ }
                }, icon = { Icon(icons[index], name) }, label = { Text(name, fontSize = 9.sp) }) }
            }
        }) { inner ->
            Box(Modifier.fillMaxSize().padding(inner)) {
                NavigationLoading("seller:$tab:$editorKey") {
                when (tab) {
                    0 -> SellerDashboard(repo, user, myProducts, onLogout) { tab = 2; editing = null; editorKey++ }
                    1 -> SellerListings(repo, myProducts, onEdit = { editing = it; tab = 2; editorKey++ }, onAdd = { editing = null; tab = 2; editorKey++ })
                    2 -> key(editorKey) { ListingEditor(repo, editing, onDone = { tab = 1; editing = null }, onBack = { tab = 1 }) }
                    3 -> OrderListScreen(repo.merchantOrders(), repo, "طلبات متجري", canEdit = true)
                    else -> SellerAccount(repo, user, onLogout)
                }
                }
            }
        }
    }
}

@Composable private fun SellerDashboard(repo: MarketRepository, user: Account, own: List<Product>, onLogout: () -> Unit, onAdd: () -> Unit) {
    val myOrders = repo.merchantOrders()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        AccountStrip(user.name, "SELLER STUDIO", onLogout)
        Spacer(Modifier.height(14.dp))
        Box(Modifier.fillMaxWidth().background(sellerGradient, RoundedCornerShape(25.dp)).padding(21.dp)) {
            Column {
                Text("🏬  SELLER STUDIO", color = Color.White.copy(alpha = .8f), fontWeight = FontWeight.Black)
                Spacer(Modifier.height(8.dp))
                Text("متجرك، علامتك،\nنجاحك القادم", fontSize = 27.sp, fontWeight = FontWeight.Black, lineHeight = 33.sp)
                Spacer(Modifier.height(12.dp))
                Pill("لوحة إدارة البائع", Gold)
            }
        }
        Spacer(Modifier.height(18.dp))
        Headline("ملخص الأداء", "أرقام متجرك في هذه النسخة")
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Metric("منتجاتي", "${own.size}", "📦", Modifier.weight(1f))
            Metric("منشورة", "${own.count { it.state == ListingState.APPROVED }}", "✅", Modifier.weight(1f), Success)
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Metric("الطلبات", "${myOrders.size}", "🛒", Modifier.weight(1f), Gold)
            Metric("قيد المراجعة", "${own.count { it.state == ListingState.PENDING }}", "⏳", Modifier.weight(1f), Pink)
        }
        Spacer(Modifier.height(12.dp))
        GlassCard(Modifier.fillMaxWidth()) {
            Text("إجمالي الطلبات غير الملغاة", color = Muted, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(5.dp))
            Text(money(myOrders.filter { it.status != DeliveryState.CANCELLED }.sumOf { it.total }), color = Cyan, fontWeight = FontWeight.Black, fontSize = 25.sp)
            Text("قيمة طلبات تجريبية؛ ليست إيرادات مالية محصلة", color = Muted, fontSize = 10.sp)
        }
        Spacer(Modifier.height(15.dp))
        AnimatedAddProductButton("+ أضف منتجاً جديداً", onAdd, Modifier.fillMaxWidth(), sellerGradient)
        Spacer(Modifier.height(16.dp))
        Headline("آخر طلبات المتجر")
        Spacer(Modifier.height(10.dp))
        if (myOrders.isEmpty()) EmptyState("📬", "لا يوجد طلبات بعد")
        myOrders.take(2).forEach { order -> OrderCard(order, repo, false, Modifier.fillMaxWidth()); Spacer(Modifier.height(10.dp)) }
    }
}

@Composable private fun SellerListings(repo: MarketRepository, own: List<Product>, onEdit: (Product) -> Unit, onAdd: () -> Unit) {
    val toast = notice()
    var toDelete by remember { mutableStateOf<Product?>(null) }
    if (toDelete != null) AlertDialog(
        onDismissRequest = { toDelete = null }, title = { Text("حذف الإعلان؟") },
        text = { Text("سيتم حذف الإعلان والتقييمات المتعلقة به، مع الاحتفاظ بسجل الطلبات السابقة.") },
        confirmButton = { TextButton(onClick = { toast(repo.deleteProduct(toDelete!!.id)); toDelete = null }) { Text("حذف نهائي", color = Pink) } },
        dismissButton = { TextButton(onClick = { toDelete = null }) { Text("إلغاء") } }
    )
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
        item {
            Headline("إعلانات متجري", "موافقة المدير مطلوبة على أي إعلان جديد")
            Spacer(Modifier.height(12.dp))
            AnimatedAddProductButton("إضافة منتج ✦", onAdd, Modifier.fillMaxWidth(), sellerGradient)
        }
        if (own.isEmpty()) item { EmptyState("📦", "لم تضف أي منتج بعد") }
        items(own, key = { it.id }) { p ->
            GlassCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ProductVisual(p, Modifier.size(96.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(p.title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(money(p.price), color = Cyan, fontWeight = FontWeight.Black)
                        Text("المخزون: ${p.stock}", color = Muted, fontSize = 11.sp)
                        Spacer(Modifier.height(5.dp))
                        Pill(p.state.label, when (p.state) { ListingState.APPROVED -> Success; ListingState.PENDING -> Gold; ListingState.REJECTED -> Pink })
                    }
                }
                if (p.state == ListingState.REJECTED) {
                    Spacer(Modifier.height(8.dp))
                    Text("سبب الرفض من المدير: ${p.rejectionReason}", color = Pink, fontSize = 12.sp)
                    Spacer(Modifier.height(4.dp))
                    Text("عدّل الإعلان وأعد إرساله للمراجعة", color = Gold, fontSize = 11.sp)
                }
                Spacer(Modifier.height(11.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    OutlinedButton(onClick = { onEdit(p) }, modifier = Modifier.weight(1f)) { Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("تعديل") }
                    OutlinedButton(onClick = { toDelete = p }, modifier = Modifier.weight(1f)) { Icon(Icons.Rounded.Delete, null, tint = Pink, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("حذف", color = Pink) }
                }
            }
        }
    }
}

/** Shared editor: seller submissions require approval; admin editing approves directly. */
@Composable fun ListingEditor(repo: MarketRepository, original: Product?, onDone: () -> Unit, onBack: () -> Unit) {
    val toast = notice()
    var title by remember { mutableStateOf(original?.title ?: "") }
    var description by remember { mutableStateOf(original?.description ?: "") }
    var category by remember { mutableStateOf(original?.category ?: "إلكترونيات") }
    var price by remember { mutableStateOf(original?.price?.toString() ?: "") }
    var oldPrice by remember { mutableStateOf(original?.oldPrice?.toString() ?: "") }
    var stock by remember { mutableStateOf(original?.stock?.toString() ?: "1") }
    var emoji by remember { mutableStateOf(original?.emoji ?: "🎁") }
    var photo by remember { mutableStateOf(original?.imagePath ?: "") }
    val accepted = remember { mutableStateListOf<PayMethod>().apply { addAll(original?.payments ?: listOf(PayMethod.COD)) } }
    var submitted by remember { mutableStateOf(false) }
    var uploading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(submitted) {
        if (submitted) {
            delay(1400) // Let the success animation finish before returning to My Products.
            onDone()
        }
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) { val path = repo.savePhoto(uri); if (path != null) photo = path else toast(ResultMessage(false, "تعذر استيراد الصورة؛ الحد الأقصى 6 ميجابايت")) }
    }
    val cats = listOf("إلكترونيات", "أزياء", "منزل", "جمال", "رياضة", "أخرى")
    Box(Modifier.fillMaxSize()) {
        ProductEditorEntrance {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowForward, "عودة") }
            Text(if (original == null) "إضافة منتج جديد" else "تعديل المنتج", fontWeight = FontWeight.Black, fontSize = 21.sp)
        }
        Spacer(Modifier.height(7.dp))
        GlassCard(Modifier.fillMaxWidth()) {
            Pill(if (repo.me?.role == Role.ADMIN) "نشر بصلاحيات المدير" else "يرسل للمراجعة قبل النشر", Gold)
            Spacer(Modifier.height(13.dp))
            ProductVisual(original?.copy(imagePath = photo, emoji = emoji) ?: Product("", "", "", "", category, 0.0, 0.0, 1, emoji, photo), Modifier.fillMaxWidth().height(180.dp))
            Spacer(Modifier.height(11.dp))
            OutlinedButton(onClick = { launcher.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.AddAPhoto, null); Spacer(Modifier.width(8.dp)); Text(if (photo.isBlank()) "اختيار صورة من الجهاز" else "تغيير صورة المنتج")
            }
            Spacer(Modifier.height(13.dp))
            OutlinedTextField(title, { title = it }, label = { Text("اسم المنتج") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(description, { description = it }, label = { Text("الوصف والمواصفات") }, minLines = 3, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(10.dp))
            Text("القسم", fontWeight = FontWeight.Bold)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                cats.forEach { c -> FilterChip(category == c, onClick = { category = c }, label = { Text(c) }) }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(price, { price = it }, label = { Text("السعر (JOD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(9.dp))
            OutlinedTextField(oldPrice, { oldPrice = it }, label = { Text("السعر قبل الخصم (JOD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(9.dp))
            OutlinedTextField(stock, { stock = it }, label = { Text("الكمية في المخزون") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(11.dp))
            Text("رمز توضيحي إذا لم تُرفع صورة", fontWeight = FontWeight.Bold)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("🎁", "🎧", "⌚", "👜", "👟", "💻", "📱", "🎮", "💄", "🏠", "🔌").forEach { e ->
                    FilterChip(emoji == e, onClick = { emoji = e }, label = { Text(e, fontSize = 20.sp) })
                }
            }
            Spacer(Modifier.height(10.dp))
            Text("طرق الدفع التي تقبلها", fontWeight = FontWeight.ExtraBold)
            PayMethod.entries.forEach { method ->
                Row(Modifier.fillMaxWidth().clickable { if (method in accepted) accepted.remove(method) else accepted.add(method) }, verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = method in accepted, onCheckedChange = { checked -> if (checked) { if (method !in accepted) accepted.add(method) } else accepted.remove(method) })
                    Text(method.label, fontSize = 12.sp)
                }
            }
            Text("الخيارات البنكية والبطاقات محاكاة فقط، ولا تجمع بيانات بطاقات.", fontSize = 11.sp, color = Gold)
            Spacer(Modifier.height(15.dp))
            ShineButton(if (uploading) "⏳ جاري رفع الصورة وحفظ الإعلان..." else "💎 حفظ الإعلان", onClick = {
                if (!submitted && !uploading) {
                    uploading = true
                    scope.launch {
                        val operation = {
                            repo.saveProduct(original?.id, title, description, category, price.toDoubleOrNull() ?: -1.0, oldPrice.toDoubleOrNull() ?: 0.0,
                                stock.toIntOrNull() ?: -1, emoji, photo, accepted.toList())
                        }
                        val result = if (repo.cloudEnabled) withContext(Dispatchers.IO) { operation() } else operation()
                        uploading = false
                        if (result.ok) submitted = true else toast(result)
                    }
                }
            }, modifier = Modifier.fillMaxWidth(), brush = if (repo.me?.role == Role.ADMIN) adminGradient else sellerGradient, enabled = !submitted && !uploading)
        }
        Spacer(Modifier.height(25.dp))
        }
        }
        AnimatedVisibility(visible = submitted, enter = fadeIn(tween(160))) {
            ProductSubmissionCelebration(isAdmin = repo.me?.role == Role.ADMIN)
        }
    }
}

@Composable private fun SellerAccount(repo: MarketRepository, user: Account, onLogout: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        AccountStrip(user.name, "SELLER STUDIO", onLogout)
        Spacer(Modifier.height(18.dp))
        BrandLogo(Modifier.size(125.dp).align(Alignment.CenterHorizontally))
        Spacer(Modifier.height(13.dp))
        Headline("حساب متجري", "بيانات البائع وإحصائيات سريعة")
        Spacer(Modifier.height(10.dp))
        GlassCard(Modifier.fillMaxWidth()) {
            Text("اسم المتجر: ${user.name}", fontWeight = FontWeight.ExtraBold)
            Text("البريد: ${user.email}", color = Muted, fontSize = 12.sp)
            Text("المعرف: ${user.id.take(8)}", color = Muted, fontSize = 11.sp)
            Spacer(Modifier.height(8.dp))
            Text(if (repo.cloudEnabled) "${repo.connectionText} · لا توجد مدفوعات حقيقية" else "نسخة محلية · لا توجد مدفوعات حقيقية", color = Gold, fontSize = 11.sp)
        }
        Spacer(Modifier.height(17.dp))
        CreatorSignature(Modifier.align(Alignment.CenterHorizontally))
        Spacer(Modifier.height(14.dp))
        ShineButton("تسجيل الخروج", onLogout, Modifier.fillMaxWidth(), sellerGradient)
    }
}
