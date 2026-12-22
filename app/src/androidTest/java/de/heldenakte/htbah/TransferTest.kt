package de.heldenakte.htbah

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.Base64
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.util.zip.CRC32

class TransferTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    private fun png(width: Int = 2, height: Int = 2, color: Int = Color.TRANSPARENT): ByteArray {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        return try {
            bitmap.eraseColor(color)
            ByteArrayOutputStream().use { output ->
                assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output))
                output.toByteArray()
            }
        } finally {
            bitmap.recycle()
        }
    }

    private fun encode(bytes: ByteArray) = Base64.encodeToString(bytes, Base64.NO_WRAP)

    @Test fun officialPdfSheetsSupportBothLanguagesAndOverflow() {
        val example = exampleHero()
        val basic = example.copy(profile = Profile(name = "Mara Falk", age = "32", profession = "Cartographer", portrait = encode(png(color = Color.BLUE))), advantages = emptyList(),
            disadvantages = emptyList(), traits = emptyList())
        val detailed = example.copy(
            profile = example.profile.copy(notes = "Lange Spielnotiz. ".repeat(900)),
            skills = example.skills + List(12) { Skill(name = "Additional skill ${it + 1}", group = Group.HANDELN) }
        )
        for (language in listOf("de", "en")) {
            val sheet = File(context.cacheDir, "htbah-$language.pdf")
            sheet.outputStream().use { writeCharacterPdf(context, basic, it, language) }
            PdfRenderer(ParcelFileDescriptor.open(sheet, ParcelFileDescriptor.MODE_READ_ONLY)).use { renderer ->
                assertEquals(1, renderer.pageCount)
                renderer.openPage(0).use { page ->
                    val bitmap = Bitmap.createBitmap(page.width, page.height, Bitmap.Config.ARGB_8888)
                    try {
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        val pixel = bitmap.getPixel(493, 170)
                        assertTrue(Color.blue(pixel) > 200 && Color.red(pixel) < 30 && Color.green(pixel) < 30)
                    } finally {
                        bitmap.recycle()
                    }
                }
            }
            val longSheet = File(context.cacheDir, "htbah-overflow-$language.pdf")
            longSheet.outputStream().use { writeCharacterPdf(context, detailed, it, language) }
            PdfRenderer(ParcelFileDescriptor.open(longSheet, ParcelFileDescriptor.MODE_READ_ONLY)).use { renderer ->
                assertTrue(renderer.pageCount > 2)
            }
        }
    }

    @Test fun characterTransferRestoresLocalData() = runBlocking(Dispatchers.IO) {
        val store = AppStore.shared(context)
        val source = store.seedExample()
        assertNull(source.profile.portrait)
        val portrait = encode(png())
        store.changeHero(source.id) {
            it.copy(profile = it.profile.copy(portrait = portrait), lifePoints = 73, spentFlash = mapOf(Group.WISSEN to 1))
        }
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

    @Test fun oversizedPortraitIsRejectedBeforePersisting() = runBlocking(Dispatchers.IO) {
        // Modify only the PNG header: the file is tiny but advertises an excessive pixel size.
        val bytes = png()
        ByteBuffer.wrap(bytes).putInt(16, 20_000).putInt(20, 20_000)
        val crc = CRC32().apply { update(bytes, 12, 17) }
        ByteBuffer.wrap(bytes).putInt(29, crc.value.toInt())
        val portrait = encode(bytes)
        assertNull(decodePortrait(portrait, 256))
        assertThrows(IllegalArgumentException::class.java) { validateImportedPortrait(portrait) }

        val store = AppStore.shared(context)
        val before = store.data.heroes.size
        val source = exampleHero().copy(profile = Profile(name = "Invalid image", portrait = portrait))
        val json = AppJson.encodeToString(CharacterPackage(character = source))
        assertThrows(IllegalArgumentException::class.java) { store.importCharacter(json) }
        assertEquals(before, store.data.heroes.size)
    }

    @Test fun validLargerPortraitIsDownsampled() {
        val encoded = encode(png(2000, 3))
        val normalized = validateImportedPortrait(encoded)
        assertNotEquals(encoded, normalized)
        val bitmap = checkNotNull(decodePortrait(normalized, 256))
        try {
            assertTrue(bitmap.width <= 256 && bitmap.height <= 256)
        } finally {
            bitmap.recycle()
        }
    }

    @Test fun concurrentImportsAndEditsAreNotLost() = runBlocking(Dispatchers.IO) {
        val store = AppStore.shared(context)
        val source = store.createHero()
        val json = AppJson.encodeToString(CharacterPackage(character = exampleHero()))
        val imported = async { store.importCharacter(json) }
        val edit = async { store.changeHero(source.id) { it.copy(profile = it.profile.copy(name = "Concurrent edit")) } }
        edit.await()
        val importedHero = imported.await()
        val reloaded = AppStore(context)
        assertEquals("Concurrent edit", reloaded.hero(source.id)?.profile?.name)
        assertEquals(importedHero, reloaded.hero(importedHero.id))
    }
}
