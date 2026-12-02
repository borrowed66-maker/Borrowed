package com.borrowed.app.util

import android.content.Context
import android.net.Uri
import android.provider.ContactsContract

/** The name and phone number read from a selected contact. */
data class ContactDetails(
    val name: String,
    val phoneNumber: String
)

/** Reads the selected contact's name and first available phone number. */
object ContactPickerHelper {

    fun getContactDetails(context: Context, contactUri: Uri): ContactDetails? {
        val resolver = context.contentResolver
        var contactId: String? = null
        var contactName = ""

        resolver.query(
            contactUri,
            arrayOf(
                ContactsContract.Contacts._ID,
                ContactsContract.Contacts.DISPLAY_NAME
            ),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                contactId = cursor.getString(
                    cursor.getColumnIndexOrThrow(ContactsContract.Contacts._ID)
                )
                contactName = cursor.getString(
                    cursor.getColumnIndexOrThrow(ContactsContract.Contacts.DISPLAY_NAME)
                ) ?: ""
            }
        }

        val id = contactId ?: return null
        var phoneNumber: String? = null

        resolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
            "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
            arrayOf(id),
            "${ContactsContract.CommonDataKinds.Phone.IS_SUPER_PRIMARY} DESC"
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                phoneNumber = cursor.getString(
                    cursor.getColumnIndexOrThrow(
                        ContactsContract.CommonDataKinds.Phone.NUMBER
                    )
                )
            }
        }

        val number = phoneNumber ?: return null
        return ContactDetails(name = contactName, phoneNumber = number)
    }
}
