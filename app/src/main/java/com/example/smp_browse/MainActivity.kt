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
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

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
        // Filter chips
        val chipGroup = findViewById<com.google.android.material.chip.ChipGroup>(R.id.chipGroupCategories)
        chipGroup.setOnCheckedStateChangeListener { _, checkedIds ->
            val selectedId = checkedIds.firstOrNull()
            val filtered = when (selectedId) {
                R.id.chipBooks -> allProducts.filter { it.category == "Books" }
                R.id.chipElectronics -> allProducts.filter { it.category == "Electronics" }
                R.id.chipFurniture -> allProducts.filter { it.category == "Furniture" }
                else -> allProducts // chipAll or nothing selected
            }
            adapter.updateList(filtered)
        }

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