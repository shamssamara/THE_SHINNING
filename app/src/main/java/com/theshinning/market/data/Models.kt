package com.theshinning.market.data

enum class Role(val label: String, val subtitle: String) { ADMIN("المدير", "إدارة المنصة"), SELLER("البائع", "إدارة متجرك"), CUSTOMER("الزبون", "تسوّق بلا حدود") }
enum class ListingState(val label: String) { PENDING("قيد المراجعة"), APPROVED("منشور"), REJECTED("مرفوض") }
enum class DeliveryState(val label: String) { NEW("جديد"), PROCESSING("قيد التجهيز"), SHIPPED("تم الشحن"), DELIVERED("تم التسليم"), CANCELLED("ملغي") }
enum class PayMethod(val label: String) { COD("الدفع عند الاستلام"), BANK("تحويل بنكي تجريبي"), CARD_DEMO("بطاقة تجريبية - دون خصم") }
data class Account(val id: String, val name: String, val email: String, val role: Role, val salt: String, val hash: String, val active: Boolean = true)
data class Product(val id: String, val sellerId: String, val title: String, val description: String, val category: String, val price: Double, val oldPrice: Double, val stock: Int, val emoji: String, val imagePath: String = "", val payments: List<PayMethod> = listOf(PayMethod.COD), val state: ListingState = ListingState.PENDING, val rejectionReason: String = "")
data class Review(val id: String, val productId: String, val userId: String, val stars: Int, val comment: String)
data class SavedAddress(val id: String, val userId: String, val label: String, val value: String, val isDefault: Boolean = false)
data class CartItem(val userId: String, val productId: String, val qty: Int)
data class OrderItem(val productId: String, val name: String, val price: Double, val qty: Int)
data class Order(val id: String, val userId: String, val sellerId: String, val items: List<OrderItem>, val total: Double, val payment: PayMethod, val address: String, val status: DeliveryState = DeliveryState.NEW, val timestamp: Long = System.currentTimeMillis())
data class ResultMessage(val ok: Boolean, val text: String)
