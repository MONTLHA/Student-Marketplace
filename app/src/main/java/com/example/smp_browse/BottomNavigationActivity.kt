package com.example.smp_browse

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

class BottomNavigationActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!AccountRoleManager.requireAccount(this)) return
        setContentView(R.layout.activity_bottom_navigation)
        val activeTab = if (AccountRoleManager.cachedRole(this) == AccountRoleManager.SELLER) {
            BottomNavigationHelper.Tab.SELL
        } else {
            BottomNavigationHelper.Tab.HOME
        }
        BottomNavigationHelper.setupBottomNavigation(this, activeTab)
    }
}