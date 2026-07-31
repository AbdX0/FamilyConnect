package com.usd.familyconnect.features.home

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.usd.familyconnect.data.model.FamilyMember
import com.usd.familyconnect.data.repository.FamilyRepository
import com.usd.familyconnect.data.repository.PresenceRepository
import com.usd.familyconnect.data.repository.firebase.FirebaseFamilyRepository
import com.usd.familyconnect.data.repository.firebase.FirebasePresenceRepository
import kotlinx.coroutines.flow.*

/**
 * ViewModel for the Home screen.
 */
class HomeViewModel(
    val familyRepository: FamilyRepository = FirebaseFamilyRepository(),
    private val presenceRepository: PresenceRepository = FirebasePresenceRepository()
) : ViewModel() {

    private val TAG = "FamilyConnectFamily"
    private val _familyMembers = MutableStateFlow<List<FamilyMember>>(emptyList())
    val familyMembers: StateFlow<List<FamilyMember>> = _familyMembers.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _uiError = MutableStateFlow<String?>(null)
    val uiError: StateFlow<String?> = _uiError.asStateFlow()

    private var currentUserId: String? = null

    fun init(userId: String) {
        if (currentUserId == userId) return
        currentUserId = userId
        loadFamilyData(userId)
    }

    private fun loadFamilyData(userId: String) {
        Log.d(TAG, "HomeViewModel: loadFamilyData started for $userId")
        _isLoading.value = true
        _uiError.value = null

        familyRepository.getLinkedFamilyMembers(userId)
            .onEach { members ->
                Log.d(TAG, "HomeViewModel: Received ${members.size} linked members")
                _familyMembers.value = members
                _isLoading.value = false
            }
            .catch { e ->
                Log.e(TAG, "HomeViewModel: Error loading family data", e)
                _uiError.value = "Failed to load family: ${e.localizedMessage}"
                _isLoading.value = false
            }
            .launchIn(viewModelScope)
    }

    fun refresh() {
        currentUserId?.let { loadFamilyData(it) }
    }
}
