package com.example.smp_browse

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import com.google.android.material.bottomnavigation.BottomNavigationView

object BottomNavigationHelper {

    enum class Tab {
        HOME, ORDER, CATEGORIES, SELL, MESSAGE, ACCOUNT
    }

    fun setupBottomNavigation(activity: Activity, activeTab: Tab) {
        val sharedNavigation = activity.findViewById<LinearLayout>(R.id.bottomNavigation)
        if (sharedNavigation != null) {
            ViewCompat.setOnApplyWindowInsetsListener(sharedNavigation) { view, insets ->
                val navigationBarInset =
                    insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
                view.updatePadding(bottom = navigationBarInset)
                insets
            }
            ViewCompat.requestApplyInsets(sharedNavigation)
        }

        val role = AccountRoleManager.cachedRole(activity)
        val isBuyer = role == AccountRoleManager.BUYER
        val isSeller = role == AccountRoleManager.SELLER

        // 1. Check if activity uses Material BottomNavigationView
        val bottomNavigationView = activity.findViewById<BottomNavigationView>(R.id.bottomNavigationView)
        if (bottomNavigationView != null) {
            bottomNavigationView.menu.findItem(R.id.navigation_home).isVisible = isBuyer
            bottomNavigationView.menu.findItem(R.id.navigation_order).isVisible = isBuyer
            bottomNavigationView.menu.findItem(R.id.navigation_sell).isVisible = isSeller
            when (activeTab) {
                Tab.HOME -> bottomNavigationView.selectedItemId = R.id.navigation_home
                Tab.ORDER, Tab.CATEGORIES -> bottomNavigationView.selectedItemId = R.id.navigation_order
                Tab.SELL -> bottomNavigationView.selectedItemId = R.id.navigation_sell
                Tab.MESSAGE -> bottomNavigationView.selectedItemId = R.id.navigation_message
                Tab.ACCOUNT -> bottomNavigationView.selectedItemId = R.id.navigation_account
            }

            bottomNavigationView.setOnItemSelectedListener { item ->
                when (item.itemId) {
                    R.id.navigation_home -> {
                        if (!isBuyer) return@setOnItemSelectedListener false
                        if (activeTab != Tab.HOME) {
                            val intent = Intent(activity, MainActivity::class.java)
                            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                            activity.startActivity(intent)
                        }
                        true
                    }
                    R.id.navigation_order -> {
                        if (!isBuyer) return@setOnItemSelectedListener false
                        if (activeTab != Tab.ORDER && activeTab != Tab.CATEGORIES) {
                            val intent = Intent(activity, OrderDetailsCancellationActivity::class.java)
                            activity.startActivity(intent)
                        }
                        true
                    }
                    R.id.navigation_sell -> {
                        if (!isSeller) return@setOnItemSelectedListener false
                        val intent = Intent(activity, SellerHubActivity::class.java)
                        activity.startActivity(intent)
                        true
                    }
                    R.id.navigation_message -> {
                        if (activeTab != Tab.MESSAGE) {
                            val intent = Intent(activity, MessagingActivity::class.java)
                            activity.startActivity(intent)
                        }
                        true
                    }
                    R.id.navigation_account -> {
                        if (activeTab != Tab.ACCOUNT) {
                            val intent = Intent(activity, ProfileActivity::class.java)
                            activity.startActivity(intent)
                        }
                        true
                    }
                    else -> false
                }
            }
        }

        // 2. Check if activity uses custom layout_bottom_navigation
        val navHome = activity.findViewById<LinearLayout>(R.id.navHome)
        val navOrder = activity.findViewById<LinearLayout>(R.id.navOrder)
        val navSell = activity.findViewById<LinearLayout>(R.id.navSell)
        val navMessage = activity.findViewById<LinearLayout>(R.id.navMessage)
        val navAccount = activity.findViewById<LinearLayout>(R.id.navAccount)

        if (navHome != null) {
            navHome.visibility = if (isBuyer) android.view.View.VISIBLE else android.view.View.GONE
            navOrder?.visibility = if (isBuyer) android.view.View.VISIBLE else android.view.View.GONE
            navSell?.visibility = if (isSeller) android.view.View.VISIBLE else android.view.View.GONE

            val ivNavHomeIcon = activity.findViewById<ImageView>(R.id.ivNavHomeIcon)
            val tvNavHomeLabel = activity.findViewById<TextView>(R.id.tvNavHomeLabel)

            val ivNavOrderIcon = activity.findViewById<ImageView>(R.id.ivNavOrderIcon)
            val tvNavOrderLabel = activity.findViewById<TextView>(R.id.tvNavOrderLabel)

            val tvNavSellLabel = activity.findViewById<TextView>(R.id.tvNavSellLabel)

            val ivNavMessageIcon = activity.findViewById<ImageView>(R.id.ivNavMessageIcon)
            val tvNavMessageLabel = activity.findViewById<TextView>(R.id.tvNavMessageLabel)

            val ivNavAccountIcon = activity.findViewById<ImageView>(R.id.ivNavAccountIcon)
            val tvNavAccountLabel = activity.findViewById<TextView>(R.id.tvNavAccountLabel)

            val activeColor = Color.parseColor("#2563EB")
            val inactiveColor = Color.parseColor("#64748B")

            // Reset all tabs to inactive
            ivNavHomeIcon?.setColorFilter(inactiveColor)
            tvNavHomeLabel?.setTextColor(inactiveColor)

            ivNavOrderIcon?.setColorFilter(inactiveColor)
            tvNavOrderLabel?.setTextColor(inactiveColor)

            tvNavSellLabel?.setTextColor(inactiveColor)

            ivNavMessageIcon?.setColorFilter(inactiveColor)
            tvNavMessageLabel?.setTextColor(inactiveColor)

            ivNavAccountIcon?.setColorFilter(inactiveColor)
            tvNavAccountLabel?.setTextColor(inactiveColor)

            // Highlight active tab
            when (activeTab) {
                Tab.HOME -> {
                    ivNavHomeIcon?.setColorFilter(activeColor)
                    tvNavHomeLabel?.setTextColor(activeColor)
                }
                Tab.ORDER, Tab.CATEGORIES -> {
                    ivNavOrderIcon?.setColorFilter(activeColor)
                    tvNavOrderLabel?.setTextColor(activeColor)
                }
                Tab.SELL -> {
                    tvNavSellLabel?.setTextColor(activeColor)
                }
                Tab.MESSAGE -> {
                    ivNavMessageIcon?.setColorFilter(activeColor)
                    tvNavMessageLabel?.setTextColor(activeColor)
                }
                Tab.ACCOUNT -> {
                    ivNavAccountIcon?.setColorFilter(activeColor)
                    tvNavAccountLabel?.setTextColor(activeColor)
                }
            }

            // Set click listeners for custom navigation
            navHome.setOnClickListener {
                if (!isBuyer) return@setOnClickListener
                if (activeTab != Tab.HOME) {
                    val intent = Intent(activity, MainActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    activity.startActivity(intent)
                }
            }

            navOrder?.setOnClickListener {
                if (!isBuyer) return@setOnClickListener
                if (activeTab != Tab.ORDER && activeTab != Tab.CATEGORIES) {
                    val intent = Intent(activity, OrderDetailsCancellationActivity::class.java)
                    activity.startActivity(intent)
                }
            }

            navSell?.setOnClickListener {
                if (!isSeller) return@setOnClickListener
                val intent = Intent(activity, SellerHubActivity::class.java)
                activity.startActivity(intent)
            }

            navMessage?.setOnClickListener {
                if (activeTab != Tab.MESSAGE) {
                    val intent = Intent(activity, MessagingActivity::class.java)
                    activity.startActivity(intent)
                }
            }

            navAccount?.setOnClickListener {
                if (activeTab != Tab.ACCOUNT) {
                    val intent = Intent(activity, ProfileActivity::class.java)
                    activity.startActivity(intent)
                }
            }
        }
    }
}