package com.example.smp_browse

import android.os.Bundle
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.chip.ChipGroup
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : AppCompatActivity() {

    // Products fetched from Firestore
    private var allProducts: List<Product> = emptyList()

    // UI references we need to access from multiple methods
    private lateinit var adapter: ProductAdapter
    private lateinit var chipGroup: ChipGroup
    private lateinit var etSearch: TextInputEditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Debug log
        android.util.Log.d("AUTH_DEBUG", "currentUser = ${com.google.firebase.auth.FirebaseAuth.getInstance().currentUser}")

        // 1. Find views
        val rvProducts = findViewById<RecyclerView>(R.id.rvProducts)
        chipGroup = findViewById(R.id.chipGroupCategories)
        etSearch = findViewById(R.id.etSearch)

        // 2. Set up the adapter
        adapter = ProductAdapter(allProducts) { selectedProduct ->
            val intent = android.content.Intent(this, ProductDetailsActivity::class.java)
            intent.putExtra("EXTRA_PRODUCT", selectedProduct)
            startActivity(intent)
        }
        rvProducts.layoutManager = GridLayoutManager(this, 2)
        rvProducts.adapter = adapter

        // 3. Load products from Firestore (real-time listener)
        FirebaseFirestore.getInstance()
            .collection("products")
            .whereEqualTo("status", "available")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    android.util.Log.e("FirestoreProducts", "Error loading: ${error.message}", error)
                    return@addSnapshotListener
                }

                allProducts = snapshot?.documents?.mapNotNull { doc ->
                    try {
                        doc.toObject(Product::class.java)?.copy(id = doc.id)
                    } catch (e: Exception) {
                        android.util.Log.e("FirestoreProducts", "Failed to parse ${doc.id}", e)
                        null
                    }
                } ?: emptyList()

                android.util.Log.d("FirestoreProducts", "Loaded ${allProducts.size} products")

                applyFilters()
            }

        // 4. Search bar listener
        etSearch.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                applyFilters()
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })

        // 5. Chip filter listener
        chipGroup.setOnCheckedStateChangeListener { _, _ ->
            applyFilters()
        }

        // 6. Cart button click
        val cardCartButton = findViewById<com.google.android.material.card.MaterialCardView>(R.id.cardCartButton)
        cardCartButton.setOnClickListener {
            startActivity(android.content.Intent(this, CartActivity::class.java))
        }
    }

    /**
     * Applies both the category chip filter and the search query,
     * then updates the adapter.
     */
    private fun applyFilters() {
        val checkedId = chipGroup.checkedChipId
        val query = etSearch.text?.toString()?.trim()?.lowercase() ?: ""

        val filtered = allProducts.filter { product ->
            val matchesCategory = when (checkedId) {
                R.id.chipBooks -> product.category.equals("Books", ignoreCase = true)
                R.id.chipElectronics -> product.category.equals("Electronics", ignoreCase = true)
                R.id.chipFurniture -> product.category.equals("Furniture", ignoreCase = true)
                else -> true
            }
            val matchesSearch = query.isEmpty() ||
                    product.title.lowercase().contains(query) ||
                    product.sellerName.lowercase().contains(query)
            matchesCategory && matchesSearch
        }

        adapter.updateList(filtered)
    }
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

    override fun onResume() {
        super.onResume()
        val tvCartBadge = findViewById<TextView>(R.id.tvCartBadge)
        val count = CartManager.getItemCount()
        tvCartBadge.text = count.toString()
        tvCartBadge.visibility = if (count == 0) android.view.View.GONE else android.view.View.VISIBLE
    }
}