package com.example.smp_browse

import com.google.firebase.auth.FirebaseAuth

/**
 * Represents the user currently using the app.
 *
 * Right now this is faked (hardcoded) because we haven't built login yet.
 * When real auth is wired up, replace the body of `get()` with something like:

 */
object CurrentUser {

    data class Profile(
        val uid: String,
        val displayName: String,
        val email: String
    )

    private val fallback = Profile(
        uid = "guest",
        displayName = "Jane Doe",
        email = "jane.doe@campus.edu"
    )

    /**
     * Try to use Firebase Auth if a user is actually signed in.
     * Otherwise fall back to our fake test user.
     */
    fun get(): Profile {
        val authUser = FirebaseAuth.getInstance().currentUser
        return if (authUser != null) {
            Profile(
                uid = authUser.uid,
                displayName = authUser.displayName
                    ?: authUser.email?.substringBefore("@")?.replaceFirstChar { it.uppercase() }
                    ?: "Student",
                email = authUser.email ?: ""
            )
        } else {
            fallback
        }
    }
}