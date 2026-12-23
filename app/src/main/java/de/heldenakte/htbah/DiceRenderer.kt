package de.heldenakte.htbah

import android.graphics.*
import androidx.core.graphics.withMatrix
import androidx.core.graphics.withRotation
import androidx.core.graphics.withTranslation
import kotlin.math.*

private data class Point(val x: Float, val y: Float, val z: Float) {
    operator fun plus(p: Point) = Point(x + p.x, y + p.y, z + p.z)
    operator fun minus(p: Point) = Point(x - p.x, y - p.y, z - p.z)
    operator fun times(k: Float) = Point(x * k, y * k, z * k)
    fun dot(p: Point) = x * p.x + y * p.y + z * p.z
    fun cross(p: Point) = Point(y * p.z - z * p.y, z * p.x - x * p.z, x * p.y - y * p.x)
    fun unit() = this * (1f / sqrt(dot(this)))
}

private class Facet(val points: List<Point>) {
    val middle = points.reduce(Point::plus) * (1f / points.size)
    val normal = (points[1] - points[0]).cross(points[2] - points[0]).unit().let {
        if (it.dot(middle) < 0f) it * -1f else it
    }
    val up = ((if (points.size == 4 && points[0].z == points[1].z) (points[0] + points[1]) * .5f
        else points[0]) - middle).unit()
    val right = up.cross(normal).unit()
}

private fun mesh(sides: Int): List<Facet> {
    val top = Point(0f, 0f, 1f)
    val bottom = top * -1f
    fun ring(i: Int): Point {
        val angle = i * PI / 5
        val z = (if (sides == 10) .105573f else .447214f) * (if (i % 2 == 0) 1 else -1)
        val r = if (sides == 10) .88f else .8944272f
        return Point(r * cos(angle).toFloat(), r * sin(angle).toFloat(), z)
    }
    val faces = mutableListOf<Facet>()
    fun face(vararg vertices: Point) { faces += Facet(vertices.toList()) }
    if (sides == 6) {
        val p = listOf(Point(-1f, 1f, 1f), Point(1f, 1f, 1f), Point(1f, -1f, 1f), Point(-1f, -1f, 1f))
        val q = p.map { it.copy(z = -1f) }
        face(*p.toTypedArray())
        for (i in 0..3) {
            val j = (i + 1) % 4
            face(p[i], p[j], q[j], q[i])
        }
        face(*q.toTypedArray())
    } else for (i in 0..9) {
        val pole = if (i % 2 == 0) top else bottom
        if (sides == 10) face(pole, ring(i), ring(i + 1), ring(i + 2))
        else {
            face(pole, ring(i), ring(i + 2))
            face(ring(i + 1), ring(i), ring(i + 2))
        }
    }
    return faces
}

/** Orthographic projection with the scoring face normal facing the viewer at rest. */
private class Pose(body: DiceMotion.Body, val front: Facet, cube: Boolean) {
    val a = body.pitch + if (cube) .22f else 0f
    val b = body.yaw + if (cube) -.23f else 0f
    val c = body.spin
    val ca = cos(a); val sa = sin(a)
    val cb = cos(b); val sb = sin(b)
    val cc = cos(c); val sc = sin(c)

    fun map(p: Point): Point {
        val x = p.dot(front.right)
        val y = p.dot(front.up)
        val z = p.dot(front.normal)
        val v = y * ca - z * sa
        val w = y * sa + z * ca
        val u = x * cb + w * sb
        return Point(u * cc - v * sc, -u * sc - v * cc, w * cb - x * sb)
    }
}

internal class DiceRenderer(private val sides: Int) {
    private val solid = if (sides == 100) 10 else sides
    private val facets = mesh(solid)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeJoin = Paint.Join.ROUND
        isLinearText = true
        typeface = Typeface.create("sans-serif", Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    private val path = Path()
    private val matrix = Matrix()
    private val transform = FloatArray(9)
    private val felt = RadialGradient(186f, 96f, 265f, 0xff216054.toInt(), 0xff082d29.toInt(), Shader.TileMode.CLAMP)
    private val wood = LinearGradient(0f, 0f, 360f, 312f, intArrayOf(0xffa47349.toInt(), 0xff4b2c21.toInt(),
        0xff805434.toInt(), 0xff46271e.toInt()), null, Shader.TileMode.CLAMP)
    private val shadow = RadialGradient(0f, 0f, 1f, 0xa000100e.toInt(), 0x0000100e, Shader.TileMode.CLAMP)
    private val brass = 0xffecc687.toInt()
    private val ink = 0xff192e2a.toInt()

    fun draw(canvas: Canvas, width: Float, tray: DiceMotion, values: List<Int>?) {
        canvas.save()
        val scale = width / 440f
        canvas.scale(scale, scale)
        paint.style = Paint.Style.FILL
        paint.color = Color.WHITE
        paint.shader = wood
        canvas.drawRoundRect(0f, 0f, 440f, 340f, 32f, 32f, paint)
        paint.shader = felt
        canvas.drawRoundRect(12f, 12f, 428f, 328f, 22f, 22f, paint)
        paint.shader = null
        paint.style = Paint.Style.STROKE
        paint.color = brass
        paint.strokeWidth = 1.5f
        canvas.drawRoundRect(5f, 5f, 435f, 335f, 28f, 28f, paint)
        paint.color = 0xff372317.toInt()
        paint.strokeWidth = 4f
        canvas.drawRoundRect(12f, 12f, 428f, 328f, 22f, 22f, paint)
        paint.color = 0x85e2c58a.toInt()
        paint.strokeWidth = 1f
        canvas.drawRoundRect(21f, 21f, 419f, 319f, 15f, 15f, paint)
        canvas.translate(20f, 20f)
        for (x in listOf(14f,386f)) for (y in listOf(14f,286f)) {
            canvas.drawCircle(x,y,3.8f,paint)
            canvas.drawLine(x - 6, y, x + 6, y, paint)
            canvas.drawLine(x, y - 6, x, y + 6, paint)
        }
        paint.color = 0x38efd6a5
        canvas.drawCircle(200f,150f,84f,paint)
        canvas.drawCircle(200f,150f,81f,paint)
        for (i in 0..7) {
            val length = if (i % 2 == 0) 96 else 60
            canvas.withRotation(45f * i,200f,150f) {
                path.rewind()
                path.moveTo(187f,124f)
                path.lineTo(200f,150f - length)
                path.lineTo(213f,124f)
                canvas.drawPath(path,paint)
                canvas.drawLine(200f,150f - length,200f,150f,paint)
            }
        }
        paint.style = Paint.Style.FILL
        paint.color = Color.WHITE
        val r = tray.radius
        for (body in tray.bodies) {
            canvas.withTranslation(body.x + 3 + body.z * .16f, body.y + 6 + body.z * .22f) {
                canvas.scale(r * 1.14f, r * 1.05f)
                paint.shader = shadow
                canvas.drawCircle(0f,0f,1f,paint)
                paint.shader = null
            }
        }
        for ((i,body) in tray.bodies.withIndex()) {
            canvas.save()
            canvas.translate(body.x,body.y)
            val s = r * (1 + body.z * .003f)
            canvas.scale(s,s)
            val gold = sides == 100 && i % 2 == 0
            val face = values?.get(i)
            if (tray.bodies.size > 32) {
                // Very large pools use a simple silhouette to keep sensor input responsive.
                paint.color = if (gold) brass else 0xfffcf4da.toInt()
                canvas.drawRoundRect(-.78f,-.78f,.78f,.78f,.29f,.29f,paint)
                paint.color = ink
                canvas.rotate(body.spin * 57.3f)
                paint.textSize = 88f
                canvas.scale(.01f,.01f)
                canvas.drawText(digits(face, gold),0f,30f,paint)
            } else {
                if (solid == 6) canvas.scale(.58f,.58f)
                val pose = Pose(body,facets.first(),solid == 6)
                for ((index,facet) in facets.withIndex()) {
                    val normal = pose.map(facet.normal)
                    if (normal.z < .005f) continue
                    path.rewind()
                    for ((j,vertex) in facet.points.withIndex()) {
                        val point = pose.map(vertex)
                        if (j == 0) path.moveTo(point.x,point.y) else path.lineTo(point.x,point.y)
                    }
                    path.close()
                    val light = (.66f + .32f * normal.z - .16f * normal.x - .21f * normal.y).coerceIn(.35f,1f)
                    paint.color = Color.rgb((255*light).toInt(), ((if (gold) 201 else 246)*light).toInt(),
                        ((if (gold) 99 else 218)*light).toInt())
                    canvas.drawPath(path,paint)
                    paint.color = 0x90695335.toInt()
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = if (solid == 6) .042f else .018f
                    canvas.drawPath(path,paint)
                    paint.style = Paint.Style.FILL
                    if (normal.z < .26f) continue
                    val centre = pose.map(facet.middle)
                    val right = pose.map(facet.right)
                    val up = pose.map(facet.up)
                    transform[0] = right.x; transform[1] = -up.x; transform[2] = centre.x
                    transform[3] = right.y; transform[4] = -up.y; transform[5] = centre.y
                    transform[8] = 1f
                    matrix.setValues(transform)
                    canvas.withMatrix(matrix) {
                        paint.color = if (normal.z > .85f) ink else 0xad352e23.toInt()
                        val value = face?.let {
                            when {
                                sides == 100 -> (it + index) % 10
                                sides == 6 -> {
                                    val side = min(it, 7 - it) % 3 + 1
                                    val other = side % 3 + 1
                                    when (index) {
                                        0 -> it
                                        1 -> side
                                        2 -> other
                                        3 -> 7 - side
                                        4 -> 7 - other
                                        else -> 7 - it
                                    }
                                }
                                else -> (it - 1 + index) % solid + 1
                            }
                        }
                        if (solid == 6 && value != null) pips(canvas,value)
                        else {
                            val text = digits(value,gold)
                            // Paint rounds glyph advances at subpixel font sizes on some devices.
                            canvas.scale(.01f,.01f)
                            paint.textSize = when (solid) {
                                6 -> 130f
                                20 -> if (text.length > 1) 39f else 48f
                                else -> if (text.length > 1) 48f else 65f
                            }
                            val baseline = -(paint.ascent() + paint.descent()) / 2f
                            canvas.drawText(text,0f,baseline,paint)
                            if (text == "6" || text == "9") {
                                val y = baseline + 6f
                                canvas.drawRect(-11f,y,11f,y + 2.6f,paint)
                            }
                        }
                    }
                }
            }
            canvas.restore()
        }
        canvas.restore()
    }

    private fun digits(value: Int?, gold: Boolean) = when {
        value == null -> "?"
        gold -> "${value}0"
        else -> value.toString()
    }

    private fun pips(canvas: Canvas, value: Int) {
        fun dot(x: Float, y: Float) = canvas.drawCircle(x,y,.147f,paint)
        if (value % 2 == 1) dot(0f,0f)
        if (value >= 2) { dot(-.54f,-.54f); dot(.54f,.54f) }
        if (value >= 4) { dot(.54f,-.54f); dot(-.54f,.54f) }
        if (value == 6) { dot(-.54f,0f); dot(.54f,0f) }
    }
}
