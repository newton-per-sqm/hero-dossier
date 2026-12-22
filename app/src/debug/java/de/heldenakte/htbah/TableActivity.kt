package de.heldenakte.htbah

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp

/** Debug-only transport trial. The app's character store is never opened here. */
class TableActivity : ComponentActivity() {
    private companion object {
        var connection: TableConnection? by mutableStateOf(null)
        var status by mutableStateOf("Ready to join")
        var route by mutableStateOf("")
        var result by mutableStateOf("")
        var displayName by mutableStateOf("Hero Dossier")
        val joining get() = connection != null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            HeldenTheme(isSystemInDarkTheme()) {
                var invitation by remember { mutableStateOf("") }
                var name by remember { mutableStateOf(displayName) }
                val focus = LocalFocusManager.current
                Surface(Modifier.fillMaxSize().safeDrawingPadding()) {
                    Page {
                        Title("master-mind", "Hero Dossier  /  Direct connection test")
                        Panel {
                            if (!joining) {
                                OutlinedTextField(invitation, { invitation = it.trim().take(1024) },
                                    Modifier.fillMaxWidth(), label = { Text("Invitation link") }, singleLine = true)
                                OutlinedTextField(name, { name = it.take(32) }, Modifier.fillMaxWidth(),
                                    label = { Text("Display name") }, singleLine = true)
                                Small("Only join a trusted table. The host may see your network address. While connected, your display name and all new rolls, including skill or weapon names, are shared. Your sheet and past rolls stay private.")
                                Button(onClick = {
                                    focus.clearFocus()
                                    start(invitation, name.trim())
                                }, modifier = Modifier.fillMaxWidth(), enabled = invitation.isNotBlank() && name.isNotBlank()) {
                                    Text("Join table")
                                }
                            } else {
                                Text(name, style = MaterialTheme.typography.titleLarge)
                                Small("Test requests are answered automatically. Return to the app to share new dice rolls.")
                                OutlinedButton(onClick = { connection?.close("You left the table.") },
                                    modifier = Modifier.fillMaxWidth()) { Text("Leave table") }
                            }
                        }
                        Panel {
                            Text(status, style = MaterialTheme.typography.titleMedium)
                            if (route.isNotEmpty()) Small(route)
                            if (result.isNotEmpty()) Text(result, style = MaterialTheme.typography.titleLarge)
                        }
                        Spacer(Modifier.height(4.dp))
                        TextButton(onClick = { finish() }) { Text("Back to campaigns") }
                    }
                }
            }
        }
    }

    private fun start(link: String, name: String) {
        displayName = name
        route = ""
        result = ""
        connection = TableConnection(applicationContext, name,
            onStatus = { status = it }, onRoute = { route = it }, onRoll = { result = it },
            onEnd = { status = it; connection = null; route = ""; result = "" })
        connection?.join(link)
    }

    override fun onDestroy() {
        if (isFinishing && LiveTable.current == null) connection?.close("Left the table.")
        super.onDestroy()
    }
}
