package de.heldenakte.htbah

import org.junit.Assert.*
import org.junit.Test
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString

class RulesTest {
    @Test fun roundingAndIndirectBonuses() {
        val hero = exampleHero()
        assertEquals(400, Rules.spent(hero)); assertEquals(0, Rules.remaining(hero)); assertTrue(Rules.problems(hero).isEmpty())
        assertEquals(13, Rules.aptitude(hero, Group.HANDELN)); assertEquals(1, Rules.maxFlash(hero, Group.HANDELN)); assertEquals(2, Rules.maxFlash(hero, Group.WISSEN))
        assertEquals(56, Rules.skillValue(hero, hero.skills.first()))
        val changed = hero.copy(skills = hero.skills + Skill(name = "Schwimmen", group = Group.HANDELN, points = 20))
        assertEquals(15, Rules.aptitude(changed, Group.HANDELN)); assertEquals(58, Rules.skillValue(changed, changed.skills.first())); assertEquals(2, Rules.maxFlash(changed, Group.HANDELN))
        assertEquals(13, Rules.roundTenths(125)); assertEquals(12, Rules.roundTenths(124)); assertEquals(2, Rules.roundTenths(15))
        assertEquals(43, Rules.skillValue(hero, hero.skills.first().copy(useBonus = false)))
    }
    @Test fun advantagesAndDisadvantagesAreSeparateFromAptitude() {
        val hero = exampleHero(); val linked = Advantage(name = "Ausgleich", compensates = hero.disadvantages.first().id, extraSkillPoints = 30, extraLifePoints = 10)
        val changed = hero.copy(advantages = hero.advantages + linked)
        assertEquals(430, Rules.budget(changed)); assertEquals(30, Rules.remaining(changed)); assertEquals(110, Rules.maxLife(changed))
        assertEquals(Rules.aptitude(hero, Group.HANDELN), Rules.aptitude(changed, Group.HANDELN)); assertEquals(Outcome.TRIGGERED, Rules.disadvantage(19, -20)); assertEquals(Outcome.NOT_TRIGGERED, Rules.disadvantage(20, -20))
    }
    @Test fun criticalBoundaries() {
        assertEquals(Outcome.CRITICAL_SUCCESS, Rules.outcome(1, 0)); assertEquals(Outcome.CRITICAL_FAILURE, Rules.outcome(100, 100))
        assertEquals(Outcome.CRITICAL_SUCCESS, Rules.outcome(7, 70)); assertEquals(Outcome.SUCCESS, Rules.outcome(8, 70))
        assertEquals(Outcome.SUCCESS, Rules.outcome(70, 70)); assertEquals(Outcome.FAILURE, Rules.outcome(71, 70)); assertEquals(Outcome.FAILURE, Rules.outcome(97, 70)); assertEquals(Outcome.CRITICAL_FAILURE, Rules.outcome(98, 70))
        assertEquals(0, Rules.target(15, -20)); assertEquals(100, Rules.target(95, 10))
    }
    @Test fun lifeAndFlashState() {
        val hero = exampleHero().copy(lifePoints = 100)
        val damaged = Rules.changeLife(hero, -61)
        assertEquals(39, damaged.lifePoints);
        val draft = hero.copy(approved = false); assertEquals(39, Rules.withConsistentLife(draft, Rules.changeLife(draft, -61)).lifePoints); assertTrue(damaged.unconscious); assertEquals(100, Rules.undoLife(damaged).lifePoints); assertFalse(Rules.undoLife(damaged).unconscious)
        val spent = Rules.useFlash(hero, Group.HANDELN); assertEquals(0, Rules.remainingFlash(spent, Group.HANDELN)); assertEquals(2, Rules.remainingFlash(spent, Group.WISSEN)); assertEquals(spent, Rules.useFlash(spent, Group.HANDELN))
    }
    @Test fun damageAndWeaponLink() {
        assertEquals(27, Rules.damage(listOf(3,9,9,3),3,false)); assertEquals(54, Rules.damage(listOf(3,9,9,3),3,true)); assertEquals(0, Rules.damage(listOf(1),-10,false))
        val hero = exampleHero(); val weapon = hero.inventory.first { it.name == "Revolver" }.weapon!!; assertEquals(70, Rules.attackValue(hero, weapon)); assertEquals(Group.HANDELN, Rules.attackGroup(hero, weapon))
        val changed = hero.copy(skills = hero.skills.filterNot { it.id == weapon.attackSkillId }); assertEquals(Rules.aptitude(changed, Group.HANDELN), Rules.attackValue(changed, weapon))
    }
    @Test fun packageRoundTripPreservesLinks() {
        val hero = exampleHero(); val envelope = CharacterPackage(character = hero)
        val decoded = AppJson.decodeFromString<CharacterPackage>(AppJson.encodeToString(envelope)); assertEquals(envelope, decoded)
        assertEquals(hero.disadvantages.first().id, decoded.character.advantages.first().compensates)
    }
    @Test fun explicitTraitLimits() {
        val hero = exampleHero().copy(traits = listOf(Trait(name = "Besserwisser", description = "", effect = TraitEffect.BETTER_KNOWLEDGE)))
        assertEquals(50, Rules.maxSkill(hero)); assertEquals(2, Rules.maxFlash(hero, Group.HANDELN)); assertTrue(Rules.problems(hero).any { it.contains("Maximum 50") })
    }
}
