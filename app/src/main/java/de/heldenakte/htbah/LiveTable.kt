package de.heldenakte.htbah

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** A single in-memory session. No access to the character store or past rolls. */
internal object LiveTable {
    var connection by mutableStateOf<TableConnection?>(null)
        private set
    val current get() = connection?.takeIf { it.admitted }
    var status by mutableStateOf("")
        private set
    var route by mutableStateOf("")
        private set
    var result by mutableStateOf("")
        private set
    var displayName by mutableStateOf("Hero Dossier")
        private set

    fun join(context: Context, invitation: String, name: String, hero: Hero?) {
        if (connection != null || (hero == null && name.isBlank())) return
        val app = context.applicationContext
        val service = Intent(app, TableService::class.java)
        displayName = (hero?.displayName ?: name).trim().take(80)
        val session = TableConnection(app, displayName, hero?.id,
            onStatus = { status = it }, onRoute = { route = it }, onRoll = { result = it },
            onEnd = {
                status = it
                app.stopService(service)
                connection = null
                route = ""
                result = ""
            })
        connection = session
        session.join(invitation)
        if (connection === session) {
            // Start while the user is still on the join screen, before waiting for admission.
            try {
                app.startForegroundService(service)
            } catch (_: IllegalStateException) {
                session.backgroundUnavailable = true
            } catch (_: SecurityException) {
                session.backgroundUnavailable = true
            }
        }
    }
}
