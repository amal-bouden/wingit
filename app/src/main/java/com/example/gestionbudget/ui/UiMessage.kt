package com.example.gestionbudget.ui

import com.example.gestionbudget.data.Txt

/** The mood of a message decides its icon and color in the snackbar. */
enum class MessageTone { SUCCESS, INFO, ERROR }

/**
 * A one-time message for the user ("Expense added", "Entry deleted · Undo").
 * The ViewModel sends these; the app shows each one once as a snackbar.
 */
data class UiMessage(
    val text: Txt,                  // translated when it's shown, in the language of that moment
    val tone: MessageTone = MessageTone.SUCCESS,
    val actionLabel: Txt? = null,
    val onAction: (() -> Unit)? = null,
)
