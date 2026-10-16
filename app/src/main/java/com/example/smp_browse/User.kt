package com.example.smp_browse

import com.google.firebase.firestore.IgnoreExtraProperties

@IgnoreExtraProperties
data class User(val uid: String = "",
                val email: String = "",
                val fullName: String = "",
                val campusCreditBalance: Double = 0.0,
                val averageRating: Float = 0f
)
