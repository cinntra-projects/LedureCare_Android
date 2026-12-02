package com.cinntra.ledurecare.feature.auth.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.window.DialogProperties
import com.cinntra.ledurecare.R
import com.cinntra.ledurecare.core.ui.StateKind
import com.cinntra.ledurecare.core.ui.StatePicture
import com.cinntra.ledurecare.ui.theme.Green600

/** Cannot be dismissed: the only way on is to log in again. Shows a padlock-and-clock picture, not a paragraph. */
@Composable
fun SessionExpiredDialog(onLoginAgain: () -> Unit) {
    AlertDialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        text = { StatePicture(StateKind.SessionExpired, stringResource(R.string.session_expired_title)) },
        confirmButton = {
            TextButton(onClick = onLoginAgain) {
                Text(stringResource(R.string.session_expired_action), color = Green600, fontWeight = FontWeight.Bold)
            }
        },
    )
}
