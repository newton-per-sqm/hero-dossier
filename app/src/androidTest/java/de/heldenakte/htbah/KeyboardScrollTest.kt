package de.heldenakte.htbah

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class KeyboardScrollTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private fun keyboardTopPx(): Int? = compose.runOnIdle {
        val decor = compose.activity.window.decorView
        val insets = ViewCompat.getRootWindowInsets(decor) ?: return@runOnIdle null
        if (!insets.isVisible(WindowInsetsCompat.Type.ime())) return@runOnIdle null
        decor.height - insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
    }

    @Test fun lowerFieldRemainsVisibleWhenKeyboardOpens() {
        compose.waitUntil(10_000) {
            compose.onAllNodesWithText(tr("Neuer Charakter", "New character")).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText(tr("Neuer Charakter", "New character")).performScrollTo().performClick()
        compose.onNodeWithText(tr("Weiter", "Next")).performClick()
        val field = compose.onNodeWithText(tr("Aussehen", "Appearance"))
        field.performScrollTo().performClick()
        compose.waitUntil(10_000) { keyboardTopPx() != null }
        val density = compose.activity.resources.displayMetrics.density
        compose.waitUntil(10_000) {
            val top = keyboardTopPx() ?: return@waitUntil false
            field.getUnclippedBoundsInRoot().bottom.value * density <= top + 1
        }
        field.performTextInput("Wetterfeste Kleidung")
        field.assertTextContains("Wetterfeste Kleidung")
        val bottom = field.getUnclippedBoundsInRoot().bottom.value * density
        val keyboardTop = checkNotNull(keyboardTopPx())
        assertTrue("Unterkante $bottom liegt hinter der Tastatur (ab $keyboardTop)", bottom <= keyboardTop + 1)
    }
}
