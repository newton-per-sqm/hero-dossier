package de.heldenakte.htbah

import org.junit.Assert.*
import org.junit.Test

class CombatTest {
    private val encounter = "a".repeat(24)
    private val request = "1".repeat(24)
    private val skill = Skill(name = "Fencing", group = Group.HANDELN, points = 50)
    private val sword = Weapon(dice = 2, bonus = 2, attackSkillId = skill.id)
    private val hero = Hero(lifePoints = 81, skills = listOf(skill),
        inventory = listOf(Item(name = "Note"), Item(name = "Sword", weapon = sword)),
        traits = listOf(Trait(name = "Skin", description = "", effect = TraitEffect.LEATHER_SKIN)))

    @Test fun onlyFinalDamageIsAppliedAndOnlyOnce() {
        val prompt = CombatPrompt("combat", "hit", encounter, request, before = 81, after = 68, amount = 13)
        val changed = prompt.applyTo(hero)!!
        assertEquals(68, changed.lifePoints)
        assertNull(prompt.applyTo(changed))
        assertNull(prompt.applyTo(hero.copy(lifePoints = 77)))
        assertEquals(81, Rules.undoLife(changed).lifePoints)
    }

    @Test fun rejectUnexpectedFieldsAndImpossibleOffers() {
        val text = """{"type":"combat","encounter":"$encounter","request":"$request","kind":"attack","round":2,"targets":["Wolf 2"]}"""
        assertEquals(listOf("Wolf 2"), CombatPrompt.parse(text).targets)
        assertThrows(IllegalArgumentException::class.java) { CombatPrompt.parse(text.replace("Wolf 2", "")) }
        assertThrows(IllegalArgumentException::class.java) { CombatPrompt.parse(text.replace("targets", "secrets")) }
        assertThrows(IllegalArgumentException::class.java) {
            CombatPrompt("combat", "hit", encounter, request, amount = 5, before = 81, after = 71)
        }
    }

    @Test fun linkedSkillAndWeaponAreUsedForPhysicalDice() {
        val choices = hero.combatChoices(true)
        assertEquals(2, choices.size)
        val attack = choices.first()
        assertEquals("Sword", attack.label)
        assertEquals(55, attack.value)
        val normal = combatRecords(hero, attack, 38, 55, listOf(4,7), false, "Wolf 2")
        assertEquals(13, normal.last().value)
        val critical = combatRecords(hero, attack, 1, 55, listOf(4,7), true, "Wolf 2")
        assertEquals(52, critical.last().value)
        assertEquals(1, combatRecords(hero, attack, 92, 55, emptyList(), false, "Wolf 2").size)
        assertThrows(IllegalArgumentException::class.java) {
            combatRecords(hero, attack, 38, 55, listOf(10,11), false, "Wolf 2")
        }
        val parry = hero.combatChoices(false).last()
        assertEquals("Fencing", parry.label)
        assertEquals(RollKind.PARADE, combatRecords(hero, parry, 38, 55, emptyList(), false, null).single().kind)
    }
}
