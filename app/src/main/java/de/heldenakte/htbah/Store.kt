package de.heldenakte.htbah

import android.content.Context
import android.util.AtomicFile
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import java.io.File

val AppJson = Json { ignoreUnknownKeys = true; prettyPrint = true; encodeDefaults = true }

class AppStore(context: Context) {
    companion object {
        private var sharedStore: AppStore? = null

        @Synchronized
        fun shared(context: Context): AppStore = sharedStore ?: AppStore(context.applicationContext).also {
            sharedStore = it
        }
    }

    private val directory = context.applicationContext.filesDir
    private val file = AtomicFile(File(directory, "heldenakte.json"))
    private val writeLock = Any()
    var message by mutableStateOf<String?>(null)
        private set
    private var persistedData = load()
    var data by mutableStateOf(persistedData)
        private set

    private fun load(): AppData = try {
        AppJson.decodeFromString<AppData>(file.readFully().decodeToString()).also { require(it.schema == 1) }
    } catch (_: java.io.FileNotFoundException) {
        AppData()
    } catch (e: Exception) {
        runCatching { file.baseFile.copyTo(File(directory, "heldenakte-recovery-${System.currentTimeMillis()}.json")) }
        message = tr("Lokale Daten konnten nicht gelesen werden. Eine Wiederherstellungskopie wurde versucht.", "Local data could not be read. An attempt was made to create a recovery copy.")
        AppData()
    }

    fun notify(text: String) { message = text }
    fun dismissMessage() { message = null }

    /** Serialize every mutation, including imports that run on a worker thread. */
    private fun commit(change: (AppData) -> AppData?): Boolean = synchronized(writeLock) {
        val next = change(persistedData) ?: return@synchronized false
        try {
            val out = file.startWrite()
            try {
                out.write(AppJson.encodeToString(next).encodeToByteArray())
                file.finishWrite(out)
            } catch (e: Exception) {
                file.failWrite(out)
                throw e
            }
        } catch (e: Exception) {
            notify(tr("Speichern fehlgeschlagen: ${e.localizedMessage ?: "Unbekannter Fehler"}", "Could not save: ${e.localizedMessage ?: "Unknown error"}"))
            return@synchronized false
        }
        persistedData = next
        Snapshot.withMutableSnapshot { data = next }
        true
    }

    fun createHero(): Hero = Hero().also { hero -> commit { it.copy(heroes = it.heroes + hero) } }
    fun hero(id: String?): Hero? = data.heroes.find { it.id == id }
    internal fun applyDamage(heroId: String, prompt: CombatPrompt): Boolean = commit { current ->
        val hero = current.heroes.find { it.id == heroId } ?: return@commit null
        val after = prompt.applyTo(hero) ?: return@commit null
        current.copy(heroes = current.heroes.map {
            if (it.id == heroId) after.copy(updatedAt = System.currentTimeMillis()) else it
        })
    }

    internal fun recordCombat(records: List<RollRecord>): Boolean = commit { current ->
        current.copy(rolls = (records.reversed() + current.rolls).take(1000))
    }

    fun changeHero(id: String, edit: (Hero) -> Hero) {
        commit { current ->
            val previous = current.heroes.find { it.id == id } ?: return@commit null
            val edited = edit(previous)
            val normalized = Rules.withConsistentLife(previous, edited)
            val updated = normalized.copy(updatedAt = System.currentTimeMillis())
            current.copy(heroes = current.heroes.map { if (it.id == id) updated else it })
        }
    }
    fun deleteHero(id: String) {
        commit { current ->
            current.copy(heroes = current.heroes.filterNot { it.id == id }, rolls = current.rolls.filterNot { it.heroId == id })
        }
    }
    fun duplicateHero(hero: Hero): Hero {
        // Child IDs are scoped to a hero; weapon and disadvantage links stay intact.
        val copy = hero.copy(id = newId(), profile = hero.profile.copy(name = tr("${hero.displayName} (Kopie)", "${hero.displayName} (copy)")), campaignId = null, updatedAt = System.currentTimeMillis())
        commit { it.copy(heroes = it.heroes + copy) }
        return copy
    }
    fun theme(theme: String) { commit { it.copy(theme = theme) } }
    fun language(language: String) { commit { it.copy(language = language) } }
    fun putCampaign(campaign: Campaign) {
        commit { it.copy(campaigns = it.campaigns.filterNot { existing -> existing.id == campaign.id } + campaign) }
    }
    fun deleteCampaign(id: String) {
        commit { current ->
            current.copy(campaigns = current.campaigns.filterNot { it.id == id },
                heroes = current.heroes.map { if (it.campaignId == id) it.copy(campaignId = null) else it })
        }
    }
    fun addRoll(record: RollRecord, spendGroup: Group? = null, spendLucky: Boolean = false): Boolean =
        commit { current ->
            val hero = current.heroes.find { it.id == record.heroId }
            if (spendGroup != null && (hero == null || Rules.remainingFlash(hero, spendGroup) == 0)) return@commit null
            if (spendLucky && (hero == null || hero.luckyUsed || !Rules.has(hero, TraitEffect.LUCKY_CLUMSY))) return@commit null
            val changed = if (hero != null && spendGroup != null) Rules.useFlash(hero, spendGroup) else if (hero != null && spendLucky) hero.copy(luckyUsed = true) else hero
            current.copy(heroes = current.heroes.map { if (changed != null && it.id == changed.id) changed else it },
                rolls = (listOf(record) + current.rolls).take(1000))
        }

    fun export(hero: Hero): String = AppJson.encodeToString(CharacterPackage(character = hero.copy(campaignId = null), rolls = data.rolls.filter { it.heroId == hero.id }))

    /** Called on a worker thread by the document picker. Validate before committing any changes. */
    fun importCharacter(text: String): Hero {
        val envelope = decodeCharacterPackage(text)
        val source = envelope.character
        val portrait = source.profile.portrait?.let(::validateImportedPortrait)
        val id = newId()
        val hero = source.copy(id = id, profile = source.profile.copy(portrait = portrait), campaignId = null,
            lifePoints = source.lifePoints.coerceIn(0, Rules.maxLife(source)),
            editorStep = source.editorStep.coerceIn(0, 6), approved = source.approved && Rules.problems(source).isEmpty(),
            updatedAt = System.currentTimeMillis())
        val recordIds = envelope.rolls.associate { it.id to newId() }
        val records = envelope.rolls.map { it.copy(id = recordIds.getValue(it.id), heroId = id, rerollOf = it.rerollOf?.let(recordIds::get)) }
        check(commit { current ->
            current.copy(heroes = current.heroes + hero, rolls = (records + current.rolls).take(1000))
        }) { tr("Der Charakter konnte nicht gespeichert werden.", "The character could not be saved.") }
        return hero
    }
    fun seedExample(): Hero {
        val hero = exampleHero()
        commit { it.copy(heroes = it.heroes + hero) }
        return hero
    }
}

fun exampleHero(): Hero {
    val shoot = Skill(name = tr("Schießen", "Shooting"), group = Group.HANDELN, points = 57)
    val disadvantage = Disadvantage(name = tr("Höhenangst", "Fear of heights"), group = Group.HANDELN, value = -25, description = tr("An Abgründen muss Mara ihre Angst überwinden.", "Mara must overcome her fear near cliffs."))
    return Hero(
        profile = Profile(name = "Mara Falk", age = "32", gender = tr("Weiblich", "Female"), build = tr("Athletisch", "Athletic"), profession = tr("Kartografin", "Cartographer"),
            setting = tr("Historisch", "Historical"), idea = tr("Kartografin und Fährtenleserin", "Cartographer and tracker"), origin = tr("Aufgewachsen nahe eines großen Waldgebiets.", "Grew up near a large forest."),
            motivation = tr("Eine verschollene Expedition finden.", "Find a missing expedition."), personality = tr("Ruhig, neugierig und zuverlässig.", "Calm, curious and reliable.")),
        skills = listOf(Skill(name = tr("Klettern", "Climbing"), group = Group.HANDELN, points = 43), shoot, Skill(name = tr("Schleichen", "Stealth"), group = Group.HANDELN, points = 30),
            Skill(name = tr("Orientierung", "Navigation"), group = Group.WISSEN, points = 60), Skill(name = tr("Pflanzenkunde", "Botany"), group = Group.WISSEN, points = 55),
            Skill(name = tr("Wahrnehmung", "Perception"), group = Group.WISSEN, points = 35), Skill(name = tr("Überzeugen", "Persuasion"), group = Group.SOZIALES, points = 65),
            Skill(name = tr("Menschenkenntnis", "Insight"), group = Group.SOZIALES, points = 55)),
        disadvantages = listOf(disadvantage), advantages = listOf(Advantage(name = tr("Verlässliche Ausrüstung", "Reliable equipment"), compensates = disadvantage.id, description = tr("Zusätzliche Kletterausrüstung.", "Additional climbing equipment."))),
        traits = listOf(traitPresets[3].copy(id = newId())), lifePoints = 86, approved = true,
        inventory = listOf(Item(name = tr("Kompass", "Compass"), description = tr("Messing", "Brass")), Item(name = tr("Karte", "Map")), Item(name = tr("Messer", "Knife"), weapon = Weapon()),
            Item(name = "Revolver", weapon = Weapon(dice = 7, attackSkillId = shoot.id)))
    )
}
