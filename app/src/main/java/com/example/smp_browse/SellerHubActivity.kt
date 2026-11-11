package com.example.smp_browse

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class SellerHubActivity : AppCompatActivity() {

    private val db by lazy { FirebaseFirestore.getInstance() }
    private val auth by lazy { FirebaseAuth.getInstance() }
    private lateinit var adapter: SellerProductAdapter
    private lateinit var emptyText: View
    private lateinit var listingCount: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!AccountRoleManager.requireSeller(this)) return
        setContentView(R.layout.activity_seller_hub)
        val root = findViewById<View>(R.id.sellerHubRoot)
        val initialTopPadding = root.paddingTop
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val statusBarInset = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top
            view.updatePadding(top = initialTopPadding + statusBarInset)
            insets
        }
        ViewCompat.requestApplyInsets(root)

        BottomNavigationHelper.setupBottomNavigation(this, BottomNavigationHelper.Tab.SELL)

        // Top-right "+ List Item" button
        findViewById<MaterialButton>(R.id.btnQuickList).setOnClickListener {
            startActivity(Intent(this, CreateListingActivity::class.java))
        }

        emptyText = findViewById(R.id.tvSellerEmpty)
        listingCount = findViewById(R.id.tvListingCount)

        val recycler = findViewById<RecyclerView>(R.id.rvSellerProducts)
        adapter = SellerProductAdapter(
            emptyList(),
            onEditClick = { product -> onEditListing(product) },
            onDeleteClick = { product -> onDeleteListing(product) }
        )
        recycler.layoutManager = LinearLayoutManager(this)
        recycler.adapter = adapter

        // Hidden "Create Listing" button kept for compatibility
        findViewById<MaterialButton>(R.id.btnOpenCreateListing).setOnClickListener {
            startActivity(Intent(this, CreateListingActivity::class.java))
        }

        findViewById<Button>(R.id.btnInventoryReport).setOnClickListener {
            startActivity(Intent(this, InventoryReportActivity::class.java))
        }

        findViewById<Button>(R.id.btnSalesReport).setOnClickListener {
            startActivity(Intent(this, SalesReportActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        loadListings()
    }

    private fun loadListings() {
        val user = auth.currentUser
        if (user == null) {
            emptyText.visibility = View.VISIBLE
            adapter.updateProducts(emptyList())
            return
        }

        emptyText.visibility = View.GONE

        db.collection("products")
            .whereEqualTo("sellerId", user.uid)
            .get()
            .addOnSuccessListener { snapshot ->
                val products = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(Product::class.java)?.copy(id = doc.id)
                }
                adapter.updateProducts(products)
                listingCount.text = "${products.size} total"
                emptyText.visibility =
                    if (products.isEmpty()) View.VISIBLE else View.GONE
            }
            .addOnFailureListener { error ->
                emptyText.visibility = View.VISIBLE
                Toast.makeText(
                    this,
                    error.localizedMessage ?: "Firestore error",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    /**
     * Opens CreateListingActivity in "edit" mode, passing the product data.
     */
    private fun onEditListing(product: Product) {
        val intent = Intent(this, CreateListingActivity::class.java).apply {
            putExtra("EXTRA_EDIT_PRODUCT", product)
        }
        startActivity(intent)
    }

    /**
     * Confirms, then deletes the product from Firestore.
     */
    private fun onDeleteListing(product: Product) {
        AlertDialog.Builder(this)
            .setTitle("Delete listing?")
            .setMessage("Are you sure you want to permanently delete \"${product.title}\"? This cannot be undone.")
            .setPositiveButton("Delete") { _, _ ->
                db.collection("products")
                    .document(product.id)
                    .delete()
                    .addOnSuccessListener {
                        Toast.makeText(this, "Listing deleted.", Toast.LENGTH_SHORT).show()
                        loadListings() // Refresh
                    }
                    .addOnFailureListener { e ->
                        Toast.makeText(
                            this,
                            "Failed to delete: ${e.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}