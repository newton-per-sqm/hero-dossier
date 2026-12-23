package de.heldenakte.htbah

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.WindowCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onDestroy() {
        if (isFinishing) LiveTable.connection?.leave()
        super.onDestroy()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val loaded by produceState<AppStore?>(initialValue = null) {
                value = withContext(Dispatchers.IO) { AppStore.shared(applicationContext) }
            }
            val store = loaded
            if (store == null) {
                HeldenTheme(isSystemInDarkTheme()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                return@setContent
            }
            val dark = when (store.data.theme) { "dark" -> true; "light" -> false; else -> isSystemInDarkTheme() }
            SideEffect { WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = !dark; WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightNavigationBars = !dark }
            val deviceLanguage = LocalConfiguration.current.locales[0].language
            val language = AppLocale.resolve(store.data.language, deviceLanguage)
            AppLocale.language = language
            // Recreate the screen subtree on language change while preserving all saved characters.
            key(language) { HeldenTheme(dark) { HeldenApp(store) } }
        }
    }
}

private data class Destination(val id: String, val title: String, val icon: ImageVector)
private val destinations: List<Destination> get() = listOf(Destination("home", tr("Charaktere", "Characters"), Icons.Default.Person), Destination("dice", tr("Würfel", "Dice"), Icons.Default.Star), Destination("rules", tr("Regeln", "Rules"), Icons.Default.List), Destination("campaign", tr("Kampagnen", "Campaigns"), Icons.Default.Home))

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HeldenApp(store: AppStore) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var screen by rememberSaveable { mutableStateOf("home") }
    var heroId by rememberSaveable { mutableStateOf<String?>(null) }
    var sheetTab by rememberSaveable { mutableIntStateOf(0) }
    var returnTo by rememberSaveable { mutableStateOf("home") }
    var ruleBack by rememberSaveable { mutableStateOf<String?>(null) }
    var ruleId by rememberSaveable { mutableStateOf<String?>(null) }
    var diceBack by rememberSaveable { mutableStateOf<String?>(null) }
    var request by rememberSaveable(stateSaver = rollRequestSaver) { mutableStateOf(RollRequest()) }
    var portraitTarget by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingExport by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingPdfLanguage by rememberSaveable { mutableStateOf(AppLocale.language) }
    var settings by remember { mutableStateOf(false) }
    var importing by remember { mutableStateOf(false) }
    val current = store.hero(heroId)
    val table = LiveTable.current
    val linkedHero = store.hero(table?.heroId)
    if (table != null && (table.heroId == null || linkedHero != null)) {
        table.initiative?.let { prompt ->
            key(table, prompt) { InitiativeDialog(table, prompt, linkedHero, store) }
        } ?: table.combatPrompt?.let { prompt ->
            key(table, prompt) { CombatDialog(table, prompt, linkedHero, store) }
        }
    }
    LaunchedEffect(table, linkedHero, table?.sharing) {
        if (table != null && table.heroId != null) {
            if (linkedHero == null) table.leave()
            else table.updateSheet(if (table.sharing) linkedHero.liveSheet() else null)
        }
    }
    val edit: HeroEdit = { change -> heroId?.let { store.changeHero(it, change) } }
    val snackbars = remember { SnackbarHostState() }
    val notification = store.message
    LaunchedEffect(notification) { if (notification != null) { snackbars.showSnackbar(notification); store.dismissMessage() } }

    fun openHero(hero: Hero) { heroId = hero.id; sheetTab = 0; returnTo = "home"; screen = if (hero.approved) "sheet" else "editor" }
    fun openEditor(step: Int, from: String = "sheet") { returnTo = from; edit { it.copy(editorStep = step) }; screen = "editor" }
    fun openRule(id: String) { ruleBack = screen; ruleId = id; screen = "rules" }
    fun startRoll(spec: RollRequest) { diceBack = if (screen == "dice") diceBack else screen; request = spec; screen = "dice" }
    fun resetDice() { request = RollRequest(); diceBack = null; screen = "dice" }
    fun navigate(id: String) { screen = id; if (id == "dice") resetDice(); if (id == "rules") { ruleId = null; ruleBack = null } }
    fun back() {
        screen = when (screen) {
            "editor" -> returnTo
            "sheet" -> "home"
            "export" -> "sheet"
            "rules" -> ruleBack ?: "home"
            "dice" -> diceBack ?: "home"
            else -> "home"
        }
        if (screen != "rules") ruleBack = null
        if (screen != "dice") diceBack = null
    }
    BackHandler(screen != "home") { back() }
    val portrait = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val id = portraitTarget; portraitTarget = null
        if (uri != null && id != null) scope.launch {
            runCatching { withContext(Dispatchers.IO) { importPortrait(context, uri) } }.onSuccess { encoded -> store.changeHero(id) { it.copy(profile = it.profile.copy(portrait = encoded)) } }.onFailure { store.notify(tr("Porträt nicht übernommen: ${it.localizedMessage}", "Portrait not imported: ${it.localizedMessage}")) }
        }
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && !importing) scope.launch {
            importing = true
            try {
                val hero = withContext(Dispatchers.IO) {
                    val text = context.contentResolver.openInputStream(uri)?.let { readBounded(it) }
                        ?: error(tr("Datei konnte nicht geöffnet werden.", "Could not open the file."))
                    store.importCharacter(text)
                }
                store.notify(tr("Charakter importiert.", "Character imported."))
                openHero(hero)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (failure: Exception) {
                // Parser errors can contain fragments of private input. Keep the notification bounded.
                val message = if (failure is kotlinx.serialization.SerializationException)
                    tr("Ungültige Charakterdatei.", "Invalid character file.")
                else failure.localizedMessage?.take(200) ?: tr("Ungültige Datei", "Invalid file")
                store.notify(tr("Import fehlgeschlagen: $message", "Import failed: $message"))
            } finally {
                importing = false
            }
        }
    }
    val pdfExport = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val hero = store.hero(pendingExport); pendingExport = null
        val language = pendingPdfLanguage
        if (uri != null && hero != null) scope.launch { runCatching { withContext(Dispatchers.IO) { context.contentResolver.openOutputStream(uri)?.use { writeCharacterPdf(context, hero, it, language) } ?: error(tr("Datei konnte nicht geschrieben werden.", "Could not write the file.")) } }.onSuccess { store.notify(tr("PDF gespeichert.", "PDF saved.")) }.onFailure { store.notify(tr("PDF-Export fehlgeschlagen: ${it.localizedMessage}", "PDF export failed: ${it.localizedMessage}")) } }
    }
    val jsonExport = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val hero = store.hero(pendingExport); pendingExport = null
        if (uri != null && hero != null) scope.launch { runCatching { withContext(Dispatchers.IO) { val json = store.export(hero); context.contentResolver.openOutputStream(uri)?.use { it.write(json.encodeToByteArray()) } ?: error(tr("Datei konnte nicht geschrieben werden.", "Could not write the file.")) } }.onSuccess { store.notify(tr("Charakterpaket gespeichert.", "Character package saved.")) }.onFailure { store.notify(tr("Export fehlgeschlagen: ${it.localizedMessage}", "Export failed: ${it.localizedMessage}")) } }
    }
    val title = when (screen) { "editor" -> tr("Charakter erstellen", "Create character"); "sheet" -> tr("Charakterbogen", "Character sheet"); "export" -> tr("Teilen & Export", "Share & export"); "rules" -> tr("Regelwerk", "Rulebook"); "dice" -> tr("Würfel", "Dice"); "campaign" -> tr("Kampagnen", "Campaigns"); else -> tr("Heldenakte", "Hero Dossier") }
    val showBack = screen in listOf("editor", "sheet", "export") || screen == "rules" && ruleBack != null || screen == "dice" && diceBack != null
    val keyboardVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    Scaffold(modifier = Modifier.imePadding(), topBar = {
        TopAppBar(title = { Column { Text(title); if (screen == "home") Small("HOW TO BE A HERO") } }, navigationIcon = {
            if (showBack) IconButton(onClick = { back() }) { Icon(Icons.Default.ArrowBack, tr("Zurück", "Back")) }
        }, actions = {
            when (screen) {
                "home" -> IconButton(onClick = { settings = true }) { Icon(Icons.Default.Settings, tr("Einstellungen", "Settings")) }
                "editor" -> IconButton(onClick = { openRule(when (current?.editorStep) { 3 -> "ability"; 4 -> "traits"; 5 -> "combat"; else -> "quick" }) }) { Icon(Icons.Default.Info, tr("Regelhilfe", "Rules help")) }
                "sheet" -> IconButton(onClick = { screen = "export" }) { Icon(Icons.Default.Share, "Export") }
                "dice" -> IconButton(onClick = { openRule(if (request.kind in listOf(RollKind.ATTACK, RollKind.DAMAGE, RollKind.PARADE, RollKind.INITIATIVE)) "combat" else if (request.kind == RollKind.DISADVANTAGE) "traits" else "roll") }) { Icon(Icons.Default.Info, tr("Regelhilfe", "Rules help")) }
            }
        }, colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background))
    }, bottomBar = {
        if (!keyboardVisible && screen !in listOf("editor", "export") && !(screen == "rules" && ruleBack != null)) NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
            destinations.forEach { dest -> NavigationBarItem(selected = screen == dest.id || dest.id == "home" && screen == "sheet", onClick = { navigate(dest.id) }, icon = { Icon(dest.icon, null) }, label = { Text(dest.title) }, colors = NavigationBarItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.primaryContainer)) }
        }
    }, snackbarHost = { SnackbarHost(snackbars) }) { padding ->
        Surface(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding), color = MaterialTheme.colorScheme.background) {
            when (screen) {
                "editor" -> if (current != null) EditorScreen(current, edit, { portraitTarget = current.id; portrait.launch(arrayOf("image/*")) }, {
                    if (Rules.problems(current).isEmpty()) { edit { it.copy(approved = true, editorStep = 6) }; sheetTab = 0; screen = "sheet" }
                    else store.notify(tr("Prüfe zuerst die offenen Einträge.", "Resolve the outstanding entries first."))
                }, ::openRule) else HomeScreen(store, { openHero(store.createHero()) }, ::openHero, { openHero(store.seedExample()) }, { importer.launch(arrayOf("application/json", "application/octet-stream", "text/plain")) })
                "sheet" -> if (current != null) SheetScreen(current, edit, { openEditor(it) }, sheetTab, { sheetTab = it }, ::startRoll, { screen = "export" }) else Text(tr("Kein Charakter ausgewählt.", "No character selected."), Modifier.padding(16.dp))
                "dice" -> key(request) { DiceScreen(request, store, ::startRoll, ::resetDice) }
                "rules" -> RulesScreen(ruleId)
                "campaign" -> CampaignScreen(store, current, ::openHero)
                "export" -> if (current != null) ExportScreen(current, { language ->
                    pendingExport = current.id
                    pendingPdfLanguage = language
                    pdfExport.launch("${safeFileName(current.displayName)}_HTBAH_$language.pdf")
                }, { pendingExport = current.id; jsonExport.launch("${safeFileName(current.displayName)}.heldenakte.json") }, { importer.launch(arrayOf("application/json", "application/octet-stream", "text/plain")) }) else Text(tr("Kein Charakter ausgewählt.", "No character selected."), Modifier.padding(16.dp))
                else -> HomeScreen(store, { openHero(store.createHero()) }, ::openHero, { openHero(store.seedExample()) }, { importer.launch(arrayOf("application/json", "application/octet-stream", "text/plain")) })
            }
        }
    }
    if (importing) AlertDialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        confirmButton = {},
        title = { Text(tr("Charakter wird importiert", "Importing character")) },
        text = { Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(Modifier.size(28.dp))
            Text(tr("Die Datei wird geprüft und gespeichert.", "Checking and saving the file."))
        } }
    )
    if (settings) AlertDialog(onDismissRequest = { settings = false }, title = { Text(tr("Einstellungen", "Settings")) }, text = { Column(Modifier.verticalScroll(rememberScrollState())) {
        Text(tr("Farbschema", "Colour scheme"), style = MaterialTheme.typography.titleMedium)
        listOf("system" to "System", "light" to tr("Hell", "Light"), "dark" to tr("Dunkel", "Dark")).forEach { (id, label) -> Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) { RadioButton(selected = store.data.theme == id, onClick = { store.theme(id) }); Text(label) } }
        Text(tr("Sprache", "Language"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp))
        listOf("system" to tr("System", "System"), "de" to "Deutsch", "en" to "English").forEach { (id, label) ->
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                RadioButton(selected = store.data.language == id, onClick = { store.language(id); settings = false }); Text(label)
            }
        }
        Small(tr("Heldenakte ${BuildConfig.VERSION_NAME} · Lokale Speicherung · HTBAH-Regelstand 21.12.2026", "Hero Dossier ${BuildConfig.VERSION_NAME} · Local storage · HTBAH rules dated 2026-12-21"))
        Small(tr("Regeln: How to be a Hero e. V. und Wiki-Community", "Rules: How to be a Hero e. V. and wiki community"))
        TextButton(onClick = {
            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://creativecommons.org/licenses/by-nc-sa/4.0/"))) }
        }) { Text("CC BY-NC-SA 4.0") }
    } }, confirmButton = { TextButton(onClick = { settings = false }) { Text(tr("Schließen", "Close")) } })
}
