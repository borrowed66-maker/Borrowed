package com.borrowed.app.ui.item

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
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.borrowed.app.ui.theme.BorrowedTheme
import com.borrowed.app.util.ContactPermissionHelper
import com.borrowed.app.util.ContactPickerHelper
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/** Values entered on the Add/Edit Item screen. */
data class AddEditItemForm(
    val itemName: String,
    val borrowerName: String,
    val contactNumber: String,
    val lentDate: String,
    val returnDate: String,
    val notes: String
)

/** UI for entering and validating a lending record. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditItemScreen(
    onSave: (AddEditItemForm) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    initialItemName: String = "",
    initialBorrowerName: String = "",
    initialContactNumber: String = "",
    initialLentDate: String = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE),
    initialReturnDate: String = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE),
    initialNotes: String = "",
    isLoading: Boolean = false,
    isSaving: Boolean = false,
    isDeleting: Boolean = false,
    errorMessage: String? = null,
    isEditing: Boolean = false,
    onDelete: () -> Unit = {},
    onDismissError: () -> Unit = {}
) {
    var itemName by rememberSaveable(initialItemName) { mutableStateOf(initialItemName) }
    var borrowerName by rememberSaveable(initialBorrowerName) { mutableStateOf(initialBorrowerName) }
    var contactNumber by rememberSaveable(initialContactNumber) { mutableStateOf(initialContactNumber) }
    var lentDate by rememberSaveable(initialLentDate) { mutableStateOf(initialLentDate) }
    var returnDate by rememberSaveable(initialReturnDate) { mutableStateOf(initialReturnDate) }
    var notes by rememberSaveable(initialNotes) { mutableStateOf(initialNotes) }
    var datePickerFor by remember { mutableStateOf<String?>(null) }
    var showDeleteConfirmation by remember { mutableStateOf(false) }
    var showValidationErrors by remember { mutableStateOf(false) }

    val itemNameError = showValidationErrors && itemName.isBlank()
    val borrowerNameError = showValidationErrors && borrowerName.isBlank()
    val contactDigits = contactNumber.filter { it.isDigit() }
    val contactNumberInvalid = contactNumber.isNotBlank() &&
        (contactDigits.length !in 7..15 ||
            contactNumber.any { !it.isDigit() && it !in "+ -()" })
    val contactNumberError = showValidationErrors && contactNumberInvalid
    val parsedLentDate = runCatching { LocalDate.parse(lentDate) }.getOrNull()
    val parsedReturnDate = runCatching { LocalDate.parse(returnDate) }.getOrNull()
    val lentDateError = showValidationErrors && parsedLentDate == null
    val returnDateError = showValidationErrors &&
        (parsedReturnDate == null ||
            (parsedLentDate != null && parsedReturnDate.isBefore(parsedLentDate)))
    val context = LocalContext.current
    var contactsPermissionGranted by remember {
        mutableStateOf(ContactPermissionHelper.hasContactsPermission(context))
    }
    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        contactsPermissionGranted = granted
        if (!granted) {
            Toast.makeText(context, "Contacts permission was not granted.", Toast.LENGTH_SHORT).show()
        }
    }
    val contactPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickContact()
    ) { contactUri ->
        if (contactUri != null) {
            val contact = runCatching {
                ContactPickerHelper.getContactDetails(context, contactUri)
            }.getOrNull()

            if (contact != null) {
                if (contact.name.isNotBlank()) borrowerName = contact.name
                contactNumber = contact.phoneNumber
            } else {
                Toast.makeText(
                    context,
                    "The selected contact does not have a phone number.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = if (isEditing) "Edit lending record" else "Add lending record",
            style = MaterialTheme.typography.headlineMedium
        )
        if (isLoading) {
            Text("Loading lending record…", color = MaterialTheme.colorScheme.primary)
        }
        errorMessage?.let { message ->
            Text(message, color = MaterialTheme.colorScheme.error)
            TextButton(onClick = onDismissError) { Text("Dismiss") }
        }
        Text(
            text = "Enter the item and borrower details below.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = itemName,
            onValueChange = { itemName = it },
            enabled = !isLoading && !isSaving,
            label = { Text("Item name") },
            placeholder = { Text("e.g. Calculator") },
            singleLine = true,
            isError = itemNameError,
            supportingText = if (itemNameError) {
                { Text("Enter the item name.") }
            } else null,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = borrowerName,
            onValueChange = { borrowerName = it },
            enabled = !isLoading && !isSaving,
            label = { Text("Borrower name") },
            placeholder = { Text("Who borrowed the item?") },
            singleLine = true,
            isError = borrowerNameError,
            supportingText = if (borrowerNameError) {
                { Text("Enter the borrower's name.") }
            } else null,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = contactNumber,
            onValueChange = { contactNumber = it },
            enabled = !isLoading && !isSaving,
            label = { Text("Contact number (optional)") },
            placeholder = { Text("Enter phone number") },
            singleLine = true,
            isError = contactNumberError,
            supportingText = if (contactNumberError) {
                { Text("Enter a valid phone number with 7 to 15 digits.") }
            } else null,
            modifier = Modifier.fillMaxWidth()
        )
        if (contactsPermissionGranted) {
            TextButton(
                onClick = { contactPickerLauncher.launch(null) },
                enabled = !isLoading && !isSaving
            ) {
                Text("Choose from contacts")
            }
            Text(
                text = "Select a contact to fill in the borrower's name and phone number.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            TextButton(
                onClick = {
                    contactsPermissionLauncher.launch(ContactPermissionHelper.CONTACTS_PERMISSION)
                },
                enabled = !isLoading && !isSaving
            ) {
                Text("Allow access to contacts")
            }
        }

        OutlinedTextField(
            value = lentDate,
            onValueChange = {},
            readOnly = true,
            label = { Text("Lending date") },
            trailingIcon = {
                TextButton(onClick = { datePickerFor = "lent" }) { Text("Choose") }
            },
            isError = lentDateError,
            supportingText = if (lentDateError) {
                { Text("Choose a valid lending date.") }
            } else null,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = returnDate,
            onValueChange = {},
            readOnly = true,
            label = { Text("Expected return date") },
            trailingIcon = {
                TextButton(onClick = { datePickerFor = "return" }) { Text("Choose") }
            },
            isError = returnDateError,
            supportingText = if (returnDateError) {
                {
                    Text(
                        if (parsedReturnDate == null) {
                            "Choose a valid expected return date."
                        } else {
                            "Return date cannot be before the lending date."
                        }
                    )
                }
            } else null,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            enabled = !isLoading && !isSaving,
            label = { Text("Notes (optional)") },
            placeholder = { Text("Add any useful details") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TextButton(
                onClick = onCancel,
                enabled = !isSaving && !isDeleting,
                modifier = Modifier.weight(1f)
            ) {
                Text("Cancel")
            }
            Button(
                enabled = !isLoading && !isSaving && !isDeleting,
                onClick = {
                    showValidationErrors = true
                    if (itemName.isBlank() || borrowerName.isBlank() ||
                        contactNumberInvalid || parsedLentDate == null ||
                        parsedReturnDate == null || parsedReturnDate.isBefore(parsedLentDate)
                    ) {
                        return@Button
                    }

                    onSave(
                        AddEditItemForm(
                            itemName = itemName.trim(),
                            borrowerName = borrowerName.trim(),
                            contactNumber = contactNumber.trim(),
                            lentDate = lentDate,
                            returnDate = returnDate,
                            notes = notes.trim()
                        )
                    )
                },
                modifier = Modifier.weight(1f)
            ) {
                Text(if (isSaving) "Saving…" else "Save")
            }
        }

        if (isEditing) {
            TextButton(
                onClick = { showDeleteConfirmation = true },
                enabled = !isSaving && !isDeleting,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (isDeleting) "Deleting…" else "Delete lending record", color = MaterialTheme.colorScheme.error)
            }
        }
    }

    if (showDeleteConfirmation) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text("Delete lending record?") },
            text = { Text("This record will be permanently deleted. This action cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirmation = false
                    onDelete()
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmation = false }) { Text("Cancel") }
            }
        )
    }

    if (datePickerFor != null) {
        val currentDate = if (datePickerFor == "lent") lentDate else returnDate
        val parsedDate = runCatching { LocalDate.parse(currentDate) }
            .getOrDefault(LocalDate.now())
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = parsedDate
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { datePickerFor = null },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        val selectedDate = Instant.ofEpochMilli(millis)
                            .atZone(ZoneOffset.UTC)
                            .toLocalDate()
                            .format(DateTimeFormatter.ISO_LOCAL_DATE)
                        if (datePickerFor == "lent") lentDate = selectedDate
                        else returnDate = selectedDate
                    }
                    datePickerFor = null
                }) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { datePickerFor = null }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AddEditItemScreenPreview() {
    BorrowedTheme {
        AddEditItemScreen(
            onSave = {},
            onCancel = {}
        )
    }
}
