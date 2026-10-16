package com.example.smp_browse

import com.google.firebase.firestore.IgnoreExtraProperties

@IgnoreExtraProperties
data class Product(
                   val id: String = "",
                   val title: String = "",
                   val description: String = "",
                   val price: Double = 0.0,
                   val category: String = "", // e.g., "Books", "Electronics"
                   val condition: String = "", // e.g., "Like New", "Good"
                   val imageUrls: List<String> = emptyList(),
                   val sellerId: String = "",
                   val sellerName: String = "",
                   val status: String = "available" // "available", "sold", "pending"
) : java.io.Serializable
