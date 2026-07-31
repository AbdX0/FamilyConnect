package com.usd.familyconnect.data.model

import com.google.firebase.firestore.PropertyName
import java.util.Date

/**
 * Role assigned to a family member to control permissions.
 */
enum class UserRole {
    admin,
    member
}

/**
 * Domain model representing a family member in the Firestore database.
 */
data class FamilyMember(
    val id: String = "",
    val fullName: String = "",
    val email: String = "",
    val phoneNumber: String = "",
    val profilePhotoUrl: String? = null,
    val role: UserRole = UserRole.member,
    @get:PropertyName("isActive")
    val isActive: Boolean = true,
    val canAudioCall: Boolean = true,
    val canVideoCall: Boolean = true,
    val canUploadMedia: Boolean = true,
    val familyCode: String = "", // Unique code to invite others
    val familyId: String = "", // Current family group ID
    val linkedMembers: List<String> = emptyList(), // List of UIDs of linked family members
    val createdAt: Date = Date(),
    val lastSeen: Date = Date(),
    @get:PropertyName("isOnline")
    val isOnline: Boolean = false,
    @get:PropertyName("isProfileComplete")
    val isProfileComplete: Boolean = false
)
