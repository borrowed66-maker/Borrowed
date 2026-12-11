package com.borrowed.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.borrowed.app.data.model.BorrowedItem
import com.borrowed.app.data.remote.SupabaseClientProvider
import com.borrowed.app.data.repository.BorrowedItemRepository
import com.borrowed.app.ui.item.AddEditItemForm
import io.github.jan.supabase.auth.auth
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Loads, validates and saves lending records. */
class AddEditViewModel(
    private val repository: BorrowedItemRepository = BorrowedItemRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddEditUiState())
    val uiState = _uiState.asStateFlow()

    fun loadItem(itemId: String?) {
        if (itemId.isNullOrBlank()) return
        if (_uiState.value.item?.id == itemId || _uiState.value.isLoading) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val item = repository.getItems().getOrThrow().firstOrNull { it.id == itemId }
                if (item == null) {
                    _uiState.update { it.copy(errorMessage = "This lending record could not be found.") }
                } else {
                    _uiState.update { it.copy(item = item) }
                }
            } catch (exception: Exception) {
                _uiState.update { it.copy(errorMessage = readableError(exception)) }
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun save(form: AddEditItemForm) {
        val validationError = validate(form)
        if (validationError != null) {
            _uiState.update { it.copy(errorMessage = validationError, isSaved = false) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null, isSaved = false) }
            try {
                val userId = SupabaseClientProvider.client.auth.currentUserOrNull()?.id
                    ?: error("Please sign in again before saving a lending record.")
                val currentItem = _uiState.value.item
                val item = BorrowedItem(
                    id = currentItem?.id,
                    userId = userId,
                    itemName = form.itemName.trim(),
                    borrowerName = form.borrowerName.trim(),
                    contactNumber = form.contactNumber.trim().ifBlank { null },
                    lentDate = form.lentDate,
                    returnDate = form.returnDate,
                    notes = form.notes.trim().ifBlank { null },
                    isReturned = currentItem?.isReturned ?: false,
                    createdAt = currentItem?.createdAt
                )

                if (currentItem == null) {
                    val savedItem = repository.addItem(item).getOrThrow()
                    _uiState.update { it.copy(item = savedItem, isSaved = true) }
                } else {
                    repository.updateItem(item).getOrThrow()
                    _uiState.update { it.copy(item = item, isSaved = true) }
                }
            } catch (exception: Exception) {
                _uiState.update { it.copy(errorMessage = readableError(exception)) }
            } finally {
                _uiState.update { it.copy(isSaving = false) }
            }
        }
    }

    fun deleteItem() {
        val itemId = _uiState.value.item?.id ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isDeleting = true, errorMessage = null, isDeleted = false) }
            try {
                repository.deleteItem(itemId).getOrThrow()
                _uiState.update { it.copy(isDeleted = true) }
            } catch (exception: Exception) {
                _uiState.update { it.copy(errorMessage = readableError(exception)) }
            } finally {
                _uiState.update { it.copy(isDeleting = false) }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun validate(form: AddEditItemForm): String? {
        if (form.itemName.isBlank()) return "Enter the item name."
        if (form.borrowerName.isBlank()) return "Enter the borrower's name."
        if (form.contactNumber.isNotBlank()) {
            val digits = form.contactNumber.filter { it.isDigit() }
            if (digits.length !in 7..15 ||
                form.contactNumber.any { !it.isDigit() && it !in "+ -()" }
            ) {
                return "Enter a valid contact number with 7 to 15 digits."
            }
        }
        val lentDate = try {
            LocalDate.parse(form.lentDate)
        } catch (_: Exception) {
            return "Choose a valid lending date."
        }

        val returnDate = try {
            LocalDate.parse(form.returnDate)
        } catch (_: Exception) {
            return "Choose a valid expected return date."
        }
        if (returnDate.isBefore(lentDate)) {
            return "The expected return date cannot be before the lending date."
        }
        return null
    }

    private fun readableError(exception: Exception): String {
        val message = exception.message?.trim().orEmpty()
        return if (message.isBlank()) "Something went wrong. Please try again." else message.take(220)
    }
}
