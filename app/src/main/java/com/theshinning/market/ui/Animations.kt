package com.theshinning.market.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** A crisp spring-click and shimmer for the seller/admin 'Add Product' action. */
@Composable
fun AnimatedAddProductButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    brush: Brush = sellerGradient
) {
    val scale = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    val gleam = rememberInfiniteTransition(label = "add-product-glow")
    val glow by gleam.animateFloat(
        initialValue = .2f,
        targetValue = .85f,
        animationSpec = infiniteRepeatable(tween(1000), repeatMode = RepeatMode.Reverse),
        label = "glow"
    )
    Box(
        modifier = modifier
            .height(57.dp)
            .graphicsLayer { scaleX = scale.value; scaleY = scale.value }
            .clip(RoundedCornerShape(19.dp))
            .background(brush)
            .border(1.5.dp, Color.White.copy(alpha = glow), RoundedCornerShape(19.dp))
            .clickable(enabled = !busy) {
                busy = true
                scope.launch {
                    scale.animateTo(.89f, tween(95))
                    scale.animateTo(1.065f, tween(160, easing = FastOutSlowInEasing))
                    scale.animateTo(1f, tween(100))
                    onClick()
                    busy = false
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Icon(Icons.Rounded.AddCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(23.dp))
            Spacer(Modifier.width(9.dp))
            Text(text, color = Color.White, fontWeight = FontWeight.Black, fontSize = 15.sp)
            Spacer(Modifier.width(9.dp))
            Text("✦", color = Gold, fontSize = 20.sp, modifier = Modifier.graphicsLayer { rotationZ = glow * 45f })
        }
    }
}

/** Animated card entry for the product editor. */
@Composable
fun ProductEditorEntrance(content: @Composable () -> Unit) {
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    AnimatedVisibility(
        visible = entered,
        enter = fadeIn(animationSpec = tween(310)) +
            slideInVertically(initialOffsetY = { it / 6 }, animationSpec = tween(410, easing = FastOutSlowInEasing)),
        exit = fadeOut(tween(150))
    ) { content() }
}

/** Cart confirmation pulses immediately, without inventing a network loading operation. */
@Composable
fun AnimatedCartIconButton(onClick: suspend () -> Boolean) {
    var justAdded by remember { mutableStateOf(false) }
    var working by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val scale by animateFloatAsState(
        targetValue = if (justAdded) 1.22f else 1f,
        animationSpec = spring(dampingRatio = .48f, stiffness = 420f),
        label = "cart-icon-bounce"
    )
    LaunchedEffect(justAdded) { if (justAdded) { delay(550); justAdded = false } }
    Box(
        Modifier.size(38.dp).graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape).background(if (justAdded) Success else Pink)
            .clickable(enabled = !working) {
                working = true
                scope.launch {
                    try { if (onClick()) justAdded = true }
                    finally { working = false }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        if (working) CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(19.dp))
        else Icon(
            if (justAdded) Icons.Rounded.CheckCircle else Icons.Rounded.AddShoppingCart,
            contentDescription = "إضافة للسلة", tint = Color.White, modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
fun AnimatedCartWideButton(text: String, onClick: suspend () -> Boolean, modifier: Modifier = Modifier) {
    var justAdded by remember { mutableStateOf(false) }
    var working by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val scale by animateFloatAsState(
        if (justAdded) 1.025f else 1f,
        animationSpec = spring(dampingRatio = .62f),
        label = "cart-wide-bounce"
    )
    LaunchedEffect(justAdded) { if (justAdded) { delay(750); justAdded = false } }
    Box(modifier.graphicsLayer { scaleX = scale; scaleY = scale }) {
        ShineButton(
            if (working) "⏳ جاري تحديث السلة..." else if (justAdded) "✓ أُضيف إلى السلة" else text,
            onClick = {
                working = true
                scope.launch {
                    try { if (onClick()) justAdded = true }
                    finally { working = false }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            brush = if (justAdded) Brush.horizontalGradient(listOf(Color(0xFF168E75), Success)) else buttonGradient,
            enabled = !working
        )
    }
}

/** Only displayed AFTER repo.saveProduct returns success; seller listing is still PENDING. */
@Composable
fun ProductSubmissionCelebration(isAdmin: Boolean, modifier: Modifier = Modifier) {
    val entrance = remember { Animatable(.18f) }
    val particles = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { particles.animateTo(1f, tween(1250, easing = LinearOutSlowInEasing)) }
        entrance.animateTo(1.1f, spring(dampingRatio = .47f, stiffness = 310f))
        entrance.animateTo(1f, tween(150))
    }
    Box(
        modifier.fillMaxSize().background(Color(0xF30B0C26))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val travel = particles.value
            val cx = size.width / 2f
            val cy = size.height / 2f - 45.dp.toPx()
            val palette = listOf(Gold, Cyan, Pink, Violet, Success)
            repeat(22) { i ->
                val angle = (i * (2.0 * PI / 22.0) - PI / 2.0).toFloat()
                val distance = (48f + (i % 5) * 17f) * density * travel
                val centerPoint = Offset(cx + cos(angle) * distance, cy + sin(angle) * distance)
                drawCircle(palette[i % palette.size].copy(alpha = 1f - travel * .75f), radius = (3.2f + i % 3) * density, center = centerPoint)
            }
        }
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier.size(124.dp).graphicsLayer { scaleX = entrance.value; scaleY = entrance.value }
                    .clip(CircleShape)
                    .background(Brush.radialGradient(listOf(Success.copy(alpha = .45f), Violet.copy(alpha = .27f), Color.Transparent)))
                    .border(2.dp, Gold.copy(alpha = .7f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (isAdmin) Icons.Rounded.CheckCircle else Icons.Rounded.CloudUpload,
                    contentDescription = null, tint = Success, modifier = Modifier.size(64.dp)
                )
            }
            Spacer(Modifier.height(20.dp))
            Text("✦  THE SHINNING  ✦", color = Gold, fontWeight = FontWeight.Black, fontSize = 16.sp)
            Spacer(Modifier.height(12.dp))
            Text(
                if (isAdmin) "تم نشر إعلان المدير" else "تم إرسال الإعلان لمراجعة المدير",
                color = Color.White, fontWeight = FontWeight.Black, fontSize = 20.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                if (isAdmin) "أصبح الإعلان متاحاً للزبائن" else "لن يظهر المنتج للزبائن قبل موافقة المدير",
                color = Muted, fontSize = 13.sp, textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(21.dp))
            CircularProgressIndicator(color = Gold, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(30.dp))
            CreatorSignature()
        }
    }
}
