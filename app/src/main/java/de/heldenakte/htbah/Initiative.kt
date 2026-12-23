package de.heldenakte.htbah

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

internal data class InitiativePrompt(val encounter: String, val request: String) {
    init {
        val token = Regex("[a-f0-9]{24}")
        require(token.matches(encounter) && token.matches(request))
    }

    fun roll(heroId: String?, die: Int, action: Int, modifier: Int): RollRecord {
        require(die in 1..10 && action in 0..2_100_000 && modifier in -100..100)
        val total = die + action + modifier
        return RollRecord(heroId = heroId, name = "Initiative", kind = RollKind.INITIATIVE,
            group = Group.HANDELN, dice = listOf(die), modifier = modifier, value = total,
            outcome = Outcome.RESULT, note = "$die + $action ${signed(modifier)} = $total")
    }
}

@Composable
internal fun InitiativeDialog(table: TableConnection, prompt: InitiativePrompt, hero: Hero?, store: AppStore) {
    var manual by rememberSaveable { mutableStateOf(false) }
    var rolling by rememberSaveable { mutableStateOf(false) }
    var die by rememberSaveable { mutableStateOf("") }
    var action by rememberSaveable { mutableStateOf("") }
    var modifier by rememberSaveable { mutableStateOf("0") }
    val aptitude = hero?.let { Rules.aptitude(it, Group.HANDELN) } ?: action.toIntOrNull()
    val mod = modifier.toIntOrNull()
    val face = die.toIntOrNull()
    val valid = aptitude != null && aptitude in 0..2_100_000 && mod != null && mod in -100..100 &&
        (!manual || (face != null && face in 1..10))
    fun decline() = table.answer(prompt, null, false)
    fun submit(value: Int) {
        if (table.initiative != prompt || table.recovering || !valid) return
        val roll = prompt.roll(hero?.id, value, aptitude!!, mod!!)
        if (store.addRoll(roll)) {
            table.answer(prompt, roll, manual)
            store.notify("Initiative · " + roll.note)
        }
    }
    if (rolling) {
        DiceTray("Initiative", hero?.displayName ?: LiveTable.displayName, 10, 1,
            onCancel = { rolling = false }, enabled = !table.recovering,
            preview = { prompt.roll(hero?.id, it.single(), aptitude!!, mod!!).note },
            accept = { tr("Ergebnis senden", "Send result") }) { submit(it.single()) }
        return
    }
    AlertDialog(
        onDismissRequest = { decline() },
        title = { Text(tr("Initiative angefordert", "Initiative requested")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(hero?.displayName ?: LiveTable.displayName, style = MaterialTheme.typography.titleMedium)
                Small(tr("Du teilst W10, Handeln, Modifikator und Ergebnis direkt mit der Spielleitung.",
                    "Share your D10, Action, modifier and total directly with the GM."))
                if (hero != null) Text(tr("Handeln · $aptitude", "Action · $aptitude"))
                else OutlinedTextField(action, { action = it.take(7) }, label = { Text(tr("Handeln", "Action")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                OutlinedTextField(modifier, { modifier = it.take(4) }, label = { Text(tr("Modifikator", "Modifier")) },
                    singleLine = true, isError = mod == null || mod !in -100..100)
                TableDiceChoice(manual) { manual = it }
                if (manual) OutlinedTextField(die, { die = it.take(2) }, label = { Text(tr("W10 (1–10)", "D10 (1–10)")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
            }
        },
        confirmButton = {
            Button(enabled = valid && !table.recovering, onClick = {
                if (manual) submit(face!!) else rolling = true
            }) { Text(if (manual) tr("Ergebnis senden", "Send result") else tr("Initiative würfeln", "Roll initiative")) }
        },
        dismissButton = { TextButton(onClick = { decline() }) { Text(tr("Aussetzen", "Decline")) } }
    )
}

// Both table prompts start digitally. The choice only applies to this request.
@Composable
internal fun TableDiceChoice(physical: Boolean, change: (Boolean) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        listOf(tr("Digital", "Digital"), tr("Echte Würfel", "Physical dice")).forEachIndexed { index, label ->
            SegmentedButton(
                selected = physical == (index == 1),
                onClick = { change(index == 1) },
                shape = SegmentedButtonDefaults.itemShape(index, 2),
                label = { Text(label) }
            )
        }
    }
}
