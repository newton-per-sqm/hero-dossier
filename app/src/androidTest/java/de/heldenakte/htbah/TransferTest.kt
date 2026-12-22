package de.heldenakte.htbah

import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test

class TransferTest {
    @Test fun characterTransferRestoresLocalData() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val store = AppStore(context)
            val source = store.seedExample()
            store.changeHero(source.id) { it.copy(lifePoints = 73, spentFlash = mapOf(Group.WISSEN to 1)) }
            val saved = store.hero(source.id)!!
            val imported = store.importCharacter(store.export(saved))
            assertNotEquals(saved.id, imported.id)
            assertEquals(saved.profile, imported.profile)
            assertNotNull(imported.profile.portrait)
            assertEquals(saved.skills, imported.skills)
            assertEquals(saved.inventory, imported.inventory)
            assertEquals(saved.advantages, imported.advantages)
            assertEquals(saved.lifePoints, imported.lifePoints)
            assertEquals(saved.spentFlash, imported.spentFlash)
            val restored = AppStore(context).hero(imported.id)
            assertEquals(imported, restored)
        }
    }
}
