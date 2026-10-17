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

        val tvPaymentTotal = view.findViewById<TextView>(R.id.tvPaymentTotal)
        val btnPlaceOrder = view.findViewById<MaterialButton>(R.id.btnPlaceOrder)

        // Set the total at the bottom
        val subtotal = CartManager.getSubtotal()
        val platformFee = subtotal * 0.015
        val total = subtotal + platformFee
        tvPaymentTotal.text = "R%.2f".format(total)

        // Default to Card selected, so card fields show
        llCardFields.visibility = View.VISIBLE

        // Radio button / card click logic
        cvCardOption.setOnClickListener {
            rbCard.isChecked = true
            rbCampusCredit.isChecked = false
            llCardFields.visibility = View.VISIBLE
            cvCardOption.strokeColor = 0xFF2563EB.toInt()
            cvCampusCredit.strokeColor = 0xFFE5E7EB.toInt()
        }

        cvCampusCredit.setOnClickListener {
            rbCard.isChecked = false
            rbCampusCredit.isChecked = true
            llCardFields.visibility = View.GONE
            cvCampusCredit.strokeColor = 0xFF2563EB.toInt()
            cvCardOption.strokeColor = 0xFFE5E7EB.toInt()
        }

        // Place order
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

        // Create the order object. We snapshot cartItems so we don't lose them when we clear the cart.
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

        // Write to Firestore
        val db = FirebaseFirestore.getInstance()
        db.collection("orders")
            .add(newOrder)
            .addOnSuccessListener { docRef ->
                val generatedOrderId = docRef.id
                docRef.update("orderId", generatedOrderId)

                // Update each product to "sold"
                itemsSnapshot.forEach { cartItem ->
                    if (cartItem.product.id.isNotBlank()) {
                        db.collection("products")
                            .document(cartItem.product.id)
                            .update("status", "sold")
                    }
                }

                // Clear the cart
                CartManager.clearCart()

                // Show success
                Toast.makeText(
                    requireContext(),
                    "Order placed! Order #${generatedOrderId.takeLast(6).uppercase()}",
                    Toast.LENGTH_LONG
                ).show()

                // Launch Order Details Cancellation activity with orderId
                val intent = android.content.Intent(requireContext(), OrderDetailsCancellationActivity::class.java).apply {
                    putExtra("ORDER_ID", generatedOrderId)
                }
                startActivity(intent)

                // Close the whole checkout flow
                requireActivity().finish()
            }
            .addOnFailureListener { e ->
                Toast.makeText(
                    requireContext(),
                    "Failed to place order: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }
}