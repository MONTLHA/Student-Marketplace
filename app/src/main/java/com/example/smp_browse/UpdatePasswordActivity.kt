package com.example.smp_browse

import android.os.Bundle
import android.util.Patterns
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import com.google.firebase.auth.EmailAuthProvider

class UpdatePasswordActivity : AuthActivityBase() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!AccountRoleManager.requireAccount(this)) return
        setContentView(R.layout.activity_update_password)
//test
        val currentPassword = findViewById<EditText>(R.id.etCurrentPassword)
        val newPassword = findViewById<EditText>(R.id.etNewPassword)
        val confirmPassword = findViewById<EditText>(R.id.etConfirmNewPassword)
        val update = findViewById<Button>(R.id.btnUpdatePassword)
        val progress = findViewById<ProgressBar>(R.id.pbUpdatePassword)

        findViewById<TextView>(R.id.tvUpdateBack).setOnClickListener { finish() }

        update.setOnClickListener {
            val user = auth.currentUser
            val current = currentPassword.text.toString()
            val new = newPassword.text.toString()
            val confirm = confirmPassword.text.toString()

            when {
                user == null -> showMessage("Please log in before updating your password.")
                user.email.isNullOrBlank() -> showMessage("This account does not have an email address for password authentication.")
                current.isBlank() -> currentPassword.error = "Enter your current password"
                new.length < 6 -> newPassword.error = "Use at least 6 characters"
                new != confirm -> confirmPassword.error = "The passwords do not match"
                current == new -> newPassword.error = "Choose a password different from your current one"
                else -> {
                    setBusy(true, progress, update, currentPassword, newPassword, confirmPassword)
                    val credential = EmailAuthProvider.getCredential(user.email!!, current)
                    user.reauthenticate(credential).addOnCompleteListener(this) { reauth ->
                        if (!reauth.isSuccessful) {
                            setBusy(false, progress, update, currentPassword, newPassword, confirmPassword)
                            showMessage("Could not verify your current password. Check it and try again.")
                            return@addOnCompleteListener
                        }
                        user.updatePassword(new).addOnCompleteListener(this) { task ->
                            setBusy(false, progress, update, currentPassword, newPassword, confirmPassword)
                            if (task.isSuccessful) {
                                showMessage("Your password has been updated.")
                                finish()
                            } else {
                                showMessage(friendlyAuthError(task.exception?.message))
                            }
                        }
                    }
                }
            }
        }
    }
}
