package de.heldenakte.htbah

import kotlinx.serialization.Serializable
import java.util.UUID

const val RULE_VERSION = "HTBAH-2026-12-21"
fun newId(): String = UUID.randomUUID().toString()

@Serializable
enum class Group(private val deTitle: String, private val enTitle: String, private val deHint: String, private val enHint: String) {
    HANDELN("Handeln", "Action", "Körperliche und praktische Fähigkeiten", "Physical and practical skills"),
    WISSEN("Wissen", "Knowledge", "Kenntnisse und analytische Fähigkeiten", "Knowledge and analytical skills"),
    SOZIALES("Soziales", "Social", "Kommunikation und zwischenmenschliche Fähigkeiten", "Communication and interpersonal skills");
    val title: String get() = tr(deTitle, enTitle)
    val hint: String get() = tr(deHint, enHint)
}

@Serializable
data class Profile(
    val name: String = "",
    val age: String = "",
    val gender: String = "",
    val build: String = "",
    val religion: String = "",
    val familyStatus: String = "",
    val profession: String = "",
    val setting: String = "",
    val idea: String = "",
    val appearance: String = "",
    val origin: String = "",
    val motivation: String = "",
    val personality: String = "",
    val relationships: String = "",
    val secrets: String = "",
    val notes: String = "",
    val portrait: String? = null
)

@Serializable
data class Skill(
    val id: String = newId(),
    val name: String,
    val group: Group,
    val points: Int = 1,
    val useBonus: Boolean = true
)

@Serializable
data class Disadvantage(
    val id: String = newId(),
    val name: String,
    val group: Group,
    val value: Int? = -20,
    val description: String = ""
)

@Serializable
data class Advantage(
    val id: String = newId(),
    val name: String,
    val group: Group? = null,
    val description: String = "",
    val compensates: String? = null,
    val extraSkillPoints: Int = 0,
    val extraLifePoints: Int = 0
)

@Serializable
enum class TraitEffect { NONE, BETTER_KNOWLEDGE, LIMITED_KNOWLEDGE, LEATHER_SKIN, LIGHT_SLEEP, BLOOD_RAGE, ISLAND_TALENT, LUCKY_CLUMSY }

@Serializable
data class Trait(
    val id: String = newId(),
    val name: String,
    val description: String,
    val effect: TraitEffect = TraitEffect.NONE
)

@Serializable
data class Weapon(
    val dice: Int = 2,
    val bonus: Int = 0,
    val group: Group = Group.HANDELN,
    val attackSkillId: String? = null
) {
    val formula: String get() = formula(AppLocale.language)

    fun formula(language: String): String = (if (language == "de") "${dice}W10" else "${dice}D10") + when {
        bonus > 0 -> " + $bonus"
        bonus < 0 -> " − ${-bonus.toLong()}"
        else -> ""
    }
}

@Serializable
data class Item(
    val id: String = newId(),
    val name: String,
    val quantity: Int = 1,
    val description: String = "",
    val weapon: Weapon? = null
)

@Serializable
data class Hero(
    val id: String = newId(),
    val profile: Profile = Profile(),
    val skills: List<Skill> = emptyList(),
    val disadvantages: List<Disadvantage> = emptyList(),
    val advantages: List<Advantage> = emptyList(),
    val traits: List<Trait> = emptyList(),
    val inventory: List<Item> = emptyList(),
    val money: String = "",
    val baseBudget: Int = 400,
    val baseLifePoints: Int = 100,
    val lifePoints: Int = 100,
    val spentFlash: Map<Group, Int> = emptyMap(),
    val unconscious: Boolean = false,
    val bloodRage: Boolean = false,
    val luckyUsed: Boolean = false,
    val approved: Boolean = false,
    val editorStep: Int = 0,
    val campaignId: String? = null,
    val changes: List<LifeChange> = emptyList(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val displayName: String get() = profile.name.ifBlank { tr("Unbenannter Charakter", "Unnamed character") }
}

@Serializable
data class LifeChange(
    val previous: Int,
    val previousUnconscious: Boolean,
    val value: Int,
    val note: String,
    val time: Long = System.currentTimeMillis()
)

@Serializable
data class Campaign(
    val id: String = newId(),
    val name: String,
    val setting: String = "",
    val description: String = "",
    val sessions: List<SessionNote> = emptyList()
)

@Serializable
data class SessionNote(val id: String = newId(), val name: String, val text: String, val time: Long = System.currentTimeMillis())

@Serializable
enum class RollKind(private val de: String, private val en: String) {
    FREE("Freier Wurf", "Free roll"), SKILL("Fähigkeitsprobe", "Skill check"), GROUP("Begabungsprobe", "Aptitude check"),
    ATTACK("Angriffswurf", "Attack roll"), PARADE("Parade", "Parry"), DAMAGE("Schadenswurf", "Damage roll"),
    INITIATIVE("Initiative", "Initiative"), DISADVANTAGE("Nachteilprobe", "Disadvantage check");
    val title: String get() = tr(de, en)
}

@Serializable
enum class Outcome(private val de: String, private val en: String) {
    CRITICAL_SUCCESS("Kritischer Erfolg", "Critical success"), SUCCESS("Erfolg", "Success"),
    FAILURE("Misserfolg", "Failure"), CRITICAL_FAILURE("Kritischer Fehlschlag", "Critical failure"),
    TRIGGERED("Nachteil tritt ein", "Disadvantage triggered"), NOT_TRIGGERED("Nachteil bleibt aus", "Disadvantage not triggered"),
    RESULT("Ergebnis", "Result");
    val title: String get() = tr(de, en)
}

@Serializable
data class RollRecord(
    val id: String = newId(),
    val heroId: String? = null,
    val name: String,
    val kind: RollKind,
    val group: Group? = null,
    val target: Int? = null,
    val modifier: Int = 0,
    val dice: List<Int>,
    val value: Int,
    val outcome: Outcome,
    val criticalDamage: Boolean = false,
    val flash: Boolean = false,
    val rerollOf: String? = null,
    val note: String = "",
    val time: Long = System.currentTimeMillis()
)

@Serializable
data class AppData(
    val schema: Int = 1,
    val heroes: List<Hero> = emptyList(),
    val campaigns: List<Campaign> = emptyList(),
    val rolls: List<RollRecord> = emptyList(),
    val theme: String = "system",
    val language: String = "system"
)

@Serializable
data class CharacterPackage(val schema: Int = 1, val ruleVersion: String = RULE_VERSION, val character: Hero, val rolls: List<RollRecord> = emptyList())
