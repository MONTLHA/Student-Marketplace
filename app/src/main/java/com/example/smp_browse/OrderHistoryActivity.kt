package com.example.smp_browse

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.card.MaterialCardView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Buyer-facing order history screen.
 *
 * This activity loads Order records from Firestore, keeps them in memory for
 * status filtering, and builds the order cards shown in the history layout.
 */
class OrderHistoryActivity : AppCompatActivity() {

    // The full in-memory result is retained so changing a filter does not require another query.
    private val allOrdersList = mutableListOf<Order>()
    private var currentFilter = "all" // "all", "active", "completed", "cancelled"

    private lateinit var chipAllOrders: LinearLayout
    private lateinit var tvAllOrdersLabel: TextView
    private lateinit var tvAllOrdersCount: TextView

    private lateinit var chipActiveOrders: LinearLayout
    private lateinit var tvActiveOrdersLabel: TextView
    private lateinit var tvActiveOrdersCount: TextView

    private lateinit var chipCompletedOrders: LinearLayout
    private lateinit var tvCompletedOrdersLabel: TextView
    private lateinit var tvCompletedOrdersCount: TextView

    private lateinit var chipCancelledOrders: LinearLayout
    private lateinit var tvCancelledOrdersLabel: TextView
    private lateinit var tvCancelledOrdersCount: TextView

    private lateinit var llOrdersContainer: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!AccountRoleManager.requireBuyer(this)) return
        setContentView(R.layout.activity_order_history)

        bindViews()
        setupListeners()

        BottomNavigationHelper.setupBottomNavigation(this, BottomNavigationHelper.Tab.ACCOUNT)

        loadOrdersFromFirestore()
    }

    override fun onResume() {
        super.onResume()
        // Refresh in case the user changed an order on another screen.
        loadOrdersFromFirestore()
    }

    // Connects the layout views to the fields used for filtering and rendering.
    private fun bindViews() {
        chipAllOrders = findViewById(R.id.chipAllOrders)
        tvAllOrdersLabel = findViewById(R.id.tvAllOrdersLabel)
        tvAllOrdersCount = findViewById(R.id.tvAllOrdersCount)

        chipActiveOrders = findViewById(R.id.chipActiveOrders)
        tvActiveOrdersLabel = findViewById(R.id.tvActiveOrdersLabel)
        tvActiveOrdersCount = findViewById(R.id.tvActiveOrdersCount)

        chipCompletedOrders = findViewById(R.id.chipCompletedOrders)
        tvCompletedOrdersLabel = findViewById(R.id.tvCompletedOrdersLabel)
        tvCompletedOrdersCount = findViewById(R.id.tvCompletedOrdersCount)

        chipCancelledOrders = findViewById(R.id.chipCancelledOrders)
        tvCancelledOrdersLabel = findViewById(R.id.tvCancelledOrdersLabel)
        tvCancelledOrdersCount = findViewById(R.id.tvCancelledOrdersCount)

        llOrdersContainer = findViewById(R.id.llOrdersContainer)
    }

    // Each filter chip updates the selected filter; the back control closes this screen.
    private fun setupListeners() {
        findViewById<ImageView>(R.id.btnBack)?.setOnClickListener {
            finish()
        }

        chipAllOrders.setOnClickListener {
            selectFilter("all")
        }

        chipActiveOrders.setOnClickListener {
            selectFilter("active")
        }

        chipCompletedOrders.setOnClickListener {
            selectFilter("completed")
        }

        chipCancelledOrders.setOnClickListener {
            selectFilter("cancelled")
        }
    }

    /**
     * Reads orders from Firestore and converts each document into the app's Order model.
     * Signed-in buyers are filtered by buyerId; the fallback records below are demo data
     * used when the query returns no orders or fails.
     */
    private fun loadOrdersFromFirestore() {
        try {
            val db = FirebaseFirestore.getInstance()
            val currentUserId = FirebaseAuth.getInstance().currentUser?.uid

            val query = if (!currentUserId.isNullOrEmpty()) {
                db.collection("orders").whereEqualTo("buyerId", currentUserId)
            } else {
                db.collection("orders")
            }

            query.get()
                .addOnSuccessListener { querySnapshot ->
                    allOrdersList.clear()
                    for (doc in querySnapshot.documents) {
                        try {
                            val order = doc.toObject(Order::class.java)
                            if (order != null) {
                                val finalOrder = if (order.orderId.isBlank()) order.copy(orderId = doc.id) else order
                                allOrdersList.add(finalOrder)
                            }
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }

                    if (allOrdersList.isEmpty()) {
                        populateFallbackMockOrders()
                    }

                    updateCountsAndRender()
                }
                .addOnFailureListener {
                    allOrdersList.clear()
                    populateFallbackMockOrders()
                    updateCountsAndRender()
                }
        } catch (e: Exception) {
            e.printStackTrace()
            allOrdersList.clear()
            populateFallbackMockOrders()
            updateCountsAndRender()
        }
    }

    // Supplies sample orders for an empty or unavailable Firestore result.
    private fun populateFallbackMockOrders() {
        allOrdersList.add(
            Order(
                orderId = "AE-2023-0891",
                items = listOf(
                    CartItem(
                        Product(
                            id = "p1",
                            title = "Advanced Linear Algebra, 4th Edition",
                            price = 85.00,
                            condition = "Like New",
                            sellerName = "Jane D. (Verified Student)"
                        ),
                        quantity = 1
                    )
                ),
                subtotal = 85.00,
                total = 85.00,
                status = "delivered",
                timestamp = System.currentTimeMillis() - 1200000000L
            )
        )

        allOrdersList.add(
            Order(
                orderId = "AE-2023-0942",
                items = listOf(
                    CartItem(
                        Product(
                            id = "p2",
                            title = "TI-84 Plus CE Graphing Calculator",
                            price = 42.50,
                            condition = "Good",
                            sellerName = "Mark S. (Verified Student)"
                        ),
                        quantity = 1
                    )
                ),
                subtotal = 42.50,
                total = 42.50,
                status = "shipped",
                timestamp = System.currentTimeMillis() - 600000000L
            )
        )

        allOrdersList.add(
            Order(
                orderId = "AE-2023-0988",
                items = listOf(
                    CartItem(
                        Product(
                            id = "p3",
                            title = "Biology 101 Bundle (Textbook + Lab Manual)",
                            price = 120.00,
                            condition = "New",
                            sellerName = "Campus Bookstore"
                        ),
                        quantity = 1
                    )
                ),
                subtotal = 120.00,
                total = 120.00,
                status = "pending",
                timestamp = System.currentTimeMillis() - 100000000L
            )
        )
    }

    // Updates the counts shown on the filter chips, then redraws the currently selected view.
    private fun updateCountsAndRender() {
        val totalCount = allOrdersList.size
        val activeCount = allOrdersList.count { it.status == "pending" || it.status == "shipped" }
        val completedCount = allOrdersList.count { it.status == "delivered" || it.status == "completed" }
        val cancelledCount = allOrdersList.count { it.status == "cancelled" }

        tvAllOrdersCount.text = totalCount.toString()
        tvActiveOrdersCount.text = activeCount.toString()
        tvCompletedOrdersCount.text = completedCount.toString()
        tvCancelledOrdersCount.text = cancelledCount.toString()

        renderOrders(currentFilter)
    }

    // Keeps the selected chip styling and the list contents in sync with the chosen status.
    private fun selectFilter(filter: String) {
        currentFilter = filter

        setChipInactive(chipAllOrders, tvAllOrdersLabel, tvAllOrdersCount)
        setChipInactive(chipActiveOrders, tvActiveOrdersLabel, tvActiveOrdersCount)
        setChipInactive(chipCompletedOrders, tvCompletedOrdersLabel, tvCompletedOrdersCount)
        setChipInactive(chipCancelledOrders, tvCancelledOrdersLabel, tvCancelledOrdersCount)

        when (filter) {
            "all" -> setChipActive(chipAllOrders, tvAllOrdersLabel, tvAllOrdersCount)
            "active" -> setChipActive(chipActiveOrders, tvActiveOrdersLabel, tvActiveOrdersCount)
            "completed" -> setChipActive(chipCompletedOrders, tvCompletedOrdersLabel, tvCompletedOrdersCount)
            "cancelled" -> setChipActive(chipCancelledOrders, tvCancelledOrdersLabel, tvCancelledOrdersCount)
        }

        renderOrders(filter)
    }

    // Applies the visual style for a selected filter chip and its count badge.
    private fun setChipActive(chip: LinearLayout, label: TextView, count: TextView) {
        chip.background = ContextCompat.getDrawable(this, R.drawable.bg_chip_active)
        label.setTextColor(Color.WHITE)
        count.background = ContextCompat.getDrawable(this, R.drawable.bg_count_badge_active)
        count.setTextColor(Color.WHITE)
    }

    // Applies the neutral visual style used by filters that are not selected.
    private fun setChipInactive(chip: LinearLayout, label: TextView, count: TextView) {
        chip.background = ContextCompat.getDrawable(this, R.drawable.bg_chip_inactive)
        label.setTextColor(Color.parseColor("#334155"))
        count.background = ContextCompat.getDrawable(this, R.drawable.bg_count_badge_inactive)
        count.setTextColor(Color.parseColor("#64748B"))
    }

    /**
     * Rebuilds the visible order cards from the in-memory list. Each card shows the
     * order summary and a preview of its first item; tapping View Details passes the
     * Firestore order ID to the order-details screen.
     */
    private fun renderOrders(filter: String) {
        llOrdersContainer.removeAllViews()

        val filteredList = when (filter) {
            "active" -> allOrdersList.filter { it.status == "pending" || it.status == "shipped" }
            "completed" -> allOrdersList.filter { it.status == "delivered" || it.status == "completed" }
            "cancelled" -> allOrdersList.filter { it.status == "cancelled" }
            else -> allOrdersList
        }

        val inflater = LayoutInflater.from(this)
        val dateFormat = SimpleDateFormat("MMM d, yyyy", Locale.US)

        for (order in filteredList) {
            val cardView = inflater.inflate(R.layout.item_order_history, llOrdersContainer, false) as MaterialCardView

            val llStatusBadge = cardView.findViewById<LinearLayout>(R.id.llStatusBadge)
            val ivStatusIcon = cardView.findViewById<ImageView>(R.id.ivStatusIcon)
            val tvStatusText = cardView.findViewById<TextView>(R.id.tvStatusText)
            val btnViewDetails = cardView.findViewById<TextView>(R.id.btnViewDetails)

            val tvPlacedDate = cardView.findViewById<TextView>(R.id.tvPlacedDate)
            val tvOrderTotal = cardView.findViewById<TextView>(R.id.tvOrderTotal)
            val tvOrderNumber = cardView.findViewById<TextView>(R.id.tvOrderNumber)

            val ivItemImage = cardView.findViewById<ImageView>(R.id.ivItemImage)
            val tvItemTitle = cardView.findViewById<TextView>(R.id.tvItemTitle)
            val tvItemSeller = cardView.findViewById<TextView>(R.id.tvItemSeller)
            val tvItemCondition = cardView.findViewById<TextView>(R.id.tvItemCondition)

            // Map the stored order status to the matching badge, icon, and label.
            when (order.status) {
                "delivered", "completed" -> {
                    llStatusBadge?.background = ContextCompat.getDrawable(this, R.drawable.bg_status_delivered)
                    ivStatusIcon?.setImageResource(R.drawable.ic_check_circle)
                    ivStatusIcon?.setColorFilter(Color.parseColor("#16A34A"))
                    tvStatusText?.text = "Delivered"
                    tvStatusText?.setTextColor(Color.parseColor("#16A34A"))
                }
                "shipped" -> {
                    llStatusBadge?.background = ContextCompat.getDrawable(this, R.drawable.bg_status_shipped)
                    ivStatusIcon?.setImageResource(R.drawable.ic_truck)
                    ivStatusIcon?.setColorFilter(Color.parseColor("#2563EB"))
                    tvStatusText?.text = "Shipped"
                    tvStatusText?.setTextColor(Color.parseColor("#2563EB"))
                }
                "cancelled" -> {
                    llStatusBadge?.background = ContextCompat.getDrawable(this, R.drawable.bg_rounded_tag)
                    ivStatusIcon?.setImageResource(R.drawable.ic_clock)
                    ivStatusIcon?.setColorFilter(Color.parseColor("#EF4444"))
                    tvStatusText?.text = "Cancelled"
                    tvStatusText?.setTextColor(Color.parseColor("#EF4444"))
                }
                else -> {
                    llStatusBadge?.background = ContextCompat.getDrawable(this, R.drawable.bg_status_pending)
                    ivStatusIcon?.setImageResource(R.drawable.ic_clock)
                    ivStatusIcon?.setColorFilter(Color.parseColor("#D97706"))
                    tvStatusText?.text = "Pending"
                    tvStatusText?.setTextColor(Color.parseColor("#D97706"))
                }
            }

            tvPlacedDate?.text = dateFormat.format(Date(order.timestamp))
            tvOrderTotal?.text = "R%.2f".format(order.total)

            // Format the identifier for display; short IDs use a demo-style placeholder.
            val orderNum = if (order.orderId.length >= 6) {
                if (order.orderId.startsWith("AE-")) order.orderId else "AE-2023-${order.orderId.takeLast(4).uppercase(Locale.US)}"
            } else {
                "AE-2023-0891"
            }
            tvOrderNumber?.text = orderNum

            // The history card previews the first product, while details can show the full order.
            if (!order.items.isNullOrEmpty()) {
                val item = order.items[0]
                val title = item.product.title.ifEmpty { "Product Order" }
                tvItemTitle?.text = title
                tvItemSeller?.text = "Seller: ${item.product.sellerName.ifEmpty { "Verified Student" }}"
                tvItemCondition?.text = "Condition: ${item.product.condition.ifEmpty { "Good" }}"

                // Select a bundled illustrative image based on the title; this does not use product.imageUrls.
                if (title.contains("Algebra", ignoreCase = true) || title.contains("Linear", ignoreCase = true)) {
                    ivItemImage?.setImageResource(R.drawable.img_linear_algebra)
                } else if (title.contains("Calculator", ignoreCase = true) || title.contains("TI-84", ignoreCase = true)) {
                    ivItemImage?.setImageResource(R.drawable.img_calculator)
                } else if (title.contains("Biology", ignoreCase = true) || title.contains("Bundle", ignoreCase = true)) {
                    ivItemImage?.setImageResource(R.drawable.img_biology_bundle)
                } else {
                    ivItemImage?.setImageResource(R.drawable.img_textbook)
                }
            }

            btnViewDetails?.setOnClickListener {
                val intent = Intent(this, OrderDetailsCancellationActivity::class.java).apply {
                    putExtra("ORDER_ID", order.orderId)
                }
                startActivity(intent)
            }

            llOrdersContainer.addView(cardView)
        }
    }
}