package com.usd.familyconnect.features.auth

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.usd.familyconnect.data.repository.FamilyRepository
import com.usd.familyconnect.data.repository.firebase.FirebaseFamilyRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

/**
 * ViewModel responsible for handling Authentication state and user actions.
 */
class AuthViewModel(
    private val authRepository: AuthRepository = FirebaseAuthRepository(),
    private val familyRepository: FamilyRepository = FirebaseFamilyRepository()
) : ViewModel() {

    private val TAG = "FamilyConnectAuth"
    private val TAG_NAV = "FamilyConnectNavigation"
    private val TAG_PROFILE = "FamilyConnectProfile"
    private val _isPerformingGoogleSignIn = MutableStateFlow(false)
    private val _uiError = MutableStateFlow<String?>(null)

    // Trigger to force re-evaluation of authorizedUserFlow after profile update
    private val profileRefreshTrigger = MutableSharedFlow<Unit>(replay = 1)

    /**
     * Internal flow that performs the Firestore authorization check whenever the Firebase user changes.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val authorizedUserFlow = combine(
        authRepository.currentUser,
        profileRefreshTrigger.onStart { emit(Unit) }
    ) { user, _ -> user }.flatMapLatest { user ->
        flow {
            Log.d(TAG_NAV, "authorizedUserFlow: currentUser emitted: ${user?.email ?: "null"}")
            if (user == null) {
                emit(AuthState.Unauthenticated)
            } else {
                emit(AuthState.Loading)
                
                Log.d(TAG_NAV, "authorizedUserFlow: Ensuring profile exists for UID: ${user.id}")
                val profileResult = familyRepository.getOrCreateProfile(
                    uid = user.id,
                    email = user.email,
                    name = user.fullName,
                    photoUrl = user.profilePhotoUrl
                )
                
                val member = profileResult.getOrNull()

                if (member != null && member.isActive) {
                    Log.d(TAG_NAV, "authorizedUserFlow: Profile found. isProfileComplete: ${member.isProfileComplete}")
                    if (member.isProfileComplete) {
                        Log.d(TAG_NAV, "authorizedUserFlow: Emitting Authenticated for ${member.fullName}")
                        emit(AuthState.Authenticated(member))
                    } else {
                        Log.d(TAG_NAV, "authorizedUserFlow: Emitting ProfileIncomplete for ${member.fullName}")
                        emit(AuthState.ProfileIncomplete(member))
                    }
                } else if (profileResult.isSuccess) {
                    Log.w(TAG_NAV, "authorizedUserFlow: User account is inactive: ${user.email}")
                    emit(AuthState.Error("This account is currently inactive."))
                } else {
                    val exception = profileResult.exceptionOrNull()
                    val errorMsg = exception?.localizedMessage ?: "Unknown error"
                    Log.e(TAG_NAV, "authorizedUserFlow: FIRESTORE ERROR", exception)
                    emit(AuthState.Error("Connection error: $errorMsg"))
                }
            }
        }
    }

    /**
     * Exposes the current authentication state as a StateFlow.
     */
    val authState: StateFlow<AuthState> = combine(
        authorizedUserFlow,
        _isPerformingGoogleSignIn,
        _uiError
    ) { authorizedState, isSignInProgress, uiError ->
        val finalState = when {
            uiError != null -> AuthState.Error(uiError)
            isSignInProgress -> AuthState.Loading
            authorizedState is AuthState.Loading -> AuthState.Loading
            authorizedState is AuthState.Authenticated -> authorizedState
            authorizedState is AuthState.ProfileIncomplete -> authorizedState
            authorizedState is AuthState.Error -> authorizedState
            else -> AuthState.Unauthenticated
        }
        Log.d(TAG_NAV, "AuthState Transition: $finalState")
        finalState
    }
    .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AuthState.Idle
    )

    fun signInWithGoogle(context: Context) {
        Log.d(TAG, "signInWithGoogle: Invoked")
        _uiError.value = null
        viewModelScope.launch {
            _isPerformingGoogleSignIn.value = true
            val result = authRepository.signInWithGoogle(context)
            _isPerformingGoogleSignIn.value = false
            
            if (result.isFailure) {
                val exception = result.exceptionOrNull()
                Log.e(TAG, "signInWithGoogle failed", exception)
                _uiError.value = exception?.localizedMessage ?: "Google Sign-In failed"
            }
        }
    }

    fun resetAuth(context: Context) {
        Log.d(TAG, "resetAuth: Resetting state")
        _uiError.value = null
        _isPerformingGoogleSignIn.value = false
        viewModelScope.launch {
            authRepository.signOut(context)
        }
    }

    fun signOut(context: Context) {
        Log.d(TAG, "signOut invoked")
        viewModelScope.launch {
            authRepository.signOut(context)
        }
    }

    fun completeProfile(name: String, photoUrl: String?) {
        val currentState = authState.value
        Log.d(TAG_PROFILE, "completeProfile: Started for name=$name")
        if (currentState is AuthState.ProfileIncomplete) {
            viewModelScope.launch {
                val updatedMember = currentState.user.copy(
                    fullName = name,
                    profilePhotoUrl = photoUrl,
                    isProfileComplete = true
                )
                Log.d(TAG_PROFILE, "completeProfile: Updating Firestore...")
                val result = familyRepository.updateProfile(updatedMember)
                if (result.isSuccess) {
                    Log.d(TAG_PROFILE, "completeProfile: Update Success. Triggering refresh...")
                    profileRefreshTrigger.emit(Unit)
                } else {
                    val exception = result.exceptionOrNull()
                    Log.e(TAG_PROFILE, "completeProfile: Update Failed", exception)
                    _uiError.value = exception?.localizedMessage ?: "Failed to update profile"
                }
            }
        } else {
            Log.w(TAG_PROFILE, "completeProfile: Invalid state: $currentState")
        }
    }
}
