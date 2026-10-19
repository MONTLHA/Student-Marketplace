package com.example.smp_browse // Your package name

import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        // Handle edge-to-edge padding if you enabled it
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
            insets
        }

        // Setup Bottom Navigation Bar
        BottomNavigationHelper.setupBottomNavigation(this, BottomNavigationHelper.Tab.HOME)
        android.util.Log.d("AUTH_DEBUG", "currentUser = ${com.google.firebase.auth.FirebaseAuth.getInstance().currentUser}")
        // 1. Find the RecyclerView
        val rvProducts = findViewById<RecyclerView>(R.id.rvProducts)


        // 2. Create Fake Data
        val allProducts = getFakeProducts()

        // 3. Set up the Adapter
        val adapter = ProductAdapter(allProducts) { selectedProduct ->
            // Create an Intent to go to ProductDetailsActivity
            val intent = android.content.Intent(this, ProductDetailsActivity::class.java)

            // Pass the entire Product object as an extra
            intent.putExtra("EXTRA_PRODUCT", selectedProduct)

            // Start the new activity
            startActivity(intent)
        }

        // 4. Set the LayoutManager to a Grid with 2 columns
        rvProducts.layoutManager = GridLayoutManager(this, 2)

        // 5. Attach the adapter
        rvProducts.adapter = adapter

        // Find chip group and search field
        val chipGroup = findViewById<com.google.android.material.chip.ChipGroup>(R.id.chipGroupCategories)
        val etSearch = findViewById<com.google.android.material.textfield.TextInputEditText>(R.id.etSearch)

        // Helper that applies BOTH chip filter AND search query
        fun applyFilters() {
            val checkedId = chipGroup.checkedChipId
            val query = etSearch.text?.toString()?.trim()?.lowercase() ?: ""

            val filtered = allProducts.filter { product ->
                val matchesCategory = when (checkedId) {
                    R.id.chipBooks -> product.category == "Books"
                    R.id.chipElectronics -> product.category == "Electronics"
                    R.id.chipFurniture -> product.category == "Furniture"
                    else -> true
                }
                val matchesSearch = query.isEmpty() ||
                        product.title.lowercase().contains(query) ||
                        product.sellerName.lowercase().contains(query)
                matchesCategory && matchesSearch
            }
            adapter.updateList(filtered)
        }

        // Chip changes reapply filters
        chipGroup.setOnCheckedStateChangeListener { _, _ ->
            applyFilters()
        }

        // Search text changes reapply filters in real time
        etSearch.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                applyFilters()
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })

        // Apply once at startup so the initial state is consistent
        applyFilters()

        // Cart button click
        val cardCartButton = findViewById<com.google.android.material.card.MaterialCardView>(R.id.cardCartButton)
        cardCartButton.setOnClickListener {
            startActivity(android.content.Intent(this, CartActivity::class.java))
        }
    }


    override fun onResume() {
        super.onResume()
        val tvCartBadge = findViewById<TextView>(R.id.tvCartBadge)
        val count = CartManager.getItemCount()
        tvCartBadge.text = count.toString()
        tvCartBadge.visibility = if (count == 0) android.view.View.GONE else android.view.View.VISIBLE
    }

    // A helper function to generate fake data for UI testing
    private fun getFakeProducts(): List<Product> {
        return listOf(
            Product(
                id = "1",
                title = "Introduction to Cellular Biology",
                price = 285.0,
                condition = "Like New",
                sellerName = "Chemistry & Bio Dept.",
                imageUrls = emptyList(),
                category = "Books"
            ),
            Product(
                id = "2",
                title = "Adjustable LED Desk Lamp",
                price = 120.0,
                condition = "New",
                sellerName = "North Campus Dorms",
                imageUrls = emptyList(),
                category = "Furniture"
            ),
            Product(
                id = "3",
                title = "Compact Dorm Mini-Fridge",
                price = 360.0,
                condition = "Good",
                sellerName = "Off-Campus Housing",
                imageUrls = emptyList(),
                category = "Furniture"
            ),
            Product(
                id = "4",
                title = "TI-84 Plus CE Graphing Calculator",
                price = 250.0,
                condition = "Good",
                sellerName = "Engineering Quad",
                imageUrls = emptyList(),
                category = "Electronics"
            ),
            Product(
                id = "5",
                title = "Ergonomic Study Chair",
                price = 450.0,
                condition = "Excellent",
                sellerName = "South Campus",
                imageUrls = emptyList(),
                category = "Furniture"
            )
        )
    }
}