package de.heldenakte.htbah

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

private val inviteToken = Regex("[A-Za-z0-9_-]{24}")

private fun localAddress(host: String): Boolean {
    if (host == "localhost") return true
    val parts = host.split('.')
    if (parts.size != 4) return false
    val ip = parts.map {
        val n = it.toIntOrNull() ?: return false
        if (n !in 0..255 || it != n.toString()) return false
        n
    }
    return when (ip[0]) {
        10, 127 -> true
        172 -> ip[1] in 16..31
        192 -> ip[1] == 168
        else -> false
    }
}

/** Only an explicit LAN address or loopback can opt into HTTP signaling. */
internal fun parseTableInvitation(link: String): HttpUrl? = link.toHttpUrlOrNull()?.takeIf {
    it.encodedPath == "/join" && inviteToken.matches(it.encodedFragment.orEmpty()) &&
        it.username.isEmpty() && it.password.isEmpty() && it.query == null &&
        (it.isHttps || localAddress(it.host))
}
