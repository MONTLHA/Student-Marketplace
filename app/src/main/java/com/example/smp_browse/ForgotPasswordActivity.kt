package com.example.smp_browse

import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView

class ForgotPasswordActivity : AuthActivityBase() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_forgot_password)

        val email = findViewById<EditText>(R.id.etResetEmail)
        val send = findViewById<Button>(R.id.btnSendResetLink)
        val progress = findViewById<ProgressBar>(R.id.pbReset)
        val success = findViewById<TextView>(R.id.tvResetSuccess)
//test
        findViewById<TextView>(R.id.tvResetBack).setOnClickListener { finish() }
        findViewById<TextView>(R.id.tvBackToLogin).setOnClickListener { finish() }

        send.setOnClickListener {
            val emailText = email.text.toString().trim()
            if (!Patterns.EMAIL_ADDRESS.matcher(emailText).matches()) {
                email.error = "Enter a valid email address"
                return@setOnClickListener
            }

            setBusy(true, progress, send, email)
            auth.sendPasswordResetEmail(emailText)
                .addOnCompleteListener(this) { task ->
                    setBusy(false, progress, send, email)
                    if (task.isSuccessful) {
                        // Deliberately generic confirmation avoids disclosing whether an account exists.
                        success.text = "If an account exists for $emailText, a password-reset link has been sent. Check your inbox."
                        success.visibility = View.VISIBLE
                        send.text = "Send link again"
                    } else {
                        showMessage(friendlyAuthError(task.exception?.message))
                    }
                }
        }
    }
}
