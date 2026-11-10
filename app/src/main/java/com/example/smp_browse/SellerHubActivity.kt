
package com.example.smp_browse

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class SellerHubActivity : AppCompatActivity() {

    private val db by lazy { FirebaseFirestore.getInstance() }
    private val auth by lazy { FirebaseAuth.getInstance() }
    private lateinit var adapter: SellerProductAdapter
    private lateinit var emptyText: TextView
    private lateinit var activeListingsCount: TextView
    private lateinit var stockUnitsCount: TextView
    private lateinit var listingCount: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!AccountRoleManager.requireSeller(this)) return
        setContentView(R.layout.activity_seller_hub)
        BottomNavigationHelper.setupBottomNavigation(this, BottomNavigationHelper.Tab.SELL)

        emptyText = findViewById(R.id.tvSellerEmpty)
        activeListingsCount = findViewById(R.id.tvActiveListingsCount)
        stockUnitsCount = findViewById(R.id.tvStockUnitsCount)
        listingCount = findViewById(R.id.tvListingCount)
        val recycler = findViewById<RecyclerView>(R.id.rvSellerProducts)
        adapter = SellerProductAdapter(emptyList())

        recycler.layoutManager = LinearLayoutManager(this)
        recycler.adapter = adapter

        findViewById<Button>(R.id.btnOpenCreateListing)
            .setOnClickListener {
                startActivity(
                    Intent(this, CreateListingActivity::class.java)
                )
            }

        findViewById<Button>(R.id.btnInventoryReport)
            .setOnClickListener {
                startActivity(
                    Intent(this, InventoryReportActivity::class.java)
                )
            }

        findViewById<Button>(R.id.btnSalesReport)
            .setOnClickListener {
                startActivity(
                    Intent(this, SalesReportActivity::class.java)
                )
            }
    }

    override fun onResume() {
        super.onResume()
        loadListings()
    }

    private fun loadListings() {
        val user = auth.currentUser
        if (user == null) {
            updateSummary(emptyList())
            emptyText.visibility = View.VISIBLE
            emptyText.text = "Please sign in to manage your listings."
            adapter.updateProducts(emptyList())
            return
        }

        emptyText.visibility = View.VISIBLE
        emptyText.text = "Loading listings..."

        db.collection("products")
            .whereEqualTo("sellerId", user.uid)
            .get()
            .addOnSuccessListener { snapshot ->
                val products = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(Product::class.java)
                }

                adapter.updateProducts(products)
                updateSummary(products)
                emptyText.visibility =
                    if (products.isEmpty()) View.VISIBLE else View.GONE

                if (products.isEmpty()) {
                    emptyText.text = "You haven't listed any products yet."
                }
            }
            .addOnFailureListener { error ->
                emptyText.visibility = View.VISIBLE
                emptyText.text = "Could not load listings."
                Toast.makeText(
                    this,
                    error.localizedMessage ?: "Firestore error",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun updateSummary(products: List<Product>) {
            activeListingsCount.text = products.count { it.stockQuantity > 0 }.toString()
            stockUnitsCount.text = products.sumOf { it.stockQuantity.coerceAtLeast(0) }.toString()
            listingCount.text = "${products.size} ${if (products.size == 1) "ITEM" else "ITEMS"}"
    }
}
