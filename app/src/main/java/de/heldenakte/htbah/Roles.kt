package de.heldenakte.htbah

enum class RoleCategory(private val german: String, private val english: String) {
    EXPLORATION("Natur & Erkundung", "Nature & exploration"),
    MEDICINE("Medizin & Fürsorge", "Medicine & care"),
    INVESTIGATION("Ermittlung & Geheimdienst", "Investigation & intelligence"),
    TECHNOLOGY("Handwerk & Technik", "Crafts & technology"),
    SECURITY("Kampf & Sicherheit", "Combat & security"),
    KNOWLEDGE("Forschung & Wissen", "Research & knowledge"),
    SOCIETY("Handel & Gesellschaft", "Trade & society"),
    ARTS("Kunst & Unterhaltung", "Arts & entertainment"),
    UNDERWORLD("Unterwelt & Überleben", "Underworld & survival"),
    TRAVEL("Reisen & Transport", "Travel & transport"),
    GENERAL("Weitere Rollen", "Other roles");

    val title: String get() = tr(german, english)
}

data class RolePreset(val german: String, val english: String) {
    val title: String get() = tr(german, english)
    fun matches(query: String): Boolean = german.contains(query, true) || english.contains(query, true)
}

val roleCatalog: Map<RoleCategory, List<RolePreset>> = mapOf(
    RoleCategory.EXPLORATION to listOf(
        RolePreset("Kartograf/in", "Cartographer"), RolePreset("Entdecker/in", "Explorer"),
        RolePreset("Jäger/in", "Hunter"), RolePreset("Förster/in", "Forester"),
        RolePreset("Fährtenleser/in", "Tracker"), RolePreset("Bergführer/in", "Mountain guide"),
        RolePreset("Waldläufer/in", "Ranger"), RolePreset("Archäologe/Archäologin", "Archaeologist")
    ),
    RoleCategory.MEDICINE to listOf(
        RolePreset("Heiler/in", "Healer"), RolePreset("Arzt/Ärztin", "Doctor"),
        RolePreset("Sanitäter/in", "Paramedic"), RolePreset("Apotheker/in", "Pharmacist"),
        RolePreset("Pflegekraft", "Nurse"), RolePreset("Kräuterkundige/r", "Herbalist"),
        RolePreset("Psychologe/Psychologin", "Psychologist"), RolePreset("Tierarzt/Tierärztin", "Veterinarian")
    ),
    RoleCategory.INVESTIGATION to listOf(
        RolePreset("Ermittler/in", "Investigator"), RolePreset("Detektiv/in", "Detective"),
        RolePreset("Polizist/in", "Police officer"), RolePreset("Geheimagent/in", "Secret agent"),
        RolePreset("Journalist/in", "Journalist"), RolePreset("Forensiker/in", "Forensic analyst"),
        RolePreset("Privatermittler/in", "Private investigator"), RolePreset("Spion/in", "Spy")
    ),
    RoleCategory.TECHNOLOGY to listOf(
        RolePreset("Handwerker/in", "Craftsperson"), RolePreset("Mechaniker/in", "Mechanic"),
        RolePreset("Schmied/in", "Blacksmith"), RolePreset("Ingenieur/in", "Engineer"),
        RolePreset("Elektriker/in", "Electrician"), RolePreset("Programmierer/in", "Programmer"),
        RolePreset("Robotertechniker/in", "Robotics technician"), RolePreset("Schreiner/in", "Carpenter"),
        RolePreset("Alchemist/in", "Alchemist"), RolePreset("Erfinder/in", "Inventor")
    ),
    RoleCategory.SECURITY to listOf(
        RolePreset("Soldat/in", "Soldier"), RolePreset("Ritter/in", "Knight"),
        RolePreset("Söldner/in", "Mercenary"), RolePreset("Leibwächter/in", "Bodyguard"),
        RolePreset("Wachperson", "Guard"), RolePreset("Feuerwehrkraft", "Firefighter"),
        RolePreset("Kopfgeldjäger/in", "Bounty hunter"), RolePreset("Duellant/in", "Duelist")
    ),
    RoleCategory.KNOWLEDGE to listOf(
        RolePreset("Wissenschaftler/in", "Scientist"), RolePreset("Gelehrte/r", "Scholar"),
        RolePreset("Historiker/in", "Historian"), RolePreset("Bibliothekar/in", "Librarian"),
        RolePreset("Lehrer/in", "Teacher"), RolePreset("Astronom/in", "Astronomer"),
        RolePreset("Magier/in", "Mage"), RolePreset("Okkultist/in", "Occultist"),
        RolePreset("Student/in", "Student")
    ),
    RoleCategory.SOCIETY to listOf(
        RolePreset("Händler/in", "Merchant"), RolePreset("Diplomat/in", "Diplomat"),
        RolePreset("Adlige/r", "Noble"), RolePreset("Politiker/in", "Politician"),
        RolePreset("Anwalt/Anwältin", "Lawyer"), RolePreset("Wirt/in", "Innkeeper"),
        RolePreset("Unternehmer/in", "Entrepreneur"), RolePreset("Priester/in", "Priest"),
        RolePreset("Übersetzer/in", "Translator")
    ),
    RoleCategory.ARTS to listOf(
        RolePreset("Barde/Bardin", "Bard"), RolePreset("Musiker/in", "Musician"),
        RolePreset("Schauspieler/in", "Actor"), RolePreset("Maler/in", "Painter"),
        RolePreset("Schriftsteller/in", "Writer"), RolePreset("Akrobat/in", "Acrobat"),
        RolePreset("Fotograf/in", "Photographer"), RolePreset("Koch/Köchin", "Cook")
    ),
    RoleCategory.UNDERWORLD to listOf(
        RolePreset("Dieb/in", "Thief"), RolePreset("Schmuggler/in", "Smuggler"),
        RolePreset("Trickbetrüger/in", "Con artist"), RolePreset("Hacker/in", "Hacker"),
        RolePreset("Pirat/in", "Pirate"), RolePreset("Rebell/in", "Rebel"),
        RolePreset("Plünderer/in", "Scavenger"), RolePreset("Überlebenskünstler/in", "Survivalist")
    ),
    RoleCategory.TRAVEL to listOf(
        RolePreset("Pilot/in", "Pilot"), RolePreset("Seefahrer/in", "Sailor"),
        RolePreset("Kapitän/in", "Captain"), RolePreset("Kurier/in", "Courier"),
        RolePreset("Fahrer/in", "Driver"), RolePreset("Astronaut/in", "Astronaut"),
        RolePreset("Raumschiffnavigator/in", "Starship navigator"), RolePreset("Lokführer/in", "Train driver")
    ),
    RoleCategory.GENERAL to listOf(
        RolePreset("Abenteurer/in", "Adventurer"), RolePreset("Bauer/Bäuerin", "Farmer"),
        RolePreset("Arbeiter/in", "Worker"), RolePreset("Bedienstete/r", "Servant"),
        RolePreset("Wanderer/Wanderin", "Wanderer"), RolePreset("Flüchtling", "Refugee"),
        RolePreset("Rentner/in", "Retiree"), RolePreset("Arbeitslose/r", "Unemployed")
    )
)

internal fun roleCategory(profession: String): RoleCategory {
    val name = profession.trim()
    roleCatalog.entries.firstOrNull { (_, presets) ->
        presets.any { it.german.equals(name, true) || it.english.equals(name, true) }
    }?.let { return it.key }

    // Recognise free-text roles and characters created before the catalogue existed.
    val role = name.lowercase()
    return when {
        listOf("kartogra", "entdeck", "jäger", "förster", "expedition", "cartogra", "explor", "hunter", "forester").any { it in role } -> RoleCategory.EXPLORATION
        listOf("heil", "arzt", "ärzt", "medizin", "healer", "doctor", "medic").any { it in role } -> RoleCategory.MEDICINE
        listOf("ermitt", "detektiv", "poliz", "investigat", "detective", "police").any { it in role } -> RoleCategory.INVESTIGATION
        listOf("handwerk", "mechan", "techn", "craft", "engineer").any { it in role } -> RoleCategory.TECHNOLOGY
        else -> RoleCategory.GENERAL
    }
}
