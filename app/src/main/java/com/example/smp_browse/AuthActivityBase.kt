
package com.example.smp_browse

import android.app.Activity
import android.content.Intent
import android.view.View
import android.widget.ProgressBar
import android.widget.Toast
import com.google.firebase.auth.FirebaseAuth

open class AuthActivityBase : Activity() {

    protected val auth: FirebaseAuth by lazy {
        FirebaseAuth.getInstance()
    }
//test commit
    protected fun showMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
//test
    protected fun setBusy(
        busy: Boolean,
        progress: ProgressBar?,
        vararg views: View?
    ) {
        progress?.visibility = if (busy) View.VISIBLE else View.GONE
        views.forEach { it?.isEnabled = !busy }
    }

    protected fun friendlyAuthError(message: String?): String {
        return when {
            message.isNullOrBlank() ->
                "Something went wrong. Please try again."

            message.contains("email address is badly formatted", true) ->
                "Please enter a valid email address."

            message.contains("password is invalid", true) ||
                    message.contains("wrong-password", true) ->
                "The password is incorrect."

            message.contains("email address is already in use", true) ||
                    message.contains("email-already-in-use", true) ->
                "An account already exists for this email."

            message.contains("network", true) ->
                "Network error. Check your internet connection."

            message.contains("weak password", true) ->
                "Choose a stronger password (at least 6 characters)."

            else -> message
        }
    }

    protected fun openScreen(clazz: Class<*>) {
        startActivity(Intent(this, clazz))
    }
}
