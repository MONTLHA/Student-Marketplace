package com.example.smp_browse

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.google.android.material.appbar.MaterialToolbar

class CheckoutActivity : AppCompatActivity() {

    // Reference to the stepper views
    private lateinit var step1Circle: TextView
    private lateinit var step2Circle: TextView
    private lateinit var step3Circle: TextView
    private lateinit var step1Label: TextView
    private lateinit var step2Label: TextView
    private lateinit var step3Label: TextView
    private lateinit var line1: android.view.View
    private lateinit var line2: android.view.View

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!AccountRoleManager.requireBuyer(this)) return
        setContentView(R.layout.activity_checkout)

        BottomNavigationHelper.setupBottomNavigation(this, BottomNavigationHelper.Tab.HOME)

        // Toolbar back button
        val toolbar = findViewById<MaterialToolbar>(R.id.checkoutToolbar)
        toolbar.setNavigationOnClickListener {
            // If we're deeper than the review step, go back a step.
            // Otherwise, finish the activity.
            if (supportFragmentManager.backStackEntryCount > 0) {
                supportFragmentManager.popBackStack()
            } else {
                finish()
            }
        }

        // Cache the stepper views
        step1Circle = findViewById(R.id.step1Circle)
        step2Circle = findViewById(R.id.step2Circle)
        step3Circle = findViewById(R.id.step3Circle)
        step1Label = findViewById(R.id.step1Label)
        step2Label = findViewById(R.id.step2Label)
        step3Label = findViewById(R.id.step3Label)
        line1 = findViewById(R.id.line1)
        line2 = findViewById(R.id.line2)

        // If this is the first time creating, load the Review fragment.
        if (savedInstanceState == null) {
            loadFragment(OrderReviewFragment(), addToBackStack = false)
            updateStepper(1)
        }
    }

    /**
     * Swaps the fragment in the container.
     */
    private fun loadFragment(fragment: Fragment, addToBackStack: Boolean = true) {
        val transaction = supportFragmentManager.beginTransaction()
            .replace(R.id.checkoutFragmentContainer, fragment)
        if (addToBackStack) transaction.addToBackStack(null)
        transaction.commit()
    }

    /**
     * Call this from fragments to navigate to the next step.
     */
    fun goToStep(step: Int) {
        when (step) {
            2 -> {
                loadFragment(DeliveryFragment())
                updateStepper(2)
            }
            3 -> {
                loadFragment(PaymentFragment())
                updateStepper(3)
            }
        }
    }

    /**
     * Updates the stepper visuals based on which step we're on.
     * 1 = Review, 2 = Delivery, 3 = Payment
     */
    private fun updateStepper(currentStep: Int) {
        // Reset all to inactive
        setStepInactive(step1Circle, step1Label)
        setStepInactive(step2Circle, step2Label)
        setStepInactive(step3Circle, step3Label)
        line1.setBackgroundColor(0xFFE5E7EB.toInt())
        line2.setBackgroundColor(0xFFE5E7EB.toInt())

        // Activate the current step and all previous steps
        if (currentStep >= 1) setStepActive(step1Circle, step1Label)
        if (currentStep >= 2) {
            setStepActive(step2Circle, step2Label)
            line1.setBackgroundColor(0xFF2563EB.toInt())
        }
        if (currentStep >= 3) {
            setStepActive(step3Circle, step3Label)
            line2.setBackgroundColor(0xFF2563EB.toInt())
        }
    }

    private fun setStepActive(circle: TextView, label: TextView) {
        circle.setBackgroundResource(R.drawable.circle_step_active)
        circle.setTextColor(0xFFFFFFFF.toInt())
        label.setTextColor(0xFF2563EB.toInt())
        label.setTypeface(null, android.graphics.Typeface.BOLD)
    }

    private fun setStepInactive(circle: TextView, label: TextView) {
        circle.setBackgroundResource(R.drawable.circle_step_inactive)
        circle.setTextColor(0xFF6B7280.toInt())
        label.setTextColor(0xFF6B7280.toInt())
        label.setTypeface(null, android.graphics.Typeface.NORMAL)
    }
}