package dev.nacho.wibox.core.cloud.quii

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** A datagram can arrive cut at any point: it is dropped and the tunnel keeps listening. */
class RbUdpShortDatagramTest {
    private val loopback = InetAddress.getLoopbackAddress()

    private fun put(d: ByteArray, at: Int, value: Int) {
        for (i in 0..3) if (at + i < d.size) d[at + i] = (value shr (8 * i)).toByte()
    }

    private fun datagram(size: Int, status: Int) = ByteArray(size).also {
        put(it, 0, RbUdpConstants.MARKER.toInt())
        put(it, 0x14, status)
        put(it, 0x1C, -1)
        put(it, 0x20, size - 0x1C)
        put(it, 0x30, RbUdpConstants.CMD_CONNECT.toInt())
    }

    @Test
    fun `truncated control datagrams do not stop the receive loop`() =
        staysAlive((4..0x40).map { datagram(it, 0) })

    @Test
    fun `a connect frame cut after its header does not stop the receive loop`() =
        staysAlive(listOf(datagram(0x1C + 0x18, 0x1900)))

    private fun staysAlive(datagrams: List<ByteArray>) = runBlocking<Unit> {
        DatagramSocket(0, loopback).use { bell ->
            bell.soTimeout = 3000
            val socket = DatagramSocket(0, loopback)
            val failure = CompletableDeferred<Throwable>()
            val scope = CoroutineScope(
                SupervisorJob() + Dispatchers.Default + CoroutineExceptionHandler { _, e -> failure.complete(e) },
            )
            val tunnel = RbUdpTunnel(socket, InetSocketAddress(loopback, bell.localPort), "test")
            try {
                tunnel.start(scope)
                // The bootstrap packet says the tunnel is up.
                bell.receive(DatagramPacket(ByteArray(4096), 4096))
                for (raw in datagrams) bell.send(DatagramPacket(raw, raw.size, loopback, socket.localPort))
                assertNull(withTimeoutOrNull(1500) { failure.await() })
                // Still answering: a SYN_ACK gets the connect back.
                val synAck = RbUdpPackets.buildControl(0, 0, 0, 77, RbUdpConstants.CONTROL_SYN_ACK_STATUS)
                bell.send(DatagramPacket(synAck, synAck.size, loopback, socket.localPort))
                val answer = DatagramPacket(ByteArray(4096), 4096)
                bell.receive(answer)
                assertNotNull(answer.data)
            } finally {
                tunnel.close()
                scope.cancel()
                socket.close()
            }
        }
    }
}
