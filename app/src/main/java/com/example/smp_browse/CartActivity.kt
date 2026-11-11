package com.example.smp_browse

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton

class CartActivity : AppCompatActivity() {

    private lateinit var adapter: CartAdapter
    private lateinit var tvSubtotal: TextView
    private lateinit var tvPlatformFee: TextView
    private lateinit var tvTotal: TextView
    private lateinit var rvCartItems: RecyclerView
    private lateinit var llEmptyState: View

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!AccountRoleManager.requireBuyer(this)) return
        setContentView(R.layout.activity_cart)

        BottomNavigationHelper.setupBottomNavigation(this, BottomNavigationHelper.Tab.HOME)

        // 1. Find views
        val toolbar = findViewById<MaterialToolbar>(R.id.cartToolbar)
        rvCartItems = findViewById(R.id.rvCartItems)
        tvSubtotal = findViewById(R.id.tvSubtotal)
        tvPlatformFee = findViewById(R.id.tvPlatformFee)
        tvTotal = findViewById(R.id.tvTotal)
        llEmptyState = findViewById(R.id.llEmptyState)
        val btnProceedCheckout = findViewById<MaterialButton>(R.id.btnProceedCheckout)
        val btnStartShopping = findViewById<MaterialButton>(R.id.btnStartShopping)

        // 2. Toolbar back button (THIS handles the back arrow!)
        toolbar.setNavigationOnClickListener { finish() }

        // 2b. Start Shopping button (empty state)
        btnStartShopping.setOnClickListener {
            startActivity(
                Intent(this, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                }
            )
            finish()
        }

        // Handle the top back button
        //val btnBack = findViewById<ImageView>(R.id.btnBack)
        //btnBack.setOnClickListener { finish() }

        // 3. Set up the RecyclerView
        rvCartItems.layoutManager = LinearLayoutManager(this)

        // 4. Load cart items
        refreshCart()

        // 5. Proceed to checkout
        btnProceedCheckout.setOnClickListener {
            if (CartManager.getItemCount() == 0) {
                Toast.makeText(this, "Your cart is empty!", Toast.LENGTH_SHORT).show()
            } else {
                startActivity(android.content.Intent(this, CheckoutActivity::class.java))
            }
        }
    }

    private fun refreshCart() {
        val items = CartManager.cartItems

        val cvSummary = findViewById<com.google.android.material.card.MaterialCardView>(R.id.cvSummary)

        if (items.isEmpty()) {
            llEmptyState.visibility = View.VISIBLE
            rvCartItems.visibility = View.GONE
            cvSummary.visibility = View.GONE
        } else {
            llEmptyState.visibility = View.GONE
            rvCartItems.visibility = View.VISIBLE
            cvSummary.visibility = View.VISIBLE
        }

        adapter = CartAdapter(
            items,
            onDeleteClick = { cartItem ->
                CartManager.removeFromCart(cartItem)
                refreshCart()
            },
            onIncreaseClick = { cartItem ->
                if (CartManager.incrementQuantity(cartItem)) {
                    refreshCart()
                } else {
                    Toast.makeText(
                        this,
                        "Only ${cartItem.product.stockQuantity} available for this item.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },
            onDecreaseClick = { cartItem ->
                CartManager.decrementQuantity(cartItem)
                refreshCart()
            }
        )
        rvCartItems.adapter = adapter

        val subtotal = CartManager.getSubtotal()
        val platformFee = subtotal * 0.015
        val total = subtotal + platformFee

        tvSubtotal.text = "R%.2f".format(subtotal)
        tvPlatformFee.text = "R%.2f".format(platformFee)
        tvTotal.text = "R%.2f".format(total)
    }
}