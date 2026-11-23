package com.borrowed.app.navigation

object AppRoutes {
    const val HOME = "home"
    const val ADD_EDIT_ITEM = "add_edit_item?itemId={itemId}"
    const val ADD_EDIT_ITEM_BASE = "add_edit_item"
    const val SETTINGS = "settings"
    const val AUTHENTICATION = "authentication"

    fun addEditItem(itemId: String? = null): String =
        if (itemId.isNullOrBlank()) ADD_EDIT_ITEM_BASE else "$ADD_EDIT_ITEM_BASE?itemId=$itemId"
}
