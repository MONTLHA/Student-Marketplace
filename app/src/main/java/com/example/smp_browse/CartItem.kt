package com.example.smp_browse

import com.google.firebase.firestore.IgnoreExtraProperties

@IgnoreExtraProperties
data class CartItem(
    val product: Product = Product(),
    var quantity: Int = 1
) : java.io.Serializable {
    // Convenience: total price for this line item
    val lineTotal: Double
        get() = product.price * quantity
}