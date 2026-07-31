package com.usd.familyconnect.features.auth

import com.usd.familyconnect.data.model.FamilyMember

/**
 * Represents the different states of the Authentication flow.
 */
sealed interface AuthState {
    data object Idle : AuthState
    data object Loading : AuthState
    data class Authenticated(val user: FamilyMember) : AuthState
    data class ProfileIncomplete(val user: FamilyMember) : AuthState
    data object Unauthenticated : AuthState
    data class Error(val message: String) : AuthState
}
