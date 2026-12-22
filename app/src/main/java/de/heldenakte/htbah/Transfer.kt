package de.heldenakte.htbah

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.content.Context
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.io.InputStream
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
