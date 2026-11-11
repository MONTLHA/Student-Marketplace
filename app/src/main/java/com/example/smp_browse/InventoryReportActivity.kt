package com.example.smp_browse

import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class InventoryReportActivity : AppCompatActivity() {

    private lateinit var adapter: SellerProductAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!AccountRoleManager.requireSeller(this)) return
        setContentView(R.layout.activity_inventory_report)

        findViewById<android.widget.ImageView>(R.id.btnInventoryBack)
            .setOnClickListener { finish() }
        val tvTotalListings = findViewById<TextView>(R.id.tvTotalListings)
        val tvTotalUnits = findViewById<TextView>(R.id.tvTotalUnits)
        val tvLowStock = findViewById<TextView>(R.id.tvLowStock)
        val tvOutOfStock = findViewById<TextView>(R.id.tvOutOfStock)

        adapter = SellerProductAdapter(
            emptyList(),
            onEditClick = {},
            onDeleteClick = {},
            showActions = false
        )

        val recycler = findViewById<RecyclerView>(R.id.rvInventoryProducts)
        recycler.layoutManager = LinearLayoutManager(this)
        recycler.adapter = adapter

        val user = FirebaseAuth.getInstance().currentUser
        if (user == null) {
            Toast.makeText(this, "Sign in to view your inventory.", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        FirebaseFirestore.getInstance()
            .collection("products")
            .whereEqualTo("sellerId", user.uid)
            .get()
            .addOnSuccessListener { result ->
                val products = result.documents.mapNotNull {
                    it.toObject(Product::class.java)
                }

                val totalUnits = products.sumOf { it.stockQuantity.coerceAtLeast(0) }
                val lowStock = products.count { it.stockQuantity in 1..5 }
                val outOfStock = products.count { it.stockQuantity == 0 }

                tvTotalListings.text = products.size.toString()
                tvTotalUnits.text = totalUnits.toString()
                tvLowStock.text = lowStock.toString()
                tvOutOfStock.text = outOfStock.toString()

                adapter.updateProducts(products)
            }
            .addOnFailureListener {
                Toast.makeText(
                    this,
                    it.localizedMessage ?: "Firestore error",
                    Toast.LENGTH_LONG
                ).show()
            }
    }
}