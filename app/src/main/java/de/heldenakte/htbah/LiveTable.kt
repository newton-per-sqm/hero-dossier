package de.heldenakte.htbah

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** A consumer of newly committed rolls. No access to the store or historical records. */
internal interface LiveTable {
    fun share(roll: RollRecord, sides: Int, bonus: Int, multiplier: Int)
    fun close(reason: String)

    companion object {
        var current by mutableStateOf<LiveTable?>(null)
    }
}
