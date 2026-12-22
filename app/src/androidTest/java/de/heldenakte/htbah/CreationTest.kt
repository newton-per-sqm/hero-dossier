package de.heldenakte.htbah

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class CreationTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private fun tap(text: String) = compose.onNodeWithText(text).performScrollTo().performClick()
    private fun dialogField(label: String, value: String) {
        compose.onNodeWithText(label).performTextReplacement(value)
    }

    @Test fun customCharacterAndAgreementsAreSaved() {
        val characterName = "Ada Test ${System.currentTimeMillis()}"
        compose.waitUntil(10_000) {
            compose.onAllNodesWithText(tr("Neuer Charakter", "New character")).fetchSemanticsNodes().isNotEmpty()
        }
        tap(tr("Neuer Charakter", "New character"))
        compose.onNodeWithText(tr("Deine Idee", "Your idea")).assertExists()
        tap(tr("Berufe und Rollen durchsuchen", "Browse occupations and roles"))
        dialogField(tr("Beruf suchen", "Search occupations"), "Astro")
        tap(tr("Astronaut/in", "Astronaut"))
        compose.onNodeWithText(tr("Astronaut/in", "Astronaut")).assertExists()
        compose.onNodeWithText(tr("Weiter", "Next")).performClick()
        dialogField("Name", characterName)
        compose.onNodeWithText(tr("Weiter", "Next")).performClick()
        compose.onNodeWithText(tr("Weiter", "Next")).performClick()
        tap(tr("Fähigkeit hinzufügen", "Add skill"))
        dialogField("Name", tr("Klettern", "Climbing"))
        dialogField(tr("Investierte Punkte", "Invested points"), "40")
        compose.onNodeWithText(tr("Speichern", "Save")).performClick()
        compose.onNodeWithText("44").assertExists()
        compose.onNodeWithText(tr("Weiter", "Next")).performClick()
        tap(tr("+ Eigener Nachteil", "+ Custom disadvantage"))
        dialogField("Name", "Schreckhaft")
        compose.onNodeWithText(tr("Speichern", "Save")).performClick()
        tap(tr("Vorteil zuordnen", "Link advantage"))
        dialogField("Name", "Zusatztraining")
        dialogField(tr("Zusätzliche Fähigkeitspunkte", "Additional skill points"), "30")
        dialogField(tr("Zusätzliche Lebenspunkte", "Additional hit points"), "10")
        compose.onNodeWithText(tr("Speichern", "Save")).performClick()
        compose.onNodeWithText(tr("Budget 430 FP · Maximum 110 LP", "Budget 430 SP · Maximum 110 HP")).assertExists()
        compose.onNodeWithText(tr("Weiter", "Next")).performClick()
        tap(tr("+ Waffe", "+ Weapon"))
        dialogField("Name", "Testwaffe")
        dialogField(tr("Anzahl W10", "Number of D10"), "4")
        dialogField(tr("Bonus / Malus", "Bonus / penalty"), "3")
        compose.onNodeWithText(tr("Speichern", "Save")).performClick()
        compose.onNodeWithText(tr("4W10 + 3", "4D10 + 3")).assertExists()
        val loaded = AppStore(compose.activity.applicationContext).data.heroes.first { it.profile.name == characterName }
        assertEquals(tr("Astronaut/in", "Astronaut"), loaded.profile.profession)
        assertEquals(40, Rules.spent(loaded)); assertEquals(430, Rules.budget(loaded)); assertEquals(110, Rules.maxLife(loaded))
        assertEquals(loaded.disadvantages.single().id, loaded.advantages.single().compensates)
        assertEquals(tr("4W10 + 3", "4D10 + 3"), loaded.inventory.single().weapon?.formula)
    }
}
