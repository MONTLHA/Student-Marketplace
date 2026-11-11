package com.example.smp_browse

import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class ReviewActivity : AppCompatActivity() {

    // Selected rating (0 = none, 1-5 = number of stars)
    private var selectedRating: Int = 0

    // References to the 5 star views
    private lateinit var stars: List<ImageView>

    // Labels that appear under the stars
    private val ratingLabels = mapOf(
        0 to "Tap to rate",
        1 to "Terrible (1 of 5 stars)",
        2 to "Bad (2 of 5 stars)",
        3 to "Okay (3 of 5 stars)",
        4 to "Great (4 of 5 stars)",
        5 to "Excellent (5 of 5 stars)"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!AccountRoleManager.requireBuyer(this)) return
        setContentView(R.layout.activity_review)

        BottomNavigationHelper.setupBottomNavigation(this, BottomNavigationHelper.Tab.HOME)

        // Get the product from Intent
        val product = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            intent.getSerializableExtra("EXTRA_PRODUCT", Product::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getSerializableExtra("EXTRA_PRODUCT") as? Product
        }

        if (product == null) {
            finish()
            return
        }

        // Find views
        val btnBack = findViewById<ImageView>(R.id.btnBack)
        val btnCancel = findViewById<TextView>(R.id.btnCancel)
        val ivReviewProduct = findViewById<ImageView>(R.id.ivReviewProduct)
        val tvProductTitle = findViewById<TextView>(R.id.tvReviewProductTitle)
        val tvProductPrice = findViewById<TextView>(R.id.tvReviewProductPrice)
        val tvRatingLabel = findViewById<TextView>(R.id.tvRatingLabel)
        val tvCharCount = findViewById<TextView>(R.id.tvCharCount)
        val etComment = findViewById<TextInputEditText>(R.id.etComment)
        val switchAnonymous = findViewById<MaterialSwitch>(R.id.switchAnonymous)
        val btnSubmitReview = findViewById<MaterialButton>(R.id.btnSubmitReview)

        stars = listOf(
            findViewById(R.id.star1),
            findViewById(R.id.star2),
            findViewById(R.id.star3),
            findViewById(R.id.star4),
            findViewById(R.id.star5)
        )

        // Back and Cancel buttons both just close the screen
        btnBack.setOnClickListener { finish() }
        btnCancel.setOnClickListener { finish() }


        // Product info
        tvProductTitle.text = product.title
        tvProductPrice.text = "R%.2f".format(product.price)
        val imageUrl = product.imageUrls.firstOrNull()
            ?: "https://picsum.photos/seed/${product.id}/200/200"
        Glide.with(this).load(imageUrl).into(ivReviewProduct)

        // Star click handling
        stars.forEachIndexed { index, star ->
            star.setOnClickListener {
                selectedRating = index + 1
                updateStars()
                tvRatingLabel.text = ratingLabels[selectedRating]
            }
        }

        // Character counter
        etComment.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {
                tvCharCount.text = "${s?.length ?: 0} / 500 characters"
            }
        })

        // Submit
        btnSubmitReview.setOnClickListener {
            submitReview(product, etComment.text.toString().trim(), switchAnonymous.isChecked)
        }
    }

    private fun updateStars() {
        stars.forEachIndexed { index, star ->
            val icon = if (index < selectedRating) {
                R.drawable.ic_star_filled
            } else {
                R.drawable.ic_star_outline
            }
            star.setImageResource(icon)
        }
    }

    private fun submitReview(product: Product, comment: String, isAnonymous: Boolean) {
        // Validation
        if (selectedRating == 0) {
            Toast.makeText(this, "Please select a star rating.", Toast.LENGTH_SHORT).show()
            return
        }
        if (comment.isBlank()) {
            Toast.makeText(this, "Please write a short comment.", Toast.LENGTH_SHORT).show()
            return
        }

        // Determine buyer name (anonymous or real)
        val profile = CurrentUser.get()
        val buyerName = if (isAnonymous) "Anonymous Student" else profile.displayName

        val review = Review(
            productId = product.id,
            productTitle = product.title,
            sellerId = product.sellerId,
            buyerId = profile.uid ?: "guest",
            buyerName = buyerName,
            rating = selectedRating,
            comment = comment,
            isAnonymous = isAnonymous
        )

        // Write to Firestore
        FirebaseFirestore.getInstance()
            .collection("reviews")
            .add(review)
            .addOnSuccessListener {
                Toast.makeText(this, "Review submitted. Thank you!", Toast.LENGTH_LONG).show()
                finish()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed to submit: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }
}