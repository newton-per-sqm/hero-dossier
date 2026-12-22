package de.heldenakte.htbah

import kotlin.math.abs
import kotlin.random.Random

/** Pure, UI-independent implementation of the HTBAH core rules. */
object Rules {
    fun roundTenths(value: Int): Int = (value + 5) / 10
    fun groupPoints(hero: Hero, group: Group): Int = hero.skills.filter { it.group == group }.sumOf { it.points }
    fun spent(hero: Hero): Int = hero.skills.sumOf { it.points }
    fun budget(hero: Hero): Int = hero.baseBudget + hero.advantages.sumOf { it.extraSkillPoints }
    fun remaining(hero: Hero): Int = budget(hero) - spent(hero)
    fun aptitude(hero: Hero, group: Group): Int = roundTenths(groupPoints(hero, group))
    fun maxFlash(hero: Hero, group: Group): Int = roundTenths(aptitude(hero, group)) +
        if (has(hero, TraitEffect.BETTER_KNOWLEDGE)) 1 else 0
    fun remainingFlash(hero: Hero, group: Group): Int = (maxFlash(hero, group) - (hero.spentFlash[group] ?: 0)).coerceAtLeast(0)
    fun skillValue(hero: Hero, skill: Skill): Int = skill.points + if (skill.useBonus) aptitude(hero, skill.group) else 0
    fun maxSkill(hero: Hero): Int = if (has(hero, TraitEffect.BETTER_KNOWLEDGE)) 50 else 100
    fun maxLife(hero: Hero): Int = hero.baseLifePoints + hero.advantages.sumOf { it.extraLifePoints }
    fun has(hero: Hero, effect: TraitEffect): Boolean = effect != TraitEffect.NONE && hero.traits.any { it.effect == effect }

    fun problems(hero: Hero): List<String> = buildList {
        if (hero.profile.name.isBlank()) add(tr("Gib deinem Charakter einen Namen.", "Give your character a name."))
        if (remaining(hero) > 0) add(tr("Verteile noch ${remaining(hero)} Fähigkeitspunkte.", "Allocate ${remaining(hero)} more skill points."))
        if (remaining(hero) < 0) add(tr("Punktebudget um ${-remaining(hero)} überschritten.", "Skill point budget exceeded by ${-remaining(hero)}."))
        hero.skills.forEach { skill ->
            if (skill.name.isBlank() || skill.points < 1) add(tr("Eine Fähigkeit benötigt einen Namen und mindestens einen Punkt.", "A skill needs a name and at least one point."))
            val final = skillValue(hero, skill)
            if (final > maxSkill(hero)) add(tr("${skill.name}: $final überschreitet das Maximum ${maxSkill(hero)}.", "${skill.name}: $final exceeds the maximum of ${maxSkill(hero)}."))
        }
        if (has(hero, TraitEffect.LIMITED_KNOWLEDGE) && groupPoints(hero, Group.WISSEN) > 100) {
            add(tr("Chronische Dummheit: In Wissen dürfen höchstens 100 Punkte investiert werden.", "Chronic foolishness: no more than 100 points may be invested in Knowledge."))
        }
        if (hero.traits.size > 2) add(tr("Wähle höchstens zwei Charakteristika.", "Choose no more than two traits."))
    }.distinct()

    fun withConsistentLife(before: Hero, after: Hero): Hero {
        val adjusted = if (!before.approved && before.lifePoints == maxLife(before) && after.lifePoints == before.lifePoints && maxLife(before) != maxLife(after)) maxLife(after) else after.lifePoints.coerceIn(0, maxLife(after))
        return after.copy(lifePoints = adjusted, unconscious = after.unconscious || adjusted == 0 || adjusted < 10)
    }

    /** The last 10% of the failure interval are critical, rounded down to whole die faces.
     *  A 1 always succeeds critically, a 100 always fails critically. */
    fun outcome(roll: Int, target: Int): Outcome {
        require(roll in 1..100)
        val threshold = target.coerceIn(0, 100)
        return when {
            roll == 1 || roll <= threshold / 10 -> Outcome.CRITICAL_SUCCESS
            roll == 100 || roll > 100 - (100 - threshold) / 10 -> Outcome.CRITICAL_FAILURE
            roll <= threshold -> Outcome.SUCCESS
            else -> Outcome.FAILURE
        }
    }

    fun target(value: Int, modifier: Int): Int = (value.toLong() + modifier).coerceIn(0, 100).toInt()
    fun disadvantage(roll: Int, value: Int): Outcome {
        require(roll in 1..100 && value in -100..-1)
        return if (roll < abs(value)) Outcome.TRIGGERED else Outcome.NOT_TRIGGERED
    }
    fun roll(sides: Int, count: Int = 1, random: Random = Random.Default): List<Int> {
        require(sides in 2..100 && count in 1..100)
        return List(count) { random.nextInt(1, sides + 1) }
    }
    fun damage(dice: List<Int>, bonus: Int, critical: Boolean, rage: Boolean = false): Int {
        val base = (dice.sum().toLong() + bonus).coerceAtLeast(0)
        return (base * (if (critical) 2 else 1) * (if (rage) 2 else 1)).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    }

    fun attackSkill(hero: Hero, weapon: Weapon): Skill? = hero.skills.firstOrNull { it.id == weapon.attackSkillId }
    fun attackGroup(hero: Hero, weapon: Weapon): Group = attackSkill(hero, weapon)?.group ?: weapon.group
    fun attackValue(hero: Hero, weapon: Weapon): Int = attackSkill(hero, weapon)?.let { skillValue(hero, it) } ?: aptitude(hero, weapon.group)

    fun changeLife(hero: Hero, amount: Int, rest: Boolean = false, applyTraits: Boolean = true): Hero {
        if (amount == 0 || hero.lifePoints == 0) return hero
        var applied = amount.toLong()
        if (applyTraits && applied < 0) {
            if (has(hero, TraitEffect.LEATHER_SKIN)) applied = -((-applied + 1) / 2)
            if (hero.bloodRage && has(hero, TraitEffect.BLOOD_RAGE)) applied *= 2
        }
        if (applyTraits && applied > 0 && rest && has(hero, TraitEffect.LIGHT_SLEEP)) applied /= 2
        val next = (hero.lifePoints + applied).coerceIn(0, maxLife(hero).toLong()).toInt()
        val unconscious = hero.unconscious || next < 10 || hero.lifePoints - next > 60
        val note = if (amount < 0) tr("Schaden ${hero.lifePoints - next} LP", "Damage: ${hero.lifePoints - next} HP") else tr("Heilung ${next - hero.lifePoints} LP", "Healing: ${next - hero.lifePoints} HP")
        return hero.copy(lifePoints = next, unconscious = unconscious,
            changes = (listOf(LifeChange(hero.lifePoints, hero.unconscious, next, note)) + hero.changes).take(100))
    }
    fun undoLife(hero: Hero): Hero = hero.changes.firstOrNull()?.let { entry ->
        hero.copy(lifePoints = entry.previous.coerceIn(0, maxLife(hero)), unconscious = entry.previousUnconscious,
            changes = hero.changes.drop(1))
    } ?: hero

    fun useFlash(hero: Hero, group: Group): Hero = if (remainingFlash(hero, group) > 0) {
        hero.copy(spentFlash = hero.spentFlash + (group to ((hero.spentFlash[group] ?: 0) + 1)))
    } else hero

    fun suggestions(hero: Hero, group: Group): List<String> {
        val byRole = when (roleCategory(hero.profile.profession)) {
            RoleCategory.EXPLORATION -> listOf(
                listOf(tr("Klettern", "Climbing"), tr("Schleichen", "Stealth"), tr("Schwimmen", "Swimming"), tr("Reiten", "Riding"), tr("Bogenschießen", "Archery")),
                listOf(tr("Orientierung", "Navigation"), tr("Spurenlesen", "Tracking"), tr("Geografie", "Geography"), tr("Pflanzenkunde", "Botany"), tr("Wahrnehmung", "Perception")),
                listOf(tr("Verhandeln", "Negotiation"), tr("Menschenkenntnis", "Insight"), tr("Überzeugen", "Persuasion"), tr("Beruhigen", "Calming")))
            RoleCategory.MEDICINE -> listOf(
                listOf(tr("Erste Hilfe", "First aid"), tr("Geschicklichkeit", "Dexterity"), tr("Ausweichen", "Dodging")),
                listOf(tr("Medizin", "Medicine"), tr("Anatomie", "Anatomy"), tr("Pflanzenkunde", "Botany"), tr("Diagnostik", "Diagnosis")),
                listOf(tr("Beruhigen", "Calming"), tr("Menschenkenntnis", "Insight"), tr("Überzeugen", "Persuasion")))
            RoleCategory.INVESTIGATION -> listOf(
                listOf(tr("Schleichen", "Stealth"), tr("Schießen", "Shooting"), tr("Verfolgung", "Pursuit")),
                listOf(tr("Wahrnehmung", "Perception"), tr("Recherche", "Research"), tr("Spurenlesen", "Tracking")),
                listOf(tr("Befragen", "Interviewing"), tr("Menschenkenntnis", "Insight"), tr("Überzeugen", "Persuasion")))
            RoleCategory.TECHNOLOGY -> listOf(
                listOf(tr("Handwerk", "Crafting"), tr("Reparieren", "Repair"), tr("Geschicklichkeit", "Dexterity")),
                listOf(tr("Technik", "Engineering"), tr("Materialkunde", "Materials knowledge"), tr("Mathematik", "Mathematics")),
                listOf(tr("Verhandeln", "Negotiation"), tr("Überzeugen", "Persuasion"), tr("Kontakte", "Contacts")))
            RoleCategory.SECURITY -> listOf(
                listOf(tr("Nahkampf", "Melee combat"), tr("Schießen", "Shooting"), tr("Ausweichen", "Dodging"), tr("Athletik", "Athletics")),
                listOf(tr("Taktik", "Tactics"), tr("Waffenkunde", "Weapon knowledge"), tr("Wahrnehmung", "Perception")),
                listOf(tr("Einschüchtern", "Intimidation"), tr("Führung", "Leadership"), tr("Deeskalation", "De-escalation")))
            RoleCategory.KNOWLEDGE -> listOf(
                listOf(tr("Geschicklichkeit", "Dexterity"), tr("Experimentieren", "Experimentation"), tr("Ausweichen", "Dodging")),
                listOf(tr("Recherche", "Research"), tr("Fachwissen", "Expertise"), tr("Geschichte", "History"), tr("Sprachen", "Languages")),
                listOf(tr("Lehren", "Teaching"), tr("Argumentieren", "Reasoning"), tr("Überzeugen", "Persuasion")))
            RoleCategory.SOCIETY -> listOf(
                listOf(tr("Geschicklichkeit", "Dexterity"), tr("Reiten", "Riding"), tr("Ausweichen", "Dodging")),
                listOf(tr("Etikette", "Etiquette"), tr("Wirtschaft", "Economics"), tr("Recht", "Law"), tr("Sprachen", "Languages")),
                listOf(tr("Verhandeln", "Negotiation"), tr("Überzeugen", "Persuasion"), tr("Menschenkenntnis", "Insight"), tr("Kontakte", "Contacts")))
            RoleCategory.ARTS -> listOf(
                listOf(tr("Geschicklichkeit", "Dexterity"), tr("Tanzen", "Dancing"), tr("Kunsthandwerk", "Artistic craft")),
                listOf(tr("Kultur", "Culture"), tr("Kunstgeschichte", "Art history"), tr("Komposition", "Composition")),
                listOf(tr("Darstellen", "Performance"), tr("Unterhalten", "Entertaining"), tr("Überzeugen", "Persuasion")))
            RoleCategory.UNDERWORLD -> listOf(
                listOf(tr("Schleichen", "Stealth"), tr("Schlösser knacken", "Lockpicking"), tr("Ausweichen", "Dodging")),
                listOf(tr("Wahrnehmung", "Perception"), tr("Sicherheitssysteme", "Security systems"), tr("Unterweltkenntnis", "Underworld knowledge")),
                listOf(tr("Täuschen", "Deception"), tr("Feilschen", "Haggling"), tr("Kontakte", "Contacts")))
            RoleCategory.TRAVEL -> listOf(
                listOf(tr("Fahrzeug steuern", "Vehicle operation"), tr("Reparieren", "Repair"), tr("Reaktionsvermögen", "Reflexes")),
                listOf(tr("Orientierung", "Navigation"), tr("Wetterkunde", "Meteorology"), tr("Technik", "Engineering")),
                listOf(tr("Koordination", "Coordination"), tr("Führung", "Leadership"), tr("Verhandeln", "Negotiation")))
            RoleCategory.GENERAL -> listOf(listOf(tr("Klettern", "Climbing"), tr("Ausweichen", "Dodging"), tr("Schleichen", "Stealth"), tr("Kämpfen", "Combat")),
                listOf(tr("Wahrnehmung", "Perception"), tr("Orientierung", "Navigation"), tr("Fachwissen", "Expertise"), tr("Recherche", "Research")),
                listOf(tr("Überzeugen", "Persuasion"), tr("Menschenkenntnis", "Insight"), tr("Verhandeln", "Negotiation"), tr("Täuschen", "Deception")))
        }
        return byRole[group.ordinal].filter { name -> hero.skills.none { it.group == group && it.name.equals(name, true) } }
    }
}

val traitPresets: List<Trait> get() = listOf(
    Trait(name = tr("Furchtlos", "Fearless"), description = tr("Überwindet Einschüchterungen leichter, übersieht aber möglicherweise Warnzeichen.", "Resists intimidation more easily but may overlook warning signs.")),
    Trait(name = tr("Leichter Schlaf", "Light sleeper"), description = tr("Weniger leicht zu überraschen; bei Ruhephasen nur die Hälfte der Heilung.", "Harder to surprise; recovers only half as much health while resting."), effect = TraitEffect.LIGHT_SLEEP),
    Trait(name = tr("Sturkopf", "Stubborn"), description = tr("Schwer zu beeinflussen, hält jedoch auch an schlechten Entscheidungen fest.", "Hard to influence, even when sticking to bad decisions.")),
    Trait(name = tr("Bücherwurm", "Bookworm"), description = tr("Wissbegierig und belesen, mitunter unbeholfen im sozialen Umgang.", "Curious and well-read, sometimes awkward in social situations.")),
    Trait(name = tr("Geizhals", "Miser"), description = tr("Sparsam und finanziell gut vorbereitet, auch bei unpassenden Gelegenheiten.", "Thrifty and financially prepared, even when inappropriate.")),
    Trait(name = tr("Glücklicher Tollpatsch", "Lucky clumsy"), description = tr("Ein zusätzlicher Wiederholungswurf pro Tag nach Absprache, häufig ungeschickt.", "One additional reroll per day as agreed, often clumsy."), effect = TraitEffect.LUCKY_CLUMSY),
    Trait(name = tr("Sensibel", "Sensitive"), description = tr("Scharfe Sinne, reagiert jedoch besonders empfindlich auf Reize.", "Sharp senses, but especially sensitive to stimuli.")),
    Trait(name = tr("Lederhaut", "Tough skin"), description = tr("Halber eingehender Schaden; Initiative-Malus nach Absprache.", "Incoming damage is halved; agree on an initiative penalty."), effect = TraitEffect.LEATHER_SKIN),
    Trait(name = tr("Inselbegabung", "Savant"), description = tr("Ein Schwerpunkt ohne Probenmodifikator; bei anderen Proben −10. Konkrete Fähigkeit vereinbaren.", "One speciality without check modifiers; −10 to other checks. Agree on the specific skill."), effect = TraitEffect.ISLAND_TALENT),
    Trait(name = tr("Blutrausch", "Blood rage"), description = tr("Im Rausch Proben +20, ausgeteilter und erlittener Schaden doppelt; danach erschöpft.", "While raging: checks +20, damage dealt and received doubled; exhausted afterwards."), effect = TraitEffect.BLOOD_RAGE),
    Trait(name = tr("Promi", "Celebrity"), description = tr("Leichter Zugang und Bekanntheit; inkognito reisen ist schwieriger.", "Easier access and recognition; travelling incognito is harder.")),
    Trait(name = tr("Angsthase", "Coward"), description = tr("Wachsam gegenüber Gefahren, wird jedoch leicht durch Angst blockiert.", "Alert to danger but easily paralysed by fear.")),
    Trait(name = tr("Besserwisser", "Know-it-all"), description = tr("Maximaler Fähigkeitswert 50; je Begabung ein zusätzlicher GBP.", "Maximum skill value 50; one extra inspiration point per aptitude."), effect = TraitEffect.BETTER_KNOWLEDGE),
    Trait(name = tr("Pazifist", "Pacifist"), description = tr("Gut beim Schlichten, setzt Gewalt nur zur Selbstverteidigung ein.", "Good at resolving conflicts; uses violence only in self-defence.")),
    Trait(name = tr("Chronische Dummheit", "Chronic foolishness"), description = tr("Höchstens 100 investierte Punkte in Wissen.", "At most 100 invested points in Knowledge."), effect = TraitEffect.LIMITED_KNOWLEDGE),
    Trait(name = tr("Töricht", "Gullible"), description = tr("Wirkt sympathisch, lässt sich jedoch leicht beeinflussen.", "Appears likeable but is easily influenced."))
)
