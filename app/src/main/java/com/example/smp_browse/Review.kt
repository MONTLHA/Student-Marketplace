package com.example.smp_browse

import com.google.firebase.firestore.IgnoreExtraProperties

@IgnoreExtraProperties
data class Review(
    val reviewId: String = "",
    val productId: String = "",
    val productTitle: String = "",
    val sellerId: String = "",
    val buyerId: String = "",
    val buyerName: String = "",
    val rating: Int = 0,          // 1 through 5
    val comment: String = "",
    val isAnonymous: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)