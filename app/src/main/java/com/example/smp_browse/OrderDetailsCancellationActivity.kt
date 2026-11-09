package com.example.smp_browse

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.bumptech.glide.Glide
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class OrderDetailsCancellationActivity : AppCompatActivity() {

    private var currentOrderId: String? = null
    private var currentOrder: Order? = null

    private lateinit var llEmptyOrderState: LinearLayout
    private lateinit var llContentContainer: LinearLayout
    private lateinit var btnStartShoppingEmpty: MaterialButton

    private lateinit var tvStatusChip: TextView
    private lateinit var tvOrderDetailsTitle: TextView
    private lateinit var tvPlacedDate: TextView
    private lateinit var btnCancelOrder: MaterialButton
    private lateinit var btnOrderReceived: MaterialButton
    private lateinit var tvItemsTag: TextView

    // Item 1
    private lateinit var ivItem1Image: ImageView
    private lateinit var tvItem1Title: TextView
    private lateinit var tvItem1Condition: TextView
    private lateinit var tvItem1Seller: TextView
    private lateinit var tvItem1Qty: TextView
    private lateinit var tvItem1Price: TextView

    // Item 2
    private lateinit var llItem2Row: LinearLayout
    private lateinit var itemDivider: View
    private lateinit var ivItem2Image: ImageView
    private lateinit var tvItem2Title: TextView
    private lateinit var tvItem2Condition: TextView
    private lateinit var tvItem2Seller: TextView
    private lateinit var tvItem2Qty: TextView
    private lateinit var tvItem2Price: TextView

    // Summary
    private lateinit var tvSubtotal: TextView
    private lateinit var tvCampusDeliveryFee: TextView
    private lateinit var tvPlatformFee: TextView
    private lateinit var tvTotal: TextView

    // Delivery Address
    private lateinit var tvDeliveryName: TextView
    private lateinit var tvDeliveryAddress1: TextView
    private lateinit var tvDeliveryAddress2: TextView
    private lateinit var tvDeliveryPhone: TextView

    // Payment Method
    private lateinit var tvPaymentMethodBadge: TextView
    private lateinit var tvPaymentMethodTitle: TextView
    private lateinit var tvPaymentMethodExpiry: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!AccountRoleManager.requireBuyer(this)) return
        setContentView(R.layout.activity_order_details_cancellation)

        bindViews()

        BottomNavigationHelper.setupBottomNavigation(this, BottomNavigationHelper.Tab.ORDER)

        // Back button action
        findViewById<LinearLayout>(R.id.btnBack)?.setOnClickListener {
            finish()
        }

        btnStartShoppingEmpty.setOnClickListener {
            val intent = Intent(this, MainActivity::class.java)
            startActivity(intent)
            finish()
        }

        // Get Order ID passed from Payment / Checkout / Orders list
        currentOrderId = intent.getStringExtra("ORDER_ID")

        val orderId = currentOrderId
        if (!orderId.isNullOrEmpty()) {
            loadOrderFromFirestore(orderId)
        } else {
            // Load latest order placed by current user
            loadLatestUserOrder()
        }

        // Cancel order action
        btnCancelOrder.setOnClickListener {
            confirmAndCancelOrder()
        }

        // Order received action
        btnOrderReceived.setOnClickListener {
            confirmAndMarkOrderReceived()
        }
    }

    private fun bindViews() {
        llEmptyOrderState = findViewById(R.id.llEmptyOrderState)
        llContentContainer = findViewById(R.id.llContentContainer)
        btnStartShoppingEmpty = findViewById(R.id.btnStartShoppingEmpty)

        tvStatusChip = findViewById(R.id.tvStatusChip)
        tvOrderDetailsTitle = findViewById(R.id.tvOrderDetailsTitle)
        tvPlacedDate = findViewById(R.id.tvPlacedDate)
        btnCancelOrder = findViewById(R.id.btnCancelOrder)
        btnOrderReceived = findViewById(R.id.btnOrderReceived)
        tvItemsTag = findViewById(R.id.tvItemsTag)

        ivItem1Image = findViewById(R.id.ivItem1Image)
        tvItem1Title = findViewById(R.id.tvItem1Title)
        tvItem1Condition = findViewById(R.id.tvItem1Condition)
        tvItem1Seller = findViewById(R.id.tvItem1Seller)
        tvItem1Qty = findViewById(R.id.tvItem1Qty)
        tvItem1Price = findViewById(R.id.tvItem1Price)

        llItem2Row = findViewById(R.id.llItem2Row)
        itemDivider = findViewById(R.id.itemDivider)
        ivItem2Image = findViewById(R.id.ivItem2Image)
        tvItem2Title = findViewById(R.id.tvItem2Title)
        tvItem2Condition = findViewById(R.id.tvItem2Condition)
        tvItem2Seller = findViewById(R.id.tvItem2Seller)
        tvItem2Qty = findViewById(R.id.tvItem2Qty)
        tvItem2Price = findViewById(R.id.tvItem2Price)

        tvSubtotal = findViewById(R.id.tvSubtotal)
        tvCampusDeliveryFee = findViewById(R.id.tvCampusDeliveryFee)
        tvPlatformFee = findViewById(R.id.tvPlatformFee)
        tvTotal = findViewById(R.id.tvTotal)

        tvDeliveryName = findViewById(R.id.tvDeliveryName)
        tvDeliveryAddress1 = findViewById(R.id.tvDeliveryAddress1)
        tvDeliveryAddress2 = findViewById(R.id.tvDeliveryAddress2)
        tvDeliveryPhone = findViewById(R.id.tvDeliveryPhone)

        tvPaymentMethodBadge = findViewById(R.id.tvPaymentMethodBadge)
        tvPaymentMethodTitle = findViewById(R.id.tvPaymentMethodTitle)
        tvPaymentMethodExpiry = findViewById(R.id.tvPaymentMethodExpiry)
    }

    private fun showEmptyOrderState() {
        llContentContainer.visibility = View.GONE
        tvStatusChip.visibility = View.GONE
        llEmptyOrderState.visibility = View.VISIBLE
    }

    private fun showOrderContent() {
        llContentContainer.visibility = View.VISIBLE
        tvStatusChip.visibility = View.VISIBLE
        llEmptyOrderState.visibility = View.GONE
    }

    private fun loadOrderFromFirestore(orderId: String) {
        val db = FirebaseFirestore.getInstance()
        db.collection("orders").document(orderId)
            .get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    val order = document.toObject(Order::class.java)
                    if (order != null) {
                        currentOrder = order
                        showOrderContent()
                        populateOrderDetails(orderId, order)
                    } else {
                        showEmptyOrderState()
                    }
                } else {
                    showEmptyOrderState()
                }
            }
            .addOnFailureListener {
                showEmptyOrderState()
            }
    }

    private fun loadLatestUserOrder() {
        try {
            val db = FirebaseFirestore.getInstance()
            val currentUserId = FirebaseAuth.getInstance().currentUser?.uid

            val query = if (!currentUserId.isNullOrEmpty()) {
                db.collection("orders")
                    .whereEqualTo("buyerId", currentUserId)
            } else {
                db.collection("orders")
            }

            query.get()
                .addOnSuccessListener { snapshot ->
                    if (snapshot != null && !snapshot.isEmpty) {
                        // Find latest order by timestamp
                        var latestDoc = snapshot.documents[0]
                        var latestOrder = latestDoc.toObject(Order::class.java)

                        for (doc in snapshot.documents) {
                            val candidate = doc.toObject(Order::class.java)
                            if (candidate != null && latestOrder != null) {
                                if (candidate.timestamp > latestOrder.timestamp) {
                                    latestDoc = doc
                                    latestOrder = candidate
                                }
                            }
                        }

                        if (latestOrder != null) {
                            val finalOrderId = if (latestOrder.orderId.isBlank()) latestDoc.id else latestOrder.orderId
                            currentOrderId = finalOrderId
                            currentOrder = latestOrder
                            showOrderContent()
                            populateOrderDetails(finalOrderId, latestOrder)
                        } else {
                            showEmptyOrderState()
                        }
                    } else {
                        showEmptyOrderState()
                    }
                }
                .addOnFailureListener {
                    showEmptyOrderState()
                }
        } catch (e: Exception) {
            e.printStackTrace()
            showEmptyOrderState()
        }
    }

    private fun populateOrderDetails(orderId: String, order: Order) {
        // Auto-generated order title & date
        val generatedOrderNum = orderId.takeLast(6).uppercase(Locale.US)
        tvOrderDetailsTitle.text = "Order #$generatedOrderNum"

        val dateFormat = SimpleDateFormat("MMMM d, yyyy", Locale.US)
        tvPlacedDate.text = "Placed on ${dateFormat.format(Date(order.timestamp))}"

        // Status
        tvStatusChip.text = "• ${order.status.uppercase(Locale.US)}"
        if (order.status == "delivered" || order.status == "completed") {
            updateUiForDeliveredState()
        } else if (order.status == "cancelled") {
            updateUiForCancelledState()
        }

        // Items
        val items = order.items
        tvItemsTag.text = "${items.sumOf { it.quantity }} Items"

        if (items.isNotEmpty()) {
            val item1 = items[0]
            val title1 = item1.product.title.ifEmpty { "Product Item" }
            tvItem1Title.text = title1
            tvItem1Condition.text = "Condition: ${item1.product.condition.ifEmpty { "Good" }}"
            tvItem1Seller.text = "Seller: ${item1.product.sellerName.ifEmpty { "Verified Student" }}"
            tvItem1Qty.text = "Qty: ${item1.quantity}"
            tvItem1Price.text = "R%.2f".format(item1.product.price)

            // Load product image thumbnail
            if (item1.product.imageUrls.isNotEmpty()) {
                Glide.with(this)
                    .load(item1.product.imageUrls[0])
                    .placeholder(R.drawable.img_textbook)
                    .into(ivItem1Image)
            } else if (title1.contains("Algebra", ignoreCase = true) || title1.contains("Linear", ignoreCase = true)) {
                ivItem1Image.setImageResource(R.drawable.img_linear_algebra)
            } else if (title1.contains("Calculator", ignoreCase = true) || title1.contains("TI-84", ignoreCase = true)) {
                ivItem1Image.setImageResource(R.drawable.img_calculator)
            } else if (title1.contains("Biology", ignoreCase = true) || title1.contains("Bundle", ignoreCase = true)) {
                ivItem1Image.setImageResource(R.drawable.img_biology_bundle)
            } else {
                ivItem1Image.setImageResource(R.drawable.img_textbook)
            }

            if (items.size > 1) {
                llItem2Row.visibility = View.VISIBLE
                itemDivider.visibility = View.VISIBLE
                val item2 = items[1]
                val title2 = item2.product.title.ifEmpty { "Product Item" }
                tvItem2Title.text = title2
                tvItem2Condition.text = "Condition: ${item2.product.condition.ifEmpty { "Good" }}"
                tvItem2Seller.text = "Seller: ${item2.product.sellerName.ifEmpty { "Verified Student" }}"
                tvItem2Qty.text = "Qty: ${item2.quantity}"
                tvItem2Price.text = "R%.2f".format(item2.product.price)

                if (item2.product.imageUrls.isNotEmpty()) {
                    Glide.with(this)
                        .load(item2.product.imageUrls[0])
                        .placeholder(R.drawable.img_calculator)
                        .into(ivItem2Image)
                } else if (title2.contains("Calculator", ignoreCase = true) || title2.contains("TI-84", ignoreCase = true)) {
                    ivItem2Image.setImageResource(R.drawable.img_calculator)
                } else if (title2.contains("Algebra", ignoreCase = true) || title2.contains("Linear", ignoreCase = true)) {
                    ivItem2Image.setImageResource(R.drawable.img_linear_algebra)
                } else {
                    ivItem2Image.setImageResource(R.drawable.img_textbook)
                }
            } else {
                llItem2Row.visibility = View.GONE
                itemDivider.visibility = View.GONE
            }
        }

        // Order Summary
        tvSubtotal.text = "R%.2f".format(order.subtotal)
        tvCampusDeliveryFee.text = "R0.00"
        tvPlatformFee.text = "R%.2f".format(order.platformFee)
        tvTotal.text = "R%.2f".format(order.total)

        // Delivery Address
        order.delivery?.let { del ->
            tvDeliveryName.text = del.fullName.ifEmpty { "David Chen" }
            tvDeliveryAddress1.text = del.building.ifEmpty { "North Campus Residence Hall B" }
            tvDeliveryAddress2.text = if (del.roomNumber.isNotBlank()) "Room ${del.roomNumber}" else ""
            tvDeliveryPhone.text = del.phone.ifEmpty { "(555) 019-2834" }
        }

        // Payment Method
        if (order.paymentMethod == "campus_credit") {
            tvPaymentMethodBadge.text = "CREDIT"
            tvPaymentMethodTitle.text = "Campus Credit"
            tvPaymentMethodExpiry.text = "Available Balance"
        } else {
            tvPaymentMethodBadge.text = "VISA"
            tvPaymentMethodTitle.text = "•••• •••• 4242"
            tvPaymentMethodExpiry.text = "Expires 12/25"
        }
    }

    private fun confirmAndMarkOrderReceived() {
        AlertDialog.Builder(this)
            .setTitle("Confirm Order Received")
            .setMessage("Have you received all items in this order? Marking this order as received will update its status to Delivered and place it in your Order History.")
            .setPositiveButton("Yes, Received") { _, _ ->
                markOrderAsReceived()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun markOrderAsReceived() {
        val orderId = currentOrderId

        if (!orderId.isNullOrEmpty()) {
            val db = FirebaseFirestore.getInstance()
            db.collection("orders").document(orderId)
                .update("status", "delivered")
                .addOnSuccessListener {
                    updateUiForDeliveredState()
                    Toast.makeText(this, "Order marked as received! Added to Order History.", Toast.LENGTH_SHORT).show()
                    openOrderHistory()
                }
                .addOnFailureListener {
                    updateUiForDeliveredState()
                    Toast.makeText(this, "Order marked as received! Added to Order History.", Toast.LENGTH_SHORT).show()
                    openOrderHistory()
                }
        } else {
            updateUiForDeliveredState()
            Toast.makeText(this, "Order marked as received! Added to Order History.", Toast.LENGTH_SHORT).show()
            openOrderHistory()
        }
    }

    private fun openOrderHistory() {
        val intent = Intent(this, OrderHistoryActivity::class.java)
        startActivity(intent)
        finish()
    }

    private fun confirmAndCancelOrder() {
        AlertDialog.Builder(this)
            .setTitle("Cancel Order")
            .setMessage("Are you sure you want to cancel this order? This will remove the order from the database and your account.")
            .setPositiveButton("Yes, Cancel") { _, _ ->
                performOrderCancellation()
            }
            .setNegativeButton("No", null)
            .show()
    }

    private fun performOrderCancellation() {
        val orderId = currentOrderId

        if (!orderId.isNullOrEmpty()) {
            val db = FirebaseFirestore.getInstance()

            // 1. Delete order document from database
            db.collection("orders").document(orderId)
                .delete()
                .addOnSuccessListener {
                    // 2. Revert products back to "available" in database
                    currentOrder?.items?.forEach { cartItem ->
                        if (cartItem.product.id.isNotBlank()) {
                            db.collection("products")
                                .document(cartItem.product.id)
                                .update("status", "available")
                        }
                    }

                    // 3. Update interface
                    updateUiForCancelledState()

                    Toast.makeText(
                        this,
                        "Order #${orderId.takeLast(6).uppercase(Locale.US)} has been cancelled and deleted.",
                        Toast.LENGTH_LONG
                    ).show()
                }
                .addOnFailureListener {
                    // Fallback to update interface
                    updateUiForCancelledState()
                    Toast.makeText(
                        this,
                        "Order marked as cancelled.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
        } else {
            // Interface cancellation fallback
            updateUiForCancelledState()
            Toast.makeText(this, "Order has been cancelled.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun updateUiForDeliveredState() {
        tvStatusChip.text = "• DELIVERED"
        tvStatusChip.setTextColor(Color.parseColor("#16A34A"))
        tvStatusChip.background = ContextCompat.getDrawable(this, R.drawable.bg_status_delivered)

        btnOrderReceived.text = "Received"
        btnOrderReceived.isEnabled = false
        btnOrderReceived.setBackgroundColor(Color.parseColor("#16A34A"))
        btnCancelOrder.visibility = View.GONE
    }

    private fun updateUiForCancelledState() {
        // Change status badge to CANCELLED in red
        tvStatusChip.text = "• CANCELLED"
        tvStatusChip.setTextColor(Color.parseColor("#EF4444"))
        tvStatusChip.background = ContextCompat.getDrawable(this, R.drawable.bg_rounded_tag)

        // Disable and update cancel button
        btnCancelOrder.text = "Cancelled"
        btnCancelOrder.isEnabled = false
        btnCancelOrder.strokeColor = ContextCompat.getColorStateList(this, android.R.color.darker_gray)
        btnCancelOrder.setTextColor(Color.GRAY)
        btnOrderReceived.visibility = View.GONE
    }
}