package com.example.smp_browse

import android.content.Intent
import android.os.Bundle
import android.widget.FrameLayout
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

    // UI references
    private lateinit var adapter: ProductAdapter
    private lateinit var chipGroup: ChipGroup
    private lateinit var etSearch: TextInputEditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!AccountRoleManager.requireBuyer(this)) return
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
            insets
        }

        // Setup Bottom Navigation Bar (Home tab active)
        BottomNavigationHelper.setupBottomNavigation(this, BottomNavigationHelper.Tab.HOME)

        // Debug log
        android.util.Log.d(
            "AUTH_DEBUG",
            "currentUser = ${com.google.firebase.auth.FirebaseAuth.getInstance().currentUser}"
        )

        // 1. Find views
        val rvProducts = findViewById<RecyclerView>(R.id.rvProducts)
        chipGroup = findViewById(R.id.chipGroupCategories)
        etSearch = findViewById(R.id.etSearch)

        // 2. Set up the adapter
        adapter = ProductAdapter(allProducts) { selectedProduct ->
            val intent = Intent(this, ProductDetailsActivity::class.java)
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
                    android.util.Log.e(
                        "FirestoreProducts",
                        "Error loading: ${error.message}",
                        error
                    )
                    return@addSnapshotListener
                }

                allProducts = snapshot?.documents?.mapNotNull { doc ->
                    try {
                        doc.toObject(Product::class.java)?.copy(id = doc.id)
                    } catch (e: Exception) {
                        android.util.Log.e("FirestoreProducts", "Failed to parse: ${doc.id}", e)
                        null
                    }
                } ?: emptyList()

                android.util.Log.d("FirestoreProducts", "Loaded ${allProducts.size} products")

                // Refresh UI with current search + filter applied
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
        val cardCartButton = findViewById<FrameLayout>(R.id.cardCartButton)
        cardCartButton?.setOnClickListener {
            startActivity(Intent(this, CartActivity::class.java))
        }
        // 7. Clear all filters
        val tvClearAll = findViewById<TextView>(R.id.tvClearAll)
        tvClearAll.setOnClickListener {
            // 1. Clear search
            etSearch.text?.clear()

            // 2. Reset chips to "All Categories"
            chipGroup.check(R.id.chipAll)

            // 3. Hide keyboard if it's open
            val imm = getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
            imm.hideSoftInputFromWindow(etSearch.windowToken, 0)

            // 4. Re-apply filters (which will now show all products)
            applyFilters()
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
                R.id.chipElectronics -> product.category.equals(
                    "Electronics",
                    ignoreCase = true
                )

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

    override fun onResume() {
        super.onResume()
        val tvCartBadge = findViewById<TextView>(R.id.tvCartBadge)
        if (tvCartBadge != null) {
            val count = CartManager.getItemCount()
            tvCartBadge.text = count.toString()
            tvCartBadge.visibility =
                if (count == 0) android.view.View.GONE else android.view.View.VISIBLE
        }
    }
}