package com.theshinning.market.ui

import android.graphics.BitmapFactory
import com.theshinning.market.BuildConfig
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.ui.platform.LocalContext
import android.widget.Toast
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import kotlinx.coroutines.delay
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theshinning.market.R
import com.theshinning.market.data.*
import java.io.File
import java.util.Locale

val Ink = Color(0xFF0B0C26)
val Night = Color(0xFF141639)
val Panel = Color(0xFF24234A)
val Violet = Color(0xFF986BFF)
val Pink = Color(0xFFFF5BB6)
val Cyan = Color(0xFF4BE8FF)
val Gold = Color(0xFFFFD26F)
val Muted = Color(0xFFBDB8DD)
val Success = Color(0xFF66E5AE)

val heroGradient = Brush.linearGradient(listOf(Color(0xFF4326A5), Color(0xFF8F37AF), Color(0xFFEA5D8A)))
val buttonGradient = Brush.horizontalGradient(listOf(Color(0xFF6B61FF), Color(0xFFC54BD1), Color(0xFFFF7388)))
val sellerGradient = Brush.horizontalGradient(listOf(Color(0xFF0B93B2), Color(0xFF5C5FE6)))
val adminGradient = Brush.horizontalGradient(listOf(Color(0xFF916C26), Color(0xFFB6557F)))

@Composable fun ShinningTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Violet, secondary = Pink, tertiary = Cyan,
            background = Ink, surface = Panel, surfaceVariant = Night,
            onPrimary = Color.White, onSecondary = Color.White,
            onBackground = Color.White, onSurface = Color.White
        ), content = content
    )
}

@Composable fun NightBackground(content: @Composable BoxScope.() -> Unit) {
    Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).background(Brush.verticalGradient(listOf(Ink, Color(0xFF19133B), Ink)))) {
        Box(Modifier.size(260.dp).offset(x = (-130).dp, y = 80.dp).background(Brush.radialGradient(listOf(Violet.copy(alpha = .14f), Color.Transparent)), CircleShape))
        Box(Modifier.size(260.dp).align(Alignment.BottomEnd).offset(x = 95.dp, y = 80.dp).background(Brush.radialGradient(listOf(Pink.copy(alpha = .13f), Color.Transparent)), CircleShape))
        content()
    }
}

@Composable fun BrandLogo(modifier: Modifier = Modifier, wide: Boolean = false) {
    Image(
        painter = painterResource(R.drawable.brand_logo), contentDescription = "THE SHINNING logo",
        modifier = modifier.clip(RoundedCornerShape(if (wide) 22.dp else 30.dp)), contentScale = ContentScale.Fit
    )
}

/** Designer credit: shown on onboarding, role chooser, transition, and account pages. */
@Composable fun CreatorSignature(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(Brush.horizontalGradient(listOf(Color(0xFF29204C), Color(0xFF34224D), Color(0xFF202B59))))
            .border(1.dp, Gold.copy(alpha = .57f), RoundedCornerShape(50))
            .padding(horizontal = 15.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Gold, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            "CREATED BY SHAMS SAMARA",
            color = Gold,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.6.sp,
            maxLines = 1
        )
    }
}

@Composable fun Headline(title: String, subtitle: String = "", action: @Composable (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
            if (subtitle.isNotEmpty()) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Muted)
        }
        if (action != null) action()
    }
}

@Composable fun ShineButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, brush: Brush = buttonGradient, enabled: Boolean = true) {
    Box(
        modifier = modifier.height(52.dp).clip(RoundedCornerShape(17.dp)).background(if (enabled) brush else Brush.horizontalGradient(listOf(Color.DarkGray, Color.Gray)))
            .clickable(enabled = enabled, onClick = onClick), contentAlignment = Alignment.Center
    ) { Text(text, fontWeight = FontWeight.ExtraBold, color = Color.White, fontSize = 15.sp) }
}

@Composable fun GlassCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.clip(RoundedCornerShape(22.dp)).background(Panel.copy(alpha = .90f)).border(1.dp, Color.White.copy(alpha = .08f), RoundedCornerShape(22.dp)).padding(16.dp), content = content)
}

@Composable fun Pill(text: String, tint: Color = Violet, modifier: Modifier = Modifier) {
    Box(modifier.clip(RoundedCornerShape(50)).background(tint.copy(alpha = .17f)).border(1.dp, tint.copy(alpha = .35f), RoundedCornerShape(50)).padding(horizontal = 11.dp, vertical = 6.dp)) {
        Text(text, fontSize = 10.sp, color = tint, fontWeight = FontWeight.Bold)
    }
}

@Composable fun ProductVisual(product: Product, modifier: Modifier = Modifier) {
    val palette = when (product.category) {
        "إلكترونيات" -> listOf(Color(0xFF2348A0), Color(0xFF43238C), Color(0xFF8A3DBA))
        "أزياء" -> listOf(Color(0xFF873D88), Color(0xFFE168A5), Color(0xFFFC9D83))
        "منزل" -> listOf(Color(0xFF007B89), Color(0xFF1B9EA0), Color(0xFF68B4CE))
        "جمال" -> listOf(Color(0xFFA74383), Color(0xFFC4618E), Color(0xFFFFAA9C))
        else -> listOf(Color(0xFF367E7D), Color(0xFF5C63AF), Color(0xFF8A52B2))
    }
    val bitmap = remember(product.imagePath) {
        runCatching {
            val file = File(product.imagePath)
            if (!file.exists() || !file.isFile) null else {
                val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, options)
                val max = maxOf(options.outWidth, options.outHeight)
                val sample = if (max > 800) max / 800 else 1
                BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample.coerceAtLeast(1) })
            }
        }.getOrNull()
    }
    Box(modifier.clip(RoundedCornerShape(20.dp)).background(Brush.linearGradient(palette)), contentAlignment = Alignment.Center) {
        Box(Modifier.size(115.dp).align(Alignment.TopEnd).offset(x = 42.dp, y = (-35).dp).background(Color.White.copy(alpha = .08f), CircleShape))
        if (product.imagePath.startsWith("/media/") && BuildConfig.CLOUD_MODE) {
            // Server re-encodes uploaded pictures to WebP; Coil caches and crossfades the image.
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(BuildConfig.API_BASE_URL.trimEnd('/') + product.imagePath)
                    .crossfade(true)
                    .build(),
                contentDescription = product.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else if (bitmap != null) Image(bitmap.asImageBitmap(), product.title, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Text(product.emoji, fontSize = 65.sp)
        Box(Modifier.align(Alignment.TopStart).padding(9.dp)) { Pill("✨ HOT", Gold) }
    }
}

fun money(value: Double): String = String.format(Locale.US, "%.2f JOD", value)

@Composable fun ProductTile(product: Product, rating: Double, onOpen: () -> Unit, onCart: suspend () -> Boolean, modifier: Modifier = Modifier) {
    Column(modifier.clip(RoundedCornerShape(21.dp)).background(Panel).clickable(onClick = onOpen).padding(9.dp)) {
        ProductVisual(product, Modifier.fillMaxWidth().height(150.dp))
        Spacer(Modifier.height(9.dp))
        Text(product.title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 13.sp)
        Text("★ ${if (rating > 0) String.format(Locale.US, "%.1f", rating) else "جديد"}  ·  ${product.category}", color = Gold, fontSize = 10.sp)
        Spacer(Modifier.height(5.dp))
        Text(money(product.price), fontWeight = FontWeight.Black, color = Cyan, fontSize = 15.sp)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text(money(product.oldPrice), color = Muted, fontSize = 10.sp, textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough)
            AnimatedCartIconButton(onClick = onCart)
        }
    }
}

@Composable fun Metric(title: String, value: String, icon: String, modifier: Modifier = Modifier, color: Color = Cyan) {
    GlassCard(modifier) {
        Text(icon, fontSize = 26.sp)
        Spacer(Modifier.height(12.dp))
        Text(value, fontWeight = FontWeight.Black, fontSize = 23.sp, color = color)
        Text(title, fontSize = 11.sp, color = Muted)
    }
}

@Composable fun EmptyState(emoji: String, title: String, subtitle: String = "") {
    Column(Modifier.fillMaxWidth().padding(38.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(emoji, fontSize = 62.sp)
        Spacer(Modifier.height(10.dp))
        Text(title, fontWeight = FontWeight.Bold, fontSize = 18.sp, textAlign = TextAlign.Center)
        if (subtitle.isNotEmpty()) Text(subtitle, color = Muted, textAlign = TextAlign.Center, fontSize = 12.sp)
    }
}

@Composable fun notice(): (ResultMessage) -> Unit {
    val context = LocalContext.current
    val language = LocalMarketSettings.current.language
    return remember(context, language) { { result -> Toast.makeText(context, translate(result.text, language), Toast.LENGTH_LONG).show() } }
}

/** Short, branded transition on real screen changes; no fake network request. */
@Composable fun NavigationLoading(route: Any?, content: @Composable () -> Unit) {
    var loading by remember { mutableStateOf(false) }
    var first by remember { mutableStateOf(true) }
    LaunchedEffect(route) {
        if (first) { first = false; return@LaunchedEffect }
        loading = true
        delay(260)
        loading = false
    }
    Crossfade(targetState = loading, animationSpec = tween(180), label = "shinning-navigation") { busy ->
        if (busy) {
            Box(Modifier.fillMaxSize().background(Ink), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    BrandLogo(Modifier.size(105.dp))
                    Spacer(Modifier.height(18.dp))
                    CircularProgressIndicator(color = Cyan, strokeWidth = 3.dp)
                    Spacer(Modifier.height(14.dp))
                    Text("جاري الانتقال...", color = Gold, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(18.dp))
                    CreatorSignature()
                }
            }
        } else content()
    }
}

@Composable fun AccountStrip(name: String, role: String, onLogout: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(buttonGradient), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.AutoAwesome, null, tint = Color.White)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text("مرحباً، $name", fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1)
            Text("THE SHINNING  ·  $role", color = Muted, fontSize = 10.sp)
        }
        LanguageSwitcher()
        IconButton(onClick = onLogout) { Icon(Icons.Rounded.Logout, "خروج", tint = Pink) }
    }
}

@Composable fun OrderCard(order: Order, repo: MarketRepository, canEdit: Boolean, modifier: Modifier = Modifier) {
    val toast = notice()
    GlassCard(modifier) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("طلب #${order.id.take(8)}", fontWeight = FontWeight.ExtraBold)
            Pill(order.status.label, if (order.status == DeliveryState.DELIVERED) Success else Gold)
        }
        Spacer(Modifier.height(7.dp))
        Text("الزبون: ${repo.displayName(order.userId)} · البائع: ${repo.displayName(order.sellerId)}", color = Muted, fontSize = 11.sp)
        order.items.forEach { Text("• ${it.name} × ${it.qty}", fontSize = 12.sp, modifier = Modifier.padding(vertical = 2.dp)) }
        Spacer(Modifier.height(5.dp))
        Text("العنوان: ${order.address}", fontSize = 11.sp, color = Muted)
        Text("طريقة الدفع: ${order.payment.label}", fontSize = 11.sp, color = Muted)
        Text(money(order.total), fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = Cyan)
        if (canEdit) {
            val actions = when (order.status) {
                DeliveryState.NEW -> listOf(DeliveryState.PROCESSING, DeliveryState.CANCELLED)
                DeliveryState.PROCESSING -> listOf(DeliveryState.SHIPPED, DeliveryState.CANCELLED)
                DeliveryState.SHIPPED -> listOf(DeliveryState.DELIVERED)
                else -> emptyList()
            }
            if (actions.isNotEmpty()) {
                Spacer(Modifier.height(9.dp))
                actions.forEach { next ->
                    OutlinedButton(onClick = { toast(repo.changeOrder(order.id, next)) }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (next == DeliveryState.CANCELLED) "إلغاء الطلب وإرجاع المخزون" else "تغيير إلى: ${next.label}")
                    }
                }
            }
        }
    }
}
