package com.example.smp_browse

import com.google.firebase.firestore.IgnoreExtraProperties

@IgnoreExtraProperties
data class DeliveryInfo(
    val fullName: String = "",
    val building: String = "",
    val roomNumber: String = "",
    val phone: String = "",
    val instructions: String = ""
) {
    /**
     * Returns true if the required fields are filled in.
     */
    fun isValid(): Boolean {
        return fullName.isNotBlank() && building.isNotBlank() && phone.isNotBlank()
    }
}