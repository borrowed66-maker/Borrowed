package com.borrowed.app.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.borrowed.app.data.model.BorrowedItem
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** Schedules a reminder for 9:00 am on an item's expected return date. */
object ReminderScheduler {

    private const val REMINDER_HOUR = 9

    /** Schedules a reminder. Returns false if the item has no ID or its reminder time has passed. */
    fun scheduleReminder(context: Context, item: BorrowedItem): Boolean {
        val itemId = item.id ?: return false

        // Remove an older alarm before checking the updated record.
        // This prevents a previous reminder firing after the due date changes.
        cancelReminder(context, itemId)

        if (item.isReturned) return false

        val returnDate = try {
            LocalDate.parse(item.returnDate)
        } catch (_: Exception) {
            return false
        }
        val reminderTime = returnDate.atTime(LocalTime.of(REMINDER_HOUR, 0))
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

        if (reminderTime <= System.currentTimeMillis()) return false

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = createPendingIntent(context, item)

        // This inexact alarm does not require the special exact-alarm permission.
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            reminderTime,
            pendingIntent
        )
        return true
    }

    /** Cancels the scheduled reminder for the given item. */
    fun cancelReminder(context: Context, itemId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = createPendingIntent(context, itemId)
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun createPendingIntent(context: Context, item: BorrowedItem): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_SHOW_REMINDER
            data = android.net.Uri.parse("borrowed://reminder/${item.id}")
            putExtra(ReminderReceiver.EXTRA_ITEM_ID, item.id)
            putExtra(ReminderReceiver.EXTRA_ITEM_NAME, item.itemName)
            putExtra(ReminderReceiver.EXTRA_BORROWER_NAME, item.borrowerName)
        }
        return PendingIntent.getBroadcast(
            context,
            item.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createPendingIntent(context: Context, itemId: String): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_SHOW_REMINDER
            data = android.net.Uri.parse("borrowed://reminder/$itemId")
        }
        return PendingIntent.getBroadcast(
            context,
            itemId.hashCode(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: PendingIntent.getBroadcast(
            context,
            itemId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
