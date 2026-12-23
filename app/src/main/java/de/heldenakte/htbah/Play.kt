package de.heldenakte.htbah

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** A roll is prepared from the current sheet, with its source retained for follow-up actions. */
@Serializable
data class RollRequest(
    val kind: RollKind = RollKind.FREE,
    val heroId: String? = null,
    val name: String = tr("Freier Wurf", "Free roll"),
    val group: Group? = null,
    val target: Int = 0,
    val item: Item? = null,
    val disadvantage: Disadvantage? = null,
    val critical: Boolean = false
) {
    val isProbe: Boolean get() = kind in setOf(RollKind.SKILL, RollKind.GROUP, RollKind.ATTACK, RollKind.PARADE)
}

internal val rollRequestSaver = Saver<RollRequest, String>(
    save = { AppJson.encodeToString(it) }, restore = { AppJson.decodeFromString(it) })
private val resultSaver = Saver<RollRecord?, String>(
    save = { AppJson.encodeToString(it) }, restore = { AppJson.decodeFromString(it) })

@Composable
fun SheetScreen(hero: Hero, edit: HeroEdit, openEditor: (Int) -> Unit,
    roll: (RollRequest) -> Unit, onExport: () -> Unit) {
    var tab by rememberSaveable(hero.id) { mutableIntStateOf(0) }
    var group by rememberSaveable(hero.id) { mutableStateOf(Group.HANDELN) }
    var lifeDialog by remember { mutableStateOf<Int?>(null) }
    var reset by remember { mutableStateOf(false) }
    var parade by remember { mutableStateOf(false) }
    fun check(kind: RollKind, name: String, g: Group, value: Int, item: Item? = null) = roll(RollRequest(kind, hero.id, name, g, value, item))
    Page {
        HeroHeader(hero) { openEditor(1) }
        if (!hero.approved || Rules.problems(hero).isNotEmpty()) Panel {
            Text(tr("Charakterentwurf", "Character draft"), fontWeight = FontWeight.SemiBold)
            if (Rules.problems(hero).isNotEmpty()) Small(Rules.problems(hero).joinToString("\n"))
            TextButton(onClick = { openEditor(6) }) { Text(tr("Überprüfen und abschließen", "Review and finish")) }
        }
        Panel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Small(tr("Lebenspunkte", "Hit points"))
                    Text("${hero.lifePoints} / ${Rules.maxLife(hero)}", fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    when { hero.lifePoints == 0 -> Text(tr("Verstorben", "Deceased"), color = MaterialTheme.colorScheme.error); hero.unconscious -> Text(tr("Bewusstlos", "Unconscious"), color = MaterialTheme.colorScheme.error); else -> Small(tr("Handlungsfähig", "Able to act")) }
                }
                OutlinedButton(onClick = { edit { Rules.changeLife(it, -5) } }, modifier = Modifier.width(54.dp), contentPadding = PaddingValues(0.dp)) { Text("−5") }
                Spacer(Modifier.width(6.dp))
                OutlinedButton(onClick = { edit { Rules.changeLife(it, 5) } }, modifier = Modifier.width(54.dp), contentPadding = PaddingValues(0.dp)) { Text("+5") }
            }
            LinearProgressIndicator(progress = { hero.lifePoints.toFloat() / Rules.maxLife(hero).coerceAtLeast(1) }, modifier = Modifier.fillMaxWidth())
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = { lifeDialog = -1 }, modifier = Modifier.weight(1f), enabled = hero.lifePoints > 0) { Text(tr("Schaden", "Damage")) }
                OutlinedButton(onClick = { lifeDialog = 1 }, modifier = Modifier.weight(1f), enabled = hero.lifePoints > 0) { Text(tr("Heilung", "Healing")) }
                IconButton(onClick = { edit(Rules::undoLife) }, enabled = hero.changes.isNotEmpty()) { Icon(Icons.Default.Refresh, tr("Letzte LP-Änderung rückgängig machen", "Undo last HP change")) }
            }
            if (hero.unconscious && hero.lifePoints >= 10) TextButton(onClick = { edit { it.copy(unconscious = false) } }) { Text(tr("Nach medizinischer Versorgung aufwecken", "Wake up after medical care")) }
            hero.changes.firstOrNull()?.let { Small(it.note) }
            if (Rules.has(hero, TraitEffect.BLOOD_RAGE)) Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(hero.bloodRage, { value -> edit { it.copy(bloodRage = value) } }); Spacer(Modifier.width(8.dp)); Text(tr("Blutrausch aktiv", "Blood rage active"))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            listOf(tr("Fähigkeiten", "Skills"), tr("Inventar", "Inventory"), tr("Profil", "Profile")).forEachIndexed { index, text -> FilterChip(selected = tab == index, onClick = { tab = index }, label = { Text(text, maxLines = 1) }, modifier = Modifier.weight(1f)) }
        }
        when (tab) {
            1 -> InventoryEditor(hero, edit,
                attack = { item -> item.weapon?.let { w -> check(RollKind.ATTACK, item.name, Rules.attackGroup(hero, w), Rules.attackValue(hero, w), item) } },
                damage = { item -> roll(RollRequest(RollKind.DAMAGE, hero.id, item.name, item = item)) })
            2 -> ProfilePanel(hero, edit, openEditor, roll)
            else -> {
                GroupSelector(group, { group = it }, hero, play = true)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { check(RollKind.GROUP, group.title, group, Rules.aptitude(hero, group)) }) { Text(tr("${group.title}-Probe", "${group.title} check")) }
                    Small(tr("${Rules.remainingFlash(hero, group)} / ${Rules.maxFlash(hero, group)} GBP", "${Rules.remainingFlash(hero, group)} / ${Rules.maxFlash(hero, group)} IP"))
                }
                hero.skills.filter { it.group == group }.forEach { skill ->
                    OutlinedCard(onClick = { check(RollKind.SKILL, skill.name, group, Rules.skillValue(hero, skill)) }, modifier = Modifier.fillMaxWidth(), shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(skill.name, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                            Text(Rules.skillValue(hero, skill).toString(), color = groupColor(group), fontSize = 24.sp, fontWeight = FontWeight.Bold)
                            Icon(Icons.Default.Star, tr("Würfeln", "Roll"), tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                if (hero.skills.none { it.group == group }) Small(tr("Noch keine Fähigkeiten in ${group.title}.", "No skills in ${group.title} yet."))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { roll(RollRequest(RollKind.INITIATIVE, hero.id, "Initiative", Group.HANDELN, Rules.aptitude(hero, Group.HANDELN))) }, modifier = Modifier.weight(1f)) { Text("Initiative") }
                    OutlinedButton(onClick = { parade = true }, modifier = Modifier.weight(1f)) { Text(tr("Parade", "Parry")) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { openEditor(3) }, modifier = Modifier.weight(1f)) { Text(tr("Bearbeiten", "Edit")) }
                    OutlinedButton(onClick = { reset = true }, modifier = Modifier.weight(1f)) { Text(tr("Neuer Spielabend", "New session")) }
                }
            }
        }
        OutlinedButton(onClick = onExport, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Share, null); Spacer(Modifier.width(6.dp)); Text(tr("Charakterbogen & Export", "Character sheet & export")) }
    }
    if (lifeDialog != null) {
        val direction = lifeDialog!!
        var amount by remember { mutableIntStateOf(10) }; var rest by remember { mutableStateOf(false) }; var apply by remember { mutableStateOf(true) }
        AlertDialog(onDismissRequest = { lifeDialog = null }, title = { Text(if (direction < 0) tr("Schaden eintragen", "Record damage") else tr("Heilung eintragen", "Record healing")) },
            text = { DialogFields {
                NumberField(tr("Lebenspunkte", "Hit points"), amount, { amount = it }, 1..100000)
                if (direction > 0) Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(rest, { rest = it }); Text(tr("Ruhephase", "Rest period")) }
                Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(apply, { apply = it }); Text(tr("Charakteristika berücksichtigen", "Apply trait effects")) }
                if (direction < 0) Small(tr("Ein Verlust von über 60 LP bei einem Angriff macht bewusstlos.", "Losing more than 60 HP from one attack causes unconsciousness."))
            } }, confirmButton = { TextButton(onClick = { edit { Rules.changeLife(it, direction * amount, rest, apply) }; lifeDialog = null }) { Text(tr("Anwenden", "Apply")) } }, dismissButton = { TextButton(onClick = { lifeDialog = null }) { Text(tr("Abbrechen", "Cancel")) } })
    }
    if (reset) AlertDialog(onDismissRequest = { reset = false }, title = { Text(tr("Neuer Spielabend", "New session")) }, text = { Text(tr("Geistesblitzpunkte und der tägliche Wiederholungswurf werden aufgefüllt.", "Inspiration points and the daily reroll are replenished.")) },
        confirmButton = { TextButton(onClick = { edit { it.copy(spentFlash = emptyMap(), luckyUsed = false) }; reset = false }) { Text(tr("Auffüllen", "Replenish")) } }, dismissButton = { TextButton(onClick = { reset = false }) { Text(tr("Abbrechen", "Cancel")) } })
    if (parade) AlertDialog(onDismissRequest = { parade = false }, title = { Text(tr("Parade", "Parry")) }, text = { Column {
        Small(tr("Kritische Angriffe und Schusswaffen können nicht pariert werden. Einmal pro Runde.", "Critical attacks and firearms cannot be parried. Once per round."))
        TextButton(onClick = { parade = false; check(RollKind.PARADE, tr("Parade: Handeln", "Parry: Action"), Group.HANDELN, Rules.aptitude(hero, Group.HANDELN)) }) { Text(tr("Handeln · ${Rules.aptitude(hero, Group.HANDELN)}", "Action · ${Rules.aptitude(hero, Group.HANDELN)}")) }
        hero.skills.filter { it.group == Group.HANDELN }.forEach { skill -> TextButton(onClick = { parade = false; check(RollKind.PARADE, tr("Parade: ${skill.name}", "Parry: ${skill.name}"), skill.group, Rules.skillValue(hero, skill)) }) { Text("${skill.name} · ${Rules.skillValue(hero, skill)}") } }
    } }, confirmButton = { TextButton(onClick = { parade = false }) { Text(tr("Schließen", "Close")) } })
}

@Composable
private fun ProfilePanel(hero: Hero, edit: HeroEdit, openEditor: (Int) -> Unit, roll: (RollRequest) -> Unit) {
    Panel {
        Section(tr("Identität", "Identity")) { TextButton(onClick = { openEditor(1) }) { Text(tr("Bearbeiten", "Edit")) } }
        listOf(tr("Alter", "Age") to hero.profile.age, tr("Geschlecht", "Gender") to hero.profile.gender, tr("Statur", "Build") to hero.profile.build,
            "Religion" to hero.profile.religion, tr("Familienstand", "Marital status") to hero.profile.familyStatus, tr("Aussehen", "Appearance") to hero.profile.appearance).forEach { (label, value) -> if (value.isNotBlank()) { Small(label); Text(value) } }
        Section(tr("Hintergrund", "Background")) { TextButton(onClick = { openEditor(2) }) { Text(tr("Bearbeiten", "Edit")) } }
        listOf(tr("Herkunft", "Origin") to hero.profile.origin, "Motivation" to hero.profile.motivation, tr("Persönlichkeit", "Personality") to hero.profile.personality, tr("Beziehungen", "Relationships") to hero.profile.relationships, tr("Geheimnisse", "Secrets") to hero.profile.secrets)
            .forEach { (label, value) -> if (value.isNotBlank()) { Small(label); Text(value) } }
    }
    Section(tr("Vor- und Nachteile", "Advantages and disadvantages")) { TextButton(onClick = { openEditor(4) }) { Text(tr("Bearbeiten", "Edit")) } }
    hero.disadvantages.forEach { d -> Panel {
        Text(tr("${d.name} · ${d.value ?: "Erzählerisch"}", "${d.name} · ${d.value ?: "Narrative"}"), fontWeight = FontWeight.Bold); Small("${d.group.title} · ${d.description}")
        hero.advantages.filter { it.compensates == d.id }.forEach { Small(tr("Ausgleich: ${it.name}", "Compensation: ${it.name}")) }
        if (d.value != null) OutlinedButton(onClick = { roll(RollRequest(RollKind.DISADVANTAGE, hero.id, d.name, d.group, disadvantage = d)) }) { Text(tr("Nachteil würfeln", "Roll disadvantage")) }
    } }
    hero.advantages.forEach { a -> Panel { Text(a.name, fontWeight = FontWeight.Bold); Small(a.description); hero.disadvantages.find { it.id == a.compensates }?.let { Small(tr("Ausgleich für ${it.name}", "Compensation for ${it.name}")) }; if (a.extraSkillPoints > 0 || a.extraLifePoints > 0) Small(tr("+${a.extraSkillPoints} FP · +${a.extraLifePoints} LP", "+${a.extraSkillPoints} SP · +${a.extraLifePoints} HP")) } }
    hero.traits.forEach { t -> Panel { Text(t.name, fontWeight = FontWeight.SemiBold); Small(t.description) } }
    Field(tr("Spielnotizen", "Session notes"), hero.profile.notes, { v -> edit { it.copy(profile = it.profile.copy(notes = v)) } }, multiline = true)
}

@Composable
fun DiceScreen(request: RollRequest, store: AppStore, follow: (RollRequest) -> Unit, reset: () -> Unit) {
    val hero = store.hero(request.heroId)
    val rage = hero?.let { it.bloodRage && Rules.has(it, TraitEffect.BLOOD_RAGE) } == true
    var modifier by rememberSaveable(request) { mutableIntStateOf(0) }
    var sides by rememberSaveable(request) { mutableIntStateOf(100) }
    var count by rememberSaveable(request) { mutableIntStateOf(1) }
    var critical by rememberSaveable(request) { mutableStateOf(request.critical) }
    var result by rememberSaveable(request, stateSaver = resultSaver) { mutableStateOf<RollRecord?>(null) }
    var pending by rememberSaveable(request) { mutableStateOf<String?>(null) }
    val weapon = request.item?.weapon
    val appliedModifier = modifier + if (request.isProbe && rage) 20 else 0
    val target = if (request.isProbe) Rules.target(request.target, appliedModifier) else null
    val rerolled = result?.let { current -> current.rerollOf != null || store.data.rolls.any { it.rerollOf == current.id } } == true
    val canFlash = result?.outcome == Outcome.FAILURE && !rerolled && hero != null && request.group != null && Rules.remainingFlash(hero, request.group) > 0
    val canLucky = result != null && !rerolled && hero != null && Rules.has(hero, TraitEffect.LUCKY_CLUMSY) && !hero.luckyUsed
    fun doRoll(flash: Boolean = false, lucky: Boolean = false) {
        if ((flash && !canFlash) || (lucky && !canLucky)) return
        pending = when { flash -> "flash"; lucky -> "lucky"; else -> "roll" }
    }
    fun recordFor(dice: List<Int>, flash: Boolean, lucky: Boolean): RollRecord {
        val freeReroll = pending == "reroll"
        val prior = if (flash || lucky || freeReroll) result?.id else null
        val outcome = when {
            request.isProbe -> Rules.outcome(dice.first(), target!!)
            request.kind == RollKind.DISADVANTAGE -> Rules.disadvantage(dice.first(), request.disadvantage?.value ?: -1)
            else -> Outcome.RESULT
        }
        val value = when (request.kind) {
            RollKind.DAMAGE -> Rules.damage(dice, weapon?.bonus ?: 0, critical, rage)
            RollKind.INITIATIVE -> dice.sum() + request.target + modifier
            RollKind.FREE -> dice.sum() + modifier
            else -> dice.first()
        }
        val note = when {
            request.isProbe -> tr("${dice.first()} gegen Zielwert $target", "${dice.first()} versus target $target")
            request.kind == RollKind.DISADVANTAGE -> "${dice.first()} ${if (outcome == Outcome.TRIGGERED) "<" else "≥"} ${-(request.disadvantage?.value ?: -1)}"
            request.kind == RollKind.DAMAGE -> tr("${dice.sum()} ${signed(weapon?.bonus ?: 0)}${if (critical) " · kritisch ×2" else ""}${if (rage) " · Blutrausch ×2" else ""} = $value", "${dice.sum()} ${signed(weapon?.bonus ?: 0)}${if (critical) " · critical ×2" else ""}${if (rage) " · Blood rage ×2" else ""} = $value")
            request.kind == RollKind.INITIATIVE -> "${dice.first()} + ${request.target} ${signed(modifier)} = $value"
            else -> "${dice.sum()} ${signed(modifier)} = $value"
        }
        return RollRecord(heroId = hero?.id, name = request.name, kind = request.kind, group = request.group, target = target,
            modifier = appliedModifier, dice = dice, value = value, outcome = outcome, criticalDamage = request.kind == RollKind.DAMAGE && critical,
            flash = flash, rerollOf = prior, note = note + when {
                lucky -> tr(" · Glücklicher Tollpatsch", " · Lucky clumsy")
                flash -> tr(" · 1 GBP", " · 1 IP")
                freeReroll -> tr(" · Nachwurf", " · Reroll")
                else -> ""
            })
    }
    fun keep(record: RollRecord, lucky: Boolean, again: Boolean = false): Boolean {
        if (pending == null) return false
        pending = null
        if (store.addRoll(record, if (record.flash) request.group else null, lucky)) {
            result = record
            if (again) pending = "reroll"
            LiveTable.current?.let { table ->
                when (record.kind) {
                    RollKind.FREE -> table.share(record, sides, modifier, 1)
                    RollKind.DAMAGE -> table.share(record, 10, weapon?.bonus ?: 0,
                        (if (critical) 2 else 1) * (if (rage) 2 else 1))
                    RollKind.INITIATIVE -> table.share(record, 10, request.target + modifier, 1)
                    else -> table.share(record, 100, appliedModifier, 1)
                }
            }
            return true
        }
        return false
    }
    pending?.let { mode ->
        val (faces, amount) = when (request.kind) {
            RollKind.FREE -> sides to count
            RollKind.INITIATIVE -> 10 to 1
            RollKind.DAMAGE -> 10 to (weapon?.dice ?: 1)
            else -> 100 to 1
        }
        val flash = mode == "flash"
        val lucky = mode == "lucky"
        DiceTray(request.kind.title, request.name + when {
            target != null -> tr(" · Zielwert $target", " · Target $target")
            request.kind == RollKind.DAMAGE && weapon != null -> " · " + weapon.formula
            else -> ""
        }, faces, amount, onCancel = { pending = null },
            onReroll = if (request.kind == RollKind.FREE) { dice ->
                keep(recordFor(dice, false, false), lucky = false, again = true)
            } else null,
            preview = { dice ->
                val record = recordFor(dice, flash, lucky)
                if (request.kind == RollKind.FREE) record.value.toString()
                else if (record.outcome == Outcome.RESULT) record.note
                else "${record.value} · ${record.outcome.title}"
            }) { dice -> keep(recordFor(dice, flash, lucky), lucky) }
    }
    Page {
        Title(request.kind.title, hero?.displayName.orEmpty())
        LiveTable.current?.let { table ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(when {
                    !table.sharesRollsFor(request.heroId) -> tr("Anderer Charakter · nur lokal", "Different character · local only")
                    table.recovering -> tr("Warte auf die Verbindung …", "Waiting for the connection…")
                    else -> tr("Neue Würfe werden mit master-mind geteilt", "Sharing new rolls with master-mind")
                },
                    Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = { table.leave() }) { Text(tr("Tisch verlassen", "Leave table")) }
            }
        }
        Panel {
            Text(request.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            when {
                request.isProbe -> {
                    Small(tr("W100 · ${request.group?.title ?: "Probe"}", "D100 · ${request.group?.title ?: "Check"}"))
                    Text(tr("Basiswert ${request.target}", "Base value ${request.target}"))
                    NumberField(tr("Situativer Bonus / Malus", "Situational bonus / penalty"), modifier, { modifier = it; result = null }, -100..100)
                    if (rage) Small(tr("Blutrausch: +20 auf Proben", "Blood rage: +20 to checks"))
                    Text(tr("Zielwert $target", "Target $target"), fontWeight = FontWeight.Bold)
                }
                request.kind == RollKind.DAMAGE -> {
                    Text(tr("${weapon?.formula ?: "1W10"} Schaden", "${weapon?.formula ?: "1D10"} damage"))
                    Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(critical, { critical = it; result = null }); Text(tr("Kritischer Treffer · ×2", "Critical hit · ×2")) }
                    if (rage) Small(tr("Blutrausch: Schaden zusätzlich ×2", "Blood rage: additional damage multiplier ×2"))
                }
                request.kind == RollKind.INITIATIVE -> {
                    Text(tr("1W10 + Handeln ${request.target}", "1D10 + Action ${request.target}"))
                    NumberField(tr("Situativer Initiative-Modifikator", "Situational initiative modifier"), modifier, { modifier = it; result = null }, -100..100)
                }
                request.kind == RollKind.DISADVANTAGE -> {
                    Text(tr("Nachteilwert ${request.disadvantage?.value}", "Disadvantage value ${request.disadvantage?.value}"))
                    Small(tr("Ein Wurf unter ${-(request.disadvantage?.value ?: -1)} löst den Nachteil aus.", "A roll below ${-(request.disadvantage?.value ?: -1)} triggers the disadvantage."))
                }
                else -> {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(6,10,20,100).forEach { die -> FilterChip(selected = sides == die, onClick = { sides = die; result = null }, label = { Text(tr("W$die", "D$die")) }, modifier = Modifier.weight(1f)) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { NumberField(tr("Anzahl", "Number"), count, { count = it; result = null }, 1..100, Modifier.weight(1f)); NumberField(tr("Modifikator", "Modifier"), modifier, { modifier = it; result = null }, -10000..10000, Modifier.weight(1f)) }
                }
            }
            val current = result
            val bad = current?.outcome in listOf(Outcome.FAILURE, Outcome.CRITICAL_FAILURE, Outcome.TRIGGERED)
            val good = current?.outcome in listOf(Outcome.SUCCESS, Outcome.CRITICAL_SUCCESS, Outcome.NOT_TRIGGERED)
            Surface(Modifier.fillMaxWidth(), shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp), color = if (bad) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer) {
                Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    if (current == null) { Icon(Icons.Default.Star, null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.primary); Text(tr("Bereit zum Würfeln", "Ready to roll")) }
                    else {
                        Text(if (request.kind == RollKind.DAMAGE && critical) tr("Kritischer Schaden", "Critical damage") else current.outcome.title, fontWeight = FontWeight.SemiBold, color = if (bad) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                        Text(current.value.toString(), fontSize = 52.sp, lineHeight = 55.sp, fontWeight = FontWeight.Bold)
                        Text(current.note, style = MaterialTheme.typography.bodyMedium)
                        Small(tr("Einzelwürfe: ${current.dice.joinToString(" · ")}", "Individual rolls: ${current.dice.joinToString(" · ")}"))
                    }
                }
            }
            if (request.kind == RollKind.ATTACK && good && request.item != null && current != null) {
                Button(onClick = { follow(RollRequest(RollKind.DAMAGE, hero?.id, request.item.name, item = request.item, critical = current.outcome == Outcome.CRITICAL_SUCCESS)) }, modifier = Modifier.fillMaxWidth()) { Text(tr("Schaden würfeln · ${weapon?.formula}", "Roll damage · ${weapon?.formula}")) }
                OutlinedButton(onClick = { doRoll() }, modifier = Modifier.fillMaxWidth()) { Text(tr("Angriff neu würfeln", "Roll attack again")) }
            } else Button(onClick = { doRoll() }, modifier = Modifier.fillMaxWidth()) { Text(when { request.isProbe || request.kind == RollKind.DISADVANTAGE -> tr("W100 würfeln", "Roll D100"); request.kind == RollKind.INITIATIVE -> tr("Initiative würfeln", "Roll initiative"); request.kind == RollKind.DAMAGE -> tr("${weapon?.formula ?: "1W10"} würfeln", "Roll ${weapon?.formula ?: "1D10"}"); else -> tr("${count}W$sides würfeln", "Roll ${count}D$sides") }) }
            if (canFlash) OutlinedButton(onClick = { doRoll(flash = true) }, modifier = Modifier.fillMaxWidth()) { Text(tr("Wiederholen · 1 GBP", "Reroll · 1 IP")) }
            if (canLucky) OutlinedButton(onClick = { doRoll(lucky = true) }, modifier = Modifier.fillMaxWidth()) { Text(tr("Glücklicher Tollpatsch · wiederholen", "Lucky clumsy · reroll")) }
            if (request.kind != RollKind.FREE) TextButton(onClick = reset, modifier = Modifier.fillMaxWidth()) { Text(tr("Freier Würfel", "Free dice")) }
        }
        Tip(tr("Wie funktionieren kritische Würfe?", "How do critical rolls work?"), tr("Die 1 ist immer ein kritischer Erfolg, die 100 immer ein kritischer Fehlschlag. Weitere kritische Werte entsprechen den ersten 10 % des Erfolgsbereichs bzw. den letzten 10 % des Misserfolgsbereichs. Ganze Würfelflächen werden hier abgerundet. Ein gewöhnlicher Fehlschlag kann mit einem GBP der passenden Begabung einmal wiederholt werden.", "A 1 is always a critical success, and a 100 is always a critical failure. Other critical values are the first 10% of the success range or the last 10% of the failure range. Whole die faces are rounded down here. An ordinary failure can be rerolled once using an IP from the appropriate aptitude."))
        Section(tr("Letzte Würfe", "Recent rolls"))
        val records = store.data.rolls.take(20)
        if (records.isEmpty()) Small(tr("Deine Würfe erscheinen hier.", "Your rolls appear here."))
        records.forEach { record -> Panel { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(record.value.toString(), fontSize = 23.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f)) { Text(record.name, fontWeight = FontWeight.SemiBold); Small("${record.kind.title} · ${record.outcome.title}"); Small(record.note) }
        } } }
    }
}

internal fun signed(value: Int): String = when { value > 0 -> "+ $value"; value < 0 -> "− ${-value.toLong()}"; else -> "" }
