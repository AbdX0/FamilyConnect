package com.usd.familyconnect.features.auth

import android.content.Context
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.usd.familyconnect.R
import com.usd.familyconnect.data.model.FamilyMember
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await

/**
 * Interface defining authentication operations.
 */
interface AuthRepository {
    val currentUser: Flow<FamilyMember?>
    suspend fun signInWithGoogle(context: Context): Result<Unit>
    suspend fun signOut(context: Context)
}

/**
 * Firebase implementation of the [AuthRepository].
 */
class FirebaseAuthRepository(
    private val firebaseAuth: FirebaseAuth = FirebaseAuth.getInstance()
) : AuthRepository {

    private val TAG = "FamilyConnectAuth"
    private val _currentUser = MutableStateFlow<FamilyMember?>(null)
    override val currentUser: Flow<FamilyMember?> = _currentUser.asStateFlow()

    init {
        Log.d(TAG, "FirebaseAuthRepository: Initializing...")
        firebaseAuth.addAuthStateListener { auth ->
            val user = auth.currentUser
            Log.d(TAG, "FirebaseAuthRepository: Auth state changed. User: ${user?.email ?: "null"}, UID: ${user?.uid ?: "null"}")
            _currentUser.value = user?.toFamilyMember()
        }
    }

    override suspend fun signInWithGoogle(context: Context): Result<Unit> = runCatching {
        Log.d(TAG, "signInWithGoogle: Started")
        val credentialManager = CredentialManager.create(context)
        
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(context.getString(R.string.default_web_client_id))
            .setAutoSelectEnabled(false) // Disable auto-select to show chooser
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        Log.d(TAG, "signInWithGoogle: Requesting credentials from CredentialManager...")
        val result = try {
            credentialManager.getCredential(context, request)
        } catch (e: GetCredentialException) {
            Log.e(TAG, "signInWithGoogle: GetCredentialException caught", e)
            throw e
        }

        val credential = result.credential
        Log.d(TAG, "signInWithGoogle: Credential received. Type: ${credential.type}")

        val googleIdTokenCredential = when {
            credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL -> {
                Log.d(TAG, "signInWithGoogle: Parsing CustomCredential...")
                GoogleIdTokenCredential.createFrom(credential.data)
            }
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL -> {
                Log.d(TAG, "signInWithGoogle: Parsing direct credential...")
                GoogleIdTokenCredential.createFrom(credential.data)
            }
            else -> {
                val errorMsg = "signInWithGoogle: Unexpected credential type: ${credential.type}"
                Log.e(TAG, errorMsg)
                throw Exception(errorMsg)
            }
        }

        val idToken = googleIdTokenCredential.idToken
        Log.d(TAG, "signInWithGoogle: Google ID Token extracted (len: ${idToken.length})")

        val firebaseCredential = GoogleAuthProvider.getCredential(idToken, null)
        Log.d(TAG, "signInWithGoogle: Attempting Firebase sign-in...")
        
        val authResult = firebaseAuth.signInWithCredential(firebaseCredential).await()
        val user = authResult.user
        Log.d(TAG, "signInWithGoogle: Firebase sign-in successful. User: ${user?.email}, UID: ${user?.uid}")
        
        Unit
    }.onFailure {
        Log.e(TAG, "signInWithGoogle: FLOW FAILED", it)
        Log.e(TAG, "signInWithGoogle: Error Class: ${it.javaClass.simpleName}")
        Log.e(TAG, "signInWithGoogle: Error Message: ${it.message}")
    }

    override suspend fun signOut(context: Context) {
        Log.d(TAG, "signOut: Executing...")
        try {
            val credentialManager = CredentialManager.create(context)
            credentialManager.clearCredentialState(androidx.credentials.ClearCredentialStateRequest())
            Log.d(TAG, "signOut: Credential state cleared")
        } catch (e: Exception) {
            Log.e(TAG, "signOut: Failed to clear credential state", e)
        }
        firebaseAuth.signOut()
    }

    private fun FirebaseUser.toFamilyMember(): FamilyMember {
        return FamilyMember(
            id = uid,
            phoneNumber = phoneNumber ?: "",
            fullName = displayName ?: "",
            email = email ?: "",
            profilePhotoUrl = photoUrl?.toString()
        )
    }
}
