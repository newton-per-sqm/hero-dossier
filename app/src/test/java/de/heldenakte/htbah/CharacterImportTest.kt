package de.heldenakte.htbah

import kotlinx.serialization.encodeToString
import org.junit.Assert.*
import org.junit.Test

class CharacterImportTest {
    private fun encode(hero: Hero = exampleHero(), rolls: List<RollRecord> = emptyList()): String =
        AppJson.encodeToString(CharacterPackage(character = hero, rolls = rolls))

    @Test fun previousVersionPackagePreservesDataAndEscapedText() {
        val hero = exampleHero().let {
            it.copy(profile = it.profile.copy(notes = "Eine Notiz mit \"Zitat\", \\ und {Klammern}"))
        }
        val record = RollRecord(name = "Test", kind = RollKind.SKILL, target = 50, group = Group.HANDELN,
            dice = listOf(42), value = 42, outcome = Outcome.SUCCESS)
        val decoded = decodeCharacterPackage(encode(hero, listOf(record)))
        assertEquals(hero, decoded.character)
        assertEquals(listOf(record), decoded.rolls)
    }

    @Test fun rejectsExcessiveDepthBeforeDeserialization() {
        val nested = "[".repeat(40) + "0" + "]".repeat(40)
        val json = """{"schema":1,"character":{},"unknown":$nested}"""
        assertThrows(IllegalArgumentException::class.java) { decodeCharacterPackage(json) }
    }

    @Test fun rejectsExcessiveJsonStructure() {
        val values = "0,".repeat(350_001) + "0"
        val json = """{"character":{},"unknown":[$values]}"""
        assertThrows(IllegalArgumentException::class.java) { decodeCharacterPackage(json) }
    }

    @Test fun rejectsOversizedCollectionsAndDuplicateIdentifiers() {
        val hero = exampleHero()
        val tooMany = hero.copy(inventory = List(1001) { Item(name = "Item $it") })
        val duplicate = hero.copy(skills = hero.skills + hero.skills.first())
        assertThrows(IllegalArgumentException::class.java) { decodeCharacterPackage(encode(tooMany)) }
        assertThrows(IllegalArgumentException::class.java) { decodeCharacterPackage(encode(duplicate)) }
    }

    @Test fun rejectsOversizedTextAndInvalidRollHistory() {
        val hero = exampleHero()
        val longNotes = hero.copy(profile = hero.profile.copy(notes = "a".repeat(100_001)))
        val badRoll = RollRecord(name = "Bad", kind = RollKind.FREE, dice = List(101) { 1 }, value = 101, outcome = Outcome.RESULT)
        val validRoll = badRoll.copy(dice = listOf(100), value = 100)
        assertThrows(IllegalArgumentException::class.java) { decodeCharacterPackage(encode(longNotes)) }
        assertThrows(IllegalArgumentException::class.java) { decodeCharacterPackage(encode(rolls = listOf(badRoll))) }
        assertThrows(IllegalArgumentException::class.java) { decodeCharacterPackage(encode(rolls = listOf(validRoll, validRoll))) }
    }

    @Test fun boundedReadRejectsOversizeAndAcceptsBoundary() {
        assertEquals("abcd", readBounded("abcd".byteInputStream(), 4))
        assertThrows(IllegalArgumentException::class.java) { readBounded("abcde".byteInputStream(), 4) }
    }
}
