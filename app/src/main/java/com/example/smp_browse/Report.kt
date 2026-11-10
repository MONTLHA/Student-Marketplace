package com.example.smp_browse

import com.google.firebase.firestore.IgnoreExtraProperties

@IgnoreExtraProperties
data class Report(
    val reportId: String = "",
    val productId: String = "",
    val productTitle: String = "",
    val reportedSellerId: String = "",
    val reporterId: String = "",
    val reporterName: String = "",
    val reason: String = "",
    val comment: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val status: String = "pending"  // For admin workflow: pending, reviewed, dismissed, actioned
)