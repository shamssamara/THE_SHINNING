package com.theshinning.market.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theshinning.market.data.*
import com.theshinning.market.ui.*
import com.theshinning.market.ui.Text

@Composable fun RoleWelcome(onSelect: (Role) -> Unit) {
    NightBackground {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { LanguageSwitcher() }
            Spacer(Modifier.height(4.dp))
            BrandLogo(Modifier.size(176.dp))
            Spacer(Modifier.height(12.dp))
            Text("THE SHINNING", fontSize = 31.sp, fontWeight = FontWeight.Black, color = Gold)
            Text("متجر يلمع باختياراتك ✦", fontSize = 14.sp, color = Muted)
            Spacer(Modifier.height(25.dp))
            Headline("كيف تريد الدخول؟", "ثلاث تجارب متكاملة، منصة واحدة")
            Spacer(Modifier.height(15.dp))
            RoleOption("🛍️", "دخول الزبون", "اكتشف المنتجات والعروض وأضف للسلة", heroGradient) { onSelect(Role.CUSTOMER) }
            Spacer(Modifier.height(13.dp))
            RoleOption("🏬", "مساحة البائع", "انشر منتجاتك وتابع الطلبات والمبيعات", sellerGradient) { onSelect(Role.SELLER) }
            Spacer(Modifier.height(13.dp))
            RoleOption("🛡️", "لوحة المدير", "تحكم بالمنتجات والمستخدمين والمراجعات", adminGradient) { onSelect(Role.ADMIN) }
            Spacer(Modifier.height(24.dp))
            Pill("✨ تسوّق · ابتكر · تألق", Gold)
            Spacer(Modifier.height(12.dp))
            Text("تسوق ومزامنة متعددة الأجهزة · المدفوعات تجريبية", color = Muted, fontSize = 11.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(13.dp))
            CreatorSignature()
        }
    }
}

@Composable private fun RoleOption(emoji: String, title: String, subtitle: String, gradient: Brush, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(105.dp).background(gradient, RoundedCornerShape(23.dp)).clickable(onClick = onClick).padding(17.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(emoji, fontSize = 36.sp)
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Black, fontSize = 20.sp, color = Color.White)
            Text(subtitle, fontSize = 11.sp, color = Color.White.copy(alpha = .85f))
        }
        Icon(Icons.Rounded.ArrowBackIosNew, contentDescription = "الدخول", tint = Color.White)
    }
}

@Composable fun AuthScreen(role: Role, repo: MarketRepository, onBack: () -> Unit) {
    var register by remember(role) { mutableStateOf(false) }
    var name by remember(role) { mutableStateOf("") }
    var email by remember(role) { mutableStateOf("") }
    var password by remember(role) { mutableStateOf("") }
    var feedback by remember(role) { mutableStateOf("") }
    var authenticating by remember(role) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val demo = when (role) {
        Role.ADMIN -> "admin@shinning.demo" to "Admin@123"
        Role.SELLER -> "seller@shinning.demo" to "Seller@123"
        Role.CUSTOMER -> "customer@shinning.demo" to "Customer@123"
    }
    NightBackground {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(23.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowForward, "رجوع", tint = Color.White) }
                Text("العودة لاختيار الحساب", color = Muted, fontSize = 12.sp)
            }
            Spacer(Modifier.height(12.dp))
            BrandLogo(Modifier.size(118.dp))
            Spacer(Modifier.height(18.dp))
            Text(if (register) "إنشاء حساب ${role.label}" else "أهلاً بك في ${role.label}", fontSize = 25.sp, fontWeight = FontWeight.Black)
            Text(role.subtitle, color = Muted, fontSize = 13.sp)
            Spacer(Modifier.height(25.dp))
            GlassCard(Modifier.fillMaxWidth()) {
                if (role != Role.ADMIN) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(register.not(), onClick = { register = false; feedback = "" }, label = { Text("تسجيل الدخول") }, modifier = Modifier.weight(1f))
                        FilterChip(register, onClick = { register = true; feedback = "" }, label = { Text("إنشاء حساب") }, modifier = Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(13.dp))
                if (register) {
                    OutlinedTextField(name, { name = it }, label = { Text(if (role == Role.SELLER) "اسم المتجر / البائع" else "الاسم الكامل") }, leadingIcon = { Icon(Icons.Rounded.Badge, null) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(12.dp))
                }
                OutlinedTextField(email, { email = it }, label = { Text("البريد الإلكتروني") }, leadingIcon = { Icon(Icons.Rounded.Email, null) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(password, { password = it }, label = { Text("كلمة المرور") }, leadingIcon = { Icon(Icons.Rounded.Lock, null) }, singleLine = true, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(19.dp))
                ShineButton(if (authenticating) "⏳ جاري الاتصال..." else if (register) "إنشاء حسابي ✨" else "دخول إلى ${role.label}", onClick = {
                    authenticating = true
                    scope.launch {
                        val result = if (repo.cloudEnabled) withContext(Dispatchers.IO) {
                            if (register) repo.signUp(role, name, email, password) else repo.signIn(role, email, password)
                        } else if (register) repo.signUp(role, name, email, password) else repo.signIn(role, email, password)
                        feedback = if (result.ok) "" else result.text
                        authenticating = false
                    }
                }, modifier = Modifier.fillMaxWidth(), brush = when (role) { Role.ADMIN -> adminGradient; Role.SELLER -> sellerGradient; else -> buttonGradient }, enabled = !authenticating)
                if (feedback.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(feedback, color = Pink, fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(15.dp))
            GlassCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("🧪", fontSize = 22.sp)
                    Spacer(Modifier.width(8.dp))
                    Text("حساب تجريبي جاهز", fontWeight = FontWeight.ExtraBold)
                }
                Spacer(Modifier.height(5.dp))
                Text(demo.first, color = Cyan, fontSize = 12.sp)
                Text(demo.second, color = Gold, fontSize = 12.sp)
                Spacer(Modifier.height(10.dp))
                OutlinedButton(onClick = { register = false; email = demo.first; password = demo.second; feedback = "" }, modifier = Modifier.fillMaxWidth()) {
                    Text("تعبئة بيانات التجربة")
                }
            }
            Spacer(Modifier.height(20.dp))
            Text(if (repo.cloudEnabled) "${repo.apiAddress} · حسابك وطلباتك على الخادم" else "التخزين محلي للتجربة", color = Muted, fontSize = 10.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(15.dp))
            CreatorSignature()
        }
    }
}
