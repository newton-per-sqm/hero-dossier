package de.heldenakte.htbah

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.sp

typealias HeroEdit = ((Hero) -> Hero) -> Unit
val editorSteps: List<String> get() = listOf(tr("Konzept", "Concept"), tr("Identität & Aussehen", "Identity & appearance"), tr("Hintergrund", "Background"), tr("Fähigkeiten", "Skills"), tr("Vor- und Nachteile", "Advantages and disadvantages"), tr("Ausrüstung", "Equipment"), tr("Abschluss", "Finish"))

@Composable
fun EditorScreen(hero: Hero, edit: HeroEdit, portrait: () -> Unit, finish: () -> Unit, openRule: (String) -> Unit) {
    val step = hero.editorStep.coerceIn(0, 6)
    fun move(to: Int) = edit { it.copy(editorStep = to.coerceIn(0, 6)) }
    Column(Modifier.fillMaxSize()) {
        LinearProgressIndicator(progress = { (step + 1) / 7f }, modifier = Modifier.fillMaxWidth())
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
            Choice(tr("Schritt ${step + 1} von 7", "Step ${step + 1} of 7"), editorSteps[step], editorSteps, { move(it) })
        }
        key(step) {
            Column(Modifier.weight(1f).fillMaxWidth()) {
                when (step) {
                    0 -> ConceptEditor(hero, edit)
                    1 -> IdentityEditor(hero, edit, portrait)
                    2 -> StoryEditor(hero, edit)
                    3 -> SkillsEditor(hero, edit, { openRule("ability") })
                    4 -> AgreementsEditor(hero, edit, { openRule("traits") })
                    5 -> Page { Title(tr("Ausrüstung", "Equipment"), tr("Was trägt deine Figur bei sich?", "What does your character carry?")); Tip(tr("Welche Ausrüstung ist sinnvoll?", "Which equipment is useful?"), tr("Wähle passende Werkzeuge und Gegenstände für Beruf und Setting. Vereinbare Waffenschaden und passende Angriffsfähigkeiten mit der Spielleitung.", "Choose tools and items suited to your role and setting. Agree on weapon damage and attack skills with the game master.")); InventoryEditor(hero, edit) }
                    else -> ReviewEditor(hero, { move(3) })
                }
            }
        }
        HorizontalDivider()
        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (step > 0) OutlinedButton(onClick = { move(step - 1) }) { Icon(Icons.Default.ArrowBack, null); Spacer(Modifier.width(4.dp)); Text(tr("Zurück", "Back")) }
            Button(onClick = { if (step < 6) move(step + 1) else finish() }, modifier = Modifier.weight(1f), enabled = step < 6 || Rules.problems(hero).isEmpty()) {
                Text(if (step < 6) tr("Weiter", "Next") else tr("Charakter abschließen", "Finish character")); Spacer(Modifier.width(6.dp)); Icon(if (step < 6) Icons.Default.ArrowForward else Icons.Default.Check, null)
            }
        }
    }
}

@Composable
private fun ConceptEditor(hero: Hero, edit: HeroEdit) = Page {
    var choosingRole by remember { mutableStateOf(false) }
    Title(tr("Deine Idee", "Your idea"), tr("In welcher Welt lebt dein Charakter?", "What world does your character live in?"))
    Tip(tr("Wie finde ich ein Konzept?", "How do I find a concept?"), tr("Überlege dir zuerst Rolle, Setting und Erfahrungen. Eine Kartografin braucht vielleicht Orientierung und Wahrnehmung; eine Ärztin medizinisches Wissen und Menschenkenntnis.", "Start with role, setting and experiences. A cartographer may need navigation and perception; a doctor may need medicine and insight."))
    val settings = listOf(tr("Historisch", "Historical"), "Fantasy", "Modern", "Science-Fiction")
    settings.chunked(2).forEach { pair -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { pair.forEach { option ->
        FilterChip(selected = hero.profile.setting == option, onClick = { edit { it.copy(profile = it.profile.copy(setting = option)) } }, label = { Text(option) }, modifier = Modifier.weight(1f))
    } } }
    Field(tr("Eigenes Setting", "Custom setting"), hero.profile.setting, { v -> edit { it.copy(profile = it.profile.copy(setting = v)) } })
    Field(tr("Beruf / Rolle", "Occupation / role"), hero.profile.profession, { v -> edit { it.copy(profile = it.profile.copy(profession = v)) } })
    OutlinedButton(onClick = { choosingRole = true }, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Default.Search, null)
        Spacer(Modifier.width(8.dp))
        Text(tr("Berufe und Rollen durchsuchen", "Browse occupations and roles"))
    }
    Field(tr("Charakteridee", "Character concept"), hero.profile.idea, { v -> edit { it.copy(profile = it.profile.copy(idea = v)) } }, multiline = true)
    if (choosingRole) RolePicker(hero.profile.profession, { choosingRole = false }) { role ->
        edit { it.copy(profile = it.profile.copy(profession = role)) }
        choosingRole = false
    }
}

@Composable
private fun RolePicker(selected: String, close: () -> Unit, choose: (String) -> Unit) {
    var query by remember { mutableStateOf("") }
    val matches = roleCatalog.mapValues { (_, roles) -> roles.filter { it.matches(query.trim()) } }
        .filterValues { it.isNotEmpty() }
    AlertDialog(
        onDismissRequest = close,
        title = { Text(tr("Beruf / Rolle auswählen", "Choose occupation / role")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Field(tr("Beruf suchen", "Search occupations"), query, { query = it })
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 400.dp)) {
                    if (matches.isEmpty()) item {
                        Small(tr("Keine passende Rolle gefunden. Eigene Berufe kannst du im Textfeld eintragen.", "No matching role. You can enter a custom occupation in the text field."))
                    }
                    matches.forEach { (category, roles) ->
                        item {
                            Text(category.title, modifier = Modifier.padding(vertical = 8.dp),
                                style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        items(roles) { role ->
                            TextButton(onClick = { choose(role.title) }, modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(horizontal = 8.dp)) {
                                Text(role.title, Modifier.weight(1f))
                                if (role.title == selected) Icon(Icons.Default.Check, null)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = close) { Text(tr("Schließen", "Close")) } }
    )
}

@Composable
private fun IdentityEditor(hero: Hero, edit: HeroEdit, portrait: () -> Unit) = Page {
    Title(tr("Identität & Aussehen", "Identity & appearance"), tr("Verleihe deiner Figur ein Gesicht.", "Give your character a face."))
    Tip(tr("Was gehört zur Identität?", "What belongs to an identity?"), tr("Aussehen, Alter, Beruf und Herkunft helfen beim Rollenspiel. Die Angaben sind frei wählbar. Kläre außergewöhnliche Eigenschaften mit der Spielleitung.", "Appearance, age, occupation and origin help with roleplaying. Choose these freely. Discuss unusual traits with the game master."))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Portrait(hero.profile.portrait, Modifier.width(112.dp).height(150.dp), true)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = portrait, modifier = Modifier.fillMaxWidth()) { Text(tr("Porträt importieren", "Import portrait")) }
            if (hero.profile.portrait != null) TextButton(onClick = { edit { it.copy(profile = it.profile.copy(portrait = null)) } }) { Text(tr("Porträt entfernen", "Remove portrait")) }
        }
    }
    Field("Name", hero.profile.name, { v -> edit { it.copy(profile = it.profile.copy(name = v)) } })
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Field(tr("Alter", "Age"), hero.profile.age, { v -> edit { it.copy(profile = it.profile.copy(age = v)) } }, Modifier.weight(1f))
        Field(tr("Geschlecht", "Gender"), hero.profile.gender, { v -> edit { it.copy(profile = it.profile.copy(gender = v)) } }, Modifier.weight(1f))
    }
    Field(tr("Statur", "Build"), hero.profile.build, { v -> edit { it.copy(profile = it.profile.copy(build = v)) } })
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Field("Religion", hero.profile.religion, { v -> edit { it.copy(profile = it.profile.copy(religion = v)) } }, Modifier.weight(1f))
        Field(tr("Familienstand", "Marital status"), hero.profile.familyStatus, { v -> edit { it.copy(profile = it.profile.copy(familyStatus = v)) } }, Modifier.weight(1f))
    }
    Field(tr("Aussehen", "Appearance"), hero.profile.appearance, { v -> edit { it.copy(profile = it.profile.copy(appearance = v)) } }, multiline = true)
}

@Composable
private fun StoryEditor(hero: Hero, edit: HeroEdit) = Page {
    Title(tr("Hintergrund", "Background"), tr("Was hat deinen Charakter geprägt?", "What shaped your character?"))
    Tip(tr("Was macht eine Geschichte spielbar?", "What makes a story playable?"), tr("Wähle ein Ziel, eine prägende Erfahrung und eine Verbindung zu anderen Figuren. Eine offene Frage ist oft ein guter Aufhänger für ein Abenteuer.", "Choose a goal, a formative experience and a connection to other characters. An unanswered question often provides a good adventure hook."))
    Field(tr("Herkunft", "Origin"), hero.profile.origin, { v -> edit { it.copy(profile = it.profile.copy(origin = v)) } }, multiline = true)
    Field(tr("Motivation & Ziele", "Motivation & goals"), hero.profile.motivation, { v -> edit { it.copy(profile = it.profile.copy(motivation = v)) } }, multiline = true)
    Field(tr("Persönlichkeit", "Personality"), hero.profile.personality, { v -> edit { it.copy(profile = it.profile.copy(personality = v)) } }, multiline = true)
    Field(tr("Beziehungen", "Relationships"), hero.profile.relationships, { v -> edit { it.copy(profile = it.profile.copy(relationships = v)) } }, multiline = true)
    Field(tr("Geheimnisse", "Secrets"), hero.profile.secrets, { v -> edit { it.copy(profile = it.profile.copy(secrets = v)) } }, multiline = true)
    Field(tr("Anmerkungen", "Notes"), hero.profile.notes, { v -> edit { it.copy(profile = it.profile.copy(notes = v)) } }, multiline = true)
}

@Composable
fun SkillsEditor(hero: Hero, edit: HeroEdit, rule: () -> Unit) {
    var group by remember { mutableStateOf(Group.HANDELN) }
    var editing by remember { mutableStateOf<Skill?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf<Skill?>(null) }
    fun replace(skill: Skill) = edit { h -> h.copy(skills = if (h.skills.any { it.id == skill.id }) h.skills.map { if (it.id == skill.id) skill else it } else h.skills + skill) }
    Page {
        Title(tr("Fähigkeiten", "Skills"), tr("Verteile ${Rules.budget(hero)} Fähigkeitspunkte.", "Allocate ${Rules.budget(hero)} skill points."))
        Tip(tr("Wie werden die Punkte berechnet?", "How are the points calculated?"), tr("Die Summe der investierten Fähigkeitspunkte je Gruppe geteilt durch 10 (kaufmännisch gerundet) ergibt den Begabungswert. Addiere diesen auf jede Fähigkeit ihrer Gruppe. Teile die Begabung erneut durch 10 und runde für die Geistesblitzpunkte. Beispiel: 130 Punkte in Handeln → Begabung 13 → 1 GBP; Klettern 43 + 13 = 56. Fähigkeitswerte dürfen 100 nicht überschreiten. Stärken um 60–80, Nebenfähigkeiten um 25–45 sind mögliche Startwerte; passe sie deinem Charakter an.", "Divide the invested skill points in each group by 10 and round to the nearest integer to get the aptitude value. Add that value to each skill in the group. Divide the aptitude by 10 again and round to determine inspiration points. Example: 130 points in Action → aptitude 13 → 1 IP; Climbing 43 + 13 = 56. Final skill values may not exceed 100. Main skills around 60–80 and secondary skills around 25–45 are possible starting values; adapt them to your character.")) {
            TextButton(onClick = rule) { Text(tr("Kurzregelwerk öffnen", "Open quick rules")) }
        }
        Panel {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column { Small(tr("Vergeben", "Allocated")); Text("${Rules.spent(hero)} / ${Rules.budget(hero)}", fontSize = 24.sp, fontWeight = FontWeight.Bold) }
                Column(horizontalAlignment = Alignment.End) { Small(tr("Übrig", "Remaining")); Text(Rules.remaining(hero).toString(), fontSize = 24.sp, fontWeight = FontWeight.Bold,
                    color = if (Rules.remaining(hero) < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary) }
            }
            if (Rules.budget(hero) != hero.baseBudget) Small(tr("${hero.baseBudget} Grundpunkte + ${Rules.budget(hero) - hero.baseBudget} vereinbart", "${hero.baseBudget} base points + ${Rules.budget(hero) - hero.baseBudget} agreed"))
            val denominator = maxOf(Rules.budget(hero), Rules.spent(hero), 1)
            Row(Modifier.fillMaxWidth().height(8.dp)) {
                Group.entries.filter { Rules.groupPoints(hero, it) > 0 }.forEach { g ->
                    Surface(Modifier.weight(Rules.groupPoints(hero, g).toFloat()).fillMaxHeight(), color = groupColor(g)) {}
                }
                if (denominator - Rules.spent(hero) > 0) Surface(Modifier.weight((denominator - Rules.spent(hero)).toFloat()).fillMaxHeight(), color = MaterialTheme.colorScheme.outlineVariant) {}
            }
        }
        GroupSelector(group, { group = it }, hero)
        Tip(tr("${group.title}: Tipps für ${hero.profile.profession.ifBlank { "deine Figur" }}", "${group.title}: tips for ${hero.profile.profession.ifBlank { "your character" }}"), tr("${group.hint}. Übernimm einen Vorschlag mit 20 Basispunkten, wenn ausreichend Punkte verfügbar sind, oder erstelle eine eigene Fähigkeit. Ein hoher Endwert macht eine Probe wahrscheinlicher.", "${group.hint}. Add a suggestion with 20 base points if the budget allows, or create a custom skill. Higher final values improve your chance of success.")) {
            val examples = Rules.suggestions(hero, group)
            examples.chunked(2).forEach { row -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) { row.forEach { name ->
                AssistChip(onClick = { replace(Skill(name = name, group = group, points = 20)) }, enabled = Rules.remaining(hero) >= 20, label = { Text(name) }, modifier = Modifier.weight(1f))
            } } }
            if (Rules.remaining(hero) < 20) Small(tr("Gib mindestens 20 Punkte frei, um einen Vorschlag zu übernehmen.", "Free at least 20 points to add a suggestion."))
        }
        Section("${group.title} · Bonus +${Rules.aptitude(hero, group)}") { Small(tr("${Rules.maxFlash(hero, group)} GBP", "${Rules.maxFlash(hero, group)} IP")) }
        hero.skills.filter { it.group == group }.forEach { skill -> key(skill.id) {
            Panel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(skill.name, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                    IconButton(onClick = { editing = skill; showDialog = true }) { Icon(Icons.Default.Edit, tr("${skill.name} bearbeiten", "Edit ${skill.name}")) }
                    IconButton(onClick = { removing = skill }) { Icon(Icons.Default.Delete, tr("${skill.name} entfernen", "Remove ${skill.name}")) }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { replace(skill.copy(points = (skill.points - 5).coerceAtLeast(1))) }, contentPadding = PaddingValues(0.dp), modifier = Modifier.width(44.dp)) { Text("−5") }
                    key(skill.id) { NumberField(tr("Basis", "Base"), skill.points, { replace(skill.copy(points = it)) }, 1..100, Modifier.weight(1f)) }
                    OutlinedButton(onClick = { replace(skill.copy(points = (skill.points + 5).coerceAtMost(100))) }, contentPadding = PaddingValues(0.dp), modifier = Modifier.width(44.dp)) { Text("+5") }
                    val end = Rules.skillValue(hero, skill)
                    Column(Modifier.width(56.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Small(tr("Endwert", "Final")); Text(end.toString(), fontSize = 23.sp, fontWeight = FontWeight.Bold, color = if (end > Rules.maxSkill(hero)) MaterialTheme.colorScheme.error else groupColor(group))
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(skill.useBonus, { replace(skill.copy(useBonus = it)) }); Small(tr("Begabungsbonus verwenden${if (skill.useBonus) " (+${Rules.aptitude(hero, group)})" else ""}", "Apply aptitude bonus${if (skill.useBonus) " (+${Rules.aptitude(hero, group)})" else ""}")) }
                if (Rules.skillValue(hero, skill) > Rules.maxSkill(hero)) ErrorText(tr("Endwert darf ${Rules.maxSkill(hero)} nicht überschreiten.", "Final value may not exceed ${Rules.maxSkill(hero)}."))
            }
        } }
        if (hero.skills.none { it.group == group }) Small(tr("Noch keine Fähigkeiten in ${group.title}.", "No skills in ${group.title} yet."))
        Button(onClick = { editing = null; showDialog = true }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Add, null); Spacer(Modifier.width(5.dp)); Text(tr("Fähigkeit hinzufügen", "Add skill")) }
        Rules.problems(hero).filterNot { it.startsWith(tr("Gib deinem", "Give your")) }.forEach { ErrorText(it) }
    }
    if (showDialog) SkillDialog(editing ?: Skill(name = "", group = group), { showDialog = false }) { replace(it); group = it.group; showDialog = false }
    removing?.let { skill -> ConfirmDelete(tr("Fähigkeit entfernen?", "Remove skill?"), tr("Verknüpfte Waffen würfeln anschließend auf ihre Begabung.", "Linked weapons will use their aptitude instead."), { removing = null }) {
        edit { h -> h.copy(skills = h.skills.filterNot { it.id == skill.id }, inventory = h.inventory.map { item ->
            if (item.weapon?.attackSkillId == skill.id) item.copy(weapon = item.weapon.copy(attackSkillId = null, group = skill.group)) else item
        }) }; removing = null
    } }
}

@Composable
private fun SkillDialog(skill: Skill, dismiss: () -> Unit, save: (Skill) -> Unit) {
    var name by remember { mutableStateOf(skill.name) }; var group by remember { mutableStateOf(skill.group) }
    var points by remember { mutableIntStateOf(skill.points) }; var bonus by remember { mutableStateOf(skill.useBonus) }
    AlertDialog(onDismissRequest = dismiss, title = { Text(if (skill.name.isBlank()) tr("Neue Fähigkeit", "New skill") else tr("Fähigkeit bearbeiten", "Edit skill")) }, text = {
        DialogFields {
            Field("Name", name, { name = it }); Choice(tr("Begabung", "Aptitude"), group.title, Group.entries.map { it.title }, { group = Group.entries[it] })
            NumberField(tr("Investierte Punkte", "Invested points"), points, { points = it }, 1..100)
            Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(bonus, { bonus = it }); Text(tr("Begabungsbonus addieren", "Add aptitude bonus")) }
        }
    }, confirmButton = { TextButton(onClick = { save(skill.copy(name = name.trim(), group = group, points = points, useBonus = bonus)) }, enabled = name.isNotBlank()) { Text(tr("Speichern", "Save")) } }, dismissButton = { TextButton(onClick = dismiss) { Text(tr("Abbrechen", "Cancel")) } })
}

@Composable
fun AgreementsEditor(hero: Hero, edit: HeroEdit, rule: () -> Unit) {
    var disadvantage by remember { mutableStateOf<Disadvantage?>(null) }
    var advantage by remember { mutableStateOf<Advantage?>(null) }
    var trait by remember { mutableStateOf<Trait?>(null) }
    var remove by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }
    Page {
        Title(tr("Vor- und Nachteile", "Advantages and disadvantages"), tr("Optionale Eigenschaften mit der Spielleitung vereinbaren.", "Agree on optional traits and benefits with the game master."))
        Tip(tr("Wie gleichen sich Vor- und Nachteile aus?", "How do advantages and disadvantages balance?"), tr("Ein Nachteil beeinflusst die Begabungswerte nicht. Ein Wurf unter dem Betrag seines negativen Wertes löst ihn aus. Vereinbare einen proportionalen Ausgleich wie zusätzliche Fähigkeitspunkte, Lebenspunkte, Gegenstände oder besondere Möglichkeiten. Ein normaler reiner Vorteil kann als Fähigkeit bezahlt werden. Charakteristika verbinden Stärken mit Einschränkungen; höchstens zwei.", "A disadvantage does not alter aptitude values. A roll below the magnitude of its negative value triggers it. Agree on a proportional benefit such as extra skill points, hit points, equipment or special opportunities. A normal purely beneficial skill can be purchased with skill points. Traits combine strengths and limitations; choose at most two.")) { TextButton(onClick = rule) { Text(tr("Kurzregeln lesen", "Read quick rules")) } }
        Section(tr("Nachteile", "Disadvantages")) { TextButton(onClick = { disadvantage = Disadvantage(name = "", group = Group.HANDELN) }) { Text(tr("+ Eigener Nachteil", "+ Custom disadvantage")) } }
        hero.disadvantages.forEach { d ->
            Panel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text(d.name, fontWeight = FontWeight.SemiBold); Small(tr("${d.group.title} · ${d.value?.toString() ?: "Erzählerisch"}", "${d.group.title} · ${d.value?.toString() ?: "Narrative"}")) }
                    IconButton(onClick = { disadvantage = d }) { Icon(Icons.Default.Edit, tr("${d.name} bearbeiten", "Edit ${d.name}")) }
                    IconButton(onClick = { remove = tr("Nachteil und verknüpfte Vorteile?", "Remove disadvantage and linked benefits?") to { edit { h -> h.copy(disadvantages = h.disadvantages.filterNot { it.id == d.id }, advantages = h.advantages.filterNot { it.compensates == d.id }) } } }) { Icon(Icons.Default.Delete, tr("${d.name} entfernen", "Remove ${d.name}")) }
                }
                if (d.description.isNotBlank()) Small(d.description)
                hero.advantages.filter { it.compensates == d.id }.forEach { Small(tr("Ausgleich: ${it.name}", "Compensation: ${it.name}")) }
                OutlinedButton(onClick = { advantage = Advantage(name = "", compensates = d.id) }, modifier = Modifier.fillMaxWidth()) { Text(tr("Vorteil zuordnen", "Link advantage")) }
            }
        }
        if (hero.disadvantages.isEmpty()) Small(tr("Keine Nachteile festgelegt.", "No disadvantages selected."))
        Section(tr("Vorteile", "Advantages")) { TextButton(onClick = { advantage = Advantage(name = "") }) { Text(tr("+ Eigener Vorteil", "+ Custom advantage")) } }
        hero.advantages.forEach { a -> Panel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Text(a.name, fontWeight = FontWeight.SemiBold); Small(a.group?.title ?: tr("Keine feste Begabung", "No fixed aptitude")) }
                IconButton(onClick = { advantage = a }) { Icon(Icons.Default.Edit, tr("${a.name} bearbeiten", "Edit ${a.name}")) }
                IconButton(onClick = { remove = tr("Vorteil entfernen?", "Remove advantage?") to { edit { h -> h.copy(advantages = h.advantages.filterNot { it.id == a.id }) } } }) { Icon(Icons.Default.Delete, tr("${a.name} entfernen", "Remove ${a.name}")) }
            }
            if (a.description.isNotBlank()) Small(a.description)
            hero.disadvantages.find { it.id == a.compensates }?.let { Small(tr("Ausgleich für ${it.name}", "Compensation for ${it.name}")) }
            if (a.extraSkillPoints > 0 || a.extraLifePoints > 0) Text(tr("+${a.extraSkillPoints} FP · +${a.extraLifePoints} LP", "+${a.extraSkillPoints} SP · +${a.extraLifePoints} HP"), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
        } }
        if (hero.advantages.isEmpty()) Small(tr("Keine Vorteile vereinbart.", "No advantages agreed."))
        Panel { Text(tr("Budget ${Rules.budget(hero)} FP · Maximum ${Rules.maxLife(hero)} LP", "Budget ${Rules.budget(hero)} SP · Maximum ${Rules.maxLife(hero)} HP"), fontWeight = FontWeight.SemiBold) }
        Section(tr("Individuelles Startbudget", "Custom starting budget"))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumberField(tr("Grund-FP", "Base SP"), hero.baseBudget, { v -> edit { it.copy(baseBudget = v) } }, 1..100000, Modifier.weight(1f))
            NumberField(tr("Grund-LP", "Base HP"), hero.baseLifePoints, { v -> edit { it.copy(baseLifePoints = v) } }, 1..100000, Modifier.weight(1f))
        }
        Small(tr("Abweichungen vom Standard (400 FP, 100 LP) mit der Spielleitung vereinbaren.", "Agree on deviations from the standard (400 SP, 100 HP) with the game master."))
        Section(tr("Charakteristika", "Traits")) { Small("${hero.traits.size}/2") }
        hero.traits.forEach { t -> Panel {
            Row(verticalAlignment = Alignment.CenterVertically) { Text(t.name, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                IconButton(onClick = { trait = t }) { Icon(Icons.Default.Edit, tr("${t.name} bearbeiten", "Edit ${t.name}")) }
                IconButton(onClick = { edit { h -> h.copy(traits = h.traits.filterNot { it.id == t.id }) } }) { Icon(Icons.Default.Close, tr("${t.name} entfernen", "Remove ${t.name}")) }
            }
            Small(t.description)
        } }
        if (hero.traits.size < 2) {
            Choice(tr("Beispiele", "Examples"), tr("Charakteristikum wählen", "Choose a trait"), traitPresets.map { it.name }, { index ->
                val preset = traitPresets[index]
                if (hero.traits.none { it.name == preset.name }) edit { h -> h.copy(traits = h.traits + preset.copy(id = newId())) }
            })
            OutlinedButton(onClick = { trait = Trait(name = "", description = "") }, modifier = Modifier.fillMaxWidth()) { Text(tr("Eigenes Charakteristikum", "Custom trait")) }
        }
    }
    disadvantage?.let { d -> DisadvantageDialog(d, { disadvantage = null }) { updated -> edit { h -> h.copy(disadvantages = if (h.disadvantages.any { it.id == updated.id }) h.disadvantages.map { if (it.id == updated.id) updated else it } else h.disadvantages + updated) }; disadvantage = null } }
    advantage?.let { a -> AdvantageDialog(a, hero.disadvantages, { advantage = null }) { updated -> edit { h -> h.copy(advantages = if (h.advantages.any { it.id == updated.id }) h.advantages.map { if (it.id == updated.id) updated else it } else h.advantages + updated) }; advantage = null } }
    trait?.let { t -> TraitDialog(t, { trait = null }) { updated -> edit { h -> h.copy(traits = if (h.traits.any { it.id == updated.id }) h.traits.map { if (it.id == updated.id) updated else it } else (h.traits + updated).take(2)) }; trait = null } }
    remove?.let { (title, action) -> ConfirmDelete(title, tr("Die vereinbarten Punkte beziehungsweise Lebenspunkte werden neu berechnet.", "The agreed skill points or hit points will be recalculated."), { remove = null }) { action(); remove = null } }
}

@Composable
private fun DisadvantageDialog(initial: Disadvantage, dismiss: () -> Unit, save: (Disadvantage) -> Unit) {
    var name by remember { mutableStateOf(initial.name) }; var desc by remember { mutableStateOf(initial.description) }; var group by remember { mutableStateOf(initial.group) }
    var numeric by remember { mutableStateOf(initial.value != null) }; var value by remember { mutableIntStateOf(initial.value ?: -20) }
    AlertDialog(onDismissRequest = dismiss, title = { Text(tr("Nachteil", "Disadvantage")) }, text = { DialogFields {
        Field("Name", name, { name = it }); Choice(tr("Begabung", "Aptitude"), group.title, Group.entries.map { it.title }, { group = Group.entries[it] })
        Row(verticalAlignment = Alignment.CenterVertically) { Switch(numeric, { numeric = it }); Spacer(Modifier.width(8.dp)); Text(tr("Nachteilprobe mit Wert", "Disadvantage check with value")) }
        if (numeric) NumberField(tr("Negativer Wert", "Negative value"), value, { value = it }, -100..-1)
        Field(tr("Auswirkung / Auslöser", "Effect / trigger"), desc, { desc = it }, multiline = true)
        Small(tr("Vorteile und vereinbarte Ausgleiche können anschließend zugeordnet werden.", "Advantages and agreed compensation can be linked afterwards."))
    } }, confirmButton = { TextButton(onClick = { save(initial.copy(name = name.trim(), description = desc, group = group, value = if (numeric) value else null)) }, enabled = name.isNotBlank()) { Text(tr("Speichern", "Save")) } }, dismissButton = { TextButton(onClick = dismiss) { Text(tr("Abbrechen", "Cancel")) } })
}

@Composable
private fun AdvantageDialog(initial: Advantage, disadvantages: List<Disadvantage>, dismiss: () -> Unit, save: (Advantage) -> Unit) {
    var name by remember { mutableStateOf(initial.name) }; var desc by remember { mutableStateOf(initial.description) }; var group by remember { mutableStateOf(initial.group) }
    var link by remember { mutableStateOf(initial.compensates) }; var fp by remember { mutableIntStateOf(initial.extraSkillPoints) }; var lp by remember { mutableIntStateOf(initial.extraLifePoints) }
    AlertDialog(onDismissRequest = dismiss, title = { Text(tr("Vorteil / Ausgleich", "Advantage / compensation")) }, text = { DialogFields {
        Field("Name", name, { name = it }); Choice(tr("Begabung (optional)", "Aptitude (optional)"), group?.title ?: tr("Keine feste Begabung", "No fixed aptitude"), listOf(tr("Keine feste Begabung", "No fixed aptitude")) + Group.entries.map { it.title }, { group = Group.entries.getOrNull(it - 1) })
        Field(tr("Vereinbarter Effekt", "Agreed effect"), desc, { desc = it }, multiline = true)
        Choice(tr("Ausgleich für", "Compensation for"), disadvantages.find { it.id == link }?.name ?: tr("Eigenständig vereinbart", "Agreed independently"), listOf(tr("Eigenständig vereinbart", "Agreed independently")) + disadvantages.map { it.name }, { link = disadvantages.getOrNull(it - 1)?.id })
        NumberField(tr("Zusätzliche Fähigkeitspunkte", "Additional skill points"), fp, { fp = it }, 0..10000)
        NumberField(tr("Zusätzliche Lebenspunkte", "Additional hit points"), lp, { lp = it }, 0..10000)
        Small(tr("Geld, Gegenstände oder andere Sonderregeln können im Freitext festgehalten werden.", "Money, items or other house rules can be recorded in the description."))
    } }, confirmButton = { TextButton(onClick = { save(initial.copy(name = name.trim(), description = desc, group = group, compensates = link, extraSkillPoints = fp, extraLifePoints = lp)) }, enabled = name.isNotBlank()) { Text(tr("Speichern", "Save")) } }, dismissButton = { TextButton(onClick = dismiss) { Text(tr("Abbrechen", "Cancel")) } })
}

@Composable
private fun TraitDialog(initial: Trait, dismiss: () -> Unit, save: (Trait) -> Unit) {
    var name by remember { mutableStateOf(initial.name) }; var desc by remember { mutableStateOf(initial.description) }
    AlertDialog(onDismissRequest = dismiss, title = { Text(tr("Charakteristikum", "Trait")) }, text = { DialogFields {
        Field("Name", name, { name = it }); Field(tr("Stärke und Einschränkung", "Strength and limitation"), desc, { desc = it }, multiline = true)
    } }, confirmButton = { TextButton(onClick = { save(initial.copy(name = name.trim(), description = desc)) }, enabled = name.isNotBlank()) { Text(tr("Speichern", "Save")) } }, dismissButton = { TextButton(onClick = dismiss) { Text(tr("Abbrechen", "Cancel")) } })
}

@Composable
fun InventoryEditor(hero: Hero, edit: HeroEdit, attack: ((Item) -> Unit)? = null, damage: ((Item) -> Unit)? = null) {
    var item by remember { mutableStateOf<Item?>(null) }
    var show by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf<Item?>(null) }
    Field(tr("Geld / Finanzen", "Money / finances"), hero.money, { v -> edit { it.copy(money = v) } })
    Section(tr("Waffen", "Weapons")) { TextButton(onClick = { item = Item(name = "", weapon = Weapon()); show = true }) { Text(tr("+ Waffe", "+ Weapon")) } }
    hero.inventory.filter { it.weapon != null }.forEach { weaponItem -> val weapon = requireNotNull(weaponItem.weapon); Panel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Text(weaponItem.name, fontWeight = FontWeight.Bold); Small(tr("${Rules.attackSkill(hero, weapon)?.name ?: Rules.attackGroup(hero, weapon).title} · Angriff ${Rules.attackValue(hero, weapon)}", "${Rules.attackSkill(hero, weapon)?.name ?: Rules.attackGroup(hero, weapon).title} · Attack ${Rules.attackValue(hero, weapon)}")) }
            Text(weapon.formula, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
            IconButton(onClick = { item = weaponItem; show = true }) { Icon(Icons.Default.Edit, tr("${weaponItem.name} bearbeiten", "Edit ${weaponItem.name}")) }
        }
        if (weaponItem.description.isNotBlank()) Small(weaponItem.description)
        if (attack != null && damage != null) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { attack(weaponItem) }, modifier = Modifier.weight(1f).semantics { contentDescription = tr("Angriff mit ${weaponItem.name}", "Attack with ${weaponItem.name}") }) { Text(tr("Angriff", "Attack")) }
                OutlinedButton(onClick = { damage(weaponItem) }, modifier = Modifier.weight(1f).semantics { contentDescription = tr("Schaden mit ${weaponItem.name}", "Damage with ${weaponItem.name}") }) { Text(tr("Schaden", "Damage")) }
            }
        }
        TextButton(onClick = { removing = weaponItem }) { Text(tr("Entfernen", "Remove"), color = MaterialTheme.colorScheme.error) }
    } }
    if (hero.inventory.none { it.weapon != null }) Small(tr("Noch keine Waffen.", "No weapons yet."))
    Section(tr("Gegenstände", "Items")) { TextButton(onClick = { item = Item(name = ""); show = true }) { Text(tr("+ Gegenstand", "+ Item")) } }
    hero.inventory.filter { it.weapon == null }.forEach { gear -> Panel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Text(gear.name, fontWeight = FontWeight.SemiBold); if (gear.description.isNotBlank()) Small(gear.description) }
            Small("×${gear.quantity}"); IconButton(onClick = { item = gear; show = true }) { Icon(Icons.Default.Edit, tr("${gear.name} bearbeiten", "Edit ${gear.name}")) }; IconButton(onClick = { removing = gear }) { Icon(Icons.Default.Delete, tr("${gear.name} entfernen", "Remove ${gear.name}")) }
        }
    } }
    if (hero.inventory.none { it.weapon == null }) Small(tr("Noch keine Gegenstände.", "No items yet."))
    if (show) item?.let { current -> ItemDialog(current, hero, { show = false }) { updated -> edit { h -> h.copy(inventory = if (h.inventory.any { it.id == updated.id }) h.inventory.map { if (it.id == updated.id) updated else it } else h.inventory + updated) }; show = false } }
    // Dialogs are part of the shared inventory editor in both the wizard and the character sheet.
    removing?.let { current -> ConfirmDelete(tr("Gegenstand entfernen?", "Remove item?"), current.name, { removing = null }) { edit { h -> h.copy(inventory = h.inventory.filterNot { it.id == current.id }) }; removing = null } }
}

@Composable
private fun ItemDialog(initial: Item, hero: Hero, dismiss: () -> Unit, save: (Item) -> Unit) {
    var name by remember { mutableStateOf(initial.name) }; var desc by remember { mutableStateOf(initial.description) }; var qty by remember { mutableIntStateOf(initial.quantity) }
    var isWeapon by remember { mutableStateOf(initial.weapon != null) }; var count by remember { mutableIntStateOf(initial.weapon?.dice ?: 2) }; var bonus by remember { mutableIntStateOf(initial.weapon?.bonus ?: 0) }
    var group by remember { mutableStateOf(initial.weapon?.group ?: Group.HANDELN) }; var skillId by remember { mutableStateOf(initial.weapon?.attackSkillId) }
    val attackChoices = Group.entries.map { Triple(it, null as String?, "${it.title} (${Rules.aptitude(hero, it)})") } + hero.skills.map { Triple(it.group, it.id, "${it.name} (${Rules.skillValue(hero, it)}) · ${it.group.title}") }
    AlertDialog(onDismissRequest = dismiss, title = { Text(if (isWeapon) tr("Waffe", "Weapon") else tr("Gegenstand", "Item")) }, text = { DialogFields {
        Field("Name", name, { name = it }); Field(tr("Beschreibung", "Description"), desc, { desc = it }, multiline = true)
        NumberField(tr("Menge", "Quantity"), qty, { qty = it }, 1..99999)
        Row(verticalAlignment = Alignment.CenterVertically) { Switch(isWeapon, { isWeapon = it }); Spacer(Modifier.width(7.dp)); Text(tr("Waffe mit Schadenswert", "Weapon with damage value")) }
        if (isWeapon) {
            Choice(tr("Angriffsfähigkeit", "Attack skill"), attackChoices.find { it.first == group && it.second == skillId }?.third ?: group.title, attackChoices.map { it.third }, { val choice = attackChoices[it]; group = choice.first; skillId = choice.second })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { NumberField(tr("Anzahl W10", "Number of D10"), count, { count = it }, 1..100, Modifier.weight(1f)); NumberField(tr("Bonus / Malus", "Bonus / penalty"), bonus, { bonus = it }, -10000..10000, Modifier.weight(1f)) }
            Small(tr("Schaden: ${Weapon(count, bonus).formula}", "Damage: ${Weapon(count, bonus).formula}"))
        }
    } }, confirmButton = { TextButton(onClick = { save(initial.copy(name = name.trim(), description = desc, quantity = qty, weapon = if (isWeapon) Weapon(count, bonus, group, skillId) else null)) }, enabled = name.isNotBlank()) { Text(tr("Speichern", "Save")) } }, dismissButton = { TextButton(onClick = dismiss) { Text(tr("Abbrechen", "Cancel")) } })
}

@Composable
private fun ReviewEditor(hero: Hero, correct: () -> Unit) = Page {
    Title(tr("Deine Heldenakte", "Your Hero Dossier"), tr("Überprüfe deinen Charakter.", "Review your character."))
    Tip(tr("Woran erkenne ich einen fertigen Charakter?", "How do I know my character is ready?"), tr("Alle verfügbaren Punkte sollten verteilt sein, der Name muss feststehen und die Fähigkeitsgrenzen sind einzuhalten. Optionale Angaben können später bearbeitet werden.", "Allocate all available points, enter a name and respect the skill limits. Optional details can be edited later."))
    HeroHeader(hero)
    Panel {
        Text(tr("Punktebudget ${Rules.spent(hero)} / ${Rules.budget(hero)}", "Skill point budget ${Rules.spent(hero)} / ${Rules.budget(hero)}"), fontWeight = FontWeight.SemiBold)
        Group.entries.forEach { group -> Text(tr("${group.title}: ${Rules.aptitude(hero, group)} · ${Rules.maxFlash(hero, group)} GBP", "${group.title}: ${Rules.aptitude(hero, group)} · ${Rules.maxFlash(hero, group)} IP"), color = groupColor(group)) }
        Text(tr("Lebenspunkte: ${Rules.maxLife(hero)}", "Hit points: ${Rules.maxLife(hero)}"))
        Small(tr("${hero.advantages.size} Vorteile · ${hero.disadvantages.size} Nachteile · ${hero.inventory.size} Gegenstände", "${hero.advantages.size} advantages · ${hero.disadvantages.size} disadvantages · ${hero.inventory.size} items"))
    }
    if (Rules.problems(hero).isEmpty()) Panel { Text(tr("Alle Pflichtwerte sind gültig.", "All required values are valid."), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold) }
    else { Rules.problems(hero).forEach { ErrorText(it) }; OutlinedButton(onClick = correct, modifier = Modifier.fillMaxWidth()) { Text(tr("Punkte bearbeiten", "Edit points")) } }
}
