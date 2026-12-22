package de.heldenakte.htbah

import org.junit.Assert.*
import org.junit.Test

class TableProtocolTest {
    private val token = "1234567890123456789012_-"
    private val offer = "v=0\r\nm=application 9 UDP/DTLS/SCTP webrtc-datachannel\r\n" +
        "a=candidate:1 1 udp 100 127.0.0.1 55555 typ host\r\n"

    @Test fun invitationsRequireHttpsOutsideLocalNetworks() {
        for (host in listOf("localhost", "127.0.0.1", "10.1.1.1", "192.168.4.3", "172.16.0.1", "172.31.0.1")) {
            assertEquals(token, parseTableInvitation("http://$host:8787/join#$token")?.fragment)
        }
        for (host in listOf("example.org", "172.15.0.1", "172.32.0.1", "10.0.0.256", "010.0.0.1",
            "192.168.1.3.example.org", "203.0.113.1", "0.0.0.0", "169.254.1.1")) {
            assertNull(host, parseTableInvitation("http://$host/join#$token"))
        }
        assertEquals(token, parseTableInvitation("https://example.org/join#$token")?.fragment)
    }

    @Test fun invitationRequiresAnUnambiguousPathAndSecret() {
        for (url in listOf("https://a/join", "https://a/join#short", "https://a/join/#$token",
            "https://a/join?token=$token#$token", "https://user:pass@a/join#$token",
            "https://a/join#$token!", "file:///join#$token")) {
            assertNull(url, parseTableInvitation(url))
        }
    }

    @Test fun onlyDirectDataChannelsAreAccepted() {
        for (candidate in listOf("host", "srflx", "prflx")) {
            assertTrue(dataOnly(offer.replace("typ host", "typ $candidate")))
        }
        assertFalse(dataOnly(offer.replace("typ host", "typ relay")))
        assertFalse(dataOnly(offer.replace("typ host", "typ unknown")))
        assertFalse(dataOnly(offer + "m=audio 9 RTP/AVP 96\r\n"))
        assertFalse(dataOnly(offer.substringBefore("a=candidate:")))
        assertFalse(dataOnly(offer + "x".repeat(24000)))
    }
}
