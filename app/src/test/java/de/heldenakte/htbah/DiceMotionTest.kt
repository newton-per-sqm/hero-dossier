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
