package de.heldenakte.htbah

import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.google.zxing.qrcode.QRCodeWriter
import java.net.Inet4Address
import java.net.InetAddress
import org.junit.Assert.*
import org.junit.Test

class LivePartyTest {
    private val ticket = "1234567890123456789012_-"
    private val invite = "http://192.168.3.8:8787/join#$ticket"

    @Test fun wifiRepliesMustMatchTheSearchAndSubnet() {
        val local = InetAddress.getByName("192.168.3.15") as Inet4Address
        fun parse(msg: String, host: String = "192.168.3.8") =
            nearbyTable(msg, "test", InetAddress.getByName(host) as Inet4Address, local, 24)
        val reply = "MM1 test 8787 A12C87 $ticket"
        assertEquals(invite, parse(reply)?.link)
        assertNull(parse(reply, "192.168.4.8"))
        assertNull(parse(reply, "203.0.113.1"))
        assertNull(parse(reply.replace("test", "unrelated")))
        assertNull(parse(reply.replace("8787", "0")))
        assertNull(parse(reply.replace(ticket, "wrong")))
        assertNull(parse("$reply extra"))
    }

    @Test fun qrRoundTripPreservesTheSecretAndRejectsOtherDestinations() {
        fun scan(text: String): String {
            val bits = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 400, 400)
            val pixels = IntArray(400 * 400) { if (bits[it % 400, it / 400]) -0x1000000 else -1 }
            val source = RGBLuminanceSource(400, 400, pixels)
            return QRCodeReader().decode(BinaryBitmap(HybridBinarizer(source))).text
        }
        assertEquals(ticket, parseTableInvitation(scan(invite))?.fragment)
        assertNull(parseTableInvitation(scan("https://example.org/unrelated")))
    }

    @Test fun sheetIncludesComputedValuesAndOmitsPrivateFields() {
        val hero = Hero(id = "private-id", profile = Profile(name = "Mara", profession = "Scout",
            notes = "private-note", secrets = "private-secret", portrait = "private-portrait"),
            lifePoints = 82, skills = listOf(Skill(name = "Run", group = Group.HANDELN, points = 25)),
            inventory = listOf(Item(name = "Bow", description = "private-description", weapon = Weapon()),
                Item(name = "private-item")), campaignId = "private-campaign")
        val sheet = hero.liveSheet()
        assertEquals("Mara", sheet.name)
        assertEquals(28, sheet.skills.single().value)
        assertEquals(3, sheet.groups.first().aptitude)
        assertEquals(77, Rules.changeLife(hero, -5).liveSheet().hp)
        val json = sheetMessage(sheet)
        assertFalse(json.contains("private-"))
        assertTrue(json.contains("Bow"))
        assertEquals("""{"type":"sheet","sheet":null}""", sheetMessage(null))
    }
}
