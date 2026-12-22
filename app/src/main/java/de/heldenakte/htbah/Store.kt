package de.heldenakte.htbah

import android.content.Context
import android.util.AtomicFile
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import java.io.File

val AppJson = Json { ignoreUnknownKeys = true; prettyPrint = true; encodeDefaults = true }

class AppStore(private val context: Context) {
    private val file = AtomicFile(File(context.filesDir, "heldenakte.json"))
    var message by mutableStateOf<String?>(null)
        private set
    var data by mutableStateOf(load())
        private set

    private fun load(): AppData = try {
        AppJson.decodeFromString<AppData>(file.readFully().decodeToString()).also { require(it.schema == 1) }
    } catch (_: java.io.FileNotFoundException) {
        AppData()
    } catch (e: Exception) {
        runCatching { file.baseFile.copyTo(File(context.filesDir, "heldenakte-recovery-${System.currentTimeMillis()}.json")) }
        message = tr("Lokale Daten konnten nicht gelesen werden. Eine Wiederherstellungskopie wurde versucht.", "Local data could not be read. An attempt was made to create a recovery copy.")
        AppData()
    }

    fun notify(text: String) { message = text }
    fun dismissMessage() { message = null }
    private fun commit(next: AppData) {
        try {
            val out = file.startWrite()
            try {
                out.write(AppJson.encodeToString(next).encodeToByteArray())
                file.finishWrite(out)
            } catch (e: Exception) {
                file.failWrite(out)
                throw e
            }
            data = next
        } catch (e: Exception) {
            notify(tr("Speichern fehlgeschlagen: ${e.localizedMessage ?: "Unbekannter Fehler"}", "Could not save: ${e.localizedMessage ?: "Unknown error"}"))
        }
    }

    fun createHero(): Hero = Hero().also { commit(data.copy(heroes = data.heroes + it)) }
    fun hero(id: String?): Hero? = data.heroes.find { it.id == id }
    fun changeHero(id: String, edit: (Hero) -> Hero) {
        val previous = hero(id) ?: return
        val edited = edit(previous)
        val normalized = Rules.withConsistentLife(previous, edited)
        val updated = normalized.copy(updatedAt = System.currentTimeMillis())
        commit(data.copy(heroes = data.heroes.map { if (it.id == id) updated else it }))
    }
    fun deleteHero(id: String) = commit(data.copy(heroes = data.heroes.filterNot { it.id == id }, rolls = data.rolls.filterNot { it.heroId == id }))
    fun duplicateHero(hero: Hero): Hero {
        // Child IDs are scoped to a hero; weapon and disadvantage links stay intact.
        val copy = hero.copy(id = newId(), profile = hero.profile.copy(name = tr("${hero.displayName} (Kopie)", "${hero.displayName} (copy)")), campaignId = null, updatedAt = System.currentTimeMillis())
        commit(data.copy(heroes = data.heroes + copy))
        return copy
    }
    fun theme(theme: String) = commit(data.copy(theme = theme))
    fun language(language: String) = commit(data.copy(language = language))
    fun putCampaign(campaign: Campaign) = commit(data.copy(campaigns = data.campaigns.filterNot { it.id == campaign.id } + campaign))
    fun deleteCampaign(id: String) = commit(data.copy(campaigns = data.campaigns.filterNot { it.id == id }, heroes = data.heroes.map { if (it.campaignId == id) it.copy(campaignId = null) else it }))
    fun addRoll(record: RollRecord, spendGroup: Group? = null, spendLucky: Boolean = false): Boolean {
        val hero = hero(record.heroId)
        if (spendGroup != null && (hero == null || Rules.remainingFlash(hero, spendGroup) == 0)) return false
        if (spendLucky && (hero == null || hero.luckyUsed || !Rules.has(hero, TraitEffect.LUCKY_CLUMSY))) return false
        val changed = if (hero != null && spendGroup != null) Rules.useFlash(hero, spendGroup) else if (hero != null && spendLucky) hero.copy(luckyUsed = true) else hero
        val next = data.copy(heroes = data.heroes.map { if (changed != null && it.id == changed.id) changed else it }, rolls = (listOf(record) + data.rolls).take(1000))
        commit(next)
        return data.rolls.firstOrNull()?.id == record.id
    }
    fun export(hero: Hero): String = AppJson.encodeToString(CharacterPackage(character = hero.copy(campaignId = null), rolls = data.rolls.filter { it.heroId == hero.id }))
    fun importCharacter(text: String): Hero {
        val envelope = AppJson.decodeFromString<CharacterPackage>(text)
        require(envelope.schema == 1) { tr("Dieses Dateiformat wird nicht unterstützt.", "This file format is not supported.") }
        val source = envelope.character
        require(source.skills.size <= 1000 && source.inventory.size <= 1000 && source.advantages.size <= 200 && source.disadvantages.size <= 200) { tr("Die Datei enthält zu viele Einträge.", "The file contains too many entries.") }
        require(source.baseBudget in 1..100000 && source.baseLifePoints in 1..100000 && source.traits.size <= 2)
        require(source.skills.all { it.points in 1..100 && it.name.isNotBlank() } && source.skills.map { it.id }.distinct().size == source.skills.size)
        require(source.advantages.all { it.extraSkillPoints in 0..10000 && it.extraLifePoints in 0..10000 })
        require(source.disadvantages.all { it.value == null || it.value in -100..-1 })
        require(source.inventory.all { it.quantity in 1..99999 && (it.weapon == null || (it.weapon.dice in 1..100 && it.weapon.bonus in -10000..10000)) })
        require(source.profile.portrait == null || source.profile.portrait.length <= 6_000_000)
        val id = newId()
        val hero = source.copy(id = id, campaignId = null, lifePoints = source.lifePoints.coerceIn(0, Rules.maxLife(source)),
            spentFlash = source.spentFlash.mapValues { it.value.coerceAtLeast(0) }, editorStep = source.editorStep.coerceIn(0,6),
            approved = source.approved && Rules.problems(source).isEmpty(), updatedAt = System.currentTimeMillis())
        val sourceRecords = envelope.rolls.take(1000)
        val recordIds = sourceRecords.associate { it.id to newId() }
        val records = sourceRecords.map { it.copy(id = recordIds.getValue(it.id), heroId = id, rerollOf = it.rerollOf?.let(recordIds::get)) }
        commit(data.copy(heroes = data.heroes + hero, rolls = (records + data.rolls).take(1000)))
        return hero
    }
    fun seedExample(): Hero {
        val hero = exampleHero().let { example ->
            val portrait = runCatching { android.util.Base64.encodeToString(context.assets.open("mara.jpg").use { it.readBytes() }, android.util.Base64.NO_WRAP) }.getOrNull()
            example.copy(profile = example.profile.copy(portrait = portrait))
        }
        commit(data.copy(heroes = data.heroes + hero))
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
