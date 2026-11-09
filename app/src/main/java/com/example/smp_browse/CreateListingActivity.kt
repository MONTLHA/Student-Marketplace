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

    private val pickFromGalleryLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            selectedImageUri = uri
            showImagePreview(uri)
        }
    }

    private val takePhotoLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            selectedImageUri = uri
            showImagePreview(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!AccountRoleManager.requireSeller(this)) return
        setContentView(R.layout.activity_create_listing)

        val title = findViewById<TextInputEditText>(R.id.etProductTitle)
        val description = findViewById<TextInputEditText>(R.id.etProductDescription)
        val price = findViewById<TextInputEditText>(R.id.etProductPrice)
        val stock = findViewById<TextInputEditText>(R.id.etStockQuantity)
        val category = findViewById<Spinner>(R.id.spProductCategory)
        val condition = findViewById<Spinner>(R.id.spProductCondition)
        val save = findViewById<Button>(R.id.btnSaveListing)

        val cvImagePreview = findViewById<CardView>(R.id.cvImagePreview)
        //val ivImagePreview = findViewById<ImageView>(R.id.ivImagePreview)
        //val llPlaceholder = findViewById<LinearLayout>(R.id.llImagePickerPlaceholder)
        val btnPickGallery = findViewById<Button>(R.id.btnPickGallery)
        val btnTakePhoto = findViewById<Button>(R.id.btnTakePhoto)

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
            takePhotoLauncher.launch(uri)   // <-- uri is non-null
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
            save.text = "Publishing..."

            val imageUri = selectedImageUri
            if (imageUri != null) {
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
                        save.text = "Publish Listing"
                        toast("Image upload failed: ${error.message}")
                    }
                )
            } else {
                saveListingToFirestore(
                    imageUrls = emptyList(),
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
            // Read the image from the Uri into a temp file
            val inputStream = contentResolver.openInputStream(imageUri)
                ?: throw IOException("Could not open image URI")
            val tempFile = File.createTempFile("upload_", ".jpg", cacheDir).apply {
                inputStream.use { input ->
                    outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
            }

            // Build the multipart body with the "file" field and "upload_preset" field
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
        val ref = db.collection("products").document()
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
            "createdAt" to System.currentTimeMillis(),
            "createdOn" to FieldValue.serverTimestamp()
        )

        ref.set(product)
            .addOnSuccessListener {
                toast("Listing published successfully.")
                finish()
            }
            .addOnFailureListener { error ->
                saveButton.isEnabled = true
                saveButton.text = "Publish Listing"
                toast("Could not save listing: ${error.localizedMessage}")
            }
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
}