package de.heldenakte.htbah

import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class DiceMotionTest {
    @Test fun percentilesHaveUnambiguousTensAndUnits() {
        for (i in 1..100) {
            val (tens, units) = trayFaces(100,listOf(i))
            assertEquals(i % 100,tens * 10 + units)
        }
        assertEquals(listOf(0,0,0,1,6,0),trayFaces(100,listOf(100,1,60)))
        assertEquals(listOf(1,10),trayFaces(10,listOf(1,10)))
    }

    @Test fun ignoreStartupNoiseTiltAndAContinuedShake() {
        val filter = TrayMotion()
        var t = 0L
        fun sample(x: Float, y: Float = 0f, z: Float = 9.81f) =
            filter.sample(x,y,z,0,t.also { t += 20_000_000L })
        repeat(30) { assertFalse(sample(0f)) }
        repeat(20) { assertFalse(sample(it / 5f)) }
        assertTrue(filter.tiltX < -1f)
        assertFalse(sample(16f))
        assertTrue(sample(-16f))
        repeat(12) { assertFalse(sample(if (it % 2 == 0) 16f else -16f)) }
        t += 2_000_000_000
        assertFalse(sample(15f))
        assertFalse(sample(-15f))
    }

    @Test fun rotationAndCollisionsAffectMotionButNeverLaunchTheThrow() {
        val filter = TrayMotion()
        filter.sample(0f,0f,9f,1,0L)
        repeat(40) { filter.sample(0f,3f,9f,1,20_000_000L * (it + 1)) }
        assertTrue(filter.tiltX > 2f)
        val tray = DiceMotion(2)
        val (left,right) = tray.bodies
        left.vx = 500f
        repeat(10) { tray.step(.008f,0f,0f) }
        assertTrue(right.vx > 0f)
        assertFalse(tray.launched)
        assertFalse(tray.stopped)
    }

    @Test fun impactsFollowActualContactsAndFadeWithSpeed() {
        fun die(speed: Float): DiceMotion {
            val tray = DiceMotion(1)
            tray.launch(0f,0f,Random(1))
            tray.bodies.single().apply {
                vx = speed
                vy = 0f
                vz = 0f
            }
            return tray
        }
        val idle = DiceMotion(1)
        idle.bodies.single().vx = 900f
        repeat(30) { assertNull(idle.step(.016f,0f,0f)) }
        val fast = die(720f)
        fast.bodies.single().x = DiceMotion.WIDTH - fast.radius
        val rail = requireNotNull(fast.step(.008f,0f,0f))
        assertEquals(Contact.RAIL, rail.contact)
        assertTrue(rail.x > DiceMotion.WIDTH / 2)
        val slow = die(200f)
        slow.bodies.single().x = DiceMotion.WIDTH - slow.radius
        assertTrue(requireNotNull(slow.step(.008f,0f,0f)).strength < rail.strength)
        val floor = die(0f)
        floor.bodies.single().vz = -170f
        assertEquals(Contact.FELT, floor.step(.008f,0f,0f)?.contact)
        val rolling = die(350f)
        assertTrue(List(14) { rolling.step(.016f,0f,0f) }.any { it?.contact == Contact.ROLL })
        val pair = DiceMotion(2)
        pair.launch(0f,0f,Random(1))
        pair.bodies.forEachIndexed { index, b ->
            b.vx = if (index == 0) 300f else -300f
            b.vy = 0f
        }
        assertEquals(Contact.DICE, pair.step(.04f,0f,0f)?.contact)
    }

    @Test fun rerollsReuseTheSettledPositionsAndRestartTheContactSounds() {
        val tray = DiceMotion(1)
        tray.launch(.15f, -.85f, Random(42))
        repeat(2) {
            tray.step(.08f, 0f, 0f)
            val age = tray.age
            tray.throwAgain()
            assertEquals(age, tray.age, 0f)
            val hits = List(110) { tray.step(.016f, 0f, 0f)?.contact }
            assertTrue(Contact.FELT in hits)
            assertTrue(Contact.ROLL in hits)
            assertTrue(tray.stopped)
            val body = tray.bodies.single()
            val position = body.x to body.y
            tray.throwAgain()
            assertEquals(position, body.x to body.y)
            assertEquals(0f, tray.age, 0f)
            assertTrue(tray.launched)
        }
    }

    @Test fun densePoolsLimitSoundBurstsAndStopAtRest() {
        val tray = DiceMotion(200)
        tray.launch(.8f,.3f,Random(12))
        var previous = -1f
        var count = 0
        repeat(240) {
            val hit = tray.step(.008f,0f,0f) ?: return@repeat
            assertTrue(tray.age - previous >= .05f)
            assertTrue(hit.strength in 0f..1f)
            assertTrue(hit.x in 0f..DiceMotion.WIDTH)
            previous = tray.age
            count++
        }
        assertTrue(count in 1..31)
        assertTrue(tray.stopped)
        assertNull(tray.step(.08f,8f,8f))
    }

    @Test fun allPoolSizesSettleAndStayInsideTheRails() {
        for (count in listOf(1,2,7,32,100,200)) {
            val tray = DiceMotion(count)
            tray.launch(.5f,-1f,Random(12))
            repeat(140) { tray.step(.016f,8f,-9f) }
            assertTrue(tray.stopped)
            val snapshot = tray.bodies.map { it.x to it.y }
            tray.launch(-1f,.5f)
            tray.step(.08f,5f,6f)
            assertEquals(snapshot, tray.bodies.map { it.x to it.y })
            for (b in tray.bodies) {
                assertTrue(b.x in tray.radius..(DiceMotion.WIDTH - tray.radius))
                assertTrue(b.y in tray.radius..(DiceMotion.HEIGHT - tray.radius))
                assertEquals(0f,b.z,.01f)
                assertEquals(0f,b.yaw,.01f)
                assertEquals(0f,b.pitch,.01f)
            }
        }
    }
}
