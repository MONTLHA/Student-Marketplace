
package com.example.smp_browse

import android.os.Bundle
import android.util.Patterns
import android.content.Intent
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView

class RegisterActivity : AuthActivityBase() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        val fullName = findViewById<EditText>(R.id.etFullName)
        val email = findViewById<EditText>(R.id.etRegisterEmail)
        val password = findViewById<EditText>(R.id.etRegisterPassword)
        val register = findViewById<Button>(R.id.btnRegister)
        val loginLink = findViewById<TextView>(R.id.tvGoToLogin)
        val progress = findViewById<ProgressBar>(R.id.pbRegister)

        findViewById<TextView>(R.id.tvRegisterBack).setOnClickListener {
            finish()
        }

        loginLink.setOnClickListener {
            openScreen(LoginActivity::class.java)
        }

        register.setOnClickListener {
            val name = fullName.text.toString().trim()
            val emailText = email.text.toString().trim()
            val passwordText = password.text.toString()

            when {
                name.isBlank() ->
                    fullName.error = "Enter your full name"

                !Patterns.EMAIL_ADDRESS.matcher(emailText).matches() ->
                    email.error = "Enter a valid email"

                !isInstitutionalEmail(emailText) ->
                    email.error = "Use an institutional email address"

                passwordText.length < 6 ->
                    password.error = "Use at least 6 characters"

                else -> createAccount(
                    name, emailText, passwordText,
                    register, progress, fullName, email, password
                )
            }
        }
    }

    private fun isInstitutionalEmail(email: String): Boolean {
        val domain = email.substringAfterLast('@', "").lowercase()
        return domain.endsWith(".edu") ||
                domain.endsWith(".ac.za") ||
                domain.endsWith(".edu.za")
    }

    private fun createAccount(
        name: String,
        email: String,
        password: String,
        button: Button,
        progress: ProgressBar,
        fullName: EditText,
        emailField: EditText,
        passwordField: EditText
    ) {
        setBusy(true, progress, button, fullName, emailField, passwordField)

        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->

                if (!task.isSuccessful) {
                    setBusy(
                        false, progress, button,
                        fullName, emailField, passwordField
                    )
                    showMessage(friendlyAuthError(task.exception?.message))
                    return@addOnCompleteListener
                }

                val user = auth.currentUser

                if (user == null) {
                    setBusy(
                        false, progress, button,
                        fullName, emailField, passwordField
                    )
                    showMessage("Account created, but could not retrieve the user.")
                    return@addOnCompleteListener
                }

                user.sendEmailVerification()
                    .addOnCompleteListener(this) { verificationTask ->

                        setBusy(
                            false, progress, button,
                            fullName, emailField, passwordField
                        )

                        if (!verificationTask.isSuccessful) {
                            showMessage(
                                "Account created, but the verification email could not be sent. Try resending it."
                            )
                        }

                        startActivity(
                            Intent(this, VerifyEmailActivity::class.java)
                                .putExtra("user_name", name)
                        )
                        finish()
                    }
            }
    }
}
