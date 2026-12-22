package de.heldenakte.htbah

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

// A purpose-built allowlist. Never serialize Hero, inventory descriptions or stored roll records.
@Serializable
internal data class SheetGroup(val aptitude: Int, val inspiration: Int, val maximum: Int)
@Serializable
internal data class SheetSkill(val name: String, val group: Int, val value: Int)
@Serializable
internal data class LiveSheet(
    val name: String, val profession: String,
    val hp: Int, val maxHp: Int, val unconscious: Boolean, val rage: Boolean,
    val groups: List<SheetGroup>, val skills: List<SheetSkill>,
    val advantages: List<String>, val disadvantages: List<String>, val traits: List<String>,
    val weapons: List<String>, val truncated: Boolean
)

internal fun Hero.liveSheet(): LiveSheet {
    val weapons = inventory.filter { it.weapon != null }
    return LiveSheet(
        displayName.take(80), profile.profession.take(80),
        lifePoints, Rules.maxLife(this), unconscious, bloodRage,
        Group.entries.map { SheetGroup(Rules.aptitude(this, it), Rules.remainingFlash(this, it), Rules.maxFlash(this, it)) },
        skills.take(80).map { SheetSkill(it.name.take(64), it.group.ordinal, Rules.skillValue(this, it)) },
        advantages.take(16).map { it.name.take(64) },
        disadvantages.take(16).map { it.name.take(64) + (it.value?.let { v -> " ($v)" } ?: "") },
        traits.take(16).map { it.name.take(64) },
        weapons.take(16).map { it.name.take(64) + " · " + it.weapon!!.formula("en") },
        skills.size > 80 || listOf(advantages.size, disadvantages.size, traits.size, weapons.size).any { it > 16 }
    )
}

internal fun sheetMessage(sheet: LiveSheet?): String =
    """{"type":"sheet","sheet":${Json.encodeToString(sheet)}}"""
