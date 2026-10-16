package com.example.smp_browse

import com.google.firebase.firestore.IgnoreExtraProperties

@IgnoreExtraProperties
data class Order(
    val orderId: String = "",
    val buyerId: String = "",
    val items: List<CartItem> = emptyList(),
    val subtotal: Double = 0.0,
    val platformFee: Double = 0.0,
    val total: Double = 0.0,
    val delivery: DeliveryInfo? = null,
    val paymentMethod: String = "", // "card" or "campus_credit"
    val status: String = "pending",
    val timestamp: Long = System.currentTimeMillis()
)