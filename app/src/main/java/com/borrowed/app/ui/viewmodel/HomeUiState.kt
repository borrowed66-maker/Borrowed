package com.borrowed.app.ui.viewmodel

import com.borrowed.app.data.model.BorrowedItem
import java.time.LocalDate

/** Filters available for the Home screen item list. */
enum class HomeFilter {
    ALL,
    ACTIVE,
    RETURNED,
    OVERDUE
}

/** State displayed by the Home screen. */
data class HomeUiState(
    val items: List<BorrowedItem> = emptyList(),
    val isLoading: Boolean = false,
    val isClearingRecords: Boolean = false,
    val errorMessage: String? = null,
    val hasLoaded: Boolean = false,
    val selectedFilter: HomeFilter = HomeFilter.ALL
) {
    /** Items whose return date has passed and have not been returned. */
    val overdueItems: List<BorrowedItem>
        get() = items.filter { it.isOverdue() }

    /** Number of items that are currently overdue. */
    val overdueCount: Int
        get() = overdueItems.size

    /** Items shown after applying the selected Home screen filter. */
    val filteredItems: List<BorrowedItem>
        get() = when (selectedFilter) {
            HomeFilter.ALL -> items
            HomeFilter.ACTIVE -> items.filter { !it.isReturned }
            HomeFilter.RETURNED -> items.filter { it.isReturned }
            HomeFilter.OVERDUE -> overdueItems
        }
}

/** Checks whether an item is overdue using its yyyy-MM-dd return date. */
fun BorrowedItem.isOverdue(today: LocalDate = LocalDate.now()): Boolean {
    if (isReturned) return false

    val dueDate = try {
        LocalDate.parse(returnDate)
    } catch (_: Exception) {
        return false
    }

    return dueDate.isBefore(today)
}
