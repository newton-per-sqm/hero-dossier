package de.heldenakte.htbah

import org.junit.Assert.*
import org.junit.Test

class LocalizationTest {
    @Test fun languageSelectionAndLocalizedRules() {
        val previous = AppLocale.language
        try {
            assertEquals("de", AppLocale.resolve("system", "de"))
            assertEquals("en", AppLocale.resolve("system", "fr"))
            assertEquals("en", AppLocale.resolve("en", "de"))

            AppLocale.language = "de"
            val hero = exampleHero()
            assertEquals("Handeln", Group.HANDELN.title)
            assertEquals("4W10 + 3", Weapon(4, 3).formula)
            AppLocale.language = "en"
            assertEquals("Action", Group.HANDELN.title)
            assertEquals("Damage roll", RollKind.DAMAGE.title)
            assertEquals("4D10 + 3", Weapon(4, 3).formula)
            assertEquals("Quick start", shortRules.first().name)
            assertEquals("Klettern", hero.skills.first().name)
            assertEquals("Climbing", exampleHero().skills.first().name)
            val doctor = Hero(profile = Profile(profession = "Doctor"))
            assertTrue("Medicine" in Rules.suggestions(doctor, Group.WISSEN))
            assertEquals(400, Rules.spent(hero))
        } finally {
            AppLocale.language = previous
        }
    }

    @Test fun roleCatalogueWorksInBothLanguagesAndWithExistingCharacters() {
        val previous = AppLocale.language
        try {
            assertTrue(roleCatalog.values.sumOf { it.size } >= 80)
            val pilot = roleCatalog.getValue(RoleCategory.TRAVEL).first()
            assertTrue(pilot.matches("Pilot"))
            assertEquals(RoleCategory.TRAVEL, roleCategory(pilot.german))
            assertEquals(RoleCategory.TRAVEL, roleCategory(pilot.english))
            assertEquals(RoleCategory.EXPLORATION, roleCategory("Kartografin"))
            AppLocale.language = "de"
            val hero = Hero(profile = Profile(profession = pilot.german))
            assertTrue("Orientierung" in Rules.suggestions(hero, Group.WISSEN))
            AppLocale.language = "en"
            assertTrue("Navigation" in Rules.suggestions(hero, Group.WISSEN))
            assertEquals("2W10", Weapon().formula("de"))
            assertEquals("2D10", Weapon().formula("en"))
        } finally {
            AppLocale.language = previous
        }
    }
}
