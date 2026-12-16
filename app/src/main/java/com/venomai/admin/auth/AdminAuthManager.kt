package com.venomai.admin.auth

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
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
            "Firebase google-services.json is not configured yet."
        }
        val webClientId = resolveWebClientId()
        check(webClientId.isNotBlank()) {
            "Missing default_web_client_id in google-services.json. Enable Google Sign-In in Firebase Authentication."
        }

        val credentialManager = CredentialManager.create(activityContext)
        val idToken = requestGoogleIdToken(activityContext, credentialManager, webClientId)
        val firebaseCred = GoogleAuthProvider.getCredential(idToken, null)
        val authResult = FirebaseAuth.getInstance().signInWithCredential(firebaseCred).await()
        val user = authResult.user ?: error("Firebase Auth returned null user")
        AdminAuthUser(
            uid = user.uid,
            email = user.email.orEmpty(),
            displayName = user.displayName.orEmpty().ifBlank { "Owner Admin" }
        )
    }

    private suspend fun requestGoogleIdToken(
        activityContext: Context,
        credentialManager: CredentialManager,
        webClientId: String
    ): String {
        // Primary: Explicit Sign-In With Google picker (works even when One-Tap has no cached credential)
        try {
            val signInOption = GetSignInWithGoogleOption.Builder(webClientId).build()
            val req = GetCredentialRequest.Builder()
                .addCredentialOption(signInOption)
                .build()
            val response = credentialManager.getCredential(activityContext, req)
            return GoogleIdTokenCredential.createFrom(response.credential.data).idToken
        } catch (cancelled: GetCredentialCancellationException) {
            throw IllegalStateException("Google Sign-In cancelled by user.")
        } catch (_: NoCredentialException) {
            // Fallback below
        } catch (_: Throwable) {
            // Fallback below
        }

        // Fallback: GetGoogleIdOption with filterByAuthorizedAccounts = false
        val fallbackOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setAutoSelectEnabled(false)
            .setServerClientId(webClientId)
            .build()
        val fallbackReq = GetCredentialRequest.Builder()
            .addCredentialOption(fallbackOption)
            .build()
        try {
            val response = credentialManager.getCredential(activityContext, fallbackReq)
            return GoogleIdTokenCredential.createFrom(response.credential.data).idToken
        } catch (e: NoCredentialException) {
            throw IllegalStateException(
                "No Google account credential found on this device. Please ensure you are signed into a Google account in Android Settings and Play Services is updated."
            )
        }
    }

    suspend fun clearCredentialState() {
        runCatching {
            CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        }
    }

    fun signOut() {
        if (isFirebaseConfigured()) {
            runCatching { FirebaseAuth.getInstance().signOut() }
        }
    }
}
