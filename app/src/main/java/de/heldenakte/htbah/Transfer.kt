package de.heldenakte.htbah

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.content.Context
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import kotlin.math.max

const val MAX_CHARACTER_BYTES = 15_000_000
const val MAX_ENCODED_PORTRAIT = 6_000_000
private const val MAX_IMAGE_FILE_BYTES = 24_000_000
private const val MAX_SOURCE_DIMENSION = 16_384
private const val MAX_SOURCE_PIXELS = 100_000_000L
private const val MAX_PORTRAIT_DIMENSION = 1600

private fun imageBounds(bytes: ByteArray): BitmapFactory.Options {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    require(bounds.outWidth > 0 && bounds.outHeight > 0) {
        tr("Dieses Bildformat kann nicht gelesen werden.", "This image format cannot be read.")
    }
    require(bounds.outWidth <= MAX_SOURCE_DIMENSION &&
        bounds.outHeight <= MAX_SOURCE_DIMENSION &&
        bounds.outWidth.toLong() * bounds.outHeight <= MAX_SOURCE_PIXELS) {
        tr("Das Bild hat zu viele Pixel.", "The image contains too many pixels.")
    }
    return bounds
}

private fun decodeBoundedBitmap(bytes: ByteArray, bounds: BitmapFactory.Options, maxDimension: Int): Bitmap {
    require(maxDimension in 1..MAX_PORTRAIT_DIMENSION)
    val largest = max(bounds.outWidth, bounds.outHeight).toLong()
    var sample = 1
    while ((largest + sample - 1) / sample > maxDimension) sample *= 2
    val options = BitmapFactory.Options().apply {
        inSampleSize = sample
        inScaled = false
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
        ?: error(tr("Das Bild konnte nicht geöffnet werden.", "The image could not be opened."))
    if (bitmap.width > maxDimension || bitmap.height > maxDimension) {
        bitmap.recycle()
        error(tr("Das Bild ist zu groß.", "The image is too large."))
    }
    return bitmap
}

private fun portraitBytes(encoded: String): ByteArray {
    require(encoded.length <= MAX_ENCODED_PORTRAIT) {
        tr("Das Porträt ist zu groß.", "The portrait is too large.")
    }
    return Base64.decode(encoded, Base64.DEFAULT)
}

private fun encodePortrait(bitmap: Bitmap): String = ByteArrayOutputStream().use { out ->
    check(bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out))
    Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP).also {
        require(it.length <= MAX_ENCODED_PORTRAIT)
    }
}

/** Read the selected document once so the dimensions and decoded bytes cannot differ. */
fun importPortrait(context: Context, uri: Uri): String {
    val bytes = context.contentResolver.openInputStream(uri)?.let { readBoundedBytes(it, MAX_IMAGE_FILE_BYTES) }
        ?: error(tr("Das Bild konnte nicht geöffnet werden.", "The image could not be opened."))
    val bitmap = decodeBoundedBitmap(bytes, imageBounds(bytes), MAX_PORTRAIT_DIMENSION)
    try {
        return encodePortrait(bitmap)
    } finally {
        bitmap.recycle()
    }
}

/** Validate embedded images before saving them; preserve existing, already bounded portraits. */
fun validateImportedPortrait(encoded: String): String {
    val bytes = portraitBytes(encoded)
    val bounds = imageBounds(bytes)
    val bitmap = decodeBoundedBitmap(bytes, bounds, MAX_PORTRAIT_DIMENSION)
    try {
        return if (max(bounds.outWidth, bounds.outHeight) <= MAX_PORTRAIT_DIMENSION) encoded else encodePortrait(bitmap)
    } finally {
        bitmap.recycle()
    }
}

/** Also bounds decoding of portraits saved by older application versions. */
fun decodePortrait(encoded: String?, maxDimension: Int): Bitmap? {
    if (encoded == null) return null
    return try {
        val bytes = portraitBytes(encoded)
        decodeBoundedBitmap(bytes, imageBounds(bytes), maxDimension)
    } catch (_: Exception) {
        null
    }
}

private fun readBoundedBytes(input: InputStream, limit: Int): ByteArray = input.use {
    val buffer = ByteArray(8192)
    val result = ByteArrayOutputStream()
    var total = 0
    while (true) {
        val read = it.read(buffer)
        if (read < 0) break
        require(read > 0) { tr("Die Datei konnte nicht gelesen werden.", "Could not read the file.") }
        require(read <= limit - total) {
            tr("Diese Datei ist zu groß.", "This file is too large.")
        }
        total += read
        result.write(buffer, 0, read)
    }
    result.toByteArray()
}

fun readBounded(input: InputStream, limit: Int = MAX_CHARACTER_BYTES): String =
    readBoundedBytes(input, limit).toString(Charsets.UTF_8)

fun safeFileName(name: String): String = name.trim().replace(Regex("[^\\p{L}\\p{N} _.-]"), "_").take(70).ifBlank { tr("Charakter", "Character") }

/** A4 output with page breaks for arbitrarily long text and custom skill lists. */
fun writeCharacterPdf(hero: Hero, out: OutputStream) {
    val document = PdfDocument()
    try {
        SheetPainter(document, hero).draw()
        document.writeTo(out)
    } finally { document.close() }
}

private class SheetPainter(private val document: PdfDocument, private val hero: Hero) {
    private val width = 595
    private val height = 842
    private val margin = 36f
    private val contentWidth = width - 2*margin
    private val green = Color.rgb(49, 91, 80)
    private val ink = Color.rgb(36, 44, 37)
    private val subtle = Color.rgb(98, 109, 98)
    private val line = Color.rgb(218, 223, 215)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private lateinit var page: PdfDocument.Page
    private lateinit var canvas: Canvas
    private var pageNumber = 0
    private var y = margin

    private fun style(size: Float, color: Int = ink, bold: Boolean = false, serif: Boolean = false) {
        paint.style = Paint.Style.FILL; paint.color = color; paint.textSize = size
        paint.typeface = Typeface.create(if (serif) "serif" else "sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
    }
    private fun text(value: String, x: Float, y: Float, size: Float, color: Int = ink, bold: Boolean = false, serif: Boolean = false) {
        style(size, color, bold, serif); canvas.drawText(value, x, y, paint)
    }
    private fun newPage() {
        if (pageNumber > 0) finishPage()
        pageNumber++
        page = document.startPage(PdfDocument.PageInfo.Builder(width, height, pageNumber).create())
        canvas = page.canvas; canvas.drawColor(Color.WHITE)
        text(tr("HELDENAKTE · HTBAH", "HERO DOSSIER · HTBAH"), margin, 37f, 10f, green, true)
        paint.color = green; canvas.drawRect(margin, 43f, width-margin, 45f, paint)
        y = 79f
        if (pageNumber > 1) { text(hero.displayName.take(65), margin, y, 15f, green, true); y += 24f }
    }
    private fun finishPage() {
        text(tr("How to be a Hero · Wiki-Community · Regelstand 21.12.2026", "How to be a Hero · Wiki community · Rules dated 2026-12-21"), margin, height-22f, 8f, subtle)
        text("$pageNumber", width-margin-8, height-22f, 8f, subtle)
        document.finishPage(page)
    }
    private fun ensure(space: Float) { if (y + space > height - 42) newPage() }
    private fun lines(value: String, size: Float, available: Float, bold: Boolean = false): List<String> {
        style(size, ink, bold)
        return value.split('\n').flatMap { paragraph ->
            if (paragraph.isEmpty()) listOf("") else buildList {
                var start = 0
                while (start < paragraph.length) {
                    // Measure a bounded slice and advance the index without repeatedly copying the remaining text.
                    val end = minOf(paragraph.length, start + 2048)
                    val chunk = paragraph.substring(start, end)
                    var count = paint.breakText(chunk, true, available, null).coerceAtLeast(1)
                    if (start + count < paragraph.length) {
                        val boundary = chunk.lastIndexOf(' ', count - 1)
                        if (boundary > 0) count = boundary
                    }
                    add(chunk.take(count))
                    start += count
                    while (start < paragraph.length && paragraph[start].isWhitespace()) start++
                }
            }
        }
    }
    private fun paragraph(value: String, size: Float = 11f, color: Int = ink, bold: Boolean = false) {
        if (value.isBlank()) return
        lines(value, size, contentWidth, bold).forEach { row -> ensure(size + 5); text(row, margin, y, size, color, bold); y += size + 5 }
    }
    private fun section(name: String) {
        y += 8; ensure(38f); text(name, margin, y, 14f, green, true, true); y += 9
        paint.color = line; canvas.drawRect(margin, y, width-margin, y+1, paint); y += 16
    }
    private fun label(name: String, value: String) { if (value.isNotBlank()) { ensure(34f); paragraph(name, 9f, subtle, true); paragraph(value) } }
    private fun drawHeader() {
        val portrait = decodePortrait(hero.profile.portrait, 600)
        val textWidth = if (portrait != null) contentWidth - 125 else contentWidth
        if (portrait != null) {
            val scale = minOf(105f/portrait.width, 125f/portrait.height)
            val w = portrait.width*scale; val h = portrait.height*scale
            canvas.drawBitmap(portrait, null, RectF(width-margin-w, y-16, width-margin, y-16+h), paint)
            portrait.recycle()
        }
        lines(hero.displayName, 25f, textWidth, true).take(4).forEach { text(it, margin, y, 25f, green, true, true); y += 29 }
        val profile = hero.profile
        val details = listOf(profile.profession, profile.setting, profile.age.takeIf { it.isNotBlank() }?.let { tr("$it Jahre", "$it years") }.orEmpty(), profile.gender).filter { it.isNotBlank() }.joinToString(" · ")
        lines(details, 11f, textWidth).forEach { text(it, margin, y, 11f, subtle); y += 15 }
        text(tr("Lebenspunkte ${hero.lifePoints} / ${Rules.maxLife(hero)}", "Hit points ${hero.lifePoints} / ${Rules.maxLife(hero)}"), margin, y, 13f, ink, true); y += 19
        text(tr("Fähigkeitspunkte ${Rules.spent(hero)} / ${Rules.budget(hero)}${if (!hero.approved) " · ENTWURF" else ""}", "Skill points ${Rules.spent(hero)} / ${Rules.budget(hero)}${if (!hero.approved) " · DRAFT" else ""}"), margin, y, 11f, subtle); y = if (portrait != null) max(y+18, 196f) else y+18
    }
    fun draw() {
        newPage(); drawHeader()
        section(tr("Begabungen und Fähigkeiten", "Aptitudes and skills"))
        Group.entries.forEach { group ->
            ensure(45f)
            paragraph(tr("${group.title}   ${Rules.aptitude(hero, group)}   ·   ${Rules.remainingFlash(hero, group)}/${Rules.maxFlash(hero, group)} GBP", "${group.title}   ${Rules.aptitude(hero, group)}   ·   ${Rules.remainingFlash(hero, group)}/${Rules.maxFlash(hero, group)} IP"), 13f, green, true)
            val skills = hero.skills.filter { it.group == group }
            if (skills.isEmpty()) paragraph(tr("Keine Fähigkeiten", "No skills"), 10f, subtle)
            skills.forEach { skill ->
                val rows = lines(skill.name, 11f, contentWidth-130)
                rows.forEachIndexed { index, row ->
                    ensure(18f); text(row, margin+4, y, 11f)
                    if (index == 0) { text("${skill.points} ${if (skill.useBonus) "+ ${Rules.aptitude(hero, group)}" else ""}", width-margin-125, y, 10f, subtle); text(Rules.skillValue(hero, skill).toString(), width-margin-27, y, 12f, ink, true) }
                    y += 17
                }
            }
            y += 7
        }
        section(tr("Identität und Hintergrund", "Identity and background"))
        val p = hero.profile
        if (p.name.length > 100) label(tr("Vollständiger Name", "Full name"), p.name)
        label(tr("Statur", "Build"), p.build); label("Religion", p.religion); label(tr("Familienstand", "Marital status"), p.familyStatus); label(tr("Aussehen", "Appearance"), p.appearance); label(tr("Konzept", "Concept"), p.idea); label(tr("Herkunft", "Origin"), p.origin); label("Motivation", p.motivation); label(tr("Persönlichkeit", "Personality"), p.personality); label(tr("Beziehungen", "Relationships"), p.relationships); label(tr("Geheimnisse", "Secrets"), p.secrets)
        section(tr("Vor- und Nachteile", "Advantages and disadvantages"))
        hero.disadvantages.forEach { d -> label(tr("${d.name} · ${d.group.title} · ${d.value ?: "Erzählerisch"}", "${d.name} · ${d.group.title} · ${d.value ?: "Narrative"}"), d.description.ifBlank { "–" }); hero.advantages.filter { it.compensates == d.id }.forEach { paragraph(tr("Ausgleich: ${it.name}", "Compensation: ${it.name}"), 10f, green) } }
        hero.advantages.forEach { a -> label(a.name, listOf(a.description, if (a.extraSkillPoints > 0) tr("+${a.extraSkillPoints} FP", "+${a.extraSkillPoints} SP") else "", if (a.extraLifePoints > 0) tr("+${a.extraLifePoints} LP", "+${a.extraLifePoints} HP") else "").filter { it.isNotBlank() }.joinToString(" · ").ifBlank { "–" }) }
        hero.traits.forEach { label(it.name, it.description.ifBlank { "–" }) }
        section(tr("Inventar", "Inventory"))
        label(tr("Geld", "Money"), hero.money)
        hero.inventory.forEach { item -> label(tr("${item.name} × ${item.quantity}${item.weapon?.let { " · ${it.formula} · Angriff ${Rules.attackValue(hero,it)}" } ?: ""}", "${item.name} × ${item.quantity}${item.weapon?.let { " · ${it.formula} · Attack ${Rules.attackValue(hero,it)}" } ?: ""}"), item.description.ifBlank { "–" }) }
        section(tr("Anmerkungen", "Notes"))
        paragraph(p.notes.ifBlank { "–" })
        finishPage()
    }
}
