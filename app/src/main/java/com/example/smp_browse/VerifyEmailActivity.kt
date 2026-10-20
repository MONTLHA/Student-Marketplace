package com.example.smp_browse

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView

class VerifyEmailActivity : AuthActivityBase() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_verify_email)

        val status = findViewById<TextView>(R.id.tvVerificationStatus)
        val check = findViewById<Button>(R.id.btnCheckVerification)
        val resend = findViewById<Button>(R.id.btnResendVerification)
        val progress = findViewById<ProgressBar>(R.id.pbVerification)

        status.text = "We sent a verification link to ${auth.currentUser?.email ?: "your email address"}. Open it, then return here."
        findViewById<TextView>(R.id.tvVerificationBack).setOnClickListener {
            auth.signOut()
            openScreen(LoginActivity::class.java)
            finish()
        }
//test
        check.setOnClickListener {
            val user = auth.currentUser
            if (user == null) {
                showMessage("Please log in again after verifying your email.")
                openScreen(LoginActivity::class.java)
                finish()
                return@setOnClickListener
            }
            setBusy(true, progress, check, resend)
            user.reload().addOnCompleteListener(this) {
                setBusy(false, progress, check, resend)
                if (auth.currentUser?.isEmailVerified == true) {
                    showMessage("Email verified. You can now continue.")
                    startActivity(Intent(this, LoginActivity::class.java))
                    finish()
                } else {
                    showMessage("Your email is not verified yet. Open the link in your inbox first.")
                }
            }
        }

        resend.setOnClickListener {
            val user = auth.currentUser
            if (user == null) {
                showMessage("Please log in again to resend the verification email.")
                return@setOnClickListener
            }
            setBusy(true, progress, check, resend)
            user.sendEmailVerification().addOnCompleteListener(this) { task ->
                setBusy(false, progress, check, resend)
                showMessage(if (task.isSuccessful) "Verification email sent again." else friendlyAuthError(task.exception?.message))
            }
        }
    }
}
