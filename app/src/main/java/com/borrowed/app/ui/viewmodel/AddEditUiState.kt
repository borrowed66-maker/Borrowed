package com.borrowed.app.ui.viewmodel

import com.borrowed.app.data.model.BorrowedItem

/** State shown by the Add/Edit Item screen. */
data class AddEditUiState(
    val item: BorrowedItem? = null,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val isDeleting: Boolean = false,
    val isSaved: Boolean = false,
    val isDeleted: Boolean = false,
    val errorMessage: String? = null
)
