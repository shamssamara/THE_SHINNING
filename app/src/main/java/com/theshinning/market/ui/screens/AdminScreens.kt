package com.theshinning.market.ui.screens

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
import com.theshinning.market.data.*
import com.theshinning.market.ui.*
import com.theshinning.market.ui.Text

@Composable fun AdminArea(repo: MarketRepository, user: Account, onLogout: () -> Unit) {
    var tab by remember { mutableIntStateOf(0) }
    var editing by remember { mutableStateOf<Product?>(null) }
    var editorOpen by remember { mutableStateOf(false) }
    var editorKey by remember { mutableIntStateOf(0) }
    NightBackground {
        Scaffold(containerColor = Color.Transparent, contentWindowInsets = WindowInsets(0, 0, 0, 0), bottomBar = {
            if (!editorOpen) NavigationBar(containerColor = Night) {
                val tabs = listOf("الإحصائيات", "المنتجات", "المستخدمون", "الطلبات", "التعليقات")
                val icons = listOf(Icons.Rounded.Dashboard, Icons.Rounded.Inventory2, Icons.Rounded.Group, Icons.Rounded.LocalShipping, Icons.Rounded.RateReview)
                tabs.forEachIndexed { index, name -> NavigationBarItem(selected = tab == index, onClick = { tab = index }, icon = { Icon(icons[index], name) }, label = { Text(name, fontSize = 9.sp) }) }
            }
        }) { inner ->
            Box(Modifier.fillMaxSize().padding(inner)) {
                NavigationLoading("admin:$tab:$editorOpen:$editorKey") {
                if (editorOpen) key(editorKey) {
                    ListingEditor(repo, editing, onDone = { editorOpen = false }, onBack = { editorOpen = false })
                } else when (tab) {
                    0 -> AdminDashboard(repo, user, onLogout, onPending = { tab = 1 })
                    1 -> AdminProducts(repo,
                        onEdit = { editing = it; editorOpen = true; editorKey++ },
                        onAdd = { editing = null; editorOpen = true; editorKey++ })
                    2 -> AdminUsers(repo)
                    3 -> OrderListScreen(repo.orders.sortedByDescending { it.timestamp }, repo, "إدارة جميع الطلبات", canEdit = true)
                    else -> AdminReviews(repo)
                }
                }
            }
        }
    }
}

@Composable private fun AdminDashboard(repo: MarketRepository, user: Account, onLogout: () -> Unit, onPending: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        AccountStrip(user.name, "ADMIN CONTROL", onLogout)
        Spacer(Modifier.height(11.dp))
        Box(Modifier.fillMaxWidth().background(adminGradient, RoundedCornerShape(24.dp)).padding(22.dp)) {
            Column {
                Pill("● SYSTEM CONTROL", Gold)
                Spacer(Modifier.height(10.dp))
                Text("قوة الإدارة\nفي مكان واحد", fontSize = 29.sp, fontWeight = FontWeight.Black, lineHeight = 35.sp)
                Spacer(Modifier.height(10.dp))
                Text("تابع البائعين والمنتجات والطلبات والتعليقات", fontSize = 12.sp, color = Color.White.copy(alpha = .88f))
            }
        }
        Spacer(Modifier.height(18.dp))
        Headline("نظرة عامة على المنصة", "بيانات متزامنة من PostgreSQL عبر FastAPI")
        Spacer(Modifier.height(11.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Metric("المستخدمون", "${repo.users.size}", "👥", Modifier.weight(1f), Cyan)
            Metric("المنتجات", "${repo.products.size}", "📦", Modifier.weight(1f), Gold)
        }
        Spacer(Modifier.height(9.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Metric("طلبات الشراء", "${repo.orders.size}", "🛒", Modifier.weight(1f), Success)
            Metric("تحت المراجعة", "${repo.products.count { it.state == ListingState.PENDING }}", "🚩", Modifier.weight(1f), Pink)
        }
        Spacer(Modifier.height(13.dp))
        GlassCard(Modifier.fillMaxWidth()) {
            Text("إجمالي قيمة الطلبات غير الملغاة", color = Muted, fontSize = 12.sp)
            Spacer(Modifier.height(5.dp))
            Text(money(repo.orders.filter { it.status != DeliveryState.CANCELLED }.sumOf { it.total }), color = Gold, fontSize = 25.sp, fontWeight = FontWeight.Black)
            Text("طلبات محاكاة؛ لا تمثّل مدفوعات حقيقية", color = Muted, fontSize = 10.sp)
        }
        Spacer(Modifier.height(13.dp))
        val pending = repo.products.count { it.state == ListingState.PENDING }
        if (pending > 0) {
            GlassCard(Modifier.fillMaxWidth()) {
                Text("🚨 لديك $pending إعلان بانتظار الموافقة", fontWeight = FontWeight.ExtraBold, color = Gold)
                Spacer(Modifier.height(9.dp))
                ShineButton("مراجعة الإعلانات الآن", onPending, Modifier.fillMaxWidth(), adminGradient)
            }
        }
        Spacer(Modifier.height(13.dp))
        Headline("حالة المنصة")
        Spacer(Modifier.height(9.dp))
        GlassCard(Modifier.fillMaxWidth()) {
            Text(if (repo.cloudEnabled) "🟢 ${repo.connectionText}" else "🟡 Offline demo", fontWeight = FontWeight.Bold, color = Success)
            Spacer(Modifier.height(6.dp))
            Text(if (repo.cloudEnabled) "🔒 صلاحيات مُطبّقة في FastAPI وPostgreSQL · Room cache" else "تجربة تشغيل محلية", fontSize = 11.sp, color = Muted)
            Spacer(Modifier.height(5.dp))
            Text("💳 بوابة دفع حقيقية: غير متصلة", fontSize = 11.sp, color = Gold)
        }
        Spacer(Modifier.height(17.dp))
        CreatorSignature(Modifier.align(Alignment.CenterHorizontally))
    }
}

@Composable private fun AdminProducts(repo: MarketRepository, onEdit: (Product) -> Unit, onAdd: () -> Unit) {
    val toast = notice()
    var filter by remember { mutableStateOf("الكل") }
    var search by remember { mutableStateOf("") }
    var delete by remember { mutableStateOf<Product?>(null) }
    var reject by remember { mutableStateOf<Product?>(null) }
    var rejectionReason by remember { mutableStateOf("") }
    if (reject != null) AlertDialog(
        onDismissRequest = { reject = null; rejectionReason = "" },
        title = { Text("سبب الرفض") },
        text = {
            Column {
                Text("اكتب سبب رفض الإعلان حتى يتمكن البائع من تصحيحه", color = Muted, fontSize = 12.sp)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(rejectionReason, { rejectionReason = it },
                    label = { Text("سبب الرفض") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                if (rejectionReason.trim().length < 5)
                    Text("السبب يجب أن يكون 5 أحرف على الأقل", color = Gold, fontSize = 11.sp)
            }
        },
        confirmButton = {
            TextButton(enabled = rejectionReason.trim().length >= 5, onClick = {
                reject?.let { toast(repo.moderate(it.id, ListingState.REJECTED, rejectionReason)) }
                reject = null; rejectionReason = ""
            }) { Text("تأكيد الرفض", color = Pink) }
        },
        dismissButton = { TextButton(onClick = { reject = null; rejectionReason = "" }) { Text("إلغاء") } }
    )
    if (delete != null) AlertDialog(onDismissRequest = { delete = null }, title = { Text("حذف الإعلان نهائياً؟") },
        text = { Text("هذه العملية ستزيل الإعلان والتعليقات المرتبطة به من المتجر التجريبي.") },
        confirmButton = { TextButton(onClick = { toast(repo.deleteProduct(delete!!.id)); delete = null }) { Text("حذف", color = Pink) } },
        dismissButton = { TextButton(onClick = { delete = null }) { Text("إلغاء") } })
    val filtered = repo.products.filter {
        (filter == "الكل" || it.state.label == filter) && (search.isBlank() || it.title.contains(search, true))
    }.sortedWith(compareBy<Product> { it.state != ListingState.PENDING }.thenBy { it.title })
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Headline("الإعلانات والمنتجات", "نشر، رفض، تعديل أو حذف أي إعلان")
            Spacer(Modifier.height(9.dp))
            AnimatedAddProductButton("+ إضافة منتج بصلاحية المدير", onAdd, Modifier.fillMaxWidth(), adminGradient)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(search, { search = it }, label = { Text("ابحث عن منتج") }, leadingIcon = { Icon(Icons.Rounded.Search, null) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                listOf("الكل", "قيد المراجعة", "منشور", "مرفوض").forEach { value ->
                    FilterChip(filter == value, onClick = { filter = value }, label = { Text(value) })
                }
            }
        }
        if (filtered.isEmpty()) item { EmptyState("📭", "لا توجد منتجات بهذا التصنيف") }
        items(filtered, key = { it.id }) { p ->
            GlassCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ProductVisual(p, Modifier.size(94.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(p.title, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                        Text(money(p.price), color = Cyan, fontWeight = FontWeight.Bold)
                        Text("البائع: ${repo.displayName(p.sellerId)}", fontSize = 11.sp, color = Muted)
                        Pill(p.state.label, if (p.state == ListingState.APPROVED) Success else if (p.state == ListingState.PENDING) Gold else Pink)
                    }
                }
                if (p.rejectionReason.isNotBlank()) {
                    Spacer(Modifier.height(7.dp))
                    Text("سبب الرفض من المدير: ${p.rejectionReason}", color = Pink, fontSize = 12.sp)
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    if (p.state != ListingState.APPROVED) OutlinedButton(onClick = { toast(repo.moderate(p.id, ListingState.APPROVED)) }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(5.dp)) {
                        Text("✓ قبول", color = Success, fontSize = 12.sp)
                    }
                    if (p.state != ListingState.REJECTED) OutlinedButton(onClick = {
                        reject = p; rejectionReason = ""
                    }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(5.dp)) {
                        Text("✕ رفض", color = Gold, fontSize = 12.sp)
                    }
                    OutlinedButton(onClick = { onEdit(p) }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(5.dp)) { Text("✎ تعديل", fontSize = 12.sp) }
                    OutlinedButton(onClick = { delete = p }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(5.dp)) { Text("حذف", color = Pink, fontSize = 12.sp) }
                }
            }
        }
    }
}

@Composable private fun AdminUsers(repo: MarketRepository) {
    val toast = notice()
    var onlySellers by remember { mutableStateOf(false) }
    val list = repo.users.filter { !onlySellers || it.role == Role.SELLER }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Headline("إدارة المستخدمين", "تحكم بتفعيل وإيقاف حسابات البائعين والزبائن")
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = onlySellers, onCheckedChange = { onlySellers = it })
                Spacer(Modifier.width(9.dp))
                Text("عرض البائعين فقط", fontSize = 12.sp)
            }
        }
        items(list, key = { it.id }) { user ->
            GlassCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (user.role == Role.SELLER) "🏬" else if (user.role == Role.ADMIN) "🛡️" else "👤", fontSize = 32.sp)
                    Spacer(Modifier.width(11.dp))
                    Column(Modifier.weight(1f)) {
                        Text(user.name, fontWeight = FontWeight.ExtraBold)
                        Text(user.email, fontSize = 11.sp, color = Muted)
                        Text(user.role.label, fontSize = 10.sp, color = Cyan)
                    }
                    Pill(if (user.active) "نشط" else "موقوف", if (user.active) Success else Pink)
                }
                if (user.role != Role.ADMIN) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = { toast(repo.setUserActive(user.id, !user.active)) }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (user.active) "إيقاف الحساب" else "تفعيل الحساب", color = if (user.active) Pink else Success)
                    }
                }
            }
        }
    }
}

@Composable private fun AdminReviews(repo: MarketRepository) {
    val toast = notice()
    var delete by remember { mutableStateOf<Review?>(null) }
    if (delete != null) AlertDialog(onDismissRequest = { delete = null }, title = { Text("حذف التعليق؟") },
        text = { Text("سيتم إزالة التقييم من صفحة المنتج.") },
        confirmButton = { TextButton(onClick = { toast(repo.removeReview(delete!!.id)); delete = null }) { Text("حذف", color = Pink) } },
        dismissButton = { TextButton(onClick = { delete = null }) { Text("إلغاء") } })
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Headline("مراقبة التقييمات", "حذف التعليقات المسيئة أو المخالفة") }
        if (repo.reviews.isEmpty()) item { EmptyState("⭐", "لا توجد تقييمات") }
        items(repo.reviews.toList(), key = { it.id }) { review ->
            GlassCard(Modifier.fillMaxWidth()) {
                Text(repo.products.firstOrNull { it.id == review.productId }?.title ?: "منتج محذوف", fontWeight = FontWeight.ExtraBold)
                Text("${repo.displayName(review.userId)}  ·  ${"★".repeat(review.stars)}", fontSize = 12.sp, color = Gold)
                Spacer(Modifier.height(6.dp))
                Text(review.comment, color = Muted)
                Spacer(Modifier.height(7.dp))
                OutlinedButton(onClick = { delete = review }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.DeleteOutline, null, tint = Pink, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp)); Text("حذف التقييم المخالف", color = Pink)
                }
            }
        }
    }
}
