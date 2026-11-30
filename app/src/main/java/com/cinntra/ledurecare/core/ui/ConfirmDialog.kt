package com.cinntra.ledurecare.core.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.cinntra.ledurecare.R
import com.cinntra.ledurecare.ui.theme.Green600
import com.cinntra.ledurecare.ui.theme.Ink
import com.cinntra.ledurecare.ui.theme.Muted

/** "Are you sure?" before a form is sent. Nothing is sent until the user confirms. */
@Composable
fun ConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    title: String = stringResource(R.string.confirm_title),
    message: String = stringResource(R.string.confirm_message),
    confirmLabel: String = stringResource(R.string.confirm_yes),
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.ExtraBold, color = Ink) },
        text = { Text(message, color = Muted) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirmLabel, color = Green600, fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.sheet_cancel), color = Muted) } },
    )
}

/**
 * Wraps [onSubmit] so it asks first. While the form is not [ready] (a required field is empty) it calls [onSubmit]
 * straight away, so the form shows its own "Required" errors instead of a question about an unfinished form.
 */
@Composable
fun confirmedSubmit(
    ready: Boolean,
    title: String = stringResource(R.string.confirm_title),
    message: String = stringResource(R.string.confirm_message),
    confirmLabel: String = stringResource(R.string.confirm_yes),
    onSubmit: () -> Unit,
): () -> Unit {
    var asking by remember { mutableStateOf(false) }
    if (asking) {
        ConfirmDialog(
            onConfirm = {
                asking = false
                onSubmit()
            },
            onDismiss = { asking = false },
            title = title,
            message = message,
            confirmLabel = confirmLabel,
        )
    }
    return { if (ready) asking = true else onSubmit() }
}
