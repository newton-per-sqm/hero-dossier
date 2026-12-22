package de.heldenakte.htbah

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager

@Composable
internal fun TableScreen(back: () -> Unit) {
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    var invitation by remember { mutableStateOf("") }
    var name by remember { mutableStateOf(LiveTable.displayName) }
    val session = LiveTable.connection
    DisposableEffect(context) {
        onDispose {
            // Leaving a pending join must not enable sharing later without a visible admission.
            if (context !is android.app.Activity || !context.isChangingConfigurations) {
                LiveTable.connection?.takeUnless { it.admitted }?.leave()
            }
        }
    }
    Page {
        Title("master-mind", tr("Direkte Verbindung zum Spielleiter", "Direct connection to the game master"))
        if (LiveTable.status.isNotEmpty()) Panel {
            Text(LiveTable.status, style = MaterialTheme.typography.titleMedium)
            if (LiveTable.route.isNotEmpty()) Small(LiveTable.route)
            if (LiveTable.result.isNotEmpty()) Text(LiveTable.result, style = MaterialTheme.typography.titleLarge)
        }
        Panel {
            if (session == null) {
                OutlinedTextField(invitation, { invitation = it.trim().take(1024) }, Modifier.fillMaxWidth(),
                    label = { Text(tr("Einladungslink", "Invitation link")) }, singleLine = true)
                OutlinedTextField(name, { name = it.take(32) }, Modifier.fillMaxWidth(),
                    label = { Text(tr("Anzeigename", "Display name")) }, singleLine = true)
                Small(tr(
                    "Tritt nur einem vertrauten Tisch bei. Der Spielleiter sieht deine Netzwerkadresse, deinen Anzeigenamen und alle neuen Würfe samt Talent- oder Waffennamen. Charakterbogen und frühere Würfe bleiben privat.",
                    "Only join a trusted table. The game master can see your network address, display name and all new rolls, including skill or weapon names. Your sheet and past rolls stay private."))
                Button(onClick = {
                    focus.clearFocus()
                    LiveTable.join(context, invitation, name)
                }, modifier = Modifier.fillMaxWidth(), enabled = invitation.isNotBlank() && name.isNotBlank()) {
                    Text(tr("Tisch beitreten", "Join table"))
                }
            } else {
                Text(LiveTable.displayName, style = MaterialTheme.typography.titleLarge)
                if (session.admitted) Small(tr(
                    "Neue Würfe werden geteilt. Testwürfe beantwortet die App automatisch.",
                    "New rolls are shared. The app answers test rolls automatically."))
                OutlinedButton(onClick = { session.leave() }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (session.admitted) tr("Tisch verlassen", "Leave table") else tr("Abbrechen", "Cancel"))
                }
            }
        }
        TextButton(onClick = back) { Text(tr("Zurück zu Kampagnen", "Back to campaigns")) }
    }
}
