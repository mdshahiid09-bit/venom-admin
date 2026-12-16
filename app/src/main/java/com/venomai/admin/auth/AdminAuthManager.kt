package com.venomai.admin.auth

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.tasks.await

data class AdminAuthUser(
    val uid: String,
    val email: String,
    val displayName: String
)

class AdminAuthManager(private val context: Context) {

    fun isFirebaseConfigured(): Boolean =
        runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)

    fun currentUser(): AdminAuthUser? {
        if (!isFirebaseConfigured()) return null
        val user = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull() ?: return null
        return AdminAuthUser(
            uid = user.uid,
            email = user.email.orEmpty(),
            displayName = user.displayName.orEmpty().ifBlank { "Owner Admin" }
        )
    }

    fun resolveWebClientId(): String {
        val resId = context.resources.getIdentifier(
            "default_web_client_id",
            "string",
            context.packageName
        )
        return if (resId != 0) context.getString(resId) else ""
    }

    suspend fun signInWithGoogle(activityContext: Context): Result<AdminAuthUser> = runCatching {
        check(isFirebaseConfigured()) {
            "Firebase google-services.json is not configured yet. Extract SHA-1/SHA-256 in Termux, register com.venomai.admin in Firebase Console, and add app/google-services.json."
        }
        val webClientId = resolveWebClientId()
        check(webClientId.isNotBlank()) {
            "Missing default_web_client_id in google-services.json. Enable Google Sign-In in Firebase Authentication and re-download google-services.json."
        }
        val credentialManager = CredentialManager.create(activityContext)
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(webClientId)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()
        val response = credentialManager.getCredential(activityContext, request)
        val googleCred = GoogleIdTokenCredential.createFrom(response.credential.data)
        val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
        val authResult = FirebaseAuth.getInstance().signInWithCredential(firebaseCred).await()
        val user = authResult.user ?: error("Firebase Auth returned null user")
        AdminAuthUser(
            uid = user.uid,
            email = user.email.orEmpty(),
            displayName = user.displayName.orEmpty().ifBlank { "Owner Admin" }
        )
    }

    fun signOut() {
        if (isFirebaseConfigured()) {
            runCatching { FirebaseAuth.getInstance().signOut() }
        }
    }
}
