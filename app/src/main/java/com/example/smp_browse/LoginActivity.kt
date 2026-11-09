package com.example.smp_browse

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore

class LoginActivity : AuthActivityBase() {

    private val db by lazy { FirebaseFirestore.getInstance() }
    private lateinit var credentialManager: CredentialManager
//test
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

    val currentUser = auth.currentUser

    if (currentUser != null) {
        val userEmail = currentUser.email.orEmpty()

        if (currentUser.isEmailVerified &&
            userEmail.lowercase().endsWith(".edu.za")
        ) {
            openRoleBasedScreen()
            return
        } else {
            auth.signOut()
        }
    }

        credentialManager = CredentialManager.create(this)

        val email = findViewById<EditText>(R.id.etLoginEmail)
        val password = findViewById<EditText>(R.id.etLoginPassword)
        val login = findViewById<Button>(R.id.btnLogin)
        val googleButton = findViewById<Button>(R.id.btnGoogleSignIn)
        val progress = findViewById<ProgressBar>(R.id.pbLogin)

        findViewById<TextView>(R.id.tvLoginBack).setOnClickListener {
            finish()
        }

        findViewById<TextView>(R.id.tvGoToRegister).setOnClickListener {
            openScreen(RegisterActivity::class.java)
        }

        findViewById<TextView>(R.id.tvForgotPassword).setOnClickListener {
            openScreen(ForgotPasswordActivity::class.java)
        }

        login.setOnClickListener {
            val emailText = email.text.toString().trim()
            val passwordText = password.text.toString()

            when {
                !Patterns.EMAIL_ADDRESS.matcher(emailText).matches() ->
                    email.error = "Enter a valid email"

                !emailText.lowercase().endsWith(".edu.za") ->
                    email.error = "Only .edu.za student email addresses are allowed"

                passwordText.isBlank() ->
                    password.error = "Enter your password"

                else -> {
                    setBusy(true, progress, login, email, password)

                    auth.signInWithEmailAndPassword(emailText, passwordText)
                        .addOnCompleteListener(this) { task ->
                            if (!task.isSuccessful) {
                                setBusy(false, progress, login, email, password)
                                showMessage(
                                    friendlyAuthError(task.exception?.message)
                                )
                                return@addOnCompleteListener
                            }

                            auth.currentUser?.reload()
                                ?.addOnCompleteListener(this) {
                                    setBusy(false, progress, login, email, password)

                                    if (auth.currentUser?.isEmailVerified == true) {
                                        openRoleBasedScreen()
                                    } else {
                                        startActivity(
                                            Intent(
                                                this,
                                                VerifyEmailActivity::class.java
                                            )
                                        )
                                        showMessage(
                                            "Please verify your email before continuing."
                                        )
                                    }
                                }
                        }
                }
            }
        }

        googleButton.setOnClickListener {
            signInWithGoogle(progress, login, googleButton, email, password)
        }
    }

    private fun signInWithGoogle(
        progress: ProgressBar,
        login: Button,
        googleButton: Button,
        email: EditText,
        password: EditText
    ) {
        setBusy(true, progress, login, email, password)
        googleButton.isEnabled = false

        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(getString(R.string.default_web_client_id))
            .setAutoSelectEnabled(false)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        credentialManager.getCredentialAsync(
            this,
            request,
            android.os.CancellationSignal(),
            ContextCompat.getMainExecutor(this),
            object : androidx.credentials.CredentialManagerCallback<
                    androidx.credentials.GetCredentialResponse,
                    GetCredentialException
                    > {
                override fun onResult(result: androidx.credentials.GetCredentialResponse) {
                    try {
                        val googleCredential =
                            GoogleIdTokenCredential.createFrom(
                                result.credential.data
                            )

                        val firebaseCredential =
                            GoogleAuthProvider.getCredential(
                                googleCredential.idToken,
                                null
                            )

                        auth.signInWithCredential(firebaseCredential)
                            .addOnCompleteListener(this@LoginActivity) { task ->
                                if (!task.isSuccessful) {
                                    resetGoogleBusy(
                                        progress, login, googleButton, email, password
                                    )
                                    showMessage(
                                        friendlyAuthError(task.exception?.message)
                                    )
                                    return@addOnCompleteListener
                                }

                                val user = auth.currentUser
                                if (user == null) {
                                    resetGoogleBusy(
                                        progress, login, googleButton, email, password
                                    )
                                    showMessage("Unable to retrieve your Google account.")
                                    return@addOnCompleteListener
                                }

                                val userEmail = user.email.orEmpty()

                                if (!userEmail.lowercase().endsWith(".edu.za")) {
                                    auth.signOut()
                                    resetGoogleBusy(
                                        progress, login, googleButton, email, password
                                    )
                                    showMessage("Only .edu.za student Google accounts are allowed.")
                                    return@addOnCompleteListener
                                }

                                if (!Patterns.EMAIL_ADDRESS.matcher(userEmail).matches()) {
                                    auth.signOut()
                                    resetGoogleBusy(
                                        progress, login, googleButton, email, password
                                    )
                                    showMessage("Unable to retrieve a valid email address.")
                                    return@addOnCompleteListener
                                }

                                loadOrCreateUserProfile(
                                    user.uid,
                                    user.displayName.orEmpty(),
                                    userEmail,
                                    progress,
                                    login,
                                    googleButton,
                                    email,
                                    password
                                )
                            }
                    } catch (e: Exception) {
                        resetGoogleBusy(
                            progress, login, googleButton, email, password
                        )
                        showMessage("Could not read your Google account. Try again.")
                    }
                }

                override fun onError(e: GetCredentialException) {
                    android.util.Log.e("GoogleSignIn", "Credential request failed", e)
                    resetGoogleBusy(
                        progress, login, googleButton, email, password
                    )
                    showMessage("Google Sign-In cancelled or failed: ${e.message}")
                }
            }
        )
    }

    private fun loadOrCreateUserProfile(
        uid: String,
        name: String,
        emailAddress: String,
        progress: ProgressBar,
        login: Button,
        googleButton: Button,
        emailField: EditText,
        passwordField: EditText
    ) {
        db.collection("users").document(uid).get()
            .addOnSuccessListener { document ->
                val existingRole = document.getString("role")

                if (existingRole == "buyer" || existingRole == "seller") {
                    resetGoogleBusy(
                        progress, login, googleButton, emailField, passwordField
                    )
                    openRoleBasedScreen()
                } else {
                    askForRole { selectedRole ->
                        val userData = hashMapOf(
                            "uid" to uid,
                            "fullName" to name,
                            "email" to emailAddress,
                            "role" to selectedRole
                        )

                        db.collection("users").document(uid)
                            .set(userData)
                            .addOnSuccessListener {
                                resetGoogleBusy(
                                    progress, login, googleButton,
                                    emailField, passwordField
                                )
                                openRoleBasedScreen()
                            }
                            .addOnFailureListener { error ->
                                resetGoogleBusy(
                                    progress, login, googleButton,
                                    emailField, passwordField
                                )
                                showMessage(
                                    "Could not save your profile: ${error.message}"
                                )
                            }
                    }
                }
            }
            .addOnFailureListener { error ->
                resetGoogleBusy(
                    progress, login, googleButton, emailField, passwordField
                )
                showMessage("Could not load your profile: ${error.message}")
            }
    }

    private fun askForRole(onSelected: (String) -> Unit) {
        val group = RadioGroup(this).apply {
            orientation = RadioGroup.VERTICAL
            setPadding(40, 16, 40, 8)
        }

        val buyer = RadioButton(this).apply {
            text = getString(R.string.role_buyer)
            id = android.view.View.generateViewId()
        }

        val seller = RadioButton(this).apply {
            text = getString(R.string.role_seller)
            id = android.view.View.generateViewId()
        }

        group.addView(buyer)
        group.addView(seller)
        group.check(buyer.id)

        val dialog = AlertDialog.Builder(this)
            .setTitle(getString(R.string.choose_account_type))
            .setMessage(getString(R.string.role_selection_message))
            .setView(group)
            .setCancelable(false)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Continue", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val role = when (group.checkedRadioButtonId) {
                    buyer.id -> "buyer"
                    seller.id -> "seller"
                    else -> ""
                }

                if (role.isBlank()) {
                    Toast.makeText(
                        this, getString(R.string.select_role_error), Toast.LENGTH_SHORT
                    ).show()
                } else {
                    dialog.dismiss()
                    onSelected(role)
                }
            }
        }

        dialog.show()
    }

    private fun isInstitutionalEmail(email: String): Boolean {
        val domain = email.substringAfterLast('@', "").lowercase()
        return domain.endsWith(".edu.za")
    }

    private fun resetGoogleBusy(
        progress: ProgressBar,
        login: Button,
        googleButton: Button,
        email: EditText,
        password: EditText
    ) {
        setBusy(false, progress, login, email, password)
        googleButton.isEnabled = true
    }


    private fun openRoleBasedScreen() {
        val user = auth.currentUser

        if (user == null) {
            showMessage("Please sign in again.")
            return
        }

        db.collection("users").document(user.uid).get()
            .addOnSuccessListener { document ->
                when (document.getString("role")) {
                    "seller" -> {
                        AccountRoleManager.cacheRole(this, AccountRoleManager.SELLER)
                        startActivity(
                            Intent(this, SellerHubActivity::class.java)
                        )
                        finish()
                    }

                    "buyer" -> {
                        AccountRoleManager.cacheRole(this, AccountRoleManager.BUYER)
                        startActivity(
                            Intent(this, MainActivity::class.java)
                        )
                        finish()
                    }

                    else -> {
                        showMessage(
                            "Your account role could not be found. Please contact support."
                        )
                    }
                }
            }
            .addOnFailureListener { error ->
                android.util.Log.e(
                    "RoleNavigation",
                    "Failed to load user role",
                    error
                )
                showMessage("Could not load your account. Please try again.")
            }
    }
}
