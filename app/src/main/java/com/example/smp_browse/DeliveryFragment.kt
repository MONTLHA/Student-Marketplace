package com.example.smp_browse

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText

class DeliveryFragment : Fragment() {

    // We'll cache the current DeliveryInfo here so the Payment step can read it later
    companion object {
        var currentDeliveryInfo: DeliveryInfo? = null
    }

    private lateinit var etFullName: TextInputEditText
    private lateinit var actvBuilding: AutoCompleteTextView
    private lateinit var etRoomNumber: TextInputEditText
    private lateinit var etPhone: TextInputEditText
    private lateinit var etInstructions: TextInputEditText

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_delivery, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        etFullName = view.findViewById(R.id.etFullName)
        actvBuilding = view.findViewById(R.id.actvBuilding)
        etRoomNumber = view.findViewById(R.id.etRoomNumber)
        etPhone = view.findViewById(R.id.etPhone)
        etInstructions = view.findViewById(R.id.etInstructions)

        val tvDeliveryTotal = view.findViewById<TextView>(R.id.tvDeliveryTotal)
        val btnContinueToPayment = view.findViewById<MaterialButton>(R.id.btnContinueToPayment)

        // Populate the "Order Total" at the bottom
        val subtotal = CartManager.getSubtotal()
        val platformFee = subtotal * 0.015
        val total = subtotal + platformFee
        tvDeliveryTotal.text = "R%.2f".format(total)

        // Setup the building dropdown
        val buildings = listOf(
            "North Campus Residence Hall A",
            "North Campus Residence Hall B",
            "South Campus Residence Hall",
            "East Campus Residence Hall",
            "West Campus Residence Hall",
            "Engineering Quad",
            "Library Annex"
        )
        val buildingAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            buildings
        )
        actvBuilding.setAdapter(buildingAdapter)

        // If the user has already filled in this form, keep their input.
// Otherwise, pre-fill from CurrentUser.
        currentDeliveryInfo?.let { saved ->
            etFullName.setText(saved.fullName)
            actvBuilding.setText(saved.building, false)
            etRoomNumber.setText(saved.roomNumber)
            etPhone.setText(saved.phone)
            etInstructions.setText(saved.instructions)
        } ?: run {
            // No saved delivery info — use the logged-in user's name as default
            etFullName.setText(CurrentUser.get().displayName)
        }

        // Continue to payment
        btnContinueToPayment.setOnClickListener {
            val deliveryInfo = DeliveryInfo(
                fullName = etFullName.text.toString().trim(),
                building = actvBuilding.text.toString().trim(),
                roomNumber = etRoomNumber.text.toString().trim(),
                phone = etPhone.text.toString().trim(),
                instructions = etInstructions.text.toString().trim()
            )

            if (!deliveryInfo.isValid()) {
                Toast.makeText(
                    requireContext(),
                    "Please fill in your name, building, and phone number.",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                currentDeliveryInfo = deliveryInfo
                (requireActivity() as CheckoutActivity).goToStep(3)
            }
        }
    }
}