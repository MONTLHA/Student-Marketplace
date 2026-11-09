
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

        val summary = findViewById<TextView>(R.id.tvSalesSummary)
        val note = findViewById<TextView>(R.id.tvSalesNote)
        val user = FirebaseAuth.getInstance().currentUser

        if (user == null) {
            summary.text = "Please sign in to view your sales."
            return
        }
//test
        FirebaseFirestore.getInstance()
            .collection("orders")
            .get()
            .addOnSuccessListener { result ->
                var completedOrders = 0
                var unitsSold = 0
                var revenue = 0.0
                var matchedOrders = 0

                for (document in result.documents) {
                    val status = document.getString("status")
                        ?.lowercase(Locale.ROOT)

                    if (status !in listOf(
                            "completed", "delivered"
                        )) continue

                    val items = document.get("items") as? List<*>
                        ?: continue

                    var orderMatched = false
                    for (entry in items) {
                        val item = entry as? Map<*, *> ?: continue
                        val product = item["product"] as? Map<*, *>
                            ?: continue

                        if (product["sellerId"] != user.uid) continue

                        val quantity = (item["quantity"] as? Number)
                            ?.toInt() ?: 0
                        val lineTotal = (item["lineTotal"] as? Number)
                            ?.toDouble() ?: 0.0

                        unitsSold += quantity
                        revenue += lineTotal
                        orderMatched = true
                    }

                    if (orderMatched) {
                        matchedOrders++
                        completedOrders++
                    }
                }

                summary.text = String.format(
                    Locale.getDefault(),
                    "Completed orders: %d\nUnits sold: %d\n" +
                            "Product revenue: R%.2f",
                    completedOrders,
                    unitsSold,
                    revenue
                )

                note.text = if (matchedOrders == 0) {
                    "No attributable completed sales were found. " +
                            "Existing orders may have empty sellerId values."
                } else {
                    "Revenue sums the matched product line totals. " +
                            "Pending orders are excluded."
                }
            }
            .addOnFailureListener { error ->
                summary.text = "Unable to load sales data."
                Toast.makeText(
                    this,
                    error.localizedMessage ?: "Firestore error",
                    Toast.LENGTH_LONG
                ).show()
            }
    }
}
