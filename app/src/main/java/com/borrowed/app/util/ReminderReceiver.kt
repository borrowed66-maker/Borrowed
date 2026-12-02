package com.borrowed.app.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Receives a scheduled alarm and displays the return reminder notification. */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_SHOW_REMINDER) return

        val itemName = intent.getStringExtra(EXTRA_ITEM_NAME).orEmpty()
        val borrowerName = intent.getStringExtra(EXTRA_BORROWER_NAME).orEmpty()
        if (itemName.isBlank()) return

        NotificationHelper.showNotification(
            context = context,
            notificationId = intent.getStringExtra(EXTRA_ITEM_ID)?.hashCode() ?: itemName.hashCode(),
            title = "Return reminder",
            message = "$itemName is due to be returned by $borrowerName."
        )
    }

    companion object {
        const val ACTION_SHOW_REMINDER = "com.borrowed.app.SHOW_RETURN_REMINDER"
        const val EXTRA_ITEM_ID = "extra_item_id"
        const val EXTRA_ITEM_NAME = "extra_item_name"
        const val EXTRA_BORROWER_NAME = "extra_borrower_name"
    }
}
