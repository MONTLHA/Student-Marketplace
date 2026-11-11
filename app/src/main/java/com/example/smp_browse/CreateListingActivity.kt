package com.example.smp_browse

import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.content.FileProvider
import com.bumptech.glide.Glide
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.Response
import org.json.JSONObject
import java.io.File
import java.io.IOException

class CreateListingActivity : AppCompatActivity() {

    private val db by lazy { FirebaseFirestore.getInstance() }
    private val auth by lazy { FirebaseAuth.getInstance() }
    private val httpClient = OkHttpClient()

    private var selectedImageUri: Uri? = null
    private var pendingCameraUri: Uri? = null

    // The product being edited (null when creating a new listing)
    private var editingProduct: Product? = null

    // The current image URL(s) — either a new upload OR the original from Firestore
    private var currentImageUrl: String? = null

    private val pickFromGalleryLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            selectedImageUri = uri
            currentImageUrl = null // New image replaces any existing one
            showImagePreview(uri)
        }
    }

    private val takePhotoLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            selectedImageUri = uri
            currentImageUrl = null
            showImagePreview(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!AccountRoleManager.requireSeller(this)) return
        setContentView(R.layout.activity_create_listing)

        // Check if we're editing an existing listing
        editingProduct = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            intent.getSerializableExtra("EXTRA_EDIT_PRODUCT", Product::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getSerializableExtra("EXTRA_EDIT_PRODUCT") as? Product
        }

        val title = findViewById<TextInputEditText>(R.id.etProductTitle)
        val description = findViewById<TextInputEditText>(R.id.etProductDescription)
        val price = findViewById<TextInputEditText>(R.id.etProductPrice)
        val stock = findViewById<TextInputEditText>(R.id.etStockQuantity)
        val category = findViewById<Spinner>(R.id.spProductCategory)
        val condition = findViewById<Spinner>(R.id.spProductCondition)
        val save = findViewById<Button>(R.id.btnSaveListing)

        val cvImagePreview = findViewById<CardView>(R.id.cvImagePreview)
        val btnPickGallery = findViewById<Button>(R.id.btnPickGallery)
        val btnTakePhoto = findViewById<Button>(R.id.btnTakePhoto)

        // ---------- EDIT MODE: Pre-fill fields ----------
        editingProduct?.let { existing ->
            title.setText(existing.title)
            description.setText(existing.description)
            price.setText(existing.price.toString())
            stock.setText(existing.stockQuantity.toString())
            save.text = "Update Listing"

            // Try to pre-select the category and condition spinners
            preselectSpinnerItem(category, existing.category)
            preselectSpinnerItem(condition, existing.condition)

            // Show the existing image (if any)
            val existingImage = existing.imageUrls.firstOrNull()
            if (!existingImage.isNullOrBlank()) {
                currentImageUrl = existingImage
                Glide.with(this)
                    .load(existingImage)
                    .into(findViewById<ImageView>(R.id.ivImagePreview))
                findViewById<ImageView>(R.id.ivImagePreview).visibility = View.VISIBLE
                findViewById<LinearLayout>(R.id.llImagePickerPlaceholder).visibility = View.GONE
            }
        }

        btnPickGallery.setOnClickListener {
            pickFromGalleryLauncher.launch("image/*")
        }

        btnTakePhoto.setOnClickListener {
            val tempFile = File.createTempFile("camera_", ".jpg", cacheDir).apply {
                createNewFile()
            }
            val authority = "${packageName}.fileprovider"
            val uri = FileProvider.getUriForFile(this, authority, tempFile)
            pendingCameraUri = uri
            takePhotoLauncher.launch(uri)
        }

        cvImagePreview.setOnClickListener {
            pickFromGalleryLauncher.launch("image/*")
        }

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
            save.text = if (editingProduct != null) "Updating..." else "Publishing..."

            val imageUri = selectedImageUri
            if (imageUri != null) {
                // User picked a new image → upload to Cloudinary, then save
                uploadToCloudinary(
                    imageUri = imageUri,
                    onSuccess = { downloadUrl ->
                        saveListingToFirestore(
                            imageUrls = listOf(downloadUrl),
                            productTitle = productTitle,
                            productDescription = productDescription,
                            productPrice = productPrice,
                            productStock = productStock,
                            category = category.selectedItem.toString(),
                            condition = condition.selectedItem.toString(),
                            sellerId = user.uid,
                            sellerName = user.displayName ?: user.email ?: "Student Seller",
                            saveButton = save
                        )
                    },
                    onFailure = { error ->
                        save.isEnabled = true
                        save.text = if (editingProduct != null) "Update Listing" else "Publish Listing"
                        toast("Image upload failed: ${error.message}")
                    }
                )
            } else {
                // No new image → keep the existing image URL (or empty for new listings)
                val existingImages = currentImageUrl?.let { listOf(it) } ?: emptyList()
                saveListingToFirestore(
                    imageUrls = existingImages,
                    productTitle = productTitle,
                    productDescription = productDescription,
                    productPrice = productPrice,
                    productStock = productStock,
                    category = category.selectedItem.toString(),
                    condition = condition.selectedItem.toString(),
                    sellerId = user.uid,
                    sellerName = user.displayName ?: user.email ?: "Student Seller",
                    saveButton = save
                )
            }
        }
    }

    /**
     * Pre-selects a spinner item by its display text (case-insensitive).
     * If no match is found, leaves the default selection.
     */
    private fun preselectSpinnerItem(spinner: Spinner, value: String) {
        if (value.isBlank()) return
        for (i in 0 until spinner.count) {
            if (spinner.getItemAtPosition(i).toString().equals(value, ignoreCase = true)) {
                spinner.setSelection(i)
                return
            }
        }
    }

    private fun showImagePreview(uri: Uri) {
        findViewById<ImageView>(R.id.ivImagePreview).apply {
            setImageURI(uri)
            visibility = View.VISIBLE
        }
        findViewById<LinearLayout>(R.id.llImagePickerPlaceholder).visibility = View.GONE
    }

    /**
     * Uploads an image to Cloudinary using an unsigned upload preset.
     * Returns the secure_url via the onSuccess callback.
     */
    private fun uploadToCloudinary(
        imageUri: Uri,
        onSuccess: (String) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val cloudName = BuildConfig.CLOUDINARY_CLOUD_NAME
        val uploadPreset = BuildConfig.CLOUDINARY_UPLOAD_PRESET
        val url = "https://api.cloudinary.com/v1_1/$cloudName/image/upload"

        try {
            val inputStream = contentResolver.openInputStream(imageUri)
                ?: throw IOException("Could not open image URI")
            val tempFile = File.createTempFile("upload_", ".jpg", cacheDir).apply {
                inputStream.use { input ->
                    outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
            }

            val requestBody = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("upload_preset", uploadPreset)
                .addFormDataPart(
                    "file",
                    tempFile.name,
                    tempFile.asRequestBody("image/jpeg".toMediaType())
                )
                .build()

            val request = Request.Builder()
                .url(url)
                .post(requestBody)
                .build()

            httpClient.newCall(request).enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    runOnUiThread { onFailure(e) }
                }

                override fun onResponse(call: Call, response: Response) {
                    response.use { resp ->
                        val bodyString = resp.body?.string() ?: ""
                        if (!resp.isSuccessful) {
                            runOnUiThread {
                                onFailure(Exception("HTTP ${resp.code}: $bodyString"))
                            }
                            return
                        }
                        try {
                            val json = JSONObject(bodyString)
                            val secureUrl = json.getString("secure_url")
                            runOnUiThread { onSuccess(secureUrl) }
                        } catch (e: Exception) {
                            runOnUiThread { onFailure(e) }
                        }
                    }
                }
            })
        } catch (e: Exception) {
            onFailure(e)
        }
    }

    private fun saveListingToFirestore(
        imageUrls: List<String>,
        productTitle: String,
        productDescription: String,
        productPrice: Double,
        productStock: Int,
        category: String,
        condition: String,
        sellerId: String,
        sellerName: String,
        saveButton: Button
    ) {
        // If editing → use the existing document. Otherwise → create a new one.
        val ref = if (editingProduct != null) {
            db.collection("products").document(editingProduct!!.id)
        } else {
            db.collection("products").document()
        }

        val product = hashMapOf(
            "id" to ref.id,
            "title" to productTitle,
            "description" to productDescription,
            "price" to productPrice,
            "category" to category,
            "condition" to condition,
            "imageUrls" to imageUrls,
            "sellerId" to sellerId,
            "sellerName" to sellerName,
            "stockQuantity" to productStock,
            "status" to if (productStock > 0) "available" else "out_of_stock",
            "createdAt" to (editingProduct?.let { System.currentTimeMillis() } ?: System.currentTimeMillis()),
            "createdOn" to FieldValue.serverTimestamp()
        )

        ref.set(product)
            .addOnSuccessListener {
                toast(if (editingProduct != null) "Listing updated." else "Listing published successfully.")
                finish()
            }
            .addOnFailureListener { error ->
                saveButton.isEnabled = true
                saveButton.text = if (editingProduct != null) "Update Listing" else "Publish Listing"
                toast("Could not save listing: ${error.localizedMessage}")
            }
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
}