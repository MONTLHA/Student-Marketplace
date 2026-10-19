package com.example.smp_browse

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

class MessagingActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_messaging)

        BottomNavigationHelper.setupBottomNavigation(this, BottomNavigationHelper.Tab.MESSAGE)
    }
}
