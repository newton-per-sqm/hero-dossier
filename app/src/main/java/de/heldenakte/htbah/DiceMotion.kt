package de.heldenakte.htbah

import kotlin.math.*
import kotlin.random.Random

/** Accelerometer samples in screen coordinates. A slow change of posture only tilts the tray. */
internal class TrayMotion {
    private var startX = 0f
    private var startY = 0f
    private var gravityX = 0f
    private var gravityY = 0f
    val tiltX get() = (gravityX - startX).takeIf { abs(it) > .25f } ?: 0f
    val tiltY get() = (gravityY - startY).takeIf { abs(it) > .25f } ?: 0f
    private var gravityZ = 0f
    private var last = -1L
    private var quiet = 0f
    private var armed = false
    private var peak = 0L

    fun sample(x: Float, y: Float, z: Float, rotation: Int, nanos: Long): Boolean {
        if (!x.isFinite() || !y.isFinite() || !z.isFinite()) return false
        val sx = when (rotation) { 1 -> y; 2 -> x; 3 -> -y; else -> -x }
        val sy = when (rotation) { 1 -> x; 2 -> -y; 3 -> -x; else -> y }
        val first = last < 0
        val dt = (nanos - last) * 1e-9f
        last = nanos
        if (first || dt <= 0f || dt > .25f) {
            startX = sx
            startY = sy
            gravityX = sx
            gravityY = sy
            gravityZ = z
            quiet = 0f
            armed = false
            peak = 0L
            return false
        }
        val dx = sx - gravityX
        val dy = sy - gravityY
        val dz = z - gravityZ
        val filter = dt / (.16f + dt)
        gravityX += filter * dx
        gravityY += filter * dy
        gravityZ += filter * dz
        val strength = dx * dx + dy * dy + dz * dz
        // Require a quiet grip before each throw, then two strong samples in a short interval.
        if (!armed) {
            quiet = if (strength < 6f) quiet + dt else 0f
            armed = quiet >= .25f
        } else if (strength > 36f) {
            if (peak != 0L && nanos - peak in 8_000_000L..200_000_000L) {
                armed = false
                quiet = 0f
                peak = 0L
                return true
            }
            peak = nanos
        }
        return false
    }
}

internal fun trayFaces(sides: Int, rolls: List<Int>): List<Int> =
    if (sides == 100) rolls.flatMap { listOf(it / 10 % 10, it % 10) } else rolls

internal enum class Contact { FELT, RAIL, DICE, ROLL }
internal data class DiceImpact(val contact: Contact, val strength: Float, val x: Float)

/** Physics uses a fixed 4:3 playing area. Only Rules.roll chooses the scoring faces. */
internal class DiceMotion(count: Int) {
    companion object {
        const val WIDTH = 400f
        const val HEIGHT = 300f
        const val DURATION = 1.65f
    }

    class Body(var x: Float, var y: Float) {
        var vx = 0f
        var vy = 0f
        var z = 0f
        var vz = 0f
        var pitch = 0f
        var yaw = 0f
        var spin = 0f
        var twist = 0f
        var rollAngle = 0f
    }

    private val columns = ceil(sqrt(count * WIDTH / HEIGHT)).toInt().coerceIn(1, count)
    private val rows = (count + columns - 1) / columns
    val radius = minOf(61f, WIDTH / columns * .39f, HEIGHT / rows * .39f)
    val bodies = List(count) { i ->
        val row = i / columns
        val n = min(columns, count - row * columns)
        Body(WIDTH / 2 + (i % columns - (n - 1) / 2f) * radius * 2.26f,
            HEIGHT / 2 + (row - (rows - 1) / 2f) * radius * 2.26f)
    }
    var age = 0f
        private set
    var launched = false
        private set
    val stopped get() = age >= DURATION
    private var nextSound = 0f
    private var impact: DiceImpact? = null

    // Keep the strongest contact per frame and limit bursts even for 100 percentile dice.
    private fun contact(kind: Contact, strength: Float, x: Float) {
        if (!launched || age < nextSound || strength <= (impact?.strength ?: .10f)) return
        impact = DiceImpact(kind, strength.coerceAtMost(1f), x.coerceIn(0f, WIDTH))
    }

    fun launch(dx: Float, dy: Float, random: Random = Random.Default) {
        if (launched) return
        launched = true
        for (b in bodies) {
            val angle = random.nextFloat() * 6.283f
            val speed = 440f + random.nextFloat() * 300f
            b.vx += cos(angle) * speed + dx.coerceIn(-1f, 1f) * 440
            b.vy += sin(angle) * speed + dy.coerceIn(-1f, 1f) * 440
            b.vz = 130f + random.nextFloat() * 140f
            b.twist = random.nextFloat() * 15 - 7.5f
        }
    }

    fun throwAgain() {
        // Keep the settled positions. After an activity restart the tray starts at rest.
        if (launched && !stopped) return
        age = 0f
        nextSound = 0f
        launched = false
        for (body in bodies) body.rollAngle = 0f
        launch(.15f, -.85f)
    }

    fun step(seconds: Float, tiltX: Float, tiltY: Float): DiceImpact? {
        if (stopped || seconds <= 0f) return null
        impact = null
        val steps = ceil(seconds.coerceAtMost(.08f) * 120).toInt()
        val dt = seconds.coerceAtMost(.08f) / steps
        repeat(steps) {
            if (launched) age = min(DURATION, age + dt)
            val grip = if (!launched) .45f else ((1.2f - age) * 2).coerceIn(0f, 1f)
            val drag = exp(-dt * (if (!launched) 5f else 1.35f + 8f * (1 - grip)))
            for (b in bodies) {
                b.vx = (b.vx + tiltX.coerceIn(-10f, 10f) * 100f * grip * dt) * drag
                b.vy = (b.vy + tiltY.coerceIn(-10f, 10f) * 100f * grip * dt) * drag
                b.x += b.vx * dt
                b.y += b.vy * dt
                if (launched) {
                    val remaining = ((DURATION - age) / .48f).coerceIn(0f, 1f)
                    val pitchSpeed = b.vy / radius + b.twist
                    val yawSpeed = b.vx / radius + 12f
                    b.vz -= 980 * dt
                    b.z += b.vz * dt
                    if (b.z < 0f) {
                        b.z = 0f
                        if (b.vz < -32f) contact(Contact.FELT, -b.vz / 300f, b.x)
                        b.vz = if (b.vz < -32f) -b.vz * .43f else 0f
                        if (b.vz == 0f) {
                            // A soft edge tap per quarter turn on the felt, fading as the die settles.
                            val speed = sqrt(pitchSpeed * pitchSpeed + yawSpeed * yawSpeed) * remaining
                            b.rollAngle += speed * dt
                            if (b.rollAngle >= PI.toFloat() / 2) {
                                b.rollAngle %= PI.toFloat() / 2
                                contact(Contact.ROLL, (speed / 65f).coerceAtMost(.38f), b.x)
                            }
                        }
                    }
                    b.pitch += pitchSpeed * dt
                    b.yaw += yawSpeed * dt
                    b.spin += b.twist * dt
                    b.twist *= exp(-dt * 1.6f)
                    // Guide each die to the nearest full rotation as it comes to rest.
                    if (remaining < 1f) {
                        val align = max(0f, 1f - 3 * dt / (.48f * remaining + dt))
                        b.pitch = wrap(b.pitch) * align
                        b.yaw = wrap(b.yaw) * align
                        b.spin = wrap(b.spin) * align
                        b.vx *= align
                        b.vy *= align
                    }
                }
                walls(b)
            }
            for (i in bodies.indices) for (j in 0 until i) collide(bodies[i], bodies[j])
            for (b in bodies) walls(b)
        }
        if (impact != null) nextSound = age + .055f
        return impact
    }

    private fun wrap(angle: Float) = angle - 6.2831855f * round(angle / 6.2831855f)

    private fun walls(b: Body) {
        if (b.x < radius || b.x > WIDTH - radius) {
            contact(Contact.RAIL, (if (b.x < radius) -b.vx else b.vx) / 950f, b.x)
            b.vx = abs(b.vx) * if (b.x < radius) .66f else -.66f
            b.x = b.x.coerceIn(radius, WIDTH - radius)
        }
        if (b.y < radius || b.y > HEIGHT - radius) {
            contact(Contact.RAIL, (if (b.y < radius) -b.vy else b.vy) / 950f, b.x)
            b.vy = abs(b.vy) * if (b.y < radius) .66f else -.66f
            b.y = b.y.coerceIn(radius, HEIGHT - radius)
        }
    }

    private fun collide(a: Body, b: Body) {
        val x = b.x - a.x
        val y = b.y - a.y
        val d2 = x * x + y * y
        if (d2 >= 4 * radius * radius) return
        val d = sqrt(d2)
        val nx = if (d < .001f) 1f else x / d
        val ny = if (d < .001f) 0f else y / d
        val shift = radius - d * .5f
        a.x -= nx * shift
        a.y -= ny * shift
        b.x += nx * shift
        b.y += ny * shift
        val impulse = ((a.vx - b.vx) * nx + (a.vy - b.vy) * ny).coerceAtLeast(0f) * .84f
        contact(Contact.DICE, impulse / 1000f, (a.x + b.x) * .5f)
        a.vx -= impulse * nx
        a.vy -= impulse * ny
        b.vx += impulse * nx
        b.vy += impulse * ny
    }
}
