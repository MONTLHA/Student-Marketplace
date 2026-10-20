package com.example.smp_browse

import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.card.MaterialCardView
import com.google.firebase.auth.FirebaseAuth

class ProfileActivity : AppCompatActivity() {

    private lateinit var tvUserName: TextView
    private lateinit var tvUserEmail: TextView
    private lateinit var tvUserRole: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        // Setup bottom navigation bar (Profile/Account tab active)
        BottomNavigationHelper.setupBottomNavigation(this, BottomNavigationHelper.Tab.ACCOUNT)

        bindViews()
        loadUserData()
        setupListeners()
    }

    private fun bindViews() {
        tvUserName = findViewById(R.id.tvUserName)
        tvUserEmail = findViewById(R.id.tvUserEmail)
        tvUserRole = findViewById(R.id.tvUserRole)
    }

    private fun loadUserData() {
        val currentUser = FirebaseAuth.getInstance().currentUser
        if (currentUser != null) {
            val email = currentUser.email ?: "david.chen@university.edu"
            val name = currentUser.displayName?.ifEmpty { null }
                ?: email.substringBefore("@").replace(".", " ").capitalizeWords()

            tvUserName.text = name.ifEmpty { "David Chen" }
            tvUserEmail.text = email
        }
    }

    private fun setupListeners() {
        findViewById<LinearLayout>(R.id.btnBack)?.setOnClickListener {
            finish()
        }

        findViewById<ImageView>(R.id.btnSettingsTop)?.setOnClickListener {
            startActivity(Intent(this, UpdatePasswordActivity::class.java))
        }

        // Order History button -> Navigates to Order History page
        findViewById<MaterialCardView>(R.id.cardOrderHistory)?.setOnClickListener {
            val intent = Intent(this, OrderHistoryActivity::class.java)
            startActivity(intent)
        }

        // Seller Hub
        findViewById<MaterialCardView>(R.id.cardSellerHub)?.setOnClickListener {
            val intent = Intent(this, SellerHubActivity::class.java)
            startActivity(intent)
        }

        // Account Settings
        findViewById<MaterialCardView>(R.id.cardSettings)?.setOnClickListener {
            val intent = Intent(this, UpdatePasswordActivity::class.java)
            startActivity(intent)
        }

        // Logout
        findViewById<MaterialCardView>(R.id.cardLogout)?.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Log Out")
                .setMessage("Are you sure you want to log out of your account?")
                .setPositiveButton("Log Out") { _, _ ->
                    FirebaseAuth.getInstance().signOut()
                    val intent = Intent(this, LoginActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)
                    finish()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    private fun String.capitalizeWords(): String {
        return split(" ").joinToString(" ") { word ->
            word.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        }
    }
}