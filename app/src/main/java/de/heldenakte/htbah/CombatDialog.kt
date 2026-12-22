package de.heldenakte.htbah

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject

@Composable
internal fun CombatDialog(table: TableConnection, prompt: CombatPrompt, hero: Hero?, store: AppStore) {
    if (prompt.kind in listOf("attack", "parry")) {
        CombatRollDialog(table, prompt, hero, store)
        return
    }
    val hit = prompt.kind == "hit"
    val canApply = hit && hero != null && hero.lifePoints == prompt.before
    var error by remember { mutableStateOf(false) }
    fun acknowledge() {
        table.finishCombat(prompt, if (hit) JSONObject().put("status", "manual") else null)
    }
    AlertDialog(
        onDismissRequest = { if (!hit) acknowledge() },
        title = { Text(when (prompt.kind) {
            "hit" -> tr("Schaden erhalten", "Damage received")
            "outcome" -> tr("Angriff bestätigt", "Attack confirmed")
            else -> tr("Aktion zurückgenommen", "Action reversed")
        }) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(hero?.displayName ?: LiveTable.displayName, style = MaterialTheme.typography.titleMedium)
                when (prompt.kind) {
                    "hit" -> {
                        Text(tr("${prompt.amount} Schaden", "${prompt.amount} damage"), style = MaterialTheme.typography.headlineSmall)
                        Text("${prompt.before} → ${prompt.after} " + tr("LP", "HP"))
                        if (canApply) Small(tr("Der Betrag enthält bereits alle Effekte.", "The amount already includes all effects."))
                        else if (hero == null) Small(tr("Bitte selbst auf dem Bogen eintragen.", "Record the change on your sheet."))
                        else if (hero.lifePoints == prompt.after) Small(tr("Deine LP stimmen bereits überein.", "Your HP already match."))
                        else Small(tr("Dein Bogen zeigt ${hero.lifePoints} LP. Bitte mit der Spielleitung abgleichen.",
                            "Your sheet shows ${hero.lifePoints} HP. Check with the GM."))
                    }
                    "outcome" -> Text(tr("Dein Ziel erhält ${prompt.amount} Schaden.", "Your target takes ${prompt.amount} damage."))
                    else -> Text(tr("Die Spielleitung hat die Aktion zurückgenommen. Prüfe deinen Bogen.",
                        "The GM reversed the action. Check your sheet for any correction."))
                }
                if (error) Text(tr("LP nicht geändert. Bitte erneut prüfen.", "HP unchanged. Please check again."))
            }
        },
        confirmButton = {
            if (canApply) {
                Button(enabled = !table.recovering, onClick = {
                    if (table.combatPrompt == prompt && table.heroId == hero.id && store.applyDamage(hero.id, prompt)) {
                        table.finishCombat(prompt, JSONObject().put("status", "applied"))
                    } else error = true
                }) { Text(tr("Schaden übernehmen", "Apply damage")) }
            } else Button(onClick = { acknowledge() }) { Text(tr("Verstanden", "Acknowledge")) }
        },
        dismissButton = {
            if (canApply) TextButton(onClick = { acknowledge() }) { Text(tr("Selbst eintragen", "Record manually")) }
        }
    )
}

@Composable
private fun CombatRollDialog(table: TableConnection, prompt: CombatPrompt, hero: Hero?, store: AppStore) {
    val attack = prompt.kind == "attack"
    val options = remember(hero, attack) { hero?.combatChoices(attack).orEmpty() }
    var selected by rememberSaveable { mutableIntStateOf(0) }
    var opponent by rememberSaveable { mutableIntStateOf(0) }
    var manual by rememberSaveable { mutableStateOf(false) }
    var item by rememberSaveable { mutableStateOf(if (attack) tr("Unbewaffnet", "Unarmed") else Group.HANDELN.title) }
    var skill by rememberSaveable { mutableStateOf("") }
    var count by rememberSaveable { mutableStateOf("1") }
    var bonus by rememberSaveable { mutableStateOf("0") }
    var modifier by rememberSaveable { mutableStateOf("0") }
    var die by rememberSaveable { mutableStateOf("") }
    var damage by rememberSaveable { mutableStateOf("") }
    val choice = options.getOrNull(selected) ?: CombatChoice(item, skill.toIntOrNull() ?: -1,
        if (attack) Weapon(dice = count.toIntOrNull() ?: 0, bonus = bonus.toIntOrNull() ?: 10001) else null)
    val weapon = choice.weapon
    val rage = hero != null && hero.bloodRage && Rules.has(hero, TraitEffect.BLOOD_RAGE)
    val target = Rules.target(choice.value, (modifier.toIntOrNull() ?: 0) + if (rage) 20 else 0)
    val face = die.toIntOrNull() ?: 0
    val hits = listOf(Outcome.SUCCESS, Outcome.CRITICAL_SUCCESS)
    val needsDice = manual && attack && face in 1..100 && Rules.outcome(face, target) in hits
    val values = damage.trim().split(Regex("[,\\s+]+")).map { it.toIntOrNull() ?: 0 }
    val valid = choice.value in 0..2100000 && choice.label.isNotBlank() &&
        (modifier.toIntOrNull() ?: 101) in -100..100 &&
        (!attack || (weapon != null && weapon.dice in 1..100 && weapon.bonus in -10000..10000)) &&
        (!manual || face in 1..100) && (!needsDice || (values.size == weapon?.dice && values.all { it in 1..10 }))
    fun decline() = table.finishCombat(prompt, JSONObject().put("declined", true))

    fun submit() {
        if (!valid || table.combatPrompt != prompt) return
        val roll = if (manual) face else Rules.roll(100).single()
        val dice = if (weapon != null && Rules.outcome(roll, target) in hits) {
            if (manual) values else Rules.roll(10, weapon.dice)
        } else emptyList()
        val records = combatRecords(hero, choice, roll, target, dice, rage, prompt.targets.getOrNull(opponent))
        if (!store.recordCombat(records)) return
        val reply = JSONObject().put("weapon", choice.label.trim().take(80)).put("value", target)
            .put("die", roll).put("physical", manual)
        if (weapon != null) reply.put("target", opponent).put("count", weapon.dice).put("bonus", weapon.bonus)
            .put("rage", rage).put("dice", JSONArray(dice))
        table.finishCombat(prompt, reply)
        store.notify("${records.first().outcome.title} · $roll / $target" +
            (records.getOrNull(1)?.let { " · ${it.value} " + tr("Schaden", "damage") } ?: ""))
    }

    AlertDialog(
        onDismissRequest = { decline() },
        title = { Text(if (attack) tr("Du bist am Zug · Runde ${prompt.round}", "Your turn · Round ${prompt.round}")
            else tr("Parade angefordert", "Parry requested")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text(hero?.displayName ?: LiveTable.displayName, style = MaterialTheme.typography.titleMedium)
                if (attack) Choice(tr("Ziel", "Target"), prompt.targets[opponent], prompt.targets, { opponent = it })
                val label = if (attack) tr("Waffe", "Weapon") else tr("Parade", "Parry")
                if (options.isNotEmpty()) {
                    Choice(label, choice.label, options.map { it.label }, { selected = it })
                } else {
                    OutlinedTextField(item, { item = it.take(80) }, label = { Text(label) }, singleLine = true)
                    CombatField(tr("Wert", "Value"), skill, { skill = it })
                    if (attack) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CombatField(tr("W10", "D10s"), count, { count = it }, Modifier.weight(1f))
                        CombatField("Bonus", bonus, { bonus = it }, Modifier.weight(1f), signed = true)
                    }
                }
                Text(tr("Zielwert $target", "Target value $target") +
                    (weapon?.let { " · ${it.formula}" } ?: "") + if (rage) tr(" · Blutrausch", " · Rage") else "")
                CombatField(tr("Modifikator", "Modifier"), modifier, { modifier = it }, signed = true)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(manual, { manual = it })
                    Text(tr("Echte Würfel", "Physical dice"))
                }
                if (manual) CombatField(tr("W100 (1–100)", "D100 (1–100)"), die, { die = it })
                if (needsDice) OutlinedTextField(damage, { damage = it.take(400) }, singleLine = true,
                    label = { Text(tr("${weapon?.dice} W10 einzeln, z. B. 4 7", "${weapon?.dice} D10 values, e.g. 4 7")) })
                Small(tr("Die Spielleitung erhält deine Auswahl, die verwendeten Werte und die Würfe.",
                    "Your GM receives your selection, the values used and the rolls."))
            }
        },
        confirmButton = {
            Button(enabled = valid && !table.recovering, onClick = { submit() }) {
                Text(if (manual) tr("Ergebnis senden", "Send result") else if (attack)
                    tr("Angriff würfeln", "Roll attack") else tr("Parade würfeln", "Roll parry"))
            }
        },
        dismissButton = { TextButton(onClick = { decline() }) { Text(tr("Passen", "Pass")) } }
    )
}

@Composable
private fun CombatField(label: String, value: String, set: (String) -> Unit, modifier: Modifier = Modifier,
                        signed: Boolean = false) {
    OutlinedTextField(value, { set(it.take(8)) }, modifier = modifier, label = { Text(label) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = if (signed) KeyboardType.Text else KeyboardType.Number))
}
