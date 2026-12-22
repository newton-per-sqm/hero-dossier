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
}
