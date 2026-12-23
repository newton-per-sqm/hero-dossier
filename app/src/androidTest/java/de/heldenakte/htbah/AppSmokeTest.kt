package de.heldenakte.htbah

import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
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
        keep.performClick()
    }

    @Test fun createPlayAndExport() {
        compose.waitUntil(10_000) {
            compose.onAllNodesWithText(tr("Neuer Charakter", "New character")).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText(tr("Deine Charaktere", "Your characters")).assertExists()
        compose.onNodeWithText(if (compose.onAllNodesWithText(tr("Beispielcharakter öffnen", "Open example character")).fetchSemanticsNodes().isNotEmpty()) tr("Beispielcharakter öffnen", "Open example character") else tr("Beispielcharakter hinzufügen", "Add example character")).performScrollTo().performClick()
        compose.onNodeWithText(tr("Charakterbogen", "Character sheet")).assertExists()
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
