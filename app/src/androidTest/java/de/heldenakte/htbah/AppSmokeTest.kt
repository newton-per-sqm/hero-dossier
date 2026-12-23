package de.heldenakte.htbah

import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File

class AppSmokeTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private fun useTray(notation: String, swipe: Boolean = false) {
        val tray = compose.onNodeWithContentDescription(tr("Würfelbrett", "Dice tray") + " · " + notation)
        tray.assertIsDisplayed()
        val keep = compose.onNodeWithText(tr("Übernehmen", "Keep roll"))
        keep.assertDoesNotExist()
        if (swipe) tray.performTouchInput { swipeRight() }
        else compose.onNodeWithText(tr("Werfen", "Throw")).performClick()
        compose.waitUntil(8_000) {
            compose.onAllNodesWithText(tr("Übernehmen", "Keep roll")).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText(tr("Nachwürfeln", "Reroll")).assertDoesNotExist()
        keep.performClick()
    }

    private fun waitForCharacters() {
        compose.waitUntil(10_000) {
            compose.onAllNodesWithText(tr("Neuer Charakter", "New character")).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText(tr("Deine Charaktere", "Your characters")).assertExists()
    }

    private fun openExample() {
        val first = tr("Beispielcharakter öffnen", "Open example character")
        val add = tr("Beispielcharakter hinzufügen", "Add example character")
        compose.onNode(hasText(first) or hasText(add)).performScrollTo().performClick()
        compose.onNodeWithText(tr("Charakterbogen", "Character sheet")).assertExists()
    }

    @Test fun ruleHeadersKeepBothLinesInsideTheButton() {
        waitForCharacters()
        compose.onNodeWithContentDescription(tr("Regeln", "Rules")).performClick()
        for (rule in shortRules) {
            val header = compose.onNode(hasClickAction() and hasText(rule.name))
            header.performScrollTo()
            val button = header.getUnclippedBoundsInRoot()
            for (label in listOf(rule.name, rule.summary)) {
                val bounds = compose.onNodeWithText(label, useUnmergedTree = true)
                    .assertIsDisplayed().getUnclippedBoundsInRoot()
                assertTrue("Missing horizontal inset for $label", bounds.left > button.left && bounds.right < button.right)
            }
            header.performClick()
            compose.onNodeWithText(rule.text).assertExists()
            header.performClick()
            compose.onNodeWithText(rule.text).assertDoesNotExist()
        }
    }

    @Test fun charactersRestoresSheetAndList() {
        waitForCharacters()
        val characters = compose.onNodeWithText(tr("Charaktere", "Characters"))
        val dice = compose.onNodeWithText(tr("Würfel", "Dice"))
        val back = compose.onNodeWithContentDescription(tr("Zurück", "Back"))
        val info = compose.onNodeWithContentDescription(tr("Regeln", "Rules"))
        compose.onNodeWithText(tr("Regeln", "Rules")).assertDoesNotExist()
        compose.onNodeWithContentDescription(tr("Einstellungen", "Settings")).assertIsDisplayed()
        info.performClick()
        compose.onNodeWithText(tr("Kurzregeln", "Quick rules")).assertIsDisplayed()
        back.performClick()
        openExample()

        compose.onNodeWithText(tr("Inventar", "Inventory")).performScrollTo().performClick()
        val damage = compose.onNodeWithContentDescription(tr("Schaden mit Revolver", "Damage with Revolver"))
        damage.performScrollTo()
        val position = damage.getUnclippedBoundsInRoot().top
        damage.performClick()
        compose.onNodeWithText(tr("Schadenswurf", "Damage roll")).assertExists()
        characters.performClick()
        damage.assertIsDisplayed()
        assertEquals(position, damage.getUnclippedBoundsInRoot().top)
        compose.onNodeWithText(tr("Kampagnen", "Campaigns")).performClick()
        compose.activityRule.scenario.recreate()
        compose.waitUntil(10_000) {
            compose.onAllNodesWithText(tr("Deine Kampagnen", "Your campaigns")).fetchSemanticsNodes().isNotEmpty()
        }
        characters.performClick()
        damage.assertIsDisplayed()
        assertEquals(position, damage.getUnclippedBoundsInRoot().top)

        compose.onNodeWithText(tr("Fähigkeiten", "Skills")).performScrollTo().performClick()
        compose.onNodeWithText(tr("Wissen", "Knowledge")).performScrollTo().performClick()
        dice.performClick()
        characters.performClick()
        compose.onNodeWithText(tr("Pflanzenkunde", "Botany")).assertExists()
        compose.onNodeWithText(tr("Profil", "Profile")).performScrollTo().performClick()
        info.performClick()
        back.performClick()
        characters.performClick()
        compose.onNodeWithText(tr("Identität", "Identity")).assertExists()

        back.performClick()
        dice.performClick()
        characters.performClick()
        waitForCharacters()
        openExample()
        compose.onNodeWithText(tr("Klettern", "Climbing")).assertExists()
    }

    @Test fun freeRerollsKeepTheTrayAndRecordEachThrowOnce() {
        waitForCharacters()
        val store = AppStore.shared(compose.activity.applicationContext)
        val previous = store.data.rolls.firstOrNull()?.id
        compose.onNodeWithText(tr("Würfel", "Dice")).performClick()
        compose.onNodeWithText(tr("W6", "D6")).performClick()
        compose.onNodeWithText(tr("Anzahl", "Number")).performTextReplacement("3")
        compose.onNodeWithText(tr("Modifikator", "Modifier")).performTextReplacement("4")
        compose.onNodeWithText(tr("3W6 würfeln", "Roll 3D6")).performScrollTo().performClick()
        val sound = compose.onNodeWithContentDescription(tr("Würfelton", "Dice sound"))
        fun soundState() = sound.fetchSemanticsNode().config[SemanticsProperties.ToggleableState]
        val wasOn = soundState()
        sound.performClick()
        val again = tr("Nachwürfeln", "Reroll")
        fun waitForThrow() {
            compose.waitUntil(8_000) { compose.onAllNodesWithText(again).fetchSemanticsNodes().isNotEmpty() }
        }
        compose.onNodeWithText(again).assertDoesNotExist()
        compose.onNodeWithText(tr("Werfen", "Throw")).performClick()
        waitForThrow()
        compose.onNodeWithText(again).performClick()
        waitForThrow()
        compose.activityRule.scenario.recreate()
        waitForThrow()
        compose.onNodeWithText(again).performClick()
        waitForThrow()
        compose.onNodeWithText(tr("Übernehmen", "Keep roll")).performClick()
        compose.waitForIdle()
        val records = store.data.rolls.takeWhile { it.id != previous }
        assertEquals(3, records.size)
        assertNull(records.last().rerollOf)
        assertEquals(records[2].id, records[1].rerollOf)
        assertEquals(records[1].id, records[0].rerollOf)
        for (r in records) {
            assertEquals(RollKind.FREE, r.kind)
            assertFalse(r.flash)
            assertEquals(3, r.dice.size)
            assertTrue(r.dice.all { it in 1..6 })
            assertEquals(r.dice.sum() + 4, r.value)
        }
        compose.onNodeWithText(tr("3W6 würfeln", "Roll 3D6")).performScrollTo().performClick()
        assertNotEquals(wasOn, soundState())
        sound.performClick()
        compose.onNodeWithContentDescription(tr("Abbrechen", "Cancel")).performClick()
    }

    @Test fun createPlayAndExport() {
        waitForCharacters()
        openExample()
        compose.onNodeWithText(tr("Klettern", "Climbing")).performScrollTo().performClick()
        compose.onNodeWithText(tr("Fähigkeitsprobe", "Skill check")).assertExists()
        compose.onNodeWithText(tr("W100 würfeln", "Roll D100")).performScrollTo().performClick()
        useTray(tr("1W100", "1D100"))
        compose.onNodeWithText(tr("Letzte Würfe", "Recent rolls")).assertExists()
        compose.onNodeWithContentDescription(tr("Zurück", "Back")).performClick()
        compose.onNodeWithText(tr("Inventar", "Inventory")).performScrollTo().performClick()
        compose.onNodeWithContentDescription(tr("Schaden mit Revolver", "Damage with Revolver")).performScrollTo().performClick()
        compose.onNodeWithText(tr("Schadenswurf", "Damage roll")).assertExists()
        compose.onNodeWithText(tr("7W10 würfeln", "Roll 7D10")).performScrollTo().performClick()
        useTray(tr("7W10", "7D10"), swipe = true)
        val latest = AppStore.shared(compose.activity.applicationContext).data.rolls.first()
        assertEquals(RollKind.DAMAGE, latest.kind)
        assertEquals(7, latest.dice.size)
        assertEquals(latest.dice.sum(), latest.value)
        compose.onNodeWithText(tr("Schadenswurf", "Damage roll")).assertExists()
        compose.onNodeWithContentDescription(tr("Zurück", "Back")).performClick()
        compose.onNodeWithContentDescription("Export").performClick()
        compose.onNodeWithText(tr("PDF speichern", "Save PDF")).assertExists()
        val context = compose.activity.applicationContext
        val pdf = File(context.cacheDir, "smoke-character.pdf")
        val example = AppStore(context).data.heroes.first { it.profile.name == "Mara Falk" }
        pdf.outputStream().use { writeCharacterPdf(context, example, it) }
        assertTrue(pdf.length() > 1000)
        PdfRenderer(ParcelFileDescriptor.open(pdf, ParcelFileDescriptor.MODE_READ_ONLY)).use { renderer -> assertTrue(renderer.pageCount >= 1) }
        val longPdf = File(context.cacheDir, "smoke-long-character.pdf")
        longPdf.outputStream().use { writeCharacterPdf(context, example.copy(profile = example.profile.copy(notes = "Lange Spielnotiz. ".repeat(900))), it) }
        PdfRenderer(ParcelFileDescriptor.open(longPdf, ParcelFileDescriptor.MODE_READ_ONLY)).use { renderer -> assertTrue(renderer.pageCount > 1) }
    }
}
