package de.heldenakte.htbah

import android.content.Context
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

    fun join(context: Context, invitation: String, name: String) {
        if (connection != null || name.isBlank()) return
        displayName = name.trim().take(32)
        val session = TableConnection(context.applicationContext, displayName,
            onStatus = { status = it }, onRoute = { route = it }, onRoll = { result = it },
            onEnd = {
                status = it
                connection = null
                route = ""
                result = ""
            })
        connection = session
        session.join(invitation)
    }
}
