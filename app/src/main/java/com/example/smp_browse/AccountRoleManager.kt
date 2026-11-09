package com.example.smp_browse

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

object AccountRoleManager {

    const val BUYER = "buyer"
    const val SELLER = "seller"

    private const val PREFERENCES = "account_role"
    private const val KEY_ROLE = "role"

    fun cachedRole(context: Context): String? =
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .getString(KEY_ROLE, null)

    fun cacheRole(context: Context, role: String) {
        if (role == BUYER || role == SELLER) {
            context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_ROLE, role)
                .apply()
        }
    }

    fun clearCachedRole(context: Context) {
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_ROLE)
            .apply()
    }

    fun signOut(context: Context) {
        FirebaseAuth.getInstance().signOut()
        clearCachedRole(context)
    }

    fun requireBuyer(activity: Activity): Boolean = requireRole(activity, BUYER)

    fun requireSeller(activity: Activity): Boolean = requireRole(activity, SELLER)

    fun requireAccount(activity: Activity): Boolean {
        val role = cachedRole(activity)
        if (FirebaseAuth.getInstance().currentUser != null &&
            (role == BUYER || role == SELLER)
        ) {
            return true
        }

        Toast.makeText(activity, "Please sign in to continue.", Toast.LENGTH_LONG).show()
        activity.startActivity(
            Intent(activity, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
        )
        activity.finish()
        return false
    }

    private fun requireRole(activity: Activity, requiredRole: String): Boolean {
        val role = cachedRole(activity)
        if (FirebaseAuth.getInstance().currentUser != null && role == requiredRole) {
            return true
        }

        if (role != null && role != requiredRole) {
            Toast.makeText(
                activity,
                if (requiredRole == BUYER) {
                    "This page is available to buyer accounts only."
                } else {
                    "This page is available to seller accounts only."
                },
                Toast.LENGTH_LONG
            ).show()
            val home = if (role == SELLER) SellerHubActivity::class.java else MainActivity::class.java
            activity.startActivity(
                Intent(activity, home).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                }
            )
        } else {
            Toast.makeText(
                activity,
                "Please sign in to continue.",
                Toast.LENGTH_LONG
            ).show()
            activity.startActivity(
                Intent(activity, LoginActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                }
            )
        }
        activity.finish()
        return false
    }

    fun loadRole(context: Context, onComplete: (String?, Exception?) -> Unit) {
        val user = FirebaseAuth.getInstance().currentUser
        if (user == null) {
            clearCachedRole(context)
            onComplete(null, null)
            return
        }

        FirebaseFirestore.getInstance()
            .collection("users")
            .document(user.uid)
            .get()
            .addOnSuccessListener { document ->
                val role = document.getString("role")
                if (role == BUYER || role == SELLER) {
                    cacheRole(context, role)
                    onComplete(role, null)
                } else {
                    clearCachedRole(context)
                    onComplete(null, IllegalStateException("Account role is missing or invalid."))
                }
            }
            .addOnFailureListener { error ->
                onComplete(null, error)
            }
    }

    fun requireBuyer(activity: Activity, onAllowed: (Boolean) -> Unit) {
        requireRoleAsync(activity, BUYER, onAllowed)
    }

    fun requireSeller(activity: Activity, onAllowed: (Boolean) -> Unit) {
        requireRoleAsync(activity, SELLER, onAllowed)
    }

    private fun requireRoleAsync(
        activity: Activity,
        requiredRole: String,
        onAllowed: (Boolean) -> Unit
    ) {
        loadRole(activity) { role, error ->
            if (activity.isFinishing || activity.isDestroyed) return@loadRole
            when {
                error != null -> {
                    Toast.makeText(
                        activity,
                        "Could not verify your account role. Please try again.",
                        Toast.LENGTH_LONG
                    ).show()
                    onAllowed(false)
                }
                role == requiredRole -> onAllowed(true)
                requiredRole == BUYER && role == SELLER -> {
                    Toast.makeText(
                        activity,
                        "Only buyers can purchase products. Seller accounts can list and sell items.",
                        Toast.LENGTH_LONG
                    ).show()
                    onAllowed(false)
                }
                requiredRole == SELLER && role == BUYER -> {
                    Toast.makeText(
                        activity,
                        "Only sellers can use seller features. Register as a seller to sell.",
                        Toast.LENGTH_LONG
                    ).show()
                    onAllowed(false)
                }
                else -> {
                    Toast.makeText(
                        activity,
                        "Please sign in with a valid buyer or seller account.",
                        Toast.LENGTH_LONG
                    ).show()
                    onAllowed(false)
                }
            }
        }
    }
}
