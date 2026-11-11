package com.example.smp_browse

// =========================================================================================
// IMPORTS SECTION
// Android framework imports for UI rendering, intent navigation, colors, fonts, and graphics
// =========================================================================================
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

// Image loading library for rendering remote product images from URLs
import com.bumptech.glide.Glide

// Material Design UI components for modern cards and containers
import com.google.android.material.card.MaterialCardView

// Firebase SDK imports for Cloud Firestore database queries and authentication
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions

// Java utilities for date formatting and locale localization
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * MessagingActivity
 * =================
 * This activity handles the complete messaging system for the Student Marketplace app.
 * It operates in two main modes:
 *  1. INBOX MODE (inboxScreen): Shows a list of all active conversations (order chats & direct product chats).
 *  2. CHAT MODE (chatScreen): Real-time 1-on-1 message interface between buyer and seller.
 */
class MessagingActivity : AppCompatActivity() {

    /**
     * Data Class: ConversationThread
     * ------------------------------
     * In-memory model representing a single item in the user's Inbox list.
     * Stores participant details, associated product/order info, and preview of the latest message.
     */
    private data class ConversationThread(
        val id: String,                  // Unique identifier ("order:ORDER_ID" or "CONVERSATION_ID")
        val participantId: String,       // User ID of the chat partner (buyer or seller)
        val participantName: String,     // Display name of the chat partner
        val product: Product?,           // Product referenced in this conversation
        val orderId: String? = null,     // Order ID if this chat belongs to a placed order
        val lastMessage: String = "",    // Text preview of the most recent message
        val lastMessageAt: Long = 0L,    // Epoch timestamp of the last message (used for sorting)
        val lastSenderId: String = ""    // User ID of whoever sent the last message
    )

    // =========================================================================================
    // STATE VARIABLES
    // =========================================================================================
    private var currentThread: ConversationThread? = null       // Currently open chat thread
    private var currentProduct: Product? = null                 // Product associated with the current chat
    private var activeMessageListener: com.google.firebase.firestore.ListenerRegistration? = null // Real-time listener handle
    private val inboxThreads = linkedMapOf<String, ConversationThread>() // Map holding loaded inbox threads by ID
    private var pendingInboxReads = 0                            // Counter tracking asynchronous Firestore inbox queries

    // =========================================================================================
    // UI VIEW REFERENCES (Late-initialized when layout inflates in onCreate)
    // =========================================================================================
    private lateinit var inboxScreen: View                   // Root layout container for Inbox view
    private lateinit var chatScreen: View                    // Root layout container for Chat view
    private lateinit var tvInboxEmptyState: TextView          // Text display shown when inbox is empty or loading
    private lateinit var llConversationList: LinearLayout    // Container where conversation cards are dynamically added
    private lateinit var tvChatUserName: TextView            // Header display name of current chat partner
    private lateinit var tvChatUserRole: TextView            // Header role subtitle (e.g. "Buyer or seller")
    private lateinit var ivBannerProductImage: ImageView     // Product thumbnail image in chat top banner
    private lateinit var tvBannerProductTitle: TextView     // Product title in chat top banner
    private lateinit var tvBannerProductPrice: TextView     // Product price in chat top banner
    private lateinit var btnViewProduct: TextView           // "View >" button in banner to open product/order page
    private lateinit var scrollViewMessages: NestedScrollView// Scroll view containing chat message bubbles
    private lateinit var llMessagesContainer: LinearLayout  // Container where speech bubbles are appended dynamically
    private lateinit var etMessage: EditText                 // Text input field for typing new messages
    private lateinit var btnSend: FrameLayout               // Circular send button

    // Firebase instances initialized lazily when first accessed
    private val db by lazy { FirebaseFirestore.getInstance() }
    private val currentUserId: String?
        get() = FirebaseAuth.getInstance().currentUser?.uid

    // =========================================================================================
    // LIFECYCLE METHODS
    // =========================================================================================

    /**
     * Called when the Activity is created. Sets up layouts, back handlers, buttons, and intent routes.
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 1. Ensure user is logged in before allowing access to messaging
        if (!AccountRoleManager.requireAccount(this)) return

        setContentView(R.layout.activity_messaging)

        // 2. Find and assign all XML view references
        bindViews()

        // 3. Highlight the "Message" tab in bottom navigation bar
        BottomNavigationHelper.setupBottomNavigation(this, BottomNavigationHelper.Tab.MESSAGE)

        // 4. Intercept the system Back button gesture
        // If user is inside a Chat view, pressing Back returns them to the Inbox list instead of closing the activity
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (chatScreen.visibility == View.VISIBLE) {
                    showInbox() // Return to Inbox screen
                } else {
                    finish()    // Close MessagingActivity
                }
            }
        })

        // 5. Back arrow click listener in top header
        findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            showInbox()
        }

        // 6. Send button click listener
        btnSend.setOnClickListener { sendMessage() }

        // 7. Banner "View >" button listener
        btnViewProduct.setOnClickListener { openCurrentProductOrOrder() }

        // 8. Verify authenticated user ID
        val userId = currentUserId
        if (userId.isNullOrBlank()) {
            showInboxMessage("Sign in to view and send messages.")
            Toast.makeText(this, "Please sign in to use messages.", Toast.LENGTH_LONG).show()
            return
        }

        // 9. Process Intent extras to determine initial view mode
        val orderId = intent.getStringExtra("ORDER_ID")
            ?: intent.getStringExtra("EXTRA_ORDER_ID")
        val product = getProductFromIntent()

        when {
            // Case A: Opened from Order Details -> Open order chat
            !orderId.isNullOrBlank() -> loadOrderConversation(orderId)

            // Case B: Opened from Product Details ("Message Seller") -> Start/open direct product chat
            product != null -> startProductConversation(product)

            // Case C: Opened from Bottom Navigation -> Show Inbox list
            else -> loadInbox()
        }
    }

    /**
     * Called when Activity is destroyed. Cleans up active real-time listeners to avoid memory leaks.
     */
    override fun onDestroy() {
        activeMessageListener?.remove()
        super.onDestroy()
    }

    // =========================================================================================
    // VIEW BINDING & INTENT HELPERS
    // =========================================================================================

    /**
     * Assigns view variables to their corresponding XML elements in activity_messaging.xml
     */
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

    /**
     * Safely reads the Product object passed in the Intent across different Android API versions
     */
    private fun getProductFromIntent(): Product? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getSerializableExtra("EXTRA_PRODUCT", Product::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getSerializableExtra("EXTRA_PRODUCT") as? Product
        }
    }

    // =========================================================================================
    // INBOX DATA LOADING & RENDERING
    // =========================================================================================

    /**
     * Queries Cloud Firestore for all conversations involving the current user (orders & direct chats)
     */
    private fun loadInbox() {
        // Stop any active real-time message listener
        activeMessageListener?.remove()
        activeMessageListener = null
        currentThread = null
        currentProduct = null
        inboxThreads.clear()
        llConversationList.removeAllViews()

        // Display loading state UI
        showInboxMessage("Loading conversations...")
        chatScreen.visibility = View.GONE
        inboxScreen.visibility = View.VISIBLE

        // Initialize pending read count (1 for orders query + 1 for direct conversations query)
        pendingInboxReads = 2

        val userId = currentUserId ?: return

        // 1. Fetch Order Conversations (`orders` collection)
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

        // 2. Fetch Direct Product Conversations (`conversations` collection)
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

    /**
     * Converts a Firestore order document into a ConversationThread if the current user is buyer or seller
     */
    private fun createOrderThread(
        document: DocumentSnapshot,
        userId: String
    ): ConversationThread? {
        val order = document.toObject(Order::class.java) ?: return null
        val product = order.items.firstOrNull()?.product ?: return null

        return when {
            // Case 1: Current user is the Buyer -> Chat partner is the Seller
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
            // Case 2: Current user is the Seller -> Chat partner is the Buyer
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

    /**
     * Queries the latest message in an order's `messages` subcollection to update inbox preview text & time
     */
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
                        // Update in-memory thread map with last message info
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

    /**
     * Converts a document from `conversations` collection into a ConversationThread
     */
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

    /**
     * Reconstructs a Product object from metadata stored directly on a conversation document
     */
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

    /**
     * Decrements read counter and triggers UI refresh when all async queries complete
     */
    private fun completeInboxRead() {
        pendingInboxReads = (pendingInboxReads - 1).coerceAtLeast(0)
        if (pendingInboxReads == 0) renderInbox()
    }

    /**
     * Renders all loaded conversation threads in sorted chronological order inside the Inbox list
     */
    private fun renderInbox() {
        if (inboxScreen.visibility != View.VISIBLE) return
        llConversationList.removeAllViews()

        // Sort threads by most recent message timestamp descending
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

    /**
     * Dynamically constructs a MaterialCardView row item for a conversation thread in the Inbox list
     */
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

        // Circular avatar with participant's first initial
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

        // Formatted timestamp
        if (thread.lastMessageAt > 0L) {
            nameRow.addView(TextView(this).apply {
                text = SimpleDateFormat("MMM d", Locale.getDefault())
                    .format(Date(thread.lastMessageAt))
                setTextColor(Color.parseColor("#94A3B8"))
                textSize = 11f
            })
        }

        // Associated Product Title
        val productTitle = TextView(this).apply {
            text = thread.product?.title?.ifBlank { null } ?: "Marketplace conversation"
            setTextColor(Color.parseColor("#475569"))
            textSize = 12f
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        }

        // Last message text preview ("You: ..." or "Text...")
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

    /**
     * Displays a text message in the center of the inbox screen when empty or loading
     */
    private fun showInboxMessage(message: String) {
        tvInboxEmptyState.text = message
        tvInboxEmptyState.visibility = View.VISIBLE
        llConversationList.removeAllViews()
    }

    /**
     * Switches view state back to Inbox mode
     */
    private fun showInbox() {
        activeMessageListener?.remove()
        activeMessageListener = null
        chatScreen.visibility = View.GONE
        inboxScreen.visibility = View.VISIBLE
        currentThread = null
        currentProduct = null
        loadInbox()
    }

    // =========================================================================================
    // CHAT MODE & REAL-TIME MESSAGING
    // =========================================================================================

    /**
     * Opens the Chat view for a selected ConversationThread and attaches real-time snapshot listener
     */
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

    /**
     * Loads an order conversation document from Firestore by order ID
     */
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

    /**
     * Creates or merges a direct conversation document in `conversations` collection when clicking "Message Seller"
     */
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

        // Generate deterministic conversation document ID: "USERA_USERB" (sorted alphabetically)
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

        // Write conversation metadata to Firestore using SetOptions.merge() so existing data is preserved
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

    /**
     * Populates top product banner in chat screen with image, title, and price
     */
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

    /**
     * Fallback image selector matching product title keywords
     */
    private fun sampleProductImage(title: String): Int = when {
        title.contains("Algebra", ignoreCase = true) -> R.drawable.img_linear_algebra
        title.contains("Calculator", ignoreCase = true) -> R.drawable.img_calculator
        title.contains("Biology", ignoreCase = true) -> R.drawable.img_biology_bundle
        else -> R.drawable.img_macbook
    }

    /**
     * Opens associated product details or order details screen when clicking banner "View >" button
     */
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

    /**
     * Attaches a real-time snapshot listener on the `messages` subcollection of the active conversation thread
     */
    private fun listenToMessages(thread: ConversationThread) {
        val messages = if (thread.orderId != null) {
            db.collection("orders").document(thread.orderId).collection("messages")
        } else {
            db.collection("conversations").document(thread.id).collection("messages")
        }

        // Real-time Firestore listener receives instant updates whenever a message is added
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

    /**
     * Validates input, formats message payload, and pushes new message document to Firestore
     */
    private fun sendMessage() {
        val text = etMessage.text.toString().trim()
        if (text.isEmpty()) return

        val thread = currentThread
        val senderId = currentUserId

        if (thread == null || senderId.isNullOrBlank()) {
            Toast.makeText(this, "Select a conversation before sending a message.", Toast.LENGTH_SHORT).show()
            return
        }

        // Construct message payload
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

        // Temporarily disable send button to prevent double submits
        btnSend.isEnabled = false

        // Add message document to `messages` subcollection
        messages.add(messageData)
            .addOnSuccessListener {
                etMessage.text.clear() // Clear input field

                // Update lastMessage preview on the parent conversation document if direct chat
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

    /**
     * Clears message container and renders empty/error state text in center of chat view
     */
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

    /**
     * Clears container, iterates over sorted messages, inserts date badges, and appends speech bubbles
     */
    private fun renderMessagesList(messages: List<ChatMessage>) {
        llMessagesContainer.removeAllViews()
        val dateFormat = SimpleDateFormat("MMMM d, yyyy", Locale.getDefault())
        var previousDate: String? = null
        val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())

        messages.forEach { message ->
            val timestamp = message.getTimestampMillis()
            val dateLabel = dateFormat.format(Date(timestamp))

            // Insert Date Badge header when date changes between messages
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

            // Determine bubble alignment: Outgoing (Right / Blue) vs Incoming (Left / White)
            if (message.senderId == currentUserId) {
                appendOutgoingBubble(message.text, time)
            } else {
                appendIncomingBubble(message.text, time)
            }
        }

        // Auto-scroll to the bottom of the message container after layout pass
        scrollViewMessages.post { scrollViewMessages.fullScroll(View.FOCUS_DOWN) }
    }

    /**
     * Appends an incoming (left-aligned) white speech bubble with avatar and timestamp
     */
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

    /**
     * Appends an outgoing (right-aligned) royal blue speech bubble with timestamp
     */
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

    /**
     * Helper to construct a TextView speech bubble formatted according to outgoing vs incoming direction
     */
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

    /**
     * Helper to construct a small muted timestamp label under a speech bubble
     */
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

    // =========================================================================================
    // CONVERSION & UTILITY HELPERS
    // =========================================================================================

    /**
     * Safely converts timestamp objects (Firestore Timestamp, Date, Long) to epoch milliseconds
     */
    private fun timestampToMillis(value: Any?): Long = when (value) {
        is Timestamp -> value.toDate().time
        is Date -> value.time
        is Number -> value.toLong()
        else -> 0L
    }

    /**
     * Converts density-independent pixels (dp) to screen pixels (px)
     */
    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}