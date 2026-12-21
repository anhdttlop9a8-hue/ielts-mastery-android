package com.ieltsmastery.app.auth

import android.content.Context
import android.util.Base64
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.ieltsmastery.app.BuildConfig
import com.ieltsmastery.app.security.KeystoreVault
import org.json.JSONObject
import java.nio.charset.StandardCharsets

sealed interface GoogleAuthOutcome {
    data class Success(
        val googleSub: String,
        val displayName: String,
        val email: String?,
    ) : GoogleAuthOutcome

    data class NotConfigured(val message: String) : GoogleAuthOutcome

    data object Cancelled : GoogleAuthOutcome

    data class Failed(val message: String) : GoogleAuthOutcome
}

class GoogleAuthManager(
    private val context: Context,
    private val vault: KeystoreVault,
) {
    private val credentialManager = CredentialManager.create(context)

    fun isOAuthConfigured(): Boolean = BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank()

    suspend fun signInWithGoogle(activityContext: Context): GoogleAuthOutcome {
        val webClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID
        if (webClientId.isBlank()) {
            return GoogleAuthOutcome.NotConfigured(
                "Chưa cấu hình GOOGLE_WEB_CLIENT_ID trong GitHub Variables. " +
                    "Bạn vẫn dùng đầy đủ chế độ Guest Offline và đồng bộ ngay sau khi thêm Web Client ID.",
            )
        }

        val option = GetSignInWithGoogleOption.Builder(webClientId)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(option)
            .build()

        return try {
            val response = credentialManager.getCredential(
                request = request,
                context = activityContext,
            )
            val credential = response.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
                vault.saveSecret(KeystoreVault.KEY_GOOGLE_ID_TOKEN, googleCred.idToken)
                val sub = extractJwtSubject(googleCred.idToken) ?: googleCred.id
                val displayName = googleCred.displayName ?: googleCred.givenName ?: "IELTS Learner"
                GoogleAuthOutcome.Success(
                    googleSub = sub,
                    displayName = displayName,
                    email = googleCred.id,
                )
            } else {
                GoogleAuthOutcome.Failed("Unsupported credential type: ${credential.type}")
            }
        } catch (_: GetCredentialCancellationException) {
            GoogleAuthOutcome.Cancelled
        } catch (e: GetCredentialException) {
            GoogleAuthOutcome.Failed(e.message ?: "Google Sign-In failed")
        }
    }

    suspend fun signOut() {
        vault.clearSecret(KeystoreVault.KEY_GOOGLE_ID_TOKEN)
        runCatching {
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        }
    }

    private fun extractJwtSubject(idToken: String): String? {
        val parts = idToken.split(".")
        if (parts.size < 2) return null
        return runCatching {
            val decoded = Base64.decode(parts[1], Base64.URL_SAFE or Base64.NO_WRAP)
            val json = JSONObject(String(decoded, StandardCharsets.UTF_8))
            json.optString("sub").takeIf { it.isNotBlank() }
        }.getOrNull()
    }
}
