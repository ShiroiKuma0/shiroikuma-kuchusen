package ac.mdiq.podcini.ui.house

import ac.mdiq.podcini.R
import ac.mdiq.podcini.storage.model.Feed
import ac.mdiq.podcini.ui.sk.SkDialog
import ac.mdiq.podcini.ui.sk.SkPill
import ac.mdiq.podcini.ui.sk.SkRole
import ac.mdiq.podcini.ui.sk.SkTextField
import ac.mdiq.podcini.utils.mayHoldKey
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

/** Whether what this podcast gives out may carry a key of the listener's own. */
fun Feed.seemsPrivate(): Boolean = !username.isNullOrBlank() || mayHoldKey(downloadUrl)

/** Asked before an address that may be the listener's own leaves the app. [onWithout] shares everything but the address. */
@Composable
fun PrivateShareDialog(onDismiss: () -> Unit, onWithout: (() -> Unit)? = null, onShare: () -> Unit) {
    SkDialog(onDismiss, title = stringResource(R.string.kuchusen_private_title), icon = Icons.Rounded.Key, iconTint = ink(SkRole.ICON_BLOCK), buttons = {
        SkPill(stringResource(R.string.cancel_label), main = onWithout == null, onClick = onDismiss)
    }) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.kuchusen_private_note), color = ink(SkRole.DIALOG_TEXT), fontSize = labelSize(), modifier = Modifier.padding(bottom = 6.dp))
            if (onWithout != null) SkPill(stringResource(R.string.kuchusen_share_without), main = true) { onWithout(); onDismiss() }
            SkPill(stringResource(R.string.kuchusen_share_anyway), destructive = true) { onShare(); onDismiss() }
        }
    }
}

/** The login a podcast asks for. [refused]: one was given and was not accepted. */
@Composable
fun LoginDialog(host: String, name: String, refused: Boolean, onDismiss: () -> Unit, onLogin: (String, String) -> Unit) {
    var user by remember { mutableStateOf(name) }
    var word by remember { mutableStateOf("") }
    SkDialog(onDismiss, title = stringResource(R.string.kuchusen_login_title), icon = Icons.Rounded.Key, iconTint = ink(SkRole.ICON_CONTACT), buttons = {
        SkPill(stringResource(R.string.cancel_label), onClick = onDismiss)
        SkPill(stringResource(R.string.kuchusen_log_in), main = true, enabled = user.isNotBlank()) { onLogin(user.trim(), word) }
    }) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(if (refused) R.string.kuchusen_login_refused else R.string.kuchusen_login_note, host), color = ink(if (refused) SkRole.TEXT_UNSET else SkRole.DIALOG_TEXT), fontSize = labelSize())
            Text(stringResource(R.string.username_label), color = ink(SkRole.TEXT_NOTE), fontSize = noteSize())
            SkTextField(user, { user = it }, singleLine = true)
            Text(stringResource(R.string.password_label), color = ink(SkRole.TEXT_NOTE), fontSize = noteSize())
            SkTextField(word, { word = it }, singleLine = true, secret = true)
        }
    }
}
