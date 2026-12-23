package de.heldenakte.htbah

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.DateFormat
import java.util.Date

@Composable
fun HomeScreen(store: AppStore, create: () -> Unit, open: (Hero) -> Unit, sample: () -> Unit, onImport: () -> Unit) {
    var deleting by remember { mutableStateOf<Hero?>(null) }
    Page {
        Title(tr("Deine Charaktere", "Your characters"), tr("Alle deine Figuren an einem Ort.", "All your characters in one place."))
        Button(onClick = create, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Add, null); Spacer(Modifier.width(6.dp)); Text(tr("Neuer Charakter", "New character")) }
        OutlinedButton(onClick = onImport, modifier = Modifier.fillMaxWidth()) { Text(tr("Charakter importieren", "Import character")) }
        if (store.data.heroes.isEmpty()) Panel {
            Text(tr("Deine erste Heldenakte", "Your first Hero Dossier"), style = MaterialTheme.typography.titleLarge)
            Small(tr("Erstelle einen Charakter oder erkunde mit Mara Falk den Spielbogen und die HTBAH-Regeln.", "Create a character or explore the character sheet and HTBAH rules with Mara Falk."))
            TextButton(onClick = sample) { Text(tr("Beispielcharakter öffnen", "Open example character")) }
        }
        val finished = store.data.heroes.filter { it.approved }.sortedByDescending { it.updatedAt }
        val drafts = store.data.heroes.filterNot { it.approved }.sortedByDescending { it.updatedAt }
        if (finished.isNotEmpty()) Section(tr("Spielbereite Charaktere", "Ready-to-play characters"))
        finished.forEach { hero -> key(hero.id) {
            OutlinedCard(Modifier.fillMaxWidth(), shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp), colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Portrait(hero.profile.portrait, Modifier.fillMaxWidth().height(170.dp), true)
                Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(hero.displayName, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Medium)
                    Small(listOf(hero.profile.profession, hero.profile.setting).filter { it.isNotBlank() }.joinToString(" · "))
                    Small(tr("${hero.lifePoints}/${Rules.maxLife(hero)} LP", "${hero.lifePoints}/${Rules.maxLife(hero)} HP"))
                    val campaign = store.data.campaigns.find { it.id == hero.campaignId }; if (campaign != null) Small(tr("Kampagne: ${campaign.name}", "Campaign: ${campaign.name}"))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Button(onClick = { open(hero) }, modifier = Modifier.weight(1f)) { Text(tr("Spielen", "Play")) }
                        TextButton(onClick = { store.duplicateHero(hero) }) { Text(tr("Kopie", "Copy")) }
                        IconButton(onClick = { deleting = hero }) { Icon(Icons.Default.Delete, tr("${hero.displayName} löschen", "Delete ${hero.displayName}")) }
                    }
                }
            }
        } }
        if (drafts.isNotEmpty()) Section(tr("Entwürfe", "Drafts"))
        drafts.forEach { hero -> key(hero.id) { Panel {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Portrait(hero.profile.portrait, Modifier.size(58.dp))
                Column(Modifier.weight(1f)) { Text(hero.displayName, fontWeight = FontWeight.SemiBold); Small(tr("${editorSteps[hero.editorStep.coerceIn(0,6)]} · ${Rules.spent(hero)} FP", "${editorSteps[hero.editorStep.coerceIn(0,6)]} · ${Rules.spent(hero)} SP")) }
                IconButton(onClick = { deleting = hero }) { Icon(Icons.Default.Delete, tr("Entwurf löschen", "Delete draft")) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { open(hero) }, modifier = Modifier.weight(1f)) { Text(tr("Fortsetzen", "Continue")) }
                OutlinedButton(onClick = { store.duplicateHero(hero) }) { Text(tr("Kopie", "Copy")) }
            }
        } } }
        if (store.data.heroes.isNotEmpty()) TextButton(onClick = sample, modifier = Modifier.fillMaxWidth()) { Text(tr("Beispielcharakter hinzufügen", "Add example character")) }
    }
    deleting?.let { hero -> ConfirmDelete(tr("Charakter löschen?", "Delete character?"), tr("${hero.displayName} und sein lokaler Würfelverlauf werden entfernt.", "${hero.displayName} and their local roll history will be removed."), { deleting = null }) { store.deleteHero(hero.id); deleting = null } }
}

data class ShortRule(val id: String, val name: String, val summary: String, val text: String, val page: String)
val shortRules: List<ShortRule> get() = listOf(
    ShortRule("quick", tr("Schnellstart", "Quick start"), tr("Eine Spielrunde beginnen", "Start a session"), tr("Die Spielleitung beschreibt die Welt, die Spielenden legen ihre Handlungen fest. Bei ungewissem Ausgang entscheidet häufig eine Probe. HTBAH arbeitet hauptsächlich mit W10 und W100, daneben W6 und W20.", "The game master describes the world, and the players state their actions. A check often determines an uncertain outcome. HTBAH mainly uses D10 and D100, alongside D6 and D20."), tr("S. 3–8", "pp. 3–8")),
    ShortRule("ability", tr("Charakter & Fähigkeiten", "Character & skills"), tr("400 Punkte · 3 Begabungen", "400 points · 3 aptitudes"), tr("Ein Charakter verteilt standardmäßig 400 Punkte auf eigene Fähigkeiten. Jede gehört zu Handeln, Wissen oder Soziales. Der Begabungswert ist die Summe der investierten Punkte der Gruppe geteilt durch zehn und kaufmännisch gerundet. Normalerweise addierst du ihn zu jeder Fähigkeit der Gruppe; ein Verzicht ist möglich. Fähigkeiten brauchen mindestens einen investierten Punkt und dürfen den Endwert 100 nicht überschreiten. Bei einer ungelernten Handlung würfelst du direkt auf die passende Begabung.", "A character normally distributes 400 points among custom skills. Each belongs to Action, Knowledge or Social. An aptitude value is the sum of points invested in that group divided by ten and rounded to the nearest integer. Normally add it to each skill in the group; this bonus can be waived. Skills need at least one invested point and final values may not exceed 100. For an untrained action, roll directly against the appropriate aptitude."), tr("S. 9–14, 21–24", "pp. 9–14, 21–24")),
    ShortRule("roll", tr("Würfe & Proben", "Dice & checks"), tr("W100 und kritische Ergebnisse", "D100 and critical outcomes"), tr("Würfle W100. Ein Wurf höchstens so hoch wie der Zielwert gelingt. Die ersten zehn Prozent des Erfolgsbereichs bzw. die letzten zehn Prozent der Misserfolgsspanne sind kritisch. Die 1 gelingt immer kritisch, die 100 scheitert immer kritisch. Heldenakte rundet die beiden kritischen Intervalle auf ganze Würfelflächen nach unten. Beispiel: Wert 70 bedeutet 1–7 kritisch erfolgreich, 98–100 kritisch fehlgeschlagen. Situative Modifikatoren vereinbart die Spielleitung.", "Roll D100. A roll no higher than the target succeeds. The first ten percent of the success range and the last ten percent of the failure range are critical. A 1 is always a critical success, and a 100 is always a critical failure. Hero Dossier rounds both critical intervals down to whole die faces. Example: a target of 70 makes 1–7 critical successes and 98–100 critical failures. Situational modifiers are agreed with the game master."), tr("S. 25", "p. 25")),
    ShortRule("gbp", tr("Geistesblitzpunkte", "Inspiration points"), tr("Wiederholungswurf", "Reroll"), tr("Den Begabungswert durch zehn teilen und kaufmännisch runden. Der so berechnete GBP-Vorrat gilt nur für die entsprechende Gruppe. Nach einem gewöhnlichen Fehlschlag ist eine Wiederholung möglich, wenn dort ein Punkt vorhanden ist. Kritisch fehlgeschlagene Proben sind davon ausgeschlossen. Heldenakte ermöglicht einen GBP-Wiederholungswurf pro Probe. Bei einem neuen Spielabend oder Abenteuer werden die Vorräte aufgefüllt.", "Divide the aptitude value by ten and round to the nearest integer. The resulting IP pool applies only to that group. After an ordinary failure, a reroll is possible if a point is available. Critical failures are excluded. Hero Dossier allows one IP reroll per check. Pools replenish at the start of a new session or adventure."), tr("S. 16–17", "pp. 16–17")),
    ShortRule("lp", tr("Lebenspunkte", "Hit points"), tr("Schaden, Bewusstlosigkeit und Tod", "Damage, unconsciousness and death"), tr("Ein Charakter startet normalerweise mit 100 LP. Unter zehn LP oder nach einem Verlust von mehr als 60 LP bei einem Angriff wird er bewusstlos. Bei null LP stirbt er; bewusstlose Figuren benötigen medizinische Versorgung. Schaden und Heilung im Spielbogen eintragen und die Spielleitung über Folgen entscheiden lassen.", "A character normally starts with 100 HP. Below ten HP, or after losing more than 60 HP in a single attack, the character becomes unconscious. At zero HP the character dies; unconscious characters require medical care. Record damage and healing on the character sheet and let the game master decide the consequences."), tr("S. 15", "p. 15")),
    ShortRule("traits", tr("Vor- und Nachteile", "Advantages and disadvantages"), tr("Optionales Modul", "Optional module"), tr("Nachteile können mit einem negativen Wert in einer Begabung vereinbart werden. Sie tragen keine Fähigkeitspunkte zur Begabungsberechnung bei. Ein W100-Ergebnis unter ihrem Betrag löst die vereinbarte Auswirkung aus. Die Spielleitung kann als Ausgleich Gegenstände, Geld oder Punkte vereinbaren. Charakteristika verbinden Vor- und Nachteile; höchstens zwei dürfen gewählt werden. Reine regelhafte Vorteile können als bezahlte Fähigkeiten erfasst werden. Die App unterstützt zusätzlich frei vereinbarte Vor- und Nachteile mit optionaler Verknüpfung.", "Disadvantages may be agreed with a negative value in an aptitude. They do not contribute any skill points to the aptitude calculation. A D100 result below their magnitude triggers the agreed effect. The game master may grant items, money or points as compensation. Traits combine benefits and drawbacks; choose at most two. Normal purely beneficial abilities can be recorded as purchased skills. The app also supports freely agreed advantages and disadvantages with optional links."), tr("S. 18–20", "pp. 18–20")),
    ShortRule("combat", tr("Kampf & Schaden", "Combat & damage"), tr("Initiative, Parade und Waffen", "Initiative, parries and weapons"), tr("Zu Beginn des Kampfes W10 plus Handeln würfeln. Die höchste Initiative beginnt. Überraschte Figuren setzen die erste Runde aus. Ein Angriff ist eine Probe auf die passende Fähigkeit. Einmal pro Runde kann eine passende Parade versucht werden; kritische Angriffe und Schusswaffen lassen sich nicht parieren. Eine unbewaffnete Parade gegen eine Waffe verursacht bei Erfolg den halben Schaden. Ein kritischer Waffentreffer verdoppelt den ermittelten Schaden. Waffenwerte variieren nach Setting und Vereinbarung; Faustkampf 1W10, Messer 2W10, Schwert 5W10, Pistole 7W10 sind mögliche Richtwerte.", "At the start of combat, roll D10 plus Action. The highest initiative acts first. Surprised characters skip the first round. An attack is a check against the appropriate skill. One suitable parry may be attempted per round; critical attacks and firearms cannot be parried. A successful unarmed parry against a weapon still causes half damage. A critical weapon hit doubles the calculated damage. Weapon values vary by setting and agreement; unarmed attack 1D10, knife 2D10, sword 5D10 and pistol 7D10 are possible guidelines."), tr("S. 26–29", "pp. 26–29"))
)

@Composable
fun RulesScreen(initial: String?) {
    var query by remember { mutableStateOf("") }
    var expanded by remember(initial) { mutableStateOf(initial) }
    val context = LocalContext.current
    Page {
        Title(tr("Kurzregeln", "Quick rules"), tr("HTBAH · Regelstand 21.12.2026", "HTBAH · Rules dated 2026-12-21"))
        Field(tr("Regel suchen", "Search rules"), query, { query = it }, hint = tr("z. B. Geistesblitz", "e.g. Inspiration"))
        val found = shortRules.filter { (it.name + it.summary + it.text).contains(query, ignoreCase = true) }
        if (found.isEmpty()) Small(tr("Keine passende Regel gefunden.", "No matching rule found."))
        found.forEach { rule -> Panel {
            TextButton(
                onClick = { expanded = if (expanded == rule.id) null else rule.id },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraSmall,
                contentPadding = PaddingValues(0.dp)
            ) {
                Column(Modifier.weight(1f)) { Text(rule.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold); Small(rule.summary) }; Text(if (expanded == rule.id) "−" else "+", fontSize = 20.sp)
            }
            if (expanded == rule.id) { Text(rule.text, style = MaterialTheme.typography.bodyMedium); Small(tr("Regelwerk · ${rule.page}", "Rulebook · ${rule.page}")) }
        } }
        HorizontalDivider()
        Small(tr("How to be a Hero e. V. und Wiki-Community · Grundlage: PDF-Regelwerk vom 21. Dezember 2026. Die zugrunde liegenden Wiki-Texte stehen unter CC BY-NC-SA 4.0. Kurzregeln sind eigenständig zusammengefasst. Heldenakte ist eine unabhängige App.", "How to be a Hero e. V. and the wiki community · Based on the PDF rulebook dated December 21, 2026. The underlying wiki texts are licensed CC BY-NC-SA 4.0. Quick rules are independently summarised. Hero Dossier is an independent app."))
        OutlinedButton(onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://howtobeahero.de"))) } }, modifier = Modifier.fillMaxWidth()) { Text(tr("HTBAH-Wiki öffnen", "Open HTBAH wiki")) }
    }
}

@Composable
fun ExportScreen(hero: Hero, pdf: (String) -> Unit, export: () -> Unit, onImport: () -> Unit) = Page {
    var pdfLanguage by rememberSaveable { mutableStateOf(AppLocale.language) }
    Title(tr("Teilen & Export", "Share & export"), tr("Charakterbogen und portable Charakterdaten", "Character sheet and portable character data"))
    HeroHeader(hero)
    Panel {
        Text(tr("How to be a Hero · Originalbogen (A4)", "How to be a Hero · Original sheet (A4)"), fontWeight = FontWeight.SemiBold)
        Small(tr("Der Originalbogen wird mit deinen Charakterdaten ausgefüllt. Zusätzliche Fähigkeiten und lange Einträge erscheinen auf Folgeseiten.", "The original sheet is completed with your character data. Additional skills and long entries appear on subsequent pages."))
        Small(tr("PDF-Sprache", "PDF language"))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = pdfLanguage == "de", onClick = { pdfLanguage = "de" }, label = { Text("Deutsch") }, modifier = Modifier.weight(1f))
            FilterChip(selected = pdfLanguage == "en", onClick = { pdfLanguage = "en" }, label = { Text("English") }, modifier = Modifier.weight(1f))
        }
    }
    Button(onClick = { pdf(pdfLanguage) }, modifier = Modifier.fillMaxWidth()) { Text(tr("PDF speichern", "Save PDF")) }
    Section(tr("Charakterdaten", "Character data"))
    Small(tr("Das portable JSON-Paket enthält das Profilbild, Fähigkeiten, Inventar, Spielwerte und Würfelverlauf.", "The portable JSON package contains the portrait, skills, inventory, game state and roll history."))
    TwoActions(tr("Exportieren", "Export"), export, tr("Importieren", "Import"), onImport)
    Panel {
        Text(tr("Spielwerte", "Game stats"), fontWeight = FontWeight.SemiBold)
        Small(tr("${hero.lifePoints}/${Rules.maxLife(hero)} LP · ${Rules.spent(hero)} / ${Rules.budget(hero)} FP", "${hero.lifePoints}/${Rules.maxLife(hero)} HP · ${Rules.spent(hero)} / ${Rules.budget(hero)} SP"))
        Group.entries.forEach { g ->
            Text(tr("${g.title} ${Rules.aptitude(hero, g)} · ${Rules.remainingFlash(hero, g)}/${Rules.maxFlash(hero, g)} GBP", "${g.title} ${Rules.aptitude(hero, g)} · ${Rules.remainingFlash(hero, g)}/${Rules.maxFlash(hero, g)} IP"), color = groupColor(g), fontWeight = FontWeight.SemiBold)
            hero.skills.filter { it.group == g }.forEach { skill ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(skill.name, Modifier.weight(1f))
                    Text(Rules.skillValue(hero, skill).toString())
                }
            }
        }
    }
}

@Composable
fun CampaignScreen(store: AppStore, current: Hero?, openHero: (Hero) -> Unit) {
    var tableOpen by rememberSaveable { mutableStateOf(false) }
    if (tableOpen) {
        BackHandler { tableOpen = false }
        TableScreen(store.data.heroes, current) { tableOpen = false }
        return
    }
    var active by remember { mutableStateOf<String?>(null) }
    var editor by remember { mutableStateOf<Campaign?>(null) }
    var session by remember { mutableStateOf<SessionNote?>(null) }
    var deleting by remember { mutableStateOf<Campaign?>(null) }
    val campaign = store.data.campaigns.find { it.id == active }
    Page {
        Title(if (campaign == null) tr("Deine Kampagnen", "Your campaigns") else campaign.name, tr("Lokale Kampagnen und Spielabende", "Local campaigns and sessions"))
        if (campaign == null) {
            OutlinedButton(onClick = { tableOpen = true }, modifier = Modifier.fillMaxWidth()) {
                Text(if (LiveTable.current != null) tr("master-mind · Verbunden", "master-mind · Connected")
                     else tr("master-mind beitreten", "Join master-mind"))
            }
            Button(onClick = { editor = Campaign(name = "") }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Add, null); Spacer(Modifier.width(6.dp)); Text(tr("Neue Kampagne", "New campaign")) }
            if (store.data.campaigns.isEmpty()) Small(tr("Erstelle eine Kampagne, um Charaktere und Spielnotizen zusammenzuhalten.", "Create a campaign to keep characters and session notes together."))
            store.data.campaigns.forEach { c -> Panel {
                Text(c.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold); Small(c.setting)
                Small(tr("${store.data.heroes.count { it.campaignId == c.id }} Charaktere · ${c.sessions.size} Sitzungen", "${store.data.heroes.count { it.campaignId == c.id }} characters · ${c.sessions.size} sessions"))
                Row(verticalAlignment = Alignment.CenterVertically) { Button(onClick = { active = c.id }, modifier = Modifier.weight(1f)) { Text(tr("Öffnen", "Open")) }; IconButton(onClick = { deleting = c }) { Icon(Icons.Default.Delete, tr("Kampagne löschen", "Delete campaign")) } }
            } }
        } else {
            TextButton(onClick = { active = null }) { Icon(Icons.Default.ArrowBack, null); Text(tr("Alle Kampagnen", "All campaigns")) }
            Panel { Text(campaign.setting); Small(campaign.description); TextButton(onClick = { editor = campaign }) { Text(tr("Bearbeiten", "Edit")) } }
            Section(tr("Charaktere", "Characters"))
            store.data.heroes.forEach { hero -> Panel {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(hero.campaignId == campaign.id, { checked -> store.changeHero(hero.id) { it.copy(campaignId = if (checked) campaign.id else null) } })
                    Column(Modifier.weight(1f)) { Text(hero.displayName); Small(store.data.campaigns.find { it.id == hero.campaignId }?.name ?: tr("Keine Kampagne", "No campaign")) }
                    if (hero.campaignId == campaign.id) TextButton(onClick = { openHero(hero) }) { Text(tr("Öffnen", "Open")) }
                }
            } }
            Section(tr("Spielabende", "Sessions")) { TextButton(onClick = { session = SessionNote(name = "", text = "") }) { Text(tr("+ Sitzung", "+ Session")) } }
            campaign.sessions.sortedByDescending { it.time }.forEach { note -> Panel {
                Text(note.name, fontWeight = FontWeight.Bold); Small(DateFormat.getDateInstance(DateFormat.DEFAULT, AppLocale.locale).format(Date(note.time))); Text(note.text)
                Row { TextButton(onClick = { session = note }) { Text(tr("Bearbeiten", "Edit")) }; TextButton(onClick = { store.putCampaign(campaign.copy(sessions = campaign.sessions.filterNot { it.id == note.id })) }) { Text(tr("Entfernen", "Remove"), color = MaterialTheme.colorScheme.error) } }
            } }
            OutlinedButton(onClick = { store.data.heroes.filter { it.campaignId == campaign.id }.forEach { hero -> store.changeHero(hero.id) { it.copy(spentFlash = emptyMap(), luckyUsed = false) } } }, modifier = Modifier.fillMaxWidth()) { Text(tr("Neuer Abend: GBP auffüllen", "New session: refill IP")) }
        }
    }
    editor?.let { c -> var name by remember { mutableStateOf(c.name) }; var setting by remember { mutableStateOf(c.setting) }; var desc by remember { mutableStateOf(c.description) }
        AlertDialog(onDismissRequest = { editor = null }, title = { Text(tr("Kampagne", "Campaign")) }, text = { DialogFields { Field("Name", name, { name = it }); Field("Setting", setting, { setting = it }); Field(tr("Beschreibung", "Description"), desc, { desc = it }, multiline = true) } },
            confirmButton = { TextButton(onClick = { store.putCampaign(c.copy(name = name.trim(), setting = setting, description = desc)); active = c.id; editor = null }, enabled = name.isNotBlank()) { Text(tr("Speichern", "Save")) } }, dismissButton = { TextButton(onClick = { editor = null }) { Text(tr("Abbrechen", "Cancel")) } })
    }
    session?.let { note -> var name by remember { mutableStateOf(note.name) }; var text by remember { mutableStateOf(note.text) }
        AlertDialog(onDismissRequest = { session = null }, title = { Text(tr("Spielabend", "Session")) }, text = { DialogFields { Field(tr("Titel", "Title"), name, { name = it }); Field(tr("Notizen", "Notes"), text, { text = it }, multiline = true) } }, confirmButton = { TextButton(onClick = { campaign?.let { store.putCampaign(it.copy(sessions = it.sessions.filterNot { x -> x.id == note.id } + note.copy(name = name, text = text))) }; session = null }, enabled = name.isNotBlank()) { Text(tr("Speichern", "Save")) } }, dismissButton = { TextButton(onClick = { session = null }) { Text(tr("Abbrechen", "Cancel")) } })
    }
    deleting?.let { c -> ConfirmDelete(tr("Kampagne löschen?", "Delete campaign?"), tr("Die Figuren bleiben erhalten. Nur die Kampagne und ihre Sitzungsnotizen werden gelöscht.", "Characters are kept. Only the campaign and its session notes are deleted."), { deleting = null }) { store.deleteCampaign(c.id); deleting = null } }
}
