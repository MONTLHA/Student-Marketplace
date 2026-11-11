package com.example.smp_browse

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.google.android.material.card.MaterialCardView
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class PaymentFragment : Fragment() {

    private lateinit var rbCard: RadioButton
    private lateinit var rbCampusCredit: RadioButton
    private lateinit var cvCardOption: MaterialCardView
    private lateinit var cvCampusCredit: MaterialCardView
    private lateinit var llCardFields: LinearLayout

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_payment, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        rbCard = view.findViewById(R.id.rbCard)
        rbCampusCredit = view.findViewById(R.id.rbCampusCredit)
        cvCardOption = view.findViewById(R.id.cvCardOption)
        cvCampusCredit = view.findViewById(R.id.cvCampusCredit)
        llCardFields = view.findViewById(R.id.llCardFields)

        // Find views
        val rbCard = view.findViewById<RadioButton>(R.id.rbCard)
        val rbCampusCredit = view.findViewById<RadioButton>(R.id.rbCampusCredit)
        val cvCardOption = view.findViewById<com.google.android.material.card.MaterialCardView>(R.id.cvCardOption)
        val cvCampusCredit = view.findViewById<com.google.android.material.card.MaterialCardView>(R.id.cvCampusCredit)
        val llCardFields = view.findViewById<LinearLayout>(R.id.llCardFields)

        val tvPaymentTotal = view.findViewById<TextView>(R.id.tvPaymentTotal)
        val tvPaymentSubtotal = view.findViewById<TextView>(R.id.tvPaymentSubtotal)
        val tvPaymentFee = view.findViewById<TextView>(R.id.tvPaymentFee)
        val btnPlaceOrder = view.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnPlaceOrder)

        // Set the totals
        val subtotal = CartManager.getSubtotal()
        val platformFee = subtotal * 0.015
        val total = subtotal + platformFee

        tvPaymentSubtotal.text = "R%.2f".format(subtotal)
        tvPaymentFee.text = "R%.2f".format(platformFee)
        tvPaymentTotal.text = "R%.2f".format(total)

        // Default to Card selected
        llCardFields.visibility = View.VISIBLE

        // Card Option Click
        cvCardOption.setOnClickListener {
            rbCard.isChecked = true
            rbCampusCredit.isChecked = false
            llCardFields.visibility = View.VISIBLE
            cvCardOption.strokeColor = 0xFF1D4ED8.toInt() // Blue
            cvCampusCredit.strokeColor = 0xFFE2E8F0.toInt() // Gray
        }

        // Campus Credit Click
        cvCampusCredit.setOnClickListener {
            rbCard.isChecked = false
            rbCampusCredit.isChecked = true
            llCardFields.visibility = View.GONE
            cvCampusCredit.strokeColor = 0xFF1D4ED8.toInt() // Blue
            cvCardOption.strokeColor = 0xFFE2E8F0.toInt() // Gray
        }

        // Place Order Click
        btnPlaceOrder.setOnClickListener {
            placeOrder()
        }
    }

    private fun placeOrder() {
        val delivery = DeliveryFragment.currentDeliveryInfo
        if (delivery == null) {
            Toast.makeText(requireContext(), "Missing delivery info.", Toast.LENGTH_SHORT).show()
            return
        }

        if (CartManager.cartItems.isEmpty()) {
            Toast.makeText(requireContext(), "Your cart is empty.", Toast.LENGTH_SHORT).show()
            return
        }

        val paymentMethod = if (rbCard.isChecked) "card" else "campus_credit"
        val subtotal = CartManager.getSubtotal()
        val platformFee = subtotal * 0.015
        val total = subtotal + platformFee

        // Snapshot the cart items before clearing
        val itemsSnapshot = CartManager.cartItems.map { it.copy() }

        val newOrder = Order(
            buyerId = FirebaseAuth.getInstance().currentUser?.uid ?: "guest",
            items = itemsSnapshot,
            subtotal = subtotal,
            platformFee = platformFee,
            total = total,
            delivery = delivery,
            paymentMethod = paymentMethod,
            status = "pending"
        )

        // Write the order to Firestore
        val db = FirebaseFirestore.getInstance()
        db.collection("orders")
            .add(newOrder)
            .addOnSuccessListener { docRef ->
                android.util.Log.d("OrderFlow", "Order saved. Doc ID = ${docRef.id}")

                // Mark products as sold
                itemsSnapshot.forEach { cartItem ->
                    db.collection("products")
                        .document(cartItem.product.id)
                        .update("status", "sold")
                        .addOnFailureListener { e ->
                            android.util.Log.e("OrderFlow", "Failed to mark sold: ${cartItem.product.id}", e)
                        }
                }

                // Clear the cart
                CartManager.clearCart()

                // Launch the confirmation screen
                android.util.Log.d("OrderFlow", "Launching confirmation screen")
                val confirmationIntent = android.content.Intent(
                    requireContext(),
                    OrderConfirmationActivity::class.java
                ).apply {
                    putExtra("EXTRA_ORDER_ID", docRef.id)
                    putExtra("EXTRA_ORDER_TOTAL", total)
                    putExtra("EXTRA_ORDER_BUILDING", delivery.building)
                    putExtra("EXTRA_ORDER_ROOM", delivery.roomNumber)
                }
                startActivity(confirmationIntent)
                requireActivity().finishAffinity()
                android.util.Log.d("OrderFlow", "Done")
            }
            .addOnFailureListener { e ->
                android.util.Log.e("OrderFlow", "Order failed", e)
                Toast.makeText(
                    requireContext(),
                    "Failed to place order: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }
}