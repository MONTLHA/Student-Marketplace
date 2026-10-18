package com.example.smp_browse

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView

class LoginActivity : AuthActivityBase() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        val email = findViewById<EditText>(R.id.etLoginEmail)
        val password = findViewById<EditText>(R.id.etLoginPassword)
        val login = findViewById<Button>(R.id.btnLogin)
        val progress = findViewById<ProgressBar>(R.id.pbLogin)

        findViewById<TextView>(R.id.tvLoginBack).setOnClickListener { finish() }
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
                !Patterns.EMAIL_ADDRESS.matcher(emailText).matches() -> email.error = "Enter a valid email"
                passwordText.isBlank() -> password.error = "Enter your password"
                else -> {
                    setBusy(true, progress, login, email, password)
                    auth.signInWithEmailAndPassword(emailText, passwordText)
                        .addOnCompleteListener(this) { task ->
                            setBusy(false, progress, login, email, password)
                            if (!task.isSuccessful) {
                                showMessage(friendlyAuthError(task.exception?.message))
                            } else {
                                val user = auth.currentUser
                                user?.reload()?.addOnCompleteListener(this) {
                                    val refreshedUser = auth.currentUser
                                    if (refreshedUser?.isEmailVerified == true) {
                                        // Replace this with your team's intended post-login destination.
                                        startActivity(Intent(this, MainActivity::class.java))
                                        finish()
                                    } else {
                                        startActivity(Intent(this, VerifyEmailActivity::class.java))
                                        showMessage("Please verify your email before continuing.")
                                    }
                                }
                            }
                        }
                }
            }
        }
    }
}
