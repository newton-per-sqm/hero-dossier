package de.heldenakte.htbah

import org.junit.Assert.*
import org.junit.Test

class InitiativeTest {
    private val request = InitiativePrompt("a".repeat(24), "0".repeat(24))

    @Test fun initiativeUsesOneDieAndOneModifier() {
        val roll = request.roll("hero", 8, 17, -2)
        assertEquals(23, roll.value)
        assertEquals("hero", roll.heroId)
        assertEquals(listOf(8), roll.dice)
        assertEquals(RollKind.INITIATIVE, roll.kind)
        assertEquals(25, request.roll(null, 8, 17, 0).value)
    }

    @Test fun rejectsInvalidInputs() {
        assertThrows(IllegalArgumentException::class.java) { InitiativePrompt("wrong", request.request) }
        for (face in listOf(0, 11)) {
            assertThrows(IllegalArgumentException::class.java) { request.roll(null, face, 0, 0) }
        }
        assertThrows(IllegalArgumentException::class.java) { request.roll(null, 1, -1, 0) }
        assertThrows(IllegalArgumentException::class.java) { request.roll(null, 1, 1, 101) }
    }
}
