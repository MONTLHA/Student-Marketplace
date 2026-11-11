package com.example.smp_browse

/**
 * A simple in-memory shopping cart.
 * NOTE: This is cleared when the app is fully closed.
 */
object CartManager {

    private val _cartItems = mutableListOf<CartItem>()

    val cartItems: List<CartItem>
        get() = _cartItems

    /**
     * Adds a product to the cart.
     * - If the product is not in the cart, it's added with quantity 1.
     * - If it's already there, we do nothing (student marketplace items are unique listings).
     *   If you want adding the same product to increase quantity, uncomment the else branch.
     */
    fun addToCart(product: Product): Boolean {
        if (product.stockQuantity <= 0) return false

        val existing = _cartItems.find { it.product.id == product.id }
        if (existing == null) {
            _cartItems.add(CartItem(product, 1))
        } else {
            // Uncomment if you want re-adding to increase quantity:
            // existing.quantity++
        }
        return true
    }

    /**
     * Removes the entire line item from the cart.
     */
    fun removeFromCart(cartItem: CartItem) {
        _cartItems.removeAll { it.product.id == cartItem.product.id }
    }

    /**
     * Increases the quantity of a cart item by 1.
     */
    fun incrementQuantity(cartItem: CartItem): Boolean {
        if (cartItem.quantity >= cartItem.product.stockQuantity) return false
        cartItem.quantity++
        return true
    }

    /**
     * Decreases the quantity of a cart item by 1.
     * If quantity would drop to 0, the item is removed entirely.
     */
    fun decrementQuantity(cartItem: CartItem) {
        if (cartItem.quantity > 1) {
            cartItem.quantity--
        } else {
            removeFromCart(cartItem)
        }
    }

    /**
     * Clears the entire cart (useful after checkout).
     */
    fun clearCart() {
        _cartItems.clear()
    }

    /**
     * Total number of individual items in the cart (sum of all quantities).
     */
    fun getItemCount(): Int = _cartItems.sumOf { it.quantity }

    /**
     * Total number of distinct line items (used for "Items (N)" display).
     */
    fun getLineItemCount(): Int = _cartItems.size

    /**
     * Sum of (product.price * quantity) for all items.
     */
    fun getSubtotal(): Double = _cartItems.sumOf { it.lineTotal }
}