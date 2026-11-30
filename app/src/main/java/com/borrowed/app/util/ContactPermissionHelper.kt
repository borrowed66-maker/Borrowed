package com.borrowed.app.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager

/** Small helper for checking permission to read the user's contacts. */
object ContactPermissionHelper {

    const val CONTACTS_PERMISSION = Manifest.permission.READ_CONTACTS

    fun hasContactsPermission(context: Context): Boolean {
        return context.checkSelfPermission(CONTACTS_PERMISSION) == PackageManager.PERMISSION_GRANTED
    }
}
