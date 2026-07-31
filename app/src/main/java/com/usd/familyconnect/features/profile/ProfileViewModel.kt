package com.usd.familyconnect.features.profile

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.usd.familyconnect.data.model.FamilyMember
import com.usd.familyconnect.data.repository.FamilyRepository
import com.usd.familyconnect.data.repository.firebase.FirebaseFamilyRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface ProfileUiEffect {
    data class ShowSnackbar(val message: String) : ProfileUiEffect
}

class ProfileViewModel(
    private val familyRepository: FamilyRepository = FirebaseFamilyRepository()
) : ViewModel() {

    private val _userState = MutableStateFlow<FamilyMember?>(null)
    val userState = _userState.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving = _isSaving.asStateFlow()

    private val _uiEffect = MutableSharedFlow<ProfileUiEffect>()
    val uiEffect = _uiEffect.asSharedFlow()

    fun init(user: FamilyMember) {
        if (_userState.value == null) {
            _userState.value = user
        }
    }

    fun updateProfile(name: String, photoBytes: ByteArray?) {
        val currentUser = _userState.value ?: return
        
        viewModelScope.launch {
            _isSaving.value = true
            Log.d("FamilyConnectStorage", "Update started for user: ${currentUser.id}. Photo change: ${photoBytes != null}")
            
            var photoUrl = currentUser.profilePhotoUrl
            
            if (photoBytes != null) {
                Log.d("FamilyConnectStorage", "Image selected. size: ${photoBytes.size} bytes")
                val uploadResult = familyRepository.uploadProfilePicture(currentUser.id, photoBytes)
                if (uploadResult.isSuccess) {
                    photoUrl = uploadResult.getOrNull()
                    Log.d("FamilyConnectStorage", "Upload successful. New URL: $photoUrl")
                } else {
                    val exception = uploadResult.exceptionOrNull()
                    Log.e("FamilyConnectStorage", "Upload failed in ViewModel. Error: ${exception?.message}", exception)
                    _uiEffect.emit(ProfileUiEffect.ShowSnackbar("Failed to upload photo: ${exception?.localizedMessage}"))
                    _isSaving.value = false
                    return@launch
                }
            }
            
            val updatedUser = currentUser.copy(
                fullName = name,
                profilePhotoUrl = photoUrl
            )
            
            Log.d("FamilyConnectStorage", "Updating Firestore profile for UID: ${updatedUser.id}")
            val result = familyRepository.updateProfile(updatedUser)
            if (result.isSuccess) {
                _userState.value = updatedUser
                Log.d("FamilyConnectStorage", "Firestore updated successfully")
                _uiEffect.emit(ProfileUiEffect.ShowSnackbar("Profile updated successfully"))
            } else {
                val firestoreEx = result.exceptionOrNull()
                Log.e("FamilyConnectStorage", "Firestore update failed. Error: ${firestoreEx?.message}", firestoreEx)
                _uiEffect.emit(ProfileUiEffect.ShowSnackbar("Failed to update profile: ${firestoreEx?.localizedMessage}"))
            }
            
            _isSaving.value = false
        }
    }
}
