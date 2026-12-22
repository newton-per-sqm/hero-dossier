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
        compose.onNodeWithText(tr("Letzte Würfe", "Recent rolls")).assertExists()
        compose.onNodeWithContentDescription(tr("Zurück", "Back")).performClick()
        compose.onNodeWithText(tr("Inventar", "Inventory")).performScrollTo().performClick()
        compose.onNodeWithContentDescription(tr("Schaden mit Revolver", "Damage with Revolver")).performScrollTo().performClick()
        compose.onNodeWithText(tr("Schadenswurf", "Damage roll")).assertExists()
        compose.onNodeWithText(tr("7W10 würfeln", "Roll 7D10")).performScrollTo().performClick()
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
