package com.example.smp_browse

import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.card.MaterialCardView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest

class ProfileActivity : AppCompatActivity() {

    private lateinit var tvUserName: TextView
    private lateinit var tvUserEmail: TextView
    private lateinit var tvUserRole: TextView
    private val settings by lazy {
        getSharedPreferences("profile_settings", MODE_PRIVATE)
    }

    companion object {
        private const val KEY_SHOW_EMAIL = "show_email"
        private const val KEY_SHOW_STUDENT_BADGE = "show_student_badge"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!AccountRoleManager.requireAccount(this)) return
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
        val role = AccountRoleManager.cachedRole(this)
        tvUserRole.text = if (role == AccountRoleManager.SELLER) {
            "Seller account"
        } else {
            "Buyer account"
        }
        findViewById<MaterialCardView>(R.id.cardOrderHistory).visibility =
            if (role == AccountRoleManager.BUYER) View.VISIBLE else View.GONE
        findViewById<MaterialCardView>(R.id.cardSellerHub).visibility =
            if (role == AccountRoleManager.SELLER) View.VISIBLE else View.GONE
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
        applyProfileVisibilitySettings()
    }

    private fun setupListeners() {
        findViewById<LinearLayout>(R.id.btnBack)?.setOnClickListener {
            finish()
        }

        findViewById<ImageView>(R.id.btnSettingsTop)?.setOnClickListener {
            showSettings()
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
            showSettings()
        }

        findViewById<MaterialCardView>(R.id.cardLogout)?.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Log Out")
                .setMessage("Are you sure you want to log out of your account?")
                .setPositiveButton("Log Out") { _, _ ->
                    AccountRoleManager.signOut(this)
                    val intent = Intent(this, LoginActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)
                    finish()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    private fun showSettings() {
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(8), dp(24), 0)
        }

        val editName = TextView(this).apply {
            text = "Edit display name"
            textSize = 16f
            setTextColor(getColor(R.color.black))
            gravity = Gravity.CENTER_VERTICAL
            minHeight = dp(48)
            isClickable = true
            isFocusable = true
            setOnClickListener { showEditDisplayNameDialog() }
        }
        content.addView(editName)

        val showEmail = createSettingsSwitch(
            title = "Show email on profile",
            checked = settings.getBoolean(KEY_SHOW_EMAIL, true)
        )
        val showStudentBadge = createSettingsSwitch(
            title = "Show student badge",
            checked = settings.getBoolean(KEY_SHOW_STUDENT_BADGE, true)
        )
        content.addView(showEmail)
        content.addView(showStudentBadge)

        val dialog = AlertDialog.Builder(this)
            .setTitle("Profile settings")
            .setView(content)
            .setNegativeButton("Update password") { _, _ ->
                startActivity(Intent(this, UpdatePasswordActivity::class.java))
            }
            .setPositiveButton("Done", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                settings.edit()
                    .putBoolean(KEY_SHOW_EMAIL, showEmail.isChecked)
                    .putBoolean(KEY_SHOW_STUDENT_BADGE, showStudentBadge.isChecked)
                    .apply()
                applyProfileVisibilitySettings()
                dialog.dismiss()
            }
        }
        dialog.show()
    }

    private fun createSettingsSwitch(title: String, checked: Boolean): MaterialSwitch {
        return MaterialSwitch(this).apply {
            text = title
            textSize = 14f
            setTextColor(getColor(R.color.black))
            isChecked = checked
            minHeight = dp(52)
        }
    }

    private fun showEditDisplayNameDialog() {
        val nameInput = EditText(this).apply {
            setText(tvUserName.text)
            setSelection(text.length)
            hint = "Display name"
            maxLines = 1
        }
        val padding = dp(24)
        val inputContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(padding, dp(8), padding, 0)
            addView(
                nameInput,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            )
        }
        AlertDialog.Builder(this)
            .setTitle("Edit display name")
            .setView(inputContainer)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save") { _, _ ->
                saveDisplayName(nameInput.text.toString().trim())
            }
            .show()
    }

    private fun saveDisplayName(name: String) {
        if (name.isBlank()) {
            Toast.makeText(this, "Display name cannot be empty.", Toast.LENGTH_SHORT).show()
            return
        }
        val user = FirebaseAuth.getInstance().currentUser
        if (user == null) {
            Toast.makeText(this, "Please sign in to update your display name.", Toast.LENGTH_LONG).show()
            return
        }

        val request = UserProfileChangeRequest.Builder()
            .setDisplayName(name)
            .build()
        user.updateProfile(request)
            .addOnSuccessListener {
                tvUserName.text = name
                Toast.makeText(this, "Display name updated.", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { error ->
                Toast.makeText(
                    this,
                    "Couldn't update display name: ${error.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun applyProfileVisibilitySettings() {
        tvUserEmail.visibility =
            if (settings.getBoolean(KEY_SHOW_EMAIL, true)) View.VISIBLE else View.GONE
        tvUserRole.visibility =
            if (settings.getBoolean(KEY_SHOW_STUDENT_BADGE, true)) View.VISIBLE else View.GONE
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun String.capitalizeWords(): String {
        return split(" ").joinToString(" ") { word ->
            word.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        }
    }
}