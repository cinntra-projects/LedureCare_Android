package com.cinntra.ledurecare.core.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/**
 * A dialog that stays put while the keyboard opens. A normal dialog is a small window that the system re-centres every
 * time the keyboard changes its size, so a form in it jumped up and down while the user typed and its lower fields ended
 * up behind the keyboard. This one fills the screen (transparent, the usual dim behind it), lifts its content above the
 * keyboard with [imePadding], and lets the content scroll. A tap outside the card closes it, as with a normal dialog.
 */
@Composable
fun KeyboardSafeDialog(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)
                .systemBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            // Taps on the card itself must not reach the outside area behind it.
            Box(Modifier.pointerInput(Unit) { detectTapGestures { } }) { content() }
        }
    }
}
