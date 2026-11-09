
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!AccountRoleManager.requireSeller(this)) return
        setContentView(R.layout.activity_inventory_report)
// test
        val summary = findViewById<TextView>(R.id.tvInventorySummary)
        val adapter = SellerProductAdapter(emptyList())
        val recycler = findViewById<RecyclerView>(R.id.rvInventoryProducts)

        recycler.layoutManager = LinearLayoutManager(this)
        recycler.adapter = adapter

        val user = FirebaseAuth.getInstance().currentUser
        if (user == null) {
            summary.text = "Sign in to view your inventory."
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

                val totalUnits = products.sumOf {
                    it.stockQuantity.coerceAtLeast(0)
                }
                val lowStock = products.count {
                    it.stockQuantity in 1..5
                }
                val outOfStock = products.count {
                    it.stockQuantity == 0
                }

                summary.text = "Listings: ${products.size}   |   " +
                        "Units in stock: $totalUnits\n" +
                        "Low stock (1–5): $lowStock   |   " +
                        "Out of stock: $outOfStock"

                adapter.updateProducts(products)
            }
            .addOnFailureListener {
                summary.text = "Unable to load inventory."
                Toast.makeText(
                    this,
                    it.localizedMessage ?: "Firestore error",
                    Toast.LENGTH_LONG
                ).show()
            }
    }
}
