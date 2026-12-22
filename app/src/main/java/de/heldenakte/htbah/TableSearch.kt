package de.heldenakte.htbah

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.SystemClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.MulticastSocket
import java.net.NetworkInterface
import java.net.SocketTimeoutException
import java.util.UUID

internal data class NearbyTable(val address: String, val code: String, val link: String)

// The sender must be on the selected interface's subnet. Never follow a host supplied in a reply.
internal fun nearbyTable(text: String, nonce: String, sender: Inet4Address, local: Inet4Address, prefix: Int): NearbyTable? {
    if (!sender.isSiteLocalAddress || prefix !in 1..32) return null
    for (bit in 0 until prefix) {
        val difference = sender.address[bit / 8].toInt() xor local.address[bit / 8].toInt()
        if (difference and (128 shr (bit % 8)) != 0) return null
    }
    val parts = text.split(' ')
    if (parts.size != 5 || parts[0] != "MM1" || parts[1] != nonce || !parts[3].matches(Regex("[A-Z0-9]{6}"))) return null
    val port = parts[2].toIntOrNull()?.takeIf { it in 1..65535 } ?: return null
    val address = "${sender.hostAddress}:$port"
    val link = "http://$address/join#${parts[4]}"
    return if (parseTableInvitation(link) == null) null else NearbyTable(address, parts[3], link)
}

/** A short, user-initiated LAN multicast query. No device name or hero information is sent. */
internal suspend fun searchTables(context: Context): List<NearbyTable> = withContext(Dispatchers.IO) {
    val manager = context.getSystemService(ConnectivityManager::class.java)
    val network = requireNotNull(manager.activeNetwork)
    val transports = requireNotNull(manager.getNetworkCapabilities(network))
    require(transports.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
        transports.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET))
    val link = requireNotNull(manager.getLinkProperties(network)?.linkAddresses
        ?.firstOrNull { it.address is Inet4Address && it.address.isSiteLocalAddress })
    val local = link.address as Inet4Address
    val group = InetAddress.getByName("239.255.87.87")
    val nonce = UUID.randomUUID().toString()
    val query = "MM1 $nonce".encodeToByteArray()
    val found = linkedSetOf<NearbyTable>()
    MulticastSocket().use { socket ->
        network.bindSocket(socket)
        socket.networkInterface = requireNotNull(NetworkInterface.getByInetAddress(local))
        socket.timeToLive = 1
        socket.soTimeout = 250
        val buffer = ByteArray(160)
        repeat(3) {
            ensureActive()
            socket.send(DatagramPacket(query, query.size, group, 48787))
            val until = SystemClock.elapsedRealtime() + 850
            while (SystemClock.elapsedRealtime() < until && found.size < 32) {
                ensureActive()
                val packet = DatagramPacket(buffer, buffer.size)
                try { socket.receive(packet) } catch (_: SocketTimeoutException) { continue }
                if (packet.port != 48787) continue
                val source = packet.address as? Inet4Address ?: continue
                nearbyTable(buffer.decodeToString(0, packet.length), nonce, source, local, link.prefixLength)
                    ?.let { found.add(it) }
            }
        }
    }
    found.toList()
}
