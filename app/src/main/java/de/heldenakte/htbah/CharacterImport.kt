package de.heldenakte.htbah

import kotlinx.serialization.decodeFromString

private const val MAX_JSON_DEPTH = 32
private const val MAX_JSON_STRUCTURE = 350_000
private const val MAX_SHORT_TEXT = 1024
private const val MAX_LONG_TEXT = 100_000
private const val MAX_TOTAL_TEXT = 2_000_000

/** Limit the shape of untrusted JSON before allocating deserialized lists or traversing nested values. */
private fun checkJsonShape(text: String) {
    require(text.length <= MAX_CHARACTER_BYTES) {
        tr("Diese Datei ist zu groß.", "This file is too large.")
    }
    var depth = 0
    var tokens = 0
    var inString = false
    var escaped = false
    var stringLength = 0
    for (character in text) {
        if (inString) {
            if (escaped) {
                escaped = false
            } else if (character == '\\') {
                escaped = true
            } else if (character == '"') {
                inString = false
                continue
            }
            require(++stringLength <= MAX_ENCODED_PORTRAIT) {
                tr("Ein Dateieintrag ist zu groß.", "A file entry is too large.")
            }
        } else {
            when (character) {
                '"' -> { inString = true; stringLength = 0 }
                '{', '[' -> { depth++; tokens++ }
                '}', ']' -> { depth--; tokens++ }
                ',', ':' -> tokens++
            }
            require(depth in 0..MAX_JSON_DEPTH && tokens <= MAX_JSON_STRUCTURE) {
                tr("Die Datei ist zu komplex.", "The file is too complex.")
            }
        }
    }
    require(!inString && depth == 0) {
        tr("Ungültige JSON-Datei.", "Invalid JSON file.")
    }
}

/** Decode and validate the portable version-1 character format without accessing app state or disk. */
internal fun decodeCharacterPackage(text: String): CharacterPackage {
    checkJsonShape(text)
    val envelope = AppJson.decodeFromString<CharacterPackage>(text)
    require(envelope.schema == 1) {
        tr("Dieses Dateiformat wird nicht unterstützt.", "This file format is not supported.")
    }
    val hero = envelope.character
    require(hero.skills.size <= 1000 && hero.inventory.size <= 1000 &&
        hero.advantages.size <= 200 && hero.disadvantages.size <= 200 &&
        hero.traits.size <= 2 && hero.changes.size <= 100 && envelope.rolls.size <= 1000) {
        tr("Die Datei enthält zu viele Einträge.", "The file contains too many entries.")
    }
    require(hero.baseBudget in 1..100000 && hero.baseLifePoints in 1..100000)
    require(hero.skills.all { it.points in 1..100 && it.name.isNotBlank() })
    require(hero.advantages.all { it.extraSkillPoints in 0..10000 && it.extraLifePoints in 0..10000 })
    require(hero.disadvantages.all { it.value == null || it.value in -100..-1 })
    require(hero.inventory.all {
        it.quantity in 1..99999 && (it.weapon == null || (it.weapon.dice in 1..100 && it.weapon.bonus in -10000..10000))
    })
    require(hero.changes.all { it.previous in 0..2_100_000 && it.value in 0..2_100_000 })
    require(hero.spentFlash.values.all { it in 0..100_000 })
    require(hero.profile.portrait == null || hero.profile.portrait.length <= MAX_ENCODED_PORTRAIT)
    require(envelope.rolls.all { roll ->
        roll.dice.size in 1..100 && roll.dice.all { it in 1..100 } &&
            (roll.target == null || roll.target in 0..100) && roll.modifier in -10000..10020
    }) {
        tr("Der Würfelverlauf enthält ungültige Einträge.", "The roll history contains invalid entries.")
    }

    val idLists = listOf(hero.skills.map { it.id }, hero.inventory.map { it.id },
        hero.advantages.map { it.id }, hero.disadvantages.map { it.id }, hero.traits.map { it.id },
        envelope.rolls.map { it.id })
    require(idLists.all { ids -> ids.all { it.isNotBlank() } && ids.toSet().size == ids.size }) {
        tr("Die Datei enthält doppelte oder leere Kennungen.", "The file contains duplicate or empty identifiers.")
    }

    var totalText = 0L
    fun checkText(value: String?, limit: Int = MAX_SHORT_TEXT) {
        if (value == null) return
        totalText += value.length
        require(value.length <= limit && totalText <= MAX_TOTAL_TEXT) {
            tr("Die Datei enthält zu viel Text.", "The file contains too much text.")
        }
    }

    checkText(envelope.ruleVersion)
    checkText(hero.id)
    checkText(hero.campaignId)
    idLists.flatten().forEach { checkText(it) }
    val profile = hero.profile
    listOf(profile.name, profile.age, profile.gender, profile.build, profile.religion,
        profile.familyStatus, profile.profession, profile.setting, hero.money).forEach { checkText(it) }
    listOf(profile.idea, profile.appearance, profile.origin, profile.motivation,
        profile.personality, profile.relationships, profile.secrets, profile.notes).forEach {
        checkText(it, MAX_LONG_TEXT)
    }
    hero.skills.forEach { checkText(it.name) }
    hero.disadvantages.forEach { checkText(it.name); checkText(it.description, MAX_LONG_TEXT) }
    hero.advantages.forEach { checkText(it.name); checkText(it.description, MAX_LONG_TEXT); checkText(it.compensates) }
    hero.traits.forEach { checkText(it.name); checkText(it.description, MAX_LONG_TEXT) }
    hero.inventory.forEach {
        checkText(it.name)
        checkText(it.description, MAX_LONG_TEXT)
        checkText(it.weapon?.attackSkillId)
    }
    hero.changes.forEach { checkText(it.note, MAX_LONG_TEXT) }
    envelope.rolls.forEach {
        checkText(it.name)
        checkText(it.note, MAX_LONG_TEXT)
        checkText(it.heroId)
        checkText(it.rerollOf)
    }
    return envelope
}
