package com.example.smp_browse

import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Locale

class SalesReportActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!AccountRoleManager.requireSeller(this)) return
        setContentView(R.layout.activity_sales_report)

        findViewById<android.widget.ImageView>(R.id.btnSalesBack)
            .setOnClickListener { finish() }
        val note = findViewById<TextView>(R.id.tvSalesNote)
        val tvCompletedOrders = findViewById<TextView>(R.id.tvCompletedOrders)
        val tvUnitsSold = findViewById<TextView>(R.id.tvUnitsSold)
        val tvRevenue = findViewById<TextView>(R.id.tvRevenue)

        val user = FirebaseAuth.getInstance().currentUser
        if (user == null) {
            Toast.makeText(this, "Please sign in to view your sales.", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        FirebaseFirestore.getInstance()
            .collection("orders")
            .get()
            .addOnSuccessListener { result ->
                var completedOrders = 0
                var unitsSold = 0
                var revenue = 0.0
                var matchedOrders = 0

                for (document in result.documents) {
                    val status = document.getString("status")?.lowercase(Locale.ROOT)
                    if (status !in listOf("completed", "delivered")) continue

                    val items = document.get("items") as? List<*> ?: continue

                    var orderMatched = false
                    for (entry in items) {
                        val item = entry as? Map<*, *> ?: continue
                        val product = item["product"] as? Map<*, *> ?: continue

                        if (product["sellerId"] != user.uid) continue

                        val quantity = (item["quantity"] as? Number)?.toInt() ?: 0
                        val lineTotal = (item["lineTotal"] as? Number)?.toDouble() ?: 0.0

                        unitsSold += quantity
                        revenue += lineTotal
                        orderMatched = true
                    }

                    if (orderMatched) {
                        matchedOrders++
                        completedOrders++
                    }
                }

                // Update the new stat cards
                tvCompletedOrders.text = completedOrders.toString()
                tvUnitsSold.text = unitsSold.toString()
                tvRevenue.text = String.format(Locale.getDefault(), "R%.2f", revenue)

                note.text = if (matchedOrders == 0) {
                    "No attributable completed sales were found. Existing orders may have empty sellerId values."
                } else {
                    "Revenue sums the matched product line totals. Pending orders are excluded."
                }
            }
            .addOnFailureListener { error ->
                Toast.makeText(
                    this,
                    "Unable to load sales: ${error.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }
}