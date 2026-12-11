package com.borrowed.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.borrowed.app.data.repository.BorrowedItemRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Loads the signed-in user's lending records for the Home screen. */
class HomeViewModel(
    private val repository: BorrowedItemRepository = BorrowedItemRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState = _uiState.asStateFlow()

    init {
        loadItems()
    }

    /** Loads or refreshes the current user's lending records. */
    fun loadItems() {
        if (_uiState.value.isLoading) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    errorMessage = null
                )
            }

            try {
                val items = repository.getItems().getOrThrow()
                _uiState.update {
                    it.copy(
                        items = items,
                        isLoading = false,
                        hasLoaded = true,
                        errorMessage = null
                    )
                }
            } catch (exception: Exception) {
                val message = readableError(
                    exception,
                    "Unable to load your lending records. Please try again."
                )

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        hasLoaded = true,
                        errorMessage = message
                    )
                }
            }
        }
    }

    /** Deletes all records for the signed-in user. */
    fun clearAllItems(onSuccess: () -> Unit) {
        if (_uiState.value.isClearingRecords) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(isClearingRecords = true, errorMessage = null)
            }

            try {
                repository.deleteAllItems().getOrThrow()
                _uiState.update {
                    it.copy(
                        items = emptyList(),
                        isClearingRecords = false,
                        errorMessage = null
                    )
                }
                onSuccess()
            } catch (exception: Exception) {
                val message = readableError(
                    exception,
                    "Unable to clear your lending records. Please try again."
                )
                _uiState.update {
                    it.copy(
                        isClearingRecords = false,
                        errorMessage = message
                    )
                }
            }
        }
    }

    /** Changes the filter used by the Home screen item list. */
    fun selectFilter(filter: HomeFilter) {
        _uiState.update { it.copy(selectedFilter = filter) }
    }


    /** Marks a lending record as returned and refreshes the Home list. */
    fun markAsReturned(itemId: String) {
        viewModelScope.launch {
            try {
                repository.markAsReturned(itemId).getOrThrow()
                _uiState.update { current ->
                    current.copy(
                        items = current.items.map { item ->
                            if (item.id == itemId) item.copy(isReturned = true) else item
                        },
                        errorMessage = null
                    )
                }
            } catch (exception: Exception) {
                val message = readableError(
                    exception,
                    "Unable to update this lending record. Please try again."
                )
                _uiState.update { it.copy(errorMessage = message) }
            }
        }
    }

    private fun readableError(exception: Exception, fallbackMessage: String): String {
        val message = exception.message?.trim()

        if (message.isNullOrBlank()) {
            return fallbackMessage
        }

        return message.take(220)
    }

    /** Clears the error message after it has been displayed. */
    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
