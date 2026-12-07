package com.enaboapps.switchify.auth.google

import android.app.Activity
import androidx.annotation.StringRes
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.enaboapps.switchify.BuildConfig
import com.enaboapps.switchify.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import java.security.MessageDigest
import java.util.UUID
import kotlinx.coroutines.CancellationException

/**
 * Modern Google Sign-In implementation using Credential Manager API
 * This replaces the deprecated GoogleSignInHelper
 */
class GoogleSignInManager {

    /**
     * Sign in with Google using Credential Manager
     * @param activity Hosts the account picker. It is used for this call only and never stored,
     * so a caller that outlives the Activity (such as a ViewModel) does not leak it.
     * @param filterByAuthorizedAccounts If true, only shows accounts that have previously authorized the app
     * @return GoogleSignInResult containing the authentication result
     */
    suspend fun signIn(
        activity: Activity,
        filterByAuthorizedAccounts: Boolean = false
    ): GoogleSignInResult {
        return try {
            // Google receives the hashed nonce; Supabase receives the raw nonce and
            // verifies that its hash matches the one embedded in the ID token.
            val rawNonce = UUID.randomUUID().toString()
            val hashedNonce = sha256Hex(rawNonce)

            // Create Google ID option
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(filterByAuthorizedAccounts)
                .setServerClientId(BuildConfig.GOOGLE_WEB_CLIENT_ID)
                .setAutoSelectEnabled(true)
                .setNonce(hashedNonce)
                .build()

            // Create credential request
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            // Get credentials
            val result = CredentialManager.create(activity).getCredential(
                context = activity,
                request = request
            )

            handleCredentialResponse(result, rawNonce)
        } catch (e: NoCredentialException) {
            // No credentials available - user needs to sign in manually
            GoogleSignInResult.Error(GoogleSignInFailure.NoCredentials, e)
        } catch (e: GetCredentialException) {
            GoogleSignInResult.Error(GoogleSignInFailure.CredentialRequestFailed, e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            GoogleSignInResult.Error(GoogleSignInFailure.Unexpected, e)
        }
    }

    /**
     * Sign in with Google for new users (shows all Google accounts)
     */
    suspend fun signInForNewUser(activity: Activity): GoogleSignInResult {
        return signIn(activity, filterByAuthorizedAccounts = false)
    }

    private fun handleCredentialResponse(
        result: GetCredentialResponse,
        rawNonce: String
    ): GoogleSignInResult {
        val credential = result.credential

        return when (credential.type) {
            GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL -> {
                try {
                    val googleIdCredential = GoogleIdTokenCredential.createFrom(credential.data)
                    GoogleSignInResult.Success(
                        idToken = googleIdCredential.idToken,
                        accessToken = null, // Access token not available in Credential Manager flow
                        email = googleIdCredential.id,
                        displayName = googleIdCredential.displayName,
                        rawNonce = rawNonce
                    )
                } catch (e: Exception) {
                    GoogleSignInResult.Error(GoogleSignInFailure.CredentialParseFailed, e)
                }
            }

            else -> {
                GoogleSignInResult.Error(GoogleSignInFailure.UnexpectedCredentialType)
            }
        }
    }

    private fun sha256Hex(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }
}

/**
 * Sealed class representing Google Sign-In results
 * Updated to match the new Credential Manager API
 */
sealed class GoogleSignInResult {
    data class Success(
        val idToken: String,
        val accessToken: String?, // Note: May be null with Credential Manager
        val email: String?,
        val displayName: String?,
        val rawNonce: String
    ) : GoogleSignInResult()

    data class Error(val failure: GoogleSignInFailure, val cause: Throwable? = null) : GoogleSignInResult()
}

enum class GoogleSignInFailure(@StringRes val messageRes: Int) {
    NoCredentials(R.string.google_sign_in_error_no_credentials),
    CredentialRequestFailed(R.string.auth_error_google_sign_in_failed),
    CredentialParseFailed(R.string.auth_error_google_sign_in_failed),
    UnexpectedCredentialType(R.string.auth_error_google_sign_in_failed),
    Unexpected(R.string.auth_error_google_sign_in_failed)
}
