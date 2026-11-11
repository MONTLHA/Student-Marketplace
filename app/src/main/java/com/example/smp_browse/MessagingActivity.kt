package com.example.smp_browse

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.OnBackPressedCallback
import androidx.core.content.ContextCompat
import androidx.core.widget.NestedScrollView
import com.bumptech.glide.Glide
import com.google.android.material.card.MaterialCardView
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MessagingActivity : AppCompatActivity() {

    private data class ConversationThread(
        val id: String,
        val participantId: String,
        val participantName: String,
        val product: Product?,
        val orderId: String? = null,
        val lastMessage: String = "",
        val lastMessageAt: Long = 0L,
        val lastSenderId: String = ""
    )

    private var currentThread: ConversationThread? = null
    private var currentProduct: Product? = null
    private var activeMessageListener: com.google.firebase.firestore.ListenerRegistration? = null
    private val inboxThreads = linkedMapOf<String, ConversationThread>()
    private var pendingInboxReads = 0

    private lateinit var inboxScreen: View
    private lateinit var chatScreen: View
    private lateinit var tvInboxEmptyState: TextView
    private lateinit var llConversationList: LinearLayout
    private lateinit var tvChatUserName: TextView
    private lateinit var tvChatUserRole: TextView
    private lateinit var ivBannerProductImage: ImageView
    private lateinit var tvBannerProductTitle: TextView
    private lateinit var tvBannerProductPrice: TextView
    private lateinit var btnViewProduct: TextView
    private lateinit var scrollViewMessages: NestedScrollView
    private lateinit var llMessagesContainer: LinearLayout
    private lateinit var etMessage: EditText
    private lateinit var btnSend: FrameLayout

    private val db by lazy { FirebaseFirestore.getInstance() }
    private val currentUserId: String?
        get() = FirebaseAuth.getInstance().currentUser?.uid

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!AccountRoleManager.requireAccount(this)) return
        setContentView(R.layout.activity_messaging)
        bindViews()
        BottomNavigationHelper.setupBottomNavigation(this, BottomNavigationHelper.Tab.MESSAGE)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (chatScreen.visibility == View.VISIBLE) {
                    showInbox()
                } else {
                    finish()
                }
            }
        })

        findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            showInbox()
        }
        btnSend.setOnClickListener { sendMessage() }
        btnViewProduct.setOnClickListener { openCurrentProductOrOrder() }

        val userId = currentUserId
        if (userId.isNullOrBlank()) {
            showInboxMessage("Sign in to view and send messages.")
            Toast.makeText(this, "Please sign in to use messages.", Toast.LENGTH_LONG).show()
            return
        }

        val orderId = intent.getStringExtra("ORDER_ID")
            ?: intent.getStringExtra("EXTRA_ORDER_ID")
        val product = getProductFromIntent()
        when {
            !orderId.isNullOrBlank() -> loadOrderConversation(orderId)
            product != null -> startProductConversation(product)
            else -> loadInbox()
        }
    }

    override fun onDestroy() {
        activeMessageListener?.remove()
        super.onDestroy()
    }

    private fun bindViews() {
        inboxScreen = findViewById(R.id.inboxScreen)
        chatScreen = findViewById(R.id.chatScreen)
        tvInboxEmptyState = findViewById(R.id.tvInboxEmptyState)
        llConversationList = findViewById(R.id.llConversationList)
        tvChatUserName = findViewById(R.id.tvChatUserName)
        tvChatUserRole = findViewById(R.id.tvChatUserRole)
        ivBannerProductImage = findViewById(R.id.ivBannerProductImage)
        tvBannerProductTitle = findViewById(R.id.tvBannerProductTitle)
        tvBannerProductPrice = findViewById(R.id.tvBannerProductPrice)
        btnViewProduct = findViewById(R.id.btnViewProduct)
        scrollViewMessages = findViewById(R.id.scrollViewMessages)
        llMessagesContainer = findViewById(R.id.llMessagesContainer)
        etMessage = findViewById(R.id.etMessage)
        btnSend = findViewById(R.id.btnSend)
    }

    private fun getProductFromIntent(): Product? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getSerializableExtra("EXTRA_PRODUCT", Product::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getSerializableExtra("EXTRA_PRODUCT") as? Product
        }
    }

    private fun loadInbox() {
        activeMessageListener?.remove()
        activeMessageListener = null
        currentThread = null
        currentProduct = null
        inboxThreads.clear()
        llConversationList.removeAllViews()
        showInboxMessage("Loading conversations...")
        chatScreen.visibility = View.GONE
        inboxScreen.visibility = View.VISIBLE
        pendingInboxReads = 2

        val userId = currentUserId ?: return
        db.collection("orders").get()
            .addOnSuccessListener { snapshot ->
                val orderThreads = snapshot.documents.mapNotNull { document ->
                    createOrderThread(document, userId)
                }
                pendingInboxReads += orderThreads.size
                orderThreads.forEach { thread ->
                    loadLatestOrderMessage(thread)
                }
                completeInboxRead()
            }
            /*.addOnFailureListener { error ->
                Toast.makeText(this, "Couldn't load order conversations: ${error.message}", Toast.LENGTH_LONG).show()
                completeInboxRead()
            }*/

        db.collection("conversations")
            .whereArrayContains("participantIds", userId)
            .get()
            .addOnSuccessListener { snapshot ->
                snapshot.documents.forEach { document ->
                    createDirectThread(document, userId)?.let { thread ->
                        inboxThreads[thread.id] = thread
                    }
                }
                completeInboxRead()
                renderInbox()
            }
            .addOnFailureListener { error ->
                Toast.makeText(this, "Couldn't load direct conversations: ${error.message}", Toast.LENGTH_LONG).show()
                completeInboxRead()
            }
    }

    private fun createOrderThread(
        document: DocumentSnapshot,
        userId: String
    ): ConversationThread? {
        val order = document.toObject(Order::class.java) ?: return null
        val product = order.items.firstOrNull()?.product ?: return null

        return when {
            order.buyerId == userId -> {
                val sellerId = product.sellerId
                if (sellerId.isBlank() || sellerId == userId) return null
                ConversationThread(
                    id = "order:${document.id}",
                    participantId = sellerId,
                    participantName = product.sellerName.ifBlank { "Seller" },
                    product = product,
                    orderId = document.id
                )
            }
            order.items.any { it.product.sellerId == userId } -> {
                if (order.buyerId.isBlank() || order.buyerId == userId) return null
                ConversationThread(
                    id = "order:${document.id}",
                    participantId = order.buyerId,
                    participantName = order.delivery?.fullName?.ifBlank { null }
                        ?: "Buyer",
                    product = order.items.firstOrNull { it.product.sellerId == userId }?.product
                        ?: product,
                    orderId = document.id
                )
            }
            else -> null
        }
    }

    private fun loadLatestOrderMessage(thread: ConversationThread) {
        val orderId = thread.orderId ?: return
        db.collection("orders").document(orderId)
            .collection("messages")
            .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .limit(1)
            .get()
            .addOnSuccessListener { snapshot ->
                val latest = snapshot.documents.firstOrNull()
                if (latest != null) {
                    val message = latest.toObject(ChatMessage::class.java)
                    if (message != null) {
                        inboxThreads[thread.id] = thread.copy(
                            lastMessage = message.text,
                            lastMessageAt = message.getTimestampMillis(),
                            lastSenderId = message.senderId
                        )
                    }
                }
                completeInboxRead()
                renderInbox()
            }
            .addOnFailureListener { error ->
                android.util.Log.e("MessagingActivity", "Failed to load latest order message", error)
                completeInboxRead()
            }
    }

    private fun createDirectThread(
        document: DocumentSnapshot,
        userId: String
    ): ConversationThread? {
        val participantIds = document.get("participantIds") as? List<*> ?: return null
        val otherId = participantIds.filterIsInstance<String>().firstOrNull {
            it != userId
        } ?: return null
        val names = document.get("participantNames") as? Map<*, *>
        val participantName = names?.get(otherId) as? String
            ?: document.getString("participantName")
            ?: "Student"
        val product = productFromConversation(document)

        return ConversationThread(
            id = document.id,
            participantId = otherId,
            participantName = participantName,
            product = product,
            lastMessage = document.getString("lastMessage").orEmpty(),
            lastMessageAt = timestampToMillis(document.get("lastMessageAt")),
            lastSenderId = document.getString("lastSenderId").orEmpty()
        )
    }

    private fun productFromConversation(document: DocumentSnapshot): Product? {
        val productId = document.getString("productId").orEmpty()
        val title = document.getString("productTitle").orEmpty()
        if (productId.isBlank() && title.isBlank()) return null
        return Product(
            id = productId,
            title = title,
            price = document.getDouble("productPrice") ?: 0.0,
            imageUrls = (document.get("productImageUrls") as? List<*>)?.filterIsInstance<String>()
                ?: emptyList(),
            sellerId = document.getString("productSellerId").orEmpty(),
            sellerName = document.getString("productSellerName").orEmpty()
        )
    }

    private fun completeInboxRead() {
        pendingInboxReads = (pendingInboxReads - 1).coerceAtLeast(0)
        if (pendingInboxReads == 0) renderInbox()
    }

    private fun renderInbox() {
        if (inboxScreen.visibility != View.VISIBLE) return
        llConversationList.removeAllViews()
        val threads = inboxThreads.values.sortedByDescending { it.lastMessageAt }
        if (threads.isEmpty()) {
            showInboxMessage("No conversations yet. Open a product and message its seller to start chatting.")
            return
        }

        tvInboxEmptyState.visibility = View.GONE
        threads.forEach { thread ->
            llConversationList.addView(createConversationRow(thread))
        }
    }

    private fun createConversationRow(thread: ConversationThread): View {
        val card = MaterialCardView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(10)
            }
            radius = dp(14).toFloat()
            cardElevation = dp(1).toFloat()
            setCardBackgroundColor(Color.WHITE)
            isClickable = true
            isFocusable = true
            setOnClickListener { openConversation(thread) }
        }

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(14))
        }

        val avatar = TextView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(48), dp(48))
            gravity = Gravity.CENTER
            text = thread.participantName.firstOrNull()?.uppercaseChar()?.toString() ?: "S"
            setTextColor(Color.WHITE)
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            background = ContextCompat.getDrawable(this@MessagingActivity, R.drawable.circle_bg)
            backgroundTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#2563EB"))
        }

        val details = LinearLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                .apply { marginStart = dp(12) }
            orientation = LinearLayout.VERTICAL
        }
        val nameRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val name = TextView(this).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            text = thread.participantName
            setTextColor(Color.parseColor("#0F172A"))
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        }
        nameRow.addView(name)
        if (thread.lastMessageAt > 0L) {
            nameRow.addView(TextView(this).apply {
                text = SimpleDateFormat("MMM d", Locale.getDefault())
                    .format(Date(thread.lastMessageAt))
                setTextColor(Color.parseColor("#94A3B8"))
                textSize = 11f
            })
        }

        val productTitle = TextView(this).apply {
            text = thread.product?.title?.ifBlank { null } ?: "Marketplace conversation"
            setTextColor(Color.parseColor("#475569"))
            textSize = 12f
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        }
        val preview = TextView(this).apply {
            val message = thread.lastMessage.ifBlank { "No messages yet. Tap to open conversation." }
            text = if (thread.lastSenderId == currentUserId && thread.lastMessage.isNotBlank()) {
                "You: $message"
            } else {
                message
            }
            setTextColor(Color.parseColor("#64748B"))
            textSize = 13f
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        }
        details.addView(nameRow)
        details.addView(productTitle)
        details.addView(preview)
        row.addView(avatar)
        row.addView(details)
        card.addView(row)
        return card
    }

    private fun showInboxMessage(message: String) {
        tvInboxEmptyState.text = message
        tvInboxEmptyState.visibility = View.VISIBLE
        llConversationList.removeAllViews()
    }

    private fun showInbox() {
        activeMessageListener?.remove()
        activeMessageListener = null
        chatScreen.visibility = View.GONE
        inboxScreen.visibility = View.VISIBLE
        currentThread = null
        currentProduct = null
        loadInbox()
    }

    private fun openConversation(thread: ConversationThread) {
        currentThread = thread
        currentProduct = thread.product
        activeMessageListener?.remove()
        activeMessageListener = null

        inboxScreen.visibility = View.GONE
        chatScreen.visibility = View.VISIBLE
        tvChatUserName.text = thread.participantName
        tvChatUserRole.text = if (thread.orderId == null) {
            "Marketplace conversation"
        } else {
            "Buyer or seller"
        }
        populateProductBanner(thread.product)
        listenToMessages(thread)
    }

    private fun loadOrderConversation(orderId: String) {
        db.collection("orders").document(orderId)
            .get()
            .addOnSuccessListener { document ->
                val userId = currentUserId
                val thread = if (document.exists() && userId != null) {
                    createOrderThread(document, userId)
                } else {
                    null
                }
                if (thread == null) {
                    Toast.makeText(this, "This order has no conversation for your account.", Toast.LENGTH_LONG).show()
                    showInbox()
                } else {
                    openConversation(thread)
                }
            }
            .addOnFailureListener { error ->
                Toast.makeText(this, "Couldn't open conversation: ${error.message}", Toast.LENGTH_LONG).show()
                showInbox()
            }
    }

    private fun startProductConversation(product: Product) {
        val userId = currentUserId
        val sellerId = product.sellerId
        if (userId.isNullOrBlank()) {
            showInboxMessage("Sign in to message buyers and sellers.")
            return
        }
        if (sellerId.isBlank()) {
            Toast.makeText(this, "This listing has no seller account to message.", Toast.LENGTH_LONG).show()
            showInbox()
            return
        }
        if (sellerId == userId) {
            Toast.makeText(this, "You can't message yourself about your own listing.", Toast.LENGTH_LONG).show()
            showInbox()
            return
        }

        val participantIds = listOf(userId, sellerId).sorted()
        val conversationId = participantIds.joinToString("_")
        val currentUser = FirebaseAuth.getInstance().currentUser
        val currentUserName = currentUser?.displayName
            ?: currentUser?.email?.substringBefore("@")
            ?: "Student"
        val names = mapOf(
            userId to currentUserName,
            sellerId to product.sellerName.ifBlank { "Seller" }
        )
        val conversationData = hashMapOf<String, Any>(
            "participantIds" to participantIds,
            "participantNames" to names,
            "productId" to product.id,
            "productTitle" to product.title,
            "productPrice" to product.price,
            "productImageUrls" to product.imageUrls,
            "productSellerId" to product.sellerId,
            "productSellerName" to product.sellerName
        )

        db.collection("conversations").document(conversationId)
            .set(conversationData, SetOptions.merge())
            .addOnSuccessListener {
                val thread = ConversationThread(
                    id = conversationId,
                    participantId = sellerId,
                    participantName = names[sellerId] ?: "Seller",
                    product = product
                )
                openConversation(thread)
            }
            .addOnFailureListener { error ->
                Toast.makeText(this, "Couldn't start conversation: ${error.message}", Toast.LENGTH_LONG).show()
                showInbox()
            }
    }

    private fun populateProductBanner(product: Product?) {
        currentProduct = product
        if (product == null) {
            tvBannerProductTitle.text = "Marketplace conversation"
            tvBannerProductPrice.text = ""
            ivBannerProductImage.setImageResource(R.drawable.img_macbook)
            return
        }

        tvBannerProductTitle.text = product.title.ifBlank { "Marketplace Item" }
        tvBannerProductPrice.text = "R%.2f".format(product.price)
        val imageUrl = product.imageUrls.firstOrNull()
        if (!imageUrl.isNullOrBlank()) {
            Glide.with(this)
                .load(imageUrl)
                .placeholder(R.drawable.img_macbook)
                .into(ivBannerProductImage)
        } else {
            ivBannerProductImage.setImageResource(sampleProductImage(product.title))
        }
    }

    private fun sampleProductImage(title: String): Int = when {
        title.contains("Algebra", ignoreCase = true) -> R.drawable.img_linear_algebra
        title.contains("Calculator", ignoreCase = true) -> R.drawable.img_calculator
        title.contains("Biology", ignoreCase = true) -> R.drawable.img_biology_bundle
        else -> R.drawable.img_macbook
    }

    private fun openCurrentProductOrOrder() {
        val thread = currentThread ?: return
        if (AccountRoleManager.cachedRole(this) == AccountRoleManager.SELLER) {
            Toast.makeText(this, "Product and order pages are only available to buyers.", Toast.LENGTH_SHORT).show()
            return
        }
        val orderId = thread.orderId
        if (!orderId.isNullOrBlank()) {
            startActivity(Intent(this, OrderDetailsCancellationActivity::class.java).apply {
                putExtra("ORDER_ID", orderId)
            })
        } else {
            currentProduct?.let { product ->
                startActivity(Intent(this, ProductDetailsActivity::class.java).apply {
                    putExtra("EXTRA_PRODUCT", product)
                })
            }
        }
    }

    private fun listenToMessages(thread: ConversationThread) {
        val messages = if (thread.orderId != null) {
            db.collection("orders").document(thread.orderId).collection("messages")
        } else {
            db.collection("conversations").document(thread.id).collection("messages")
        }
        activeMessageListener = messages.addSnapshotListener { snapshot, error ->
            if (error != null) {
                showMessageState("Couldn't load messages. Check your connection and try again.")
                Toast.makeText(this, "Couldn't load messages: ${error.message}", Toast.LENGTH_LONG).show()
                return@addSnapshotListener
            }
            val chatMessages = snapshot?.documents.orEmpty().mapNotNull { document ->
                document.toObject(ChatMessage::class.java)?.copy(messageId = document.id)
            }.sortedBy { it.getTimestampMillis() }

            if (chatMessages.isEmpty()) {
                showMessageState("No messages yet.\nSend a message to start the conversation.")
            } else {
                renderMessagesList(chatMessages)
            }
        }
    }

    private fun sendMessage() {
        val text = etMessage.text.toString().trim()
        if (text.isEmpty()) return
        val thread = currentThread
        val senderId = currentUserId
        if (thread == null || senderId.isNullOrBlank()) {
            Toast.makeText(this, "Select a conversation before sending a message.", Toast.LENGTH_SHORT).show()
            return
        }

        val messageData = hashMapOf<String, Any>(
            "senderId" to senderId,
            "recipientId" to thread.participantId,
            "text" to text,
            "timestamp" to Timestamp.now()
        )
        val messages = if (thread.orderId != null) {
            db.collection("orders").document(thread.orderId).collection("messages")
        } else {
            db.collection("conversations").document(thread.id).collection("messages")
        }

        btnSend.isEnabled = false
        messages.add(messageData)
            .addOnSuccessListener {
                etMessage.text.clear()
                if (thread.orderId == null) {
                    db.collection("conversations").document(thread.id)
                        .set(
                            mapOf(
                                "lastMessage" to text,
                                "lastMessageAt" to Timestamp.now(),
                                "lastSenderId" to senderId
                            ),
                            SetOptions.merge()
                        )
                        .addOnFailureListener { error ->
                            Toast.makeText(this, "Message sent, but conversation preview couldn't be updated: ${error.message}", Toast.LENGTH_LONG).show()
                        }
                }
                btnSend.isEnabled = true
            }
            .addOnFailureListener { error ->
                btnSend.isEnabled = true
                Toast.makeText(this, "Failed to send message: ${error.message}", Toast.LENGTH_LONG).show()
            }
    }

    private fun showMessageState(message: String) {
        llMessagesContainer.removeAllViews()
        val state = TextView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(64)
                bottomMargin = dp(64)
            }
            gravity = Gravity.CENTER
            text = message
            setTextColor(Color.parseColor("#64748B"))
            textSize = 14f
        }
        llMessagesContainer.addView(state)
    }

    private fun renderMessagesList(messages: List<ChatMessage>) {
        llMessagesContainer.removeAllViews()
        val dateFormat = SimpleDateFormat("MMMM d, yyyy", Locale.getDefault())
        var previousDate: String? = null
        val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())

        messages.forEach { message ->
            val timestamp = message.getTimestampMillis()
            val dateLabel = dateFormat.format(Date(timestamp))
            if (dateLabel != previousDate) {
                val badge = TextView(this).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply {
                        gravity = Gravity.CENTER_HORIZONTAL
                        topMargin = dp(20)
                        bottomMargin = dp(20)
                    }
                    background = ContextCompat.getDrawable(this@MessagingActivity, R.drawable.bg_chat_date)
                    setPadding(dp(12), dp(4), dp(12), dp(4))
                    text = if (dateLabel == dateFormat.format(Date())) "Today" else dateLabel
                    setTextColor(Color.parseColor("#64748B"))
                    textSize = 11f
                    typeface = Typeface.DEFAULT_BOLD
                }
                llMessagesContainer.addView(badge)
                previousDate = dateLabel
            }

            val time = timeFormat.format(Date(timestamp))
            if (message.senderId == currentUserId) {
                appendOutgoingBubble(message.text, time)
            } else {
                appendIncomingBubble(message.text, time)
            }
        }
        scrollViewMessages.post { scrollViewMessages.fullScroll(View.FOCUS_DOWN) }
    }

    private fun appendIncomingBubble(text: String, time: String) {
        val row = LinearLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(16) }
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.BOTTOM
        }
        val avatar = com.google.android.material.imageview.ShapeableImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(36), dp(36))
            setImageResource(R.drawable.img_avatar_david)
            scaleType = ImageView.ScaleType.CENTER_CROP
            shapeAppearanceModel = com.google.android.material.shape.ShapeAppearanceModel.builder()
                .setAllCornerSizes(dp(18).toFloat())
                .build()
        }
        val content = LinearLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            ).apply { marginStart = dp(10) }
            orientation = LinearLayout.VERTICAL
        }
        content.addView(createBubble(text, false))
        content.addView(createTimeLabel(time))
        row.addView(avatar)
        row.addView(content)
        llMessagesContainer.addView(row)
    }

    private fun appendOutgoingBubble(text: String, time: String) {
        val row = LinearLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(16) }
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.END
        }
        row.addView(createBubble(text, true))
        row.addView(createTimeLabel(time))
        llMessagesContainer.addView(row)
    }

    private fun createBubble(text: String, outgoing: Boolean): TextView {
        return TextView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            maxWidth = resources.displayMetrics.widthPixels * 3 / 4
            background = ContextCompat.getDrawable(
                this@MessagingActivity,
                if (outgoing) R.drawable.bg_bubble_outgoing else R.drawable.bg_bubble_incoming
            )
            setPadding(dp(16), dp(12), dp(16), dp(12))
            this.text = text
            setTextColor(if (outgoing) Color.WHITE else Color.parseColor("#0F172A"))
            textSize = 14f
        }
    }

    private fun createTimeLabel(time: String): TextView {
        return TextView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(4) }
            text = time
            setTextColor(Color.parseColor("#94A3B8"))
            textSize = 11f
        }
    }

    private fun timestampToMillis(value: Any?): Long = when (value) {
        is Timestamp -> value.toDate().time
        is Date -> value.time
        is Number -> value.toLong()
        else -> 0L
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
