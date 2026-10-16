package com.example.smp_browse


data class CartItem(
    val product: Product,
    var quantity: Int = 1
) {
    // Convenience: total price for this line item
    val lineTotal: Double
        get() = product.price * quantity
}