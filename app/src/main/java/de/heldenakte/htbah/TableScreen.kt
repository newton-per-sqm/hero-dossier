package de.heldenakte.htbah

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
private fun InvitationPicker(link: String, change: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var searching by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf(emptyList<NearbyTable>()) }
    var hint by remember { mutableStateOf("") }
    val scan = rememberLauncherForActivityResult(ScanContract()) { result ->
        val value = result.contents?.trim()
        when {
            value == null -> hint = tr("Scan abgebrochen. Du kannst einen Link einfügen.", "Scan cancelled. You can paste a link.")
            value.length > 1024 || parseTableInvitation(value) == null -> {
                change("")
                hint = tr("Kein gültiger master-mind-Code.", "Invalid master-mind code.")
            }
            else -> {
                change(value)
                hint = tr("Einladung erkannt. Prüfe den Tisch vor dem Beitritt.", "Invitation found. Check the table before joining.")
            }
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = {
            hint = ""
            results = emptyList()
            scan.launch(ScanOptions().setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                .setBeepEnabled(false).setOrientationLocked(false)
                .setPrompt(tr("Einladung scannen", "Scan the table invitation")))
        }, enabled = !searching, modifier = Modifier.weight(1f)) { Text(tr("QR scannen", "Scan QR")) }
        OutlinedButton(onClick = {
            searching = true
            hint = ""
            results = emptyList()
            scope.launch {
                try {
                    results = searchTables(context.applicationContext)
                    if (results.isEmpty()) hint = tr("Kein Tisch gefunden. Ist die WLAN-Suche am Tisch aktiviert?",
                        "No tables found. Is Wi-Fi discovery enabled on the table?")
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    hint = tr("WLAN-Suche nicht verfügbar. Nutze QR-Code oder Link.",
                        "Wi-Fi search unavailable. Scan a code or paste a link.")
                } finally { searching = false }
            }
        }, enabled = !searching, modifier = Modifier.weight(1f)) {
            Text(if (searching) tr("Suche …", "Searching…") else tr("Im WLAN suchen", "Find on Wi-Fi"))
        }
    }
    if (hint.isNotEmpty()) Small(hint)
    results.forEach { table ->
        OutlinedButton(onClick = {
            change(table.link)
            results = emptyList()
            hint = tr("Tisch ${table.code} ausgewählt", "Table ${table.code} selected")
        }, modifier = Modifier.fillMaxWidth()) { Text("${table.code} · ${table.address}") }
    }
    OutlinedTextField(link, { change(it.trim().take(1024)); hint = "" }, Modifier.fillMaxWidth(),
        label = { Text(tr("Einladungslink", "Invitation link")) }, singleLine = true)
}

@Composable
private fun SessionControls(session: TableConnection) {
    val context = LocalContext.current
    Text(LiveTable.displayName, style = MaterialTheme.typography.titleLarge)
    if (session.admitted) {
        if (session.digitalTable) {
            Text(tr("Spielmodus 3 · Digital", "Game mode 3 · Connected play"), style = MaterialTheme.typography.titleSmall)
            Small(tr("Bei Initiative, Angriff und Parade kannst du auch echte Würfel verwenden.",
                "You can also use physical dice for initiative, attacks and parries."))
        }
        Small(tr("Neue Würfe werden geteilt. Testwürfe beantwortet die App automatisch.",
            "New rolls are shared. The app answers test rolls automatically."))
        if (session.heroId != null && session.supportsSheet) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Charakterbogen live teilen", "Share live sheet"), Modifier.weight(1f))
                Switch(session.sharing, { session.sharing = it })
            }
            Small(tr("Der Spielleiter sieht Name, Beruf, LP, Status, Begabungen, Geistesblitzpunkte, Fähigkeiten, Vor- und Nachteile, Eigenschaften und Waffen. Notizen und Geheimnisse bleiben privat.",
                "The GM sees name, profession, HP, conditions, aptitudes, inspiration, skills, advantages, disadvantages, traits and weapons. Notes and secrets stay private."))
        }
    }
    OutlinedButton(onClick = { session.leave() }, modifier = Modifier.fillMaxWidth()) {
        Text(if (session.admitted) tr("Tisch verlassen", "Leave table") else tr("Abbrechen", "Cancel"))
    }
    if (session.backgroundUnavailable) {
        Small(tr("Hintergrundbetrieb nicht verfügbar. Lass die App geöffnet.", "Background session unavailable. Keep the app open."))
    } else if (Build.VERSION.SDK_INT >= 33) {
        var granted by remember { mutableStateOf(context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) }
        val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
        if (!granted) TextButton(onClick = { ask.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
            Text(tr("Tischbenachrichtigung erlauben", "Allow table notification"))
        }
    }
}

@Composable
internal fun TableScreen(heroes: List<Hero>, current: Hero?, back: () -> Unit) {
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    var invitation by remember { mutableStateOf("") }
    var name by rememberSaveable { mutableStateOf("Hero Dossier") }
    var selected by rememberSaveable { mutableStateOf(current?.id) }
    val hero = heroes.find { it.id == selected }
    val session = LiveTable.connection
    DisposableEffect(context) {
        onDispose {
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
                InvitationPicker(invitation) { invitation = it }
                if (heroes.isNotEmpty()) {
                    val guest = tr("Ohne Charakter", "No character")
                    Choice(tr("Spielcharakter", "Player character"), hero?.displayName ?: guest,
                        listOf(guest) + heroes.map { it.displayName }, { selected = heroes.getOrNull(it - 1)?.id })
                }
                if (hero == null) OutlinedTextField(name, { name = it.take(32) }, Modifier.fillMaxWidth(),
                    label = { Text(tr("Anzeigename", "Display name")) }, singleLine = true)
                Small(tr(
                    "Nur vertrauten Tischen beitreten. Der Spielleiter sieht deine Netzwerkadresse, den Charakter- oder Anzeigenamen und neue Würfe samt Talent- oder Waffennamen. Den Bogen teilst du auf Wunsch nach dem Beitritt.",
                    "Join only a trusted table. The GM sees your network address, character or display name and new rolls including skill and weapon names. You can share your sheet after joining."))
                Button(onClick = {
                    focus.clearFocus()
                    LiveTable.join(context, invitation, name, hero)
                }, modifier = Modifier.fillMaxWidth(), enabled = invitation.isNotBlank() && (hero != null || name.isNotBlank())) {
                    Text(tr("Tisch beitreten", "Join table"))
                }
            } else SessionControls(session)
        }
        TextButton(onClick = back) { Text(tr("Zurück zu Kampagnen", "Back to campaigns")) }
    }
}
