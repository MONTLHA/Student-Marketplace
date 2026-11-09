
package com.example.smp_browse

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
//test
class CreateListingActivity : AppCompatActivity() {

    private val db by lazy { FirebaseFirestore.getInstance() }
    private val auth by lazy { FirebaseAuth.getInstance() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!AccountRoleManager.requireSeller(this)) return
        setContentView(R.layout.activity_create_listing)

        val title = findViewById<TextInputEditText>(R.id.etProductTitle)
        val description =
            findViewById<TextInputEditText>(R.id.etProductDescription)
        val price = findViewById<TextInputEditText>(R.id.etProductPrice)
        val stock = findViewById<TextInputEditText>(R.id.etStockQuantity)
        val imageUrl =
            findViewById<TextInputEditText>(R.id.etProductImageUrl)
        val category = findViewById<Spinner>(R.id.spProductCategory)
        val condition = findViewById<Spinner>(R.id.spProductCondition)
        val save = findViewById<Button>(R.id.btnSaveListing)

        save.setOnClickListener {
            val user = auth.currentUser
            if (user == null) {
                toast("Please sign in before creating a listing.")
                return@setOnClickListener
            }

            val productTitle = title.text.toString().trim()
            val productDescription = description.text.toString().trim()
            val productPrice = price.text.toString().toDoubleOrNull()
            val productStock = stock.text.toString().toIntOrNull()
            val image = imageUrl.text.toString().trim()

            if (productTitle.isBlank()) {
                title.error = "Enter a product title"
                return@setOnClickListener
            }
            if (productPrice == null || productPrice <= 0) {
                price.error = "Enter a valid price"
                return@setOnClickListener
            }
            if (productStock == null || productStock < 0) {
                stock.error = "Enter a valid stock quantity"
                return@setOnClickListener
            }

            save.isEnabled = false

            val ref = db.collection("products").document()
            val product = hashMapOf(
                "id" to ref.id,
                "title" to productTitle,
                "description" to productDescription,
                "price" to productPrice,
                "category" to category.selectedItem.toString(),
                "condition" to condition.selectedItem.toString(),
                "imageUrls" to if (image.isBlank()) emptyList<String>()
                else listOf(image),
                "sellerId" to user.uid,
                "sellerName" to (user.displayName ?: user.email ?: "Student Seller"),
                "stockQuantity" to productStock,
                "status" to if (productStock > 0) "available" else "out_of_stock",
                "createdAt" to System.currentTimeMillis(),
                "createdOn" to FieldValue.serverTimestamp()
            )

            ref.set(product)
                .addOnSuccessListener {
                    toast("Listing published successfully.")
                    finish()
                }
                .addOnFailureListener { error ->
                    save.isEnabled = true
                    toast("Could not save listing: ${error.localizedMessage}")
                }
        }
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
}
