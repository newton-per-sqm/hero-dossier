package de.heldenakte.htbah

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import java.io.OutputStream

/** Print-ready A4 snapshot on the original, CC-licensed HTBAH character sheet. */
fun writeCharacterPdf(context: Context, hero: Hero, out: OutputStream, language: String = AppLocale.language) {
    require(language == "de" || language == "en")
    val document = PdfDocument()
    try {
        CharacterSheetPainter(context, document, hero, language).draw()
        document.writeTo(out)
    } finally {
        document.close()
    }
}

private class CharacterSheetPainter(
    private val context: Context,
    private val document: PdfDocument,
    private val hero: Hero,
    private val language: String
) {
    private val width = 595
    private val height = 842
    private val margin = 30f
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val ink = Color.rgb(25, 25, 25)
    private val overflow = mutableListOf<Pair<String, String>>()
    private lateinit var canvas: Canvas
    private var pageNumber = 0

    private fun t(de: String, en: String): String = if (language == "de") de else en

    private fun groupTitle(group: Group): String = when (group) {
        Group.HANDELN -> t("Handeln", "Physical")
        Group.WISSEN -> t("Wissen", "Knowledge")
        Group.SOZIALES -> t("Soziales", "Social")
    }

    private val name get() = hero.profile.name.ifBlank { t("Unbenannter Charakter", "Unnamed character") }

    private fun style(size: Float, bold: Boolean = false) {
        paint.color = ink
        paint.textSize = size
        paint.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        paint.textAlign = Paint.Align.LEFT
    }

    private fun text(value: String, x: Float, baseline: Float, size: Float, bold: Boolean = false, centered: Boolean = false) {
        style(size, bold)
        if (centered) paint.textAlign = Paint.Align.CENTER
        canvas.drawText(value, x, baseline, paint)
    }

    private fun wrap(value: String, size: Float, available: Float): List<String> {
        style(size)
        return value.split('\n').flatMap { paragraph ->
            if (paragraph.isEmpty()) listOf("") else buildList {
                var start = 0
                while (start < paragraph.length) {
                    val chunk = paragraph.substring(start, minOf(paragraph.length, start + 2048))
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

    private fun field(label: String, value: String, box: RectF, centered: Boolean = false, sizes: List<Float> = listOf(12f, 10f, 8f), recordOverflow: Boolean = true) {
        if (value.isBlank()) return
        val available = box.width() - 6
        for (size in sizes) {
            val rows = wrap(value, size, available)
            if (rows.size * (size + 2) <= box.height() - 1) {
                fieldLines(rows, box, size, centered)
                return
            }
        }
        val size = sizes.last()
        val rows = wrap(value, size, available)
        val maxRows = ((box.height() - 1) / (size + 2)).toInt().coerceAtLeast(1)
        style(size)
        val last = rows[maxRows - 1]
        val count = paint.breakText(last, true, available - paint.measureText("…"), null)
        fieldLines(rows.take(maxRows - 1) + (last.take(count) + "…"), box, size, centered)
        if (recordOverflow) overflow += label to value
    }

    private fun fieldLines(rows: List<String>, box: RectF, size: Float, centered: Boolean) {
        style(size)
        val lineHeight = size + 2
        val baseline = box.centerY() - (rows.size - 1) * lineHeight / 2 - (paint.ascent() + paint.descent()) / 2
        rows.forEachIndexed { index, row ->
            text(row, if (centered) box.centerX() else box.left + 3, baseline + index * lineHeight, size, centered = centered)
        }
    }

    private fun number(value: String, box: RectF, size: Float) {
        style(size)
        val fittedSize = minOf(size, size * (box.width() - 3) / paint.measureText(value))
        fieldLines(listOf(value), box, fittedSize, centered = true)
    }

    private fun summary(label: String, value: String, box: RectF) {
        if (value.isBlank()) return
        val size = 9.5f
        val lineHeight = 12f
        val rows = wrap(value, size, box.width() - 6)
        val maxRows = ((box.height() - 4) / lineHeight).toInt()
        val visible = if (rows.size <= maxRows) rows else {
            overflow += label to value
            rows.take(maxRows - 1) + t("Vollständig auf den Folgeseiten …", "Full details on the following pages …")
        }
        visible.forEachIndexed { index, row -> text(row, box.left + 3, box.top + 10 + index * lineHeight, size) }
    }

    private fun drawProfile() {
        val p = hero.profile
        field("Name", name, RectF(27f, 75f, 379f, 103f))
        field(t("Geschlecht", "Gender"), p.gender, RectF(27f, 140f, 189f, 168f))
        field(t("Alter", "Age"), p.age, RectF(200f, 140f, 286f, 168f), centered = true)
        field(t("Lebenspunkte", "Health points"), "${hero.lifePoints} / ${Rules.maxLife(hero)}", RectF(293f, 140f, 379f, 168f), centered = true)
        field(t("Statur", "Figure"), p.build, RectF(27f, 191f, 191f, 219f))
        field("Religion", p.religion, RectF(207f, 191f, 379f, 219f))
        field(t("Beruf", "Profession"), p.profession, RectF(27f, 242f, 191f, 270f))
        field(t("Familienstand", "Marital status"), p.familyStatus, RectF(207f, 242f, 379f, 270f))

        val box = RectF(410f, 73f, 576f, 268f)
        paint.color = Color.WHITE
        canvas.drawRect(box, paint)
        decodePortrait(p.portrait, 1000)?.let { portrait ->
            try {
                val scale = minOf(box.width() / portrait.width, box.height() / portrait.height)
                val halfWidth = portrait.width * scale / 2
                val halfHeight = portrait.height * scale / 2
                canvas.drawBitmap(portrait, null, RectF(box.centerX() - halfWidth, box.centerY() - halfHeight,
                    box.centerX() + halfWidth, box.centerY() + halfHeight), paint)
            } finally {
                portrait.recycle()
            }
        }
    }

    private fun drawSkills() {
        // The original sheet has ten rows per group, with base, bonus and final-value cells.
        val columnStarts = listOf(17f, 213f, 409f)
        Group.entries.forEach { group ->
            val x = columnStarts[group.ordinal]
            val aptitude = Rules.aptitude(hero, group)
            val skills = hero.skills.filter { it.group == group }
            text(t("Begabung", "Aptitude"), x + 7, 326f, 9f)
            text(aptitude.toString(), x + 58, 342f, 17f, bold = true, centered = true)
            text(t("GBP", "IP"), x + 142, 327f, 8f, centered = true)
            number("${Rules.remainingFlash(hero, group)}/${Rules.maxFlash(hero, group)}", RectF(x + 118, 330f, x + 167, 346f), 11f)
            text(t("Fähigkeit", "Skill"), x + 3, 354f, 6.5f)
            text(t("Basis", "Base"), x + 118, 354f, 6.5f, centered = true)
            text("+", x + 137, 354f, 6.5f, centered = true)
            text(t("Wert", "Final"), x + 156, 354f, 6.5f, centered = true)
            skills.take(10).forEachIndexed { index, skill ->
                val y = 356.6f + index * 27f
                field("${groupTitle(group)} · ${index + 1}", skill.name, RectF(x, y, x + 107, y + 21), sizes = listOf(10f, 8f))
                number(skill.points.toString(), RectF(x + 107, y, x + 129, y + 21), 10f)
                number(if (skill.useBonus) aptitude.toString() else "0", RectF(x + 129, y, x + 145, y + 21), 9f)
                number(Rules.skillValue(hero, skill).toString(), RectF(x + 145, y, x + 168, y + 21), 10f)
            }
            if (skills.size > 10) {
                text(t("Weitere Fähigkeiten auf Folgeseiten", "More skills on following pages"), x, 631f, 7.5f)
                overflow += groupTitle(group) to skills.drop(10).joinToString("\n") { skill ->
                    val bonus = if (skill.useBonus) aptitude else 0
                    "${skill.name}: ${skill.points} + $bonus = ${Rules.skillValue(hero, skill)}"
                }
            }
        }
    }

    private fun inventoryText(): String = buildList {
        if (hero.money.isNotBlank()) add("${t("Geld", "Money")}: ${hero.money}")
        hero.inventory.forEach { item ->
            val weapon = item.weapon?.let {
                " (${it.formula(language)}, ${t("Angriff", "Attack")} ${Rules.attackValue(hero, it)})"
            }.orEmpty()
            val description = item.description.takeIf { it.isNotBlank() }?.let { ": $it" }.orEmpty()
            add("${item.quantity} × ${item.name}$weapon$description")
        }
    }.joinToString("\n")

    private fun notesText(): String = buildList {
        fun addEntry(label: String, value: String) { if (value.isNotBlank()) add("$label: $value") }
        val p = hero.profile
        addEntry(t("Setting", "Setting"), p.setting)
        addEntry(t("Konzept", "Concept"), p.idea)
        addEntry(t("Aussehen", "Appearance"), p.appearance)
        addEntry(t("Herkunft", "Origin"), p.origin)
        addEntry("Motivation", p.motivation)
        addEntry(t("Persönlichkeit", "Personality"), p.personality)
        addEntry(t("Beziehungen", "Relationships"), p.relationships)
        addEntry(t("Geheimnisse", "Secrets"), p.secrets)
        hero.disadvantages.forEach { d ->
            val value = d.value?.toString() ?: t("Erzählerisch", "Narrative")
            val details = listOf(d.description, hero.advantages.filter { it.compensates == d.id }.joinToString(", ") { t("Ausgleich: ${it.name}", "Compensation: ${it.name}") }).filter { it.isNotBlank() }.joinToString(" · ")
            add("${t("Nachteil", "Disadvantage")}: ${d.name} (${groupTitle(d.group)}, $value)${if (details.isNotBlank()) ": $details" else ""}")
        }
        hero.advantages.forEach { a ->
            val details = listOf(a.group?.let { groupTitle(it) }.orEmpty(), a.description,
                if (a.extraSkillPoints > 0) t("+${a.extraSkillPoints} FP", "+${a.extraSkillPoints} SP") else "",
                if (a.extraLifePoints > 0) t("+${a.extraLifePoints} LP", "+${a.extraLifePoints} HP") else "").filter { it.isNotBlank() }.joinToString(" · ")
            add("${t("Vorteil", "Advantage")}: ${a.name}${if (details.isNotBlank()) ": $details" else ""}")
        }
        hero.traits.forEach { trait -> add("${t("Charakteristikum", "Trait")}: ${trait.name}${if (trait.description.isNotBlank()) ": ${trait.description}" else ""}") }
        addEntry(t("Anmerkungen", "Notes"), p.notes)
    }.joinToString("\n")

    private fun page(draw: () -> Unit) {
        pageNumber++
        val page = document.startPage(PdfDocument.PageInfo.Builder(width, height, pageNumber).create())
        canvas = page.canvas
        try {
            canvas.drawColor(Color.WHITE)
            draw()
            text("How to be a Hero e. V. / Wiki · howtobeahero.de · CC BY-NC-SA 4.0 · ${t("Heldenakte", "Hero Dossier")}", 17f, 828f, 7.5f)
            text(pageNumber.toString(), 574f, 828f, 8f, centered = true)
        } finally {
            document.finishPage(page)
        }
    }

    fun draw() {
        page {
            val template = context.assets.open("character-sheets/$language.png").use { BitmapFactory.decodeStream(it) }
                ?: error(t("Charakterbogen konnte nicht geladen werden.", "Could not load character sheet."))
            try {
                canvas.drawBitmap(template, null, RectF(0f, 0f, width.toFloat(), height.toFloat()), paint)
            } finally {
                template.recycle()
            }
            drawProfile()
            drawSkills()
            summary(t("Inventar", "Inventory"), inventoryText(), RectF(18f, 657f, 283f, 792f))
            summary(t("Anmerkungen", "Notes"), notesText(), RectF(309f, 657f, 574f, 792f))
            if (!hero.approved) text(t("Entwurf", "Draft"), 17f, 811f, 10f, bold = true)
            text(t("Punkte zu vergeben: ${Rules.budget(hero)}", "Points to spend: ${Rules.budget(hero)}"), 309f, 811f, 10f)
            text(t("Punkte übrig: ${Rules.remaining(hero)}", "Points left: ${Rules.remaining(hero)}"), 465f, 811f, 10f)
        }
        drawOverflow()
    }

    private fun drawOverflow() {
        if (overflow.isEmpty()) return
        val contentWidth = width - 2 * margin
        val entries = overflow.flatMap { (label, value) ->
            listOf(label to true) + wrap(value, 11f, contentWidth).map { it to false } + ("" to false)
        }
        var index = 0
        while (index < entries.size) page {
            text(t("How to be a Hero – Zusatzblatt", "How to be a Hero – Additional sheet"), margin, 40f, 17f, bold = true)
            field("Name", name, RectF(margin - 3, 46f, width - margin, 77f), recordOverflow = false)
            var y = 96f
            while (index < entries.size) {
                val (line, heading) = entries[index]
                if (y + (if (heading) 32 else 15) > 805) break
                text(line, margin, y, if (heading) 13f else 11f, bold = heading)
                y += if (heading) 19f else 15f
                index++
            }
        }
    }
}
