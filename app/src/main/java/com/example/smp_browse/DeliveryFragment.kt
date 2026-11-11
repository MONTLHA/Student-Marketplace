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
    private lateinit var etBuilding: AutoCompleteTextView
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

        // 1. Find all views
        etFullName = view.findViewById(R.id.etFullName)
        etBuilding = view.findViewById(R.id.etBuilding)
        etRoomNumber = view.findViewById(R.id.etRoomNumber)
        etPhone = view.findViewById(R.id.etPhone)
        etInstructions = view.findViewById(R.id.etInstructions)

        val tvDeliveryTotal = view.findViewById<TextView>(R.id.tvDeliveryTotal)
        val btnContinueToPayment = view.findViewById<MaterialButton>(R.id.btnContinueToPayment)

        // 2. Populate the "Order Total" at the bottom
        val subtotal = CartManager.getSubtotal()
        val platformFee = subtotal * 0.015
        val total = subtotal + platformFee
        tvDeliveryTotal.text = "R%.2f".format(total)

        // 3. Setup the building dropdown (suggestions + free text)
        val buildings = listOf(
            "NorthField Building",
            "P1 Parking Area",
            "P2 Glass Area",
            "Lecturer Room LR",
            "Computer Lab",
            "Main Entrance",
            "2nd Entrance Near PnP",
            "Reception",
            "Finance Area",
            "Level 12",
            "Cyber Lab",
            "Library"
        )
        val buildingAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            buildings
        )
        etBuilding.setAdapter(buildingAdapter)

        // Show the dropdown when they tap the field
        etBuilding.setOnClickListener {
            etBuilding.showDropDown()
        }

        // 4. Pre-fill logic
        val savedInfo = currentDeliveryInfo
        if (savedInfo != null) {
            // User already filled this in — keep their input
            etFullName.setText(savedInfo.fullName)
            etBuilding.setText(savedInfo.building, false) // 'false' prevents auto-filtering the dropdown
            etRoomNumber.setText(savedInfo.roomNumber)
            etPhone.setText(savedInfo.phone)
            etInstructions.setText(savedInfo.instructions)
        } else {
            // No saved info — use the logged-in user's name as default
            etFullName.setText(CurrentUser.get().displayName)
        }

        // 5. Continue to payment
        btnContinueToPayment.setOnClickListener {
            val deliveryInfo = DeliveryInfo(
                fullName = etFullName.text.toString().trim(),
                building = etBuilding.text.toString().trim(),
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