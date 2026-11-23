package com.borrowed.app.ui.viewmodel

import com.borrowed.app.data.model.BorrowedItem

/** State displayed by the Home screen. */
data class HomeUiState(
    val items: List<BorrowedItem> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val hasLoaded: Boolean = false
)
