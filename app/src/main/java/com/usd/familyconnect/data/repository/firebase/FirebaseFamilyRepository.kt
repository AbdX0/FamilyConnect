package com.usd.familyconnect.data.repository.firebase

import android.util.Log
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.storageMetadata
import com.usd.familyconnect.data.model.FamilyMember
import com.usd.familyconnect.data.repository.FamilyRepository
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.tasks.await

/**
 * Firestore implementation of the [FamilyRepository].
 */
class FirebaseFamilyRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val storage: FirebaseStorage = FirebaseStorage.getInstance()
) : FamilyRepository {

    private val TAG = "FamilyConnectFamily"
    private val TAG_NAV = "FamilyConnectNavigation"
    private val membersCollection = firestore.collection("family_members")
    private val storageRef = storage.reference.child("profile_pictures")

    override fun getFamilyMembers(): Flow<List<FamilyMember>> = callbackFlow {
        Log.d(TAG, "Firestore: getFamilyMembers stream started")
        val subscription = membersCollection
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e(TAG, "Firestore: getFamilyMembers error", error)
                    close(error)
                    return@addSnapshotListener
                }
                
                val members = snapshot?.documents?.mapNotNull { doc ->
                    try {
                        doc.toObject(FamilyMember::class.java)?.copy(id = doc.id)
                    } catch (e: Exception) {
                        Log.e(TAG, "Firestore: Mapping error for ${doc.id}", e)
                        null
                    }
                }?.sortedBy { it.fullName } ?: emptyList()
                
                Log.d(TAG, "Firestore: Emitting ${members.size} members")
                trySend(members)
            }
        
        awaitClose { subscription.remove() }
    }

    override fun getFamilyMemberById(id: String): Flow<FamilyMember?> = 
        membersCollection.document(id).snapshots().map { snapshot ->
            snapshot.toObject(FamilyMember::class.java)?.copy(id = snapshot.id)
        }

    override suspend fun getFamilyMemberByEmail(email: String): Result<FamilyMember?> = runCatching {
        Log.d(TAG, "Firestore: Searching for member with email: $email")
        val snapshot = membersCollection
            .whereEqualTo("email", email)
            .get()
            .await()
        
        val doc = snapshot.documents.firstOrNull()
        if (doc == null) {
            Log.d(TAG, "Firestore: No matching document found for $email")
            return@runCatching null
        }

        doc.toObject(FamilyMember::class.java)?.copy(id = doc.id)
    }

    override suspend fun updateProfile(member: FamilyMember): Result<Unit> = runCatching {
        Log.d("FamilyConnectProfile", "Firestore: Updating profile for ${member.id}")
        membersCollection.document(member.id).set(member).await()
        Log.d("FamilyConnectProfile", "Firestore: Update Successful")
    }

    override suspend fun addFamilyMember(member: FamilyMember): Result<Unit> = runCatching {
        membersCollection.document(member.id).set(member).await()
    }

    override suspend fun getOrCreateProfile(uid: String, email: String, name: String, photoUrl: String?): Result<FamilyMember> = runCatching {
        Log.d(TAG_NAV, "Firestore: getOrCreateProfile for $uid")
        val docRef = membersCollection.document(uid)
        val snapshot = docRef.get().await()
        
        if (snapshot.exists()) {
            val member = snapshot.toObject(FamilyMember::class.java)!!.copy(id = snapshot.id)
            Log.d(TAG_NAV, "Firestore: Profile exists. isProfileComplete: ${member.isProfileComplete}")
            // Ensure email/name/photo are synced if they were updated in Google
            if (member.fullName != name || member.profilePhotoUrl != photoUrl) {
                val updated = member.copy(fullName = name, profilePhotoUrl = photoUrl)
                docRef.set(updated).await()
                return@runCatching updated
            }
            return@runCatching member
        } else {
            // Create new profile with unique family code
            Log.d(TAG_NAV, "Firestore: Creating new profile for $uid")
            val familyCode = generateUniqueFamilyCode()
            val newMember = FamilyMember(
                id = uid,
                fullName = name,
                email = email,
                profilePhotoUrl = photoUrl,
                familyCode = familyCode,
                isActive = true,
                isProfileComplete = false // Always show profile setup for new users
            )
            docRef.set(newMember).await()
            Log.d(TAG, "Created new profile for $email with code $familyCode")
            return@runCatching newMember
        }
    }

    override suspend fun addMemberByCode(myUid: String, code: String): Result<Unit> = runCatching {
        Log.d(TAG, "Attempting to join family with code: $code")
        
        // 1. Find the target member with this code
        val snapshot = membersCollection
            .whereEqualTo("familyCode", code.uppercase())
            .get()
            .await()
        
        val targetDoc = snapshot.documents.firstOrNull() ?: throw Exception("Invalid family code.")
        val targetUid = targetDoc.id
        
        if (targetUid == myUid) throw Exception("You cannot join your own family.")
        
        val myProfileDoc = membersCollection.document(myUid).get().await()
        val myProfile = myProfileDoc.toObject(FamilyMember::class.java)!!
        
        if (myProfile.linkedMembers.contains(targetUid)) {
            throw Exception("This member is already in your family list.")
        }

        // 2. Perform a transaction to update both profiles
        firestore.runTransaction { transaction ->
            val myRef = membersCollection.document(myUid)
            val targetRef = membersCollection.document(targetUid)
            
            transaction.update(myRef, "linkedMembers", FieldValue.arrayUnion(targetUid))
            transaction.update(targetRef, "linkedMembers", FieldValue.arrayUnion(myUid))
        }.await()
        
        Log.d(TAG, "Successfully linked $myUid and $targetUid")
    }

    override fun getLinkedFamilyMembers(uid: String): Flow<List<FamilyMember>> = callbackFlow {
        Log.d(TAG, "Listening to linked members for: $uid")
        
        // Listen to the current user's profile to get the list of linked IDs
        val userSubscription = membersCollection.document(uid).addSnapshotListener { userSnapshot, _ ->
            val linkedIds = userSnapshot?.toObject(FamilyMember::class.java)?.linkedMembers ?: emptyList()
            
            if (linkedIds.isEmpty()) {
                trySend(emptyList())
                return@addSnapshotListener
            }

            // In a real production app, we'd listen to the members whose IDs are in linkedIds
            // Firestore 'whereIn' is limited to 10-30 IDs. 
            // For a family app, 30 members is usually enough.
            membersCollection.whereIn("id", linkedIds).addSnapshotListener { membersSnapshot, error ->
                if (error != null) {
                    Log.e(TAG, "Error fetching linked members", error)
                    return@addSnapshotListener
                }
                
                val members = membersSnapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(FamilyMember::class.java)?.copy(id = doc.id)
                }?.sortedBy { it.fullName } ?: emptyList()
                
                trySend(members)
            }
        }
        
        awaitClose { userSubscription.remove() }
    }

    override suspend fun uploadProfilePicture(uid: String, bytes: ByteArray): Result<String> = runCatching {
        Log.d("FamilyConnectStorage", "Upload started for UID: $uid. Size: ${bytes.size} bytes")
        val bucket = storage.reference.bucket
        Log.d("FamilyConnectStorage", "Storage bucket: $bucket")
        
        val fileRef = storageRef.child("$uid.jpg")
        Log.d("FamilyConnectStorage", "Storage path: ${fileRef.path}")
        
        val metadata = storageMetadata {
            contentType = "image/jpeg"
        }
        
        fileRef.putBytes(bytes, metadata).await()
        Log.d("FamilyConnectStorage", "Upload success")
        
        val url = fileRef.downloadUrl.await().toString()
        Log.d("FamilyConnectStorage", "Download URL: $url")
        url
    }.onFailure { 
        Log.e("FamilyConnectStorage", "Upload failed. Exception: ${it.message}", it)
        Log.e("FamilyConnectStorage", "Root cause: ${it.cause?.message}")
    }

    private suspend fun generateUniqueFamilyCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789" // O, I, 0, 1 removed for clarity
        while (true) {
            val code = (1..6).map { chars.random() }.joinToString("")
            val snapshot = membersCollection.whereEqualTo("familyCode", code).get().await()
            if (snapshot.isEmpty) return code
        }
    }
}
