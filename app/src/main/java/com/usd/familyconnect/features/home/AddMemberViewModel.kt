package com.usd.familyconnect.features.home

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.usd.familyconnect.data.repository.FamilyRepository
import com.usd.familyconnect.data.repository.firebase.FirebaseFamilyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface AddMemberUiState {
    data object Idle : AddMemberUiState
    data object Loading : AddMemberUiState
    data object Success : AddMemberUiState
    data class Error(val message: String) : AddMemberUiState
}

class AddMemberViewModel(
    private val familyRepository: FamilyRepository = FirebaseFamilyRepository()
) : ViewModel() {

    private val TAG = "FamilyConnectFamily"
    
    private val _uiState = MutableStateFlow<AddMemberUiState>(AddMemberUiState.Idle)
    val uiState: StateFlow<AddMemberUiState> = _uiState.asStateFlow()

    fun addMemberByCode(myUid: String, code: String) {
        if (code.isBlank() || code.length != 6) {
            _uiState.value = AddMemberUiState.Error("Please enter a valid 6-character code.")
            return
        }

        viewModelScope.launch {
            _uiState.value = AddMemberUiState.Loading
            val result = familyRepository.addMemberByCode(myUid, code.trim().uppercase())
            
            result.onSuccess {
                _uiState.value = AddMemberUiState.Success
            }.onFailure { e ->
                Log.e(TAG, "Failed to add member", e)
                _uiState.value = AddMemberUiState.Error(e.localizedMessage ?: "Failed to add member.")
            }
        }
    }

    fun resetState() {
        _uiState.value = AddMemberUiState.Idle
    }
}
