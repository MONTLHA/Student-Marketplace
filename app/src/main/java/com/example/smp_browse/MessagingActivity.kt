package com.example.smp_browse

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.widget.NestedScrollView
import com.bumptech.glide.Glide
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MessagingActivity : AppCompatActivity() {

    private var currentOrderId: String? = null
    private var currentOrder: Order? = null

    private lateinit var tvChatUserName: TextView
    private lateinit var ivBannerProductImage: ImageView
    private lateinit var tvBannerProductTitle: TextView
    private lateinit var tvBannerProductPrice: TextView
    private lateinit var btnViewProduct: TextView

    private lateinit var scrollViewMessages: NestedScrollView
    private lateinit var llMessagesContainer: LinearLayout
    private lateinit var etMessage: EditText
    private lateinit var btnSend: FrameLayout

    private val db by lazy { FirebaseFirestore.getInstance() }
    private val currentUserId by lazy { FirebaseAuth.getInstance().currentUser?.uid ?: "user_guest" }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_messaging)

        bindViews()

        BottomNavigationHelper.setupBottomNavigation(this, BottomNavigationHelper.Tab.MESSAGE)

        findViewById<ImageView>(R.id.btnBack)?.setOnClickListener {
            finish()
        }

        // Read ORDER_ID from Intent
        currentOrderId = intent.getStringExtra("ORDER_ID") ?: intent.getStringExtra("EXTRA_ORDER_ID")

        val orderId = currentOrderId
        if (!orderId.isNullOrEmpty()) {
            loadOrderAndListenToMessages(orderId)
        } else {
            // Find latest order to attach chat
            findLatestOrderForMessaging()
        }

        btnSend.setOnClickListener {
            sendMessage()
        }

        btnViewProduct.setOnClickListener {
            val orderIdToOpen = currentOrderId
            if (!orderIdToOpen.isNullOrEmpty()) {
                val intent = Intent(this, OrderDetailsCancellationActivity::class.java).apply {
                    putExtra("ORDER_ID", orderIdToOpen)
                }
                startActivity(intent)
            }
        }
    }

    private fun bindViews() {
        tvChatUserName = findViewById(R.id.tvChatUserName)
        ivBannerProductImage = findViewById(R.id.ivBannerProductImage)
        tvBannerProductTitle = findViewById(R.id.tvBannerProductTitle)
        tvBannerProductPrice = findViewById(R.id.tvBannerProductPrice)
        btnViewProduct = findViewById(R.id.btnViewProduct)

        scrollViewMessages = findViewById(R.id.scrollViewMessages)
        llMessagesContainer = findViewById(R.id.llMessagesContainer)
        etMessage = findViewById(R.id.etMessage)
        btnSend = findViewById(R.id.btnSend)
    }

    private fun findLatestOrderForMessaging() {
        db.collection("orders")
            .get()
            .addOnSuccessListener { snapshot ->
                if (snapshot != null && !snapshot.isEmpty) {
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
                        val orderId = if (latestOrder.orderId.isBlank()) latestDoc.id else latestOrder.orderId
                        currentOrderId = orderId
                        currentOrder = latestOrder
                        populateBannerAndHeader(latestOrder)
                        listenToMessages(orderId)
                    } else {
                        showEmptyStateMessage()
                    }
                } else {
                    showEmptyStateMessage()
                }
            }
            .addOnFailureListener {
                showEmptyStateMessage()
            }
    }

    private fun loadOrderAndListenToMessages(orderId: String) {
        db.collection("orders").document(orderId)
            .get()
            .addOnSuccessListener { doc ->
                if (doc != null && doc.exists()) {
                    val order = doc.toObject(Order::class.java)
                    if (order != null) {
                        currentOrder = order
                        populateBannerAndHeader(order)
                    }
                }
                listenToMessages(orderId)
            }
            .addOnFailureListener {
                listenToMessages(orderId)
            }
    }

    private fun populateBannerAndHeader(order: Order) {
        // Chat user name (Seller or Buyer)
        val name = if (order.buyerId == currentUserId) {
            order.items.firstOrNull()?.product?.sellerName?.ifEmpty { "Seller" } ?: "Seller"
        } else {
            order.delivery?.fullName?.ifEmpty { "Buyer" } ?: "Buyer"
        }
        tvChatUserName.text = name

        // Banner product info
        if (order.items.isNotEmpty()) {
            val item = order.items[0]
            tvBannerProductTitle.text = item.product.title.ifEmpty { "Marketplace Item" }
            tvBannerProductPrice.text = "R%.2f".format(item.product.price)

            if (item.product.imageUrls.isNotEmpty()) {
                Glide.with(this)
                    .load(item.product.imageUrls[0])
                    .placeholder(R.drawable.img_macbook)
                    .into(ivBannerProductImage)
            } else if (item.product.title.contains("Algebra", ignoreCase = true)) {
                ivBannerProductImage.setImageResource(R.drawable.img_linear_algebra)
            } else if (item.product.title.contains("Calculator", ignoreCase = true)) {
                ivBannerProductImage.setImageResource(R.drawable.img_calculator)
            } else if (item.product.title.contains("Biology", ignoreCase = true)) {
                ivBannerProductImage.setImageResource(R.drawable.img_biology_bundle)
            } else {
                ivBannerProductImage.setImageResource(R.drawable.img_macbook)
            }
        }
    }

    private fun listenToMessages(orderId: String) {
        db.collection("orders").document(orderId)
            .collection("messages")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    return@addSnapshotListener
                }

                if (snapshot != null && !snapshot.isEmpty) {
                    val messages = snapshot.documents.mapNotNull { doc ->
                        val text = doc.getString("text") ?: ""
                        val senderId = doc.getString("senderId") ?: ""
                        val timestamp = doc.get("timestamp")
                        ChatMessage(
                            messageId = doc.id,
                            senderId = senderId,
                            text = text,
                            timestamp = timestamp
                        )
                    }.sortedBy { it.getTimestampMillis() }

                    renderMessagesList(messages)
                } else {
                    showEmptyStateMessage()
                }
            }
    }

    private fun sendMessage() {
        val text = etMessage.text.toString().trim()
        if (text.isEmpty()) return

        val orderId = currentOrderId

        val messageData = hashMapOf(
            "senderId" to currentUserId,
            "text" to text,
            "timestamp" to Timestamp.now()
        )

        etMessage.setText("")

        if (!orderId.isNullOrEmpty()) {
            db.collection("orders").document(orderId)
                .collection("messages")
                .add(messageData)
                .addOnSuccessListener {
                    // Message successfully sent to Firestore orders/{orderId}/messages
                }
                .addOnFailureListener { e ->
                    Toast.makeText(this, "Failed to send message: ${e.message}", Toast.LENGTH_SHORT).show()
                }
        } else {
            Toast.makeText(this, "No active order to attach message.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showEmptyStateMessage() {
        llMessagesContainer.removeAllViews()

        val emptyText = TextView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = 64
                bottomMargin = 64
            }
            gravity = android.view.Gravity.CENTER
            text = "No messages yet.\nType a message below to start communicating!"
            setTextColor(Color.parseColor("#64748B"))
            textSize = 14f
        }
        llMessagesContainer.addView(emptyText)
    }

    private fun renderMessagesList(messages: List<ChatMessage>) {
        llMessagesContainer.removeAllViews()

        // Today Date Badge
        val dateBadge = TextView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = android.view.Gravity.CENTER_HORIZONTAL
                topMargin = 24
                bottomMargin = 24
            }
            background = ContextCompat.getDrawable(this@MessagingActivity, R.drawable.bg_chat_date)
            setPadding(36, 12, 36, 12)
            text = "Today"
            setTextColor(Color.parseColor("#64748B"))
            textSize = 11f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        llMessagesContainer.addView(dateBadge)

        val timeFormat = SimpleDateFormat("h:mm a", Locale.US)

        for (msg in messages) {
            val isOutgoing = (msg.senderId == currentUserId)
            val timeString = timeFormat.format(Date(msg.getTimestampMillis()))

            if (isOutgoing) {
                appendOutgoingBubble(msg.text, msg.getTimestampMillis(), timeString)
            } else {
                appendIncomingBubble(msg.text, msg.getTimestampMillis(), timeString)
            }
        }

        scrollViewMessages.post {
            scrollViewMessages.fullScroll(View.FOCUS_DOWN)
        }
    }

    private fun appendIncomingBubble(text: String, timestamp: Long, timeFormatted: String? = null) {
        val timeStr = timeFormatted ?: SimpleDateFormat("h:mm a", Locale.US).format(Date(timestamp))

        val row = LinearLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 32
            }
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.BOTTOM
        }

        val avatar = com.google.android.material.imageview.ShapeableImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(72, 72)
            setImageResource(R.drawable.img_avatar_david)
            scaleType = ImageView.ScaleType.CENTER_CROP
            shapeAppearanceModel = com.google.android.material.shape.ShapeAppearanceModel.builder()
                .setAllCornerSizes(36f)
                .build()
        }

        val contentLayout = LinearLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                marginStart = 16
            }
            orientation = LinearLayout.VERTICAL
        }

        val bubble = TextView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            maxWidth = 650
            background = ContextCompat.getDrawable(this@MessagingActivity, R.drawable.bg_bubble_incoming)
            setPadding(32, 24, 32, 24)
            setText(text)
            setTextColor(Color.parseColor("#0F172A"))
            textSize = 14f
        }

        val timeTv = TextView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = 8
            }
            setText(timeStr)
            setTextColor(Color.parseColor("#94A3B8"))
            textSize = 11f
        }

        contentLayout.addView(bubble)
        contentLayout.addView(timeTv)

        row.addView(avatar)
        row.addView(contentLayout)

        llMessagesContainer.addView(row)
    }

    private fun appendOutgoingBubble(text: String, timestamp: Long, timeFormatted: String? = null) {
        val timeStr = timeFormatted ?: SimpleDateFormat("h:mm a", Locale.US).format(Date(timestamp))

        val row = LinearLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 32
            }
            orientation = LinearLayout.VERTICAL
            gravity = android.view.Gravity.END
        }

        val bubble = TextView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            maxWidth = 650
            background = ContextCompat.getDrawable(this@MessagingActivity, R.drawable.bg_bubble_outgoing)
            setPadding(32, 24, 32, 24)
            setText(text)
            setTextColor(Color.WHITE)
            textSize = 14f
        }

        val metaRow = LinearLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = 8
            }
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
        }

        val timeTv = TextView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            setText(timeStr)
            setTextColor(Color.parseColor("#94A3B8"))
            textSize = 11f
        }

        val ticks = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(36, 36).apply {
                marginStart = 8
            }
            setImageResource(R.drawable.ic_check_double)
            setColorFilter(Color.parseColor("#2563EB"))
        }

        metaRow.addView(timeTv)
        metaRow.addView(ticks)

        row.addView(bubble)
        row.addView(metaRow)

        llMessagesContainer.addView(row)

        scrollViewMessages.post {
            scrollViewMessages.fullScroll(View.FOCUS_DOWN)
        }
    }
}