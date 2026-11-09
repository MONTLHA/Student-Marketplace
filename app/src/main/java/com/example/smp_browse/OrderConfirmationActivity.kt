package com.example.smp_browse

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton

class OrderConfirmationActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!AccountRoleManager.requireBuyer(this)) return
        setContentView(R.layout.activity_order_confirmation)

        BottomNavigationHelper.setupBottomNavigation(this, BottomNavigationHelper.Tab.ACCOUNT)

        // Read the order info passed via Intent
        val orderId = intent.getStringExtra("EXTRA_ORDER_ID") ?: "000000"
        val orderTotal = intent.getDoubleExtra("EXTRA_ORDER_TOTAL", 0.0)
        val building = intent.getStringExtra("EXTRA_ORDER_BUILDING") ?: ""
        val room = intent.getStringExtra("EXTRA_ORDER_ROOM") ?: ""

        // Populate the views
        findViewById<TextView>(R.id.tvOrderNumber).text = "#${orderId.takeLast(6).uppercase()}"
        findViewById<TextView>(R.id.tvOrderTotal).text = "R%.2f".format(orderTotal)

        val addressText = buildString {
            append(building)
            if (room.isNotBlank()) {
                append(if (building.isNotBlank()) ", " else "")
                append(room)
            }
        }
        findViewById<TextView>(R.id.tvOrderAddress).text = addressText

        // Return to home — clear back stack so back button doesn't reopen checkout
        findViewById<MaterialButton>(R.id.btnBackToHome).setOnClickListener {
            val intent = Intent(this, MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }

        // Block the system back button — user must press "Continue Shopping"
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // Do nothing — prevents accidental navigation back into checkout
            }
        })
    }
}