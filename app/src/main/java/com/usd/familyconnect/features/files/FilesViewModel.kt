package com.usd.familyconnect.features.files

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.usd.familyconnect.data.model.MediaItem
import com.usd.familyconnect.data.model.MediaType
import com.usd.familyconnect.data.repository.MediaRepository
import com.usd.familyconnect.data.repository.firebase.FirebaseMediaRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface FilesUiState {
    data object Loading : FilesUiState
    data class Success(
        val photos: List<MediaItem>,
        val videos: List<MediaItem>,
        val documents: List<MediaItem>
    ) : FilesUiState
    data class Error(val message: String) : FilesUiState
    data object Empty : FilesUiState
}

class FilesViewModel(
    private val repository: MediaRepository = FirebaseMediaRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow<FilesUiState>(FilesUiState.Loading)
    val uiState: StateFlow<FilesUiState> = _uiState.asStateFlow()

    private val _selectedItems = MutableStateFlow<Set<String>>(emptySet())
    val selectedItems: StateFlow<Set<String>> = _selectedItems.asStateFlow()

    private val _isSelectionMode = MutableStateFlow(false)
    val isSelectionMode: StateFlow<Boolean> = _isSelectionMode.asStateFlow()

    private val _selectedTabIndex = MutableStateFlow(0)
    val selectedTabIndex: StateFlow<Int> = _selectedTabIndex.asStateFlow()

    init {
        loadFiles()
    }

    private fun loadFiles() {
        repository.getGalleryItems()
            .onEach { items ->
                if (items.isEmpty()) {
                    _uiState.value = FilesUiState.Empty
                } else {
                    val photos = items.filter { it.mediaType == MediaType.IMAGE }
                    val videos = items.filter { it.mediaType == MediaType.VIDEO }
                    val docs = items.filter { it.mediaType == MediaType.DOCUMENT }
                    _uiState.value = FilesUiState.Success(photos, videos, docs)
                }
            }
            .catch { e ->
                _uiState.value = FilesUiState.Error(e.message ?: "Unknown error")
            }
            .launchIn(viewModelScope)
    }

    fun toggleSelectionMode() {
        _isSelectionMode.value = !_isSelectionMode.value
        if (!_isSelectionMode.value) {
            _selectedItems.value = emptySet()
        }
    }

    fun toggleSelection(itemId: String) {
        if (!_isSelectionMode.value) {
            _isSelectionMode.value = true
        }
        _selectedItems.value = if (_selectedItems.value.contains(itemId)) {
            _selectedItems.value - itemId
        } else {
            _selectedItems.value + itemId
        }
    }

    fun deleteSelectedItems() {
        val currentState = _uiState.value
        if (currentState is FilesUiState.Success) {
            viewModelScope.launch {
                val allItems = currentState.photos + currentState.videos + currentState.documents
                val itemsToDelete = allItems.filter { _selectedItems.value.contains(it.id) }
                itemsToDelete.forEach { item ->
                    repository.deleteMedia(item.id, item.downloadUrl)
                }
                _selectedItems.value = emptySet()
                _isSelectionMode.value = false
            }
        }
    }

    fun clearSelection() {
        _selectedItems.value = emptySet()
        _isSelectionMode.value = false
    }

    fun updateSelectedTab(index: Int) {
        if (_selectedTabIndex.value != index) {
            _selectedTabIndex.value = index
        }
    }
}
