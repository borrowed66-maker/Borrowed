package com.borrowed.app.ui.home

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.borrowed.app.data.model.BorrowedItem
import com.borrowed.app.ui.components.BorrowedItemPreviewDialog
import com.borrowed.app.ui.components.ConfirmationDialog
import com.borrowed.app.ui.viewmodel.HomeFilter
import com.borrowed.app.ui.viewmodel.HomeUiState
import com.borrowed.app.ui.viewmodel.isOverdue

/**
 * Home dashboard UI with item filters and overdue information.
 *
 * Displays the signed-in user's records and sends actions to the Home ViewModel.
 */
@Composable
fun HomeScreen(
    state: HomeUiState,
    onAddItem: () -> Unit,
    onItemClick: (BorrowedItem) -> Unit,
    onSettings: () -> Unit,
    onSignOut: () -> Unit,
    onRetry: () -> Unit,
    onFilterChange: (HomeFilter) -> Unit,
    onMarkReturned: (String) -> Unit,
    notificationsEnabled: Boolean,
    onEnableReminders: () -> Unit
) {
    var selectedItem by remember { mutableStateOf<BorrowedItem?>(null) }
    var itemToMarkReturned by remember { mutableStateOf<BorrowedItem?>(null) }

    val totalItems = state.items.size
    val returnedItems = state.items.count { it.isReturned }
    val activeItems = totalItems - returnedItems

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Borrowed",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Keep track of the things you lend.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedButton(onClick = onSettings) {
                Text("Settings")
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        Button(
            onClick = onAddItem,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("＋  Add an item")
        }

        if (!notificationsEnabled) {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onEnableReminders,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Enable return reminders")
            }
            Text(
                text = "Allow notifications to receive reminders on expected return dates.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (state.errorMessage != null && state.items.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                )
            ) {
                Text(
                    text = state.errorMessage,
                    modifier = Modifier.padding(14.dp),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        Text(
            text = "Your lending summary",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SummaryCard("Total", totalItems.toString())
            SummaryCard("With others", activeItems.toString())
            SummaryCard("Returned", returnedItems.toString())
            SummaryCard("Overdue", state.overdueCount.toString())
        }

        Spacer(modifier = Modifier.height(26.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Your items",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "${state.filteredItems.size} shown",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HomeFilter.values().forEach { filter ->
                FilterChip(
                    selected = state.selectedFilter == filter,
                    onClick = { onFilterChange(filter) },
                    label = {
                        Text(
                            when (filter) {
                                HomeFilter.ALL -> "All"
                                HomeFilter.ACTIVE -> "Active"
                                HomeFilter.RETURNED -> "Returned"
                                HomeFilter.OVERDUE -> "Overdue (${state.overdueCount})"
                            }
                        )
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        when {
            state.isLoading && !state.hasLoaded -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Loading your items…")
                }
            }

            state.errorMessage != null && state.items.isEmpty() -> {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Couldn't load your items",
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = state.errorMessage,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(onClick = onRetry) {
                            Text("Try again")
                        }
                    }
                }
            }

            state.filteredItems.isEmpty() -> {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = when (state.selectedFilter) {
                                HomeFilter.ALL -> "No items yet"
                                HomeFilter.ACTIVE -> "No active items"
                                HomeFilter.RETURNED -> "No returned items"
                                HomeFilter.OVERDUE -> "No overdue items"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (state.selectedFilter == HomeFilter.ALL) {
                                "Add an item when you lend something to someone."
                            } else {
                                "There are no items in this filter."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (state.selectedFilter == HomeFilter.ALL) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(onClick = onAddItem) {
                                Text("Add your first item")
                            }
                        }
                    }
                }
            }

            else -> {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    state.filteredItems.forEach { item ->
                        BorrowedItemCard(
                            item = item,
                            onClick = { onItemClick(item) }
                        )
                    }
                }
            }
        }

        if (state.isLoading && state.hasLoaded) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator()
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        OutlinedButton(
            onClick = onSignOut,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Sign out")
        }
        Spacer(modifier = Modifier.height(12.dp))
    }

    selectedItem?.let { item ->
        BorrowedItemPreviewDialog(
            item = item,
            onDismiss = { selectedItem = null },
            onEdit = {
                selectedItem = null
                onItemClick(item)
            },
            onMarkReturned = {
                selectedItem = null
                itemToMarkReturned = item
            }
        )
    }

    itemToMarkReturned?.let { item ->
        ConfirmationDialog(
            title = "Mark as returned?",
            message = "Confirm that ${item.itemName} has been returned by ${item.borrowerName}.",
            confirmText = "Mark returned",
            onConfirm = {
                item.id?.let(onMarkReturned)
                itemToMarkReturned = null
            },
            onDismiss = { itemToMarkReturned = null }
        )
    }
}

@Composable
private fun SummaryCard(
    title: String,
    value: String
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 16.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@Composable
private fun BorrowedItemCard(
    item: BorrowedItem,
    onClick: () -> Unit
) {
    val overdue = item.isOverdue()

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.itemName,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Surface(
                    color = when {
                        item.isReturned -> MaterialTheme.colorScheme.secondaryContainer
                        overdue -> MaterialTheme.colorScheme.errorContainer
                        else -> MaterialTheme.colorScheme.primaryContainer
                    },
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = when {
                            item.isReturned -> "Returned"
                            overdue -> "Overdue"
                            else -> "With borrower"
                        },
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = when {
                            item.isReturned -> MaterialTheme.colorScheme.onSecondaryContainer
                            overdue -> MaterialTheme.colorScheme.onErrorContainer
                            else -> MaterialTheme.colorScheme.onPrimaryContainer
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(7.dp))
            Text(
                text = "Borrowed by ${item.borrowerName}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Lent: ${item.lentDate}   •   Due: ${item.returnDate}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
