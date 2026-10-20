package com.example.smp_browse

import com.google.firebase.firestore.IgnoreExtraProperties

@IgnoreExtraProperties
data class ChatMessage(
    val messageId: String = "",
    val senderId: String = "",
    val recipientId: String = "",
    val text: String = "",
    val timestamp: Any? = null
) {
    fun getTimestampMillis(): Long {
        return when (timestamp) {
            is com.google.firebase.Timestamp -> timestamp.toDate().time
            is Long -> timestamp
            is Number -> timestamp.toLong()
            else -> System.currentTimeMillis()
        }
    }
}