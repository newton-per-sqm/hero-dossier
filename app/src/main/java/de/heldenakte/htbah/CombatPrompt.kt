package de.heldenakte.htbah

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Only names released for this turn cross the channel. The GM keeps the target IDs. */
@Serializable
internal data class CombatPrompt(
    val type: String,
    val kind: String,
    val encounter: String,
    val request: String,
    val round: Int = 0,
    val targets: List<String> = emptyList(),
    val amount: Int = 0,
    val before: Int = 0,
    val after: Int = 0
) {
    init {
        val token = Regex("[a-f0-9]{24}")
        require(type == "combat" && token.matches(encounter) && token.matches(request))
        when (kind) {
            "attack" -> require(round in 1..2_100_000 && targets.size in 1..24 &&
                targets.all { it.isNotBlank() && it.length <= 80 })
            "hit" -> require(before in 1..2_100_000 && amount in 1..10_000_000 &&
                after == (before - amount).coerceAtLeast(0))
            "outcome" -> require(amount in 0..10_000_000)
            "correction", "cancel", "parry" -> Unit
            else -> error("Invalid combat message")
        }
    }

    companion object {
        fun parse(text: String) = Json.decodeFromString<CombatPrompt>(text)
    }

    fun applyTo(hero: Hero): Hero? {
        if (kind != "hit" || hero.lifePoints != before) return null
        // The GM has already accounted for armor, parry and traits in the final amount.
        return Rules.changeLife(hero, -amount, applyTraits = false).takeIf { it.lifePoints == after }
    }
}

internal data class CombatChoice(val label: String, val value: Int, val weapon: Weapon? = null)

internal fun Hero.combatChoices(attack: Boolean): List<CombatChoice> {
    val action = Rules.aptitude(this, Group.HANDELN)
    if (!attack) return listOf(CombatChoice(Group.HANDELN.title, action)) +
        skills.filter { it.group == Group.HANDELN }.map { CombatChoice(it.name, Rules.skillValue(this, it)) }
    val weapons = inventory.mapNotNull { item ->
        val weapon = item.weapon ?: return@mapNotNull null
        if (item.quantity <= 0) return@mapNotNull null
        CombatChoice(item.name.ifBlank { tr("Waffe", "Weapon") }, Rules.attackValue(this, weapon), weapon)
    }
    return weapons + CombatChoice(tr("Unbewaffnet", "Unarmed"), action, Weapon(dice = 1))
}

internal fun combatRecords(hero: Hero?, choice: CombatChoice, die: Int, target: Int, dice: List<Int>,
                           rage: Boolean, opponent: String?): List<RollRecord> {
    val outcome = Rules.outcome(die, target)
    val hit = outcome == Outcome.SUCCESS || outcome == Outcome.CRITICAL_SUCCESS
    val weapon = choice.weapon
    val label = listOfNotNull(choice.label, opponent).joinToString(" → ")
    val check = RollRecord(heroId = hero?.id, name = label, target = target,
        kind = if (weapon == null) RollKind.PARADE else RollKind.ATTACK,
        dice = listOf(die), value = die, outcome = outcome, note = "$die / $target")
    if (!hit || weapon == null) return listOf(check)
    require(dice.size == weapon.dice && dice.all { it in 1..10 })
    val critical = outcome == Outcome.CRITICAL_SUCCESS
    val damage = Rules.damage(dice, weapon.bonus, critical, rage)
    return listOf(check, RollRecord(heroId = hero?.id, name = label, kind = RollKind.DAMAGE,
        dice = dice, value = damage, outcome = Outcome.RESULT, criticalDamage = critical,
        note = "${weapon.formula} = $damage"))
}
