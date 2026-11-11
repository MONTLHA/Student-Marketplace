package com.example.smp_browse

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton

class OrderReviewFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_order_review, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val rvReviewItems = view.findViewById<RecyclerView>(R.id.rvReviewItems)
        val tvReviewItemCount = view.findViewById<TextView>(R.id.tvReviewItemCount)
        val tvReviewSubtotal = view.findViewById<TextView>(R.id.tvReviewSubtotal)
        val tvReviewPlatformFee = view.findViewById<TextView>(R.id.tvReviewPlatformFee)
        val tvReviewTotal = view.findViewById<TextView>(R.id.tvReviewTotal)
        val btnProceedToDelivery = view.findViewById<MaterialButton>(R.id.btnProceedToDelivery)

        // Set up the RecyclerView with the same CartAdapter
        rvReviewItems.layoutManager = LinearLayoutManager(requireContext())
        rvReviewItems.adapter = CartAdapter(
            CartManager.cartItems,
            onDeleteClick = { cartItem ->
                CartManager.removeFromCart(cartItem)
                updateTotals(tvReviewItemCount, tvReviewSubtotal, tvReviewPlatformFee, tvReviewTotal)
                rvReviewItems.adapter?.notifyDataSetChanged()
                // If cart becomes empty, close the checkout activity
                if (CartManager.cartItems.isEmpty()) {
                    requireActivity().finish()
                }
            },
            onIncreaseClick = { cartItem ->
                if (CartManager.incrementQuantity(cartItem)) {
                    updateTotals(tvReviewItemCount, tvReviewSubtotal, tvReviewPlatformFee, tvReviewTotal)
                    rvReviewItems.adapter?.notifyDataSetChanged()
                } else {
                    Toast.makeText(
                        requireContext(),
                        "Only ${cartItem.product.stockQuantity} available for this item.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },
            onDecreaseClick = { cartItem ->
                CartManager.decrementQuantity(cartItem)
                updateTotals(tvReviewItemCount, tvReviewSubtotal, tvReviewPlatformFee, tvReviewTotal)
                rvReviewItems.adapter?.notifyDataSetChanged()
                if (CartManager.cartItems.isEmpty()) {
                    requireActivity().finish()
                }
            }
        )

        updateTotals(tvReviewItemCount, tvReviewSubtotal, tvReviewPlatformFee, tvReviewTotal)

        btnProceedToDelivery.setOnClickListener {
            (requireActivity() as CheckoutActivity).goToStep(2)
        }
    }

    private fun updateTotals(
        tvCount: TextView,
        tvSubtotal: TextView,
        tvPlatformFee: TextView,
        tvTotal: TextView
    ) {
        val subtotal = CartManager.getSubtotal()
        val platformFee = subtotal * 0.015
        val total = subtotal + platformFee
        val itemCount = CartManager.getLineItemCount()

        tvCount.text = "Items ($itemCount)"
        tvSubtotal.text = "R%.2f".format(subtotal)
        tvPlatformFee.text = "R%.2f".format(platformFee)
        tvTotal.text = "R%.2f".format(total)
    }
}