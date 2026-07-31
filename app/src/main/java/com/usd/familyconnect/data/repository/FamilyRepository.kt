package com.usd.familyconnect.data.repository

import com.usd.familyconnect.data.model.FamilyMember
import kotlinx.coroutines.flow.Flow

/**
 * Interface defining the contract for family-related data operations.
 */
interface FamilyRepository {
    /**
     * Retrieves a stream of all family members.
     */
    fun getFamilyMembers(): Flow<List<FamilyMember>>

    /**
     * Retrieves a specific family member by their ID.
     */
    fun getFamilyMemberById(id: String): Flow<FamilyMember?>

    /**
     * Retrieves a specific family member by their email.
     */
    suspend fun getFamilyMemberByEmail(email: String): Result<FamilyMember?>

    /**
     * Updates the profile information of a family member.
     */
    suspend fun updateProfile(member: FamilyMember): Result<Unit>

    /**
     * Adds a new family member to the system.
     */
    suspend fun addFamilyMember(member: FamilyMember): Result<Unit>

    /**
     * Generates or retrieves the user profile in Firestore.
     * Ensures every user has a unique familyCode.
     */
    suspend fun getOrCreateProfile(uid: String, email: String, name: String, photoUrl: String?): Result<FamilyMember>

    /**
     * Links two users using a family code.
     * @param myUid The UID of the user entering the code.
     * @param code The family code of the person being joined.
     */
    suspend fun addMemberByCode(myUid: String, code: String): Result<Unit>

    /**
     * Retrieves family members specifically linked to the given user ID.
     */
    fun getLinkedFamilyMembers(uid: String): Flow<List<FamilyMember>>

    /**
     * Uploads a profile picture to storage and returns the download URL.
     */
    suspend fun uploadProfilePicture(uid: String, bytes: ByteArray): Result<String>
}
