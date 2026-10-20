package com.example.smp_browse

import com.bumptech.glide.Glide
import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.firestore.FirebaseFirestore

class ProductDetailsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_product_details)

        BottomNavigationHelper.setupBottomNavigation(this, BottomNavigationHelper.Tab.HOME)

        // 1. Get the Product object from the Intent
        val product = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            intent.getSerializableExtra("EXTRA_PRODUCT", Product::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getSerializableExtra("EXTRA_PRODUCT") as? Product
        }

        // Safety check - if we didn't get a product, close the screen
        if (product == null) {
            finish()
            return
        }
//test
        // 2. Find all the views
        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        val ivDetailImage = findViewById<ImageView>(R.id.ivDetailImage)
        val tvDetailPrice = findViewById<TextView>(R.id.tvDetailPrice)
        val tvDetailTitle = findViewById<TextView>(R.id.tvDetailTitle)
        val tvDetailCondition = findViewById<TextView>(R.id.tvDetailCondition)
        val tvDetailDescription = findViewById<TextView>(R.id.tvDetailDescription)
        val tvDetailSellerName = findViewById<TextView>(R.id.tvDetailSellerName)
        val fabAddToCart = findViewById<ExtendedFloatingActionButton>(R.id.fabAddToCart)
        val btnLeaveReview = findViewById<com.google.android.material.button.MaterialButton>(R.id.btnLeaveReview)

        // 3. Populate the UI with the product data
        tvDetailTitle.text = product.title
        tvDetailPrice.text = "R${product.price}"
        tvDetailCondition.text = product.condition
        tvDetailDescription.text = product.description.ifEmpty { "No description provided." }
        tvDetailSellerName.text = product.sellerName

        val imageUrl = product.imageUrls.firstOrNull()
            ?: "https://picsum.photos/seed/${product.id}/800/600"

        Glide.with(this)
            .load(imageUrl)
            .placeholder(R.drawable.ic_launcher_background)
            .into(ivDetailImage)

        // 4. Handle the back button
        toolbar.setNavigationOnClickListener {
            finish() // Closes this activity and returns to MainActivity
        }

        // 5. Handle the "Add to Cart" button
        fabAddToCart.setOnClickListener {
            CartManager.addToCart(product)
            Toast.makeText(this, "${product.title} added to cart!", Toast.LENGTH_SHORT).show()
        }

        btnLeaveReview.setOnClickListener {
            val reviewIntent = android.content.Intent(this, ReviewActivity::class.java)
            reviewIntent.putExtra("EXTRA_PRODUCT", product)
            startActivity(reviewIntent)
        }

        // Load reviews from Firestore
        val rvReviews = findViewById<RecyclerView>(R.id.rvReviews)
        val tvReviewSummary = findViewById<TextView>(R.id.tvReviewSummary)
        val tvNoReviews = findViewById<TextView>(R.id.tvNoReviews)

        rvReviews.layoutManager = LinearLayoutManager(this)

        FirebaseFirestore.getInstance()
            .collection("reviews")
            .whereEqualTo("productId", product.id)
            .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    // Most likely cause: missing Firestore index for this query.
                    // The console will print a link to create it automatically.
                    android.util.Log.e("ReviewsQuery", "Failed: ${error.message}")
                    return@addSnapshotListener
                }

                if (snapshot == null || snapshot.isEmpty) {
                    tvNoReviews.visibility = android.view.View.VISIBLE
                    rvReviews.visibility = android.view.View.GONE
                    tvReviewSummary.text = ""
                    return@addSnapshotListener
                }

                // Convert documents to Review objects
                val reviews = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(Review::class.java)
                }

                tvNoReviews.visibility = android.view.View.GONE
                rvReviews.visibility = android.view.View.VISIBLE
                rvReviews.adapter = ReviewAdapter(reviews)

                // Summary: average rating + count
                val avg = reviews.map { it.rating }.average()
                tvReviewSummary.text = "⭐ %.1f (%d)".format(avg, reviews.size)
            }
    }
}